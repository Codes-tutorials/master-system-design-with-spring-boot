import { Logger } from '../utils/Logger.js';

export class ActionExecutor {
    constructor() {
        this.logger = new Logger('ActionExecutor');
        this.retryAttempts = 3;
        this.retryDelay = 1000;
    }

    async executeAction(page, action, options = {}) {
        this.logger.info(`Executing action: ${action.action} - ${action.description}`);
        
        let lastError;
        
        for (let attempt = 1; attempt <= this.retryAttempts; attempt++) {
            try {
                const result = await this.performAction(page, action, options);
                
                if (attempt > 1) {
                    this.logger.info(`Action succeeded on attempt ${attempt}`);
                }
                
                return {
                    success: true,
                    result: result,
                    attempts: attempt
                };
                
            } catch (error) {
                lastError = error;
                this.logger.warn(`Action failed on attempt ${attempt}:`, error.message);
                
                if (attempt < this.retryAttempts) {
                    await this.delay(this.retryDelay * attempt);
                    
                    // Try to recover from common errors
                    await this.attemptRecovery(page, action, error);
                }
            }
        }
        
        return {
            success: false,
            error: lastError.message,
            attempts: this.retryAttempts
        };
    }

    async performAction(page, action, options) {
        switch (action.action) {
            case 'navigate':
                return await this.navigate(page, action);
                
            case 'click':
                return await this.click(page, action);
                
            case 'type':
                return await this.type(page, action);
                
            case 'wait':
                return await this.wait(page, action);
                
            case 'extract':
                return await this.extract(page, action);
                
            case 'scroll':
                return await this.scroll(page, action);
                
            case 'select':
                return await this.select(page, action);
                
            case 'hover':
                return await this.hover(page, action);
                
            case 'press_key':
                return await this.pressKey(page, action);
                
            case 'upload_file':
                return await this.uploadFile(page, action);
                
            default:
                throw new Error(`Unknown action type: ${action.action}`);
        }
    }

    async navigate(page, action) {
        const url = action.target || action.url;
        if (!url) {
            throw new Error('Navigate action requires a target URL');
        }

        await page.goto(url, {
            waitUntil: 'networkidle2',
            timeout: action.timeout || 30000
        });

        return {
            action: 'navigate',
            url: page.url(),
            title: await page.title()
        };
    }

    async click(page, action) {
        const selector = action.selector;
        if (!selector) {
            throw new Error('Click action requires a selector');
        }

        // Wait for element to be visible and clickable
        await page.waitForSelector(selector, { 
            visible: true, 
            timeout: action.timeout || 10000 
        });

        // Scroll element into view if needed
        await page.evaluate((sel) => {
            const element = document.querySelector(sel);
            if (element) {
                element.scrollIntoView({ behavior: 'smooth', block: 'center' });
            }
        }, selector);

        // Wait a bit for scroll to complete
        await this.delay(500);

        // Try different click methods
        try {
            await page.click(selector);
        } catch (error) {
            // Fallback to JavaScript click
            this.logger.warn('Regular click failed, trying JavaScript click');
            await page.evaluate((sel) => {
                const element = document.querySelector(sel);
                if (element) {
                    element.click();
                } else {
                    throw new Error(`Element not found: ${sel}`);
                }
            }, selector);
        }

        return {
            action: 'click',
            selector: selector,
            url: page.url()
        };
    }

    async type(page, action) {
        const selector = action.selector;
        const text = action.text;
        
        if (!selector || text === undefined) {
            throw new Error('Type action requires selector and text');
        }

        await page.waitForSelector(selector, { 
            visible: true, 
            timeout: action.timeout || 10000 
        });

        // Clear existing content first
        await page.focus(selector);
        await page.keyboard.down('Control');
        await page.keyboard.press('KeyA');
        await page.keyboard.up('Control');
        await page.keyboard.press('Backspace');

        // Type the new text
        await page.type(selector, text, { 
            delay: action.delay || 50 
        });

        return {
            action: 'type',
            selector: selector,
            text: text,
            length: text.length
        };
    }

    async wait(page, action) {
        const condition = action.condition || action.target;
        const timeout = action.timeout || 5000;

        if (condition.startsWith('selector:')) {
            const selector = condition.replace('selector:', '');
            await page.waitForSelector(selector, { timeout });
            return { action: 'wait', condition: 'selector', selector };
            
        } else if (condition === 'load' || condition === 'networkidle') {
            await page.waitForLoadState('networkidle', { timeout });
            return { action: 'wait', condition: 'networkidle' };
            
        } else if (condition === 'navigation') {
            await page.waitForNavigation({ 
                waitUntil: 'networkidle2', 
                timeout 
            });
            return { action: 'wait', condition: 'navigation' };
            
        } else if (typeof condition === 'number') {
            await this.delay(condition);
            return { action: 'wait', condition: 'timeout', duration: condition };
            
        } else {
            // Custom condition - evaluate as JavaScript
            await page.waitForFunction(condition, { timeout });
            return { action: 'wait', condition: 'custom', function: condition };
        }
    }

    async extract(page, action) {
        const selector = action.selector;
        const attribute = action.attribute || 'textContent';
        
        if (!selector) {
            throw new Error('Extract action requires a selector');
        }

        const data = await page.evaluate((sel, attr) => {
            const elements = document.querySelectorAll(sel);
            const results = [];
            
            elements.forEach(el => {
                let value;
                
                switch (attr) {
                    case 'textContent':
                        value = el.textContent?.trim();
                        break;
                    case 'innerHTML':
                        value = el.innerHTML;
                        break;
                    case 'href':
                        value = el.href;
                        break;
                    case 'src':
                        value = el.src;
                        break;
                    case 'value':
                        value = el.value;
                        break;
                    default:
                        value = el.getAttribute(attr);
                }
                
                if (value !== null && value !== undefined) {
                    results.push(value);
                }
            });
            
            return results;
        }, selector, attribute);

        return {
            action: 'extract',
            selector: selector,
            attribute: attribute,
            data: data,
            count: data.length
        };
    }

    async scroll(page, action) {
        const direction = action.direction || 'down';
        const amount = action.amount || 500;
        const target = action.target; // Optional: scroll to specific element

        if (target) {
            // Scroll to specific element
            await page.evaluate((sel) => {
                const element = document.querySelector(sel);
                if (element) {
                    element.scrollIntoView({ behavior: 'smooth', block: 'center' });
                }
            }, target);
        } else {
            // Scroll by amount
            const scrollY = direction === 'down' ? amount : -amount;
            const scrollX = direction === 'right' ? amount : direction === 'left' ? -amount : 0;
            
            await page.evaluate((x, y) => {
                window.scrollBy(x, y);
            }, scrollX, scrollY);
        }

        await this.delay(1000); // Wait for scroll to complete

        return {
            action: 'scroll',
            direction: direction,
            amount: amount,
            target: target
        };
    }

    async select(page, action) {
        const selector = action.selector;
        const value = action.value || action.text;
        
        if (!selector || !value) {
            throw new Error('Select action requires selector and value');
        }

        await page.waitForSelector(selector, { 
            visible: true, 
            timeout: action.timeout || 10000 
        });

        await page.select(selector, value);

        return {
            action: 'select',
            selector: selector,
            value: value
        };
    }

    async hover(page, action) {
        const selector = action.selector;
        
        if (!selector) {
            throw new Error('Hover action requires a selector');
        }

        await page.waitForSelector(selector, { 
            visible: true, 
            timeout: action.timeout || 10000 
        });

        await page.hover(selector);

        return {
            action: 'hover',
            selector: selector
        };
    }

    async pressKey(page, action) {
        const key = action.key;
        const modifiers = action.modifiers || [];
        
        if (!key) {
            throw new Error('Press key action requires a key');
        }

        // Press modifier keys
        for (const modifier of modifiers) {
            await page.keyboard.down(modifier);
        }

        // Press the main key
        await page.keyboard.press(key);

        // Release modifier keys
        for (const modifier of modifiers.reverse()) {
            await page.keyboard.up(modifier);
        }

        return {
            action: 'press_key',
            key: key,
            modifiers: modifiers
        };
    }

    async uploadFile(page, action) {
        const selector = action.selector;
        const filePath = action.filePath;
        
        if (!selector || !filePath) {
            throw new Error('Upload file action requires selector and filePath');
        }

        const inputElement = await page.$(selector);
        if (!inputElement) {
            throw new Error(`File input element not found: ${selector}`);
        }

        await inputElement.uploadFile(filePath);

        return {
            action: 'upload_file',
            selector: selector,
            filePath: filePath
        };
    }

    async attemptRecovery(page, action, error) {
        this.logger.info('Attempting recovery from error:', error.message);
        
        try {
            // Common recovery strategies
            if (error.message.includes('timeout') || error.message.includes('not found')) {
                // Wait a bit longer and refresh if needed
                await this.delay(2000);
                
                // Try refreshing the page if it's a navigation-related error
                if (action.action === 'navigate') {
                    await page.reload({ waitUntil: 'networkidle2' });
                }
            }
            
            if (error.message.includes('not clickable') || error.message.includes('not visible')) {
                // Scroll to make element visible
                if (action.selector) {
                    await page.evaluate((sel) => {
                        const element = document.querySelector(sel);
                        if (element) {
                            element.scrollIntoView({ behavior: 'smooth', block: 'center' });
                        }
                    }, action.selector);
                    
                    await this.delay(1000);
                }
            }
            
        } catch (recoveryError) {
            this.logger.warn('Recovery attempt failed:', recoveryError.message);
        }
    }

    async delay(ms) {
        return new Promise(resolve => setTimeout(resolve, ms));
    }

    // Utility method to check if an element exists
    async elementExists(page, selector) {
        try {
            const element = await page.$(selector);
            return element !== null;
        } catch {
            return false;
        }
    }

    // Utility method to get element text
    async getElementText(page, selector) {
        try {
            return await page.$eval(selector, el => el.textContent?.trim());
        } catch {
            return null;
        }
    }

    // Utility method to check if element is visible
    async isElementVisible(page, selector) {
        try {
            return await page.$eval(selector, el => {
                const style = window.getComputedStyle(el);
                return style.display !== 'none' && 
                       style.visibility !== 'hidden' && 
                       style.opacity !== '0';
            });
        } catch {
            return false;
        }
    }
}
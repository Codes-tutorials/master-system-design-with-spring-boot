import puppeteer from 'puppeteer';
import { OpenAIService } from '../services/OpenAIService.js';
import { PageAnalyzer } from '../services/PageAnalyzer.js';
import { ActionExecutor } from '../services/ActionExecutor.js';
import { TaskPlanner } from '../services/TaskPlanner.js';
import { Logger } from '../utils/Logger.js';

export class AgenticBrowser {
    constructor(config = {}) {
        this.config = {
            headless: config.headless ?? false,
            viewport: config.viewport ?? { width: 1920, height: 1080 },
            timeout: config.timeout ?? 30000,
            ...config
        };
        
        this.browser = null;
        this.page = null;
        this.logger = new Logger('AgenticBrowser');
        
        // Initialize services
        this.openaiService = new OpenAIService(config.openaiApiKey);
        this.pageAnalyzer = new PageAnalyzer();
        this.actionExecutor = new ActionExecutor();
        this.taskPlanner = new TaskPlanner(this.openaiService);
    }

    async initialize() {
        try {
            this.logger.info('Initializing browser...');
            
            this.browser = await puppeteer.launch({
                headless: this.config.headless,
                args: [
                    '--no-sandbox',
                    '--disable-setuid-sandbox',
                    '--disable-dev-shm-usage',
                    '--disable-accelerated-2d-canvas',
                    '--no-first-run',
                    '--no-zygote',
                    '--disable-gpu'
                ]
            });

            this.page = await this.browser.newPage();
            await this.page.setViewport(this.config.viewport);
            
            // Set user agent to avoid detection
            await this.page.setUserAgent(
                'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36'
            );

            // Enable request interception for better control
            await this.page.setRequestInterception(true);
            this.page.on('request', (request) => {
                // Block unnecessary resources to speed up loading
                if (['image', 'stylesheet', 'font'].includes(request.resourceType())) {
                    request.abort();
                } else {
                    request.continue();
                }
            });

            this.logger.info('Browser initialized successfully');
            
        } catch (error) {
            this.logger.error('Failed to initialize browser:', error);
            throw error;
        }
    }

    async executeTask(taskDescription, options = {}) {
        try {
            this.logger.info(`Executing task: ${taskDescription}`);
            
            const { onProgress, onAction, onAnalysis, maxSteps = 10 } = options;
            
            // Plan the task into steps
            const plan = await this.taskPlanner.createPlan(taskDescription, { maxSteps });
            this.logger.info('Task plan created:', plan);
            
            if (onProgress) onProgress(0, plan.steps.length, 'Task plan created');
            
            const results = [];
            
            for (let i = 0; i < plan.steps.length; i++) {
                const step = plan.steps[i];
                this.logger.info(`Executing step ${i + 1}/${plan.steps.length}: ${step.description}`);
                
                if (onProgress) onProgress(i + 1, plan.steps.length, step.description);
                
                try {
                    if (onAction) onAction(`Executing: ${step.description}`);
                    
                    const result = await this.executeStep(step);
                    results.push({
                        step: step.description,
                        success: true,
                        result: result
                    });
                    
                    // Wait between steps to avoid being too aggressive
                    await this.page.waitForTimeout(1000);
                    
                } catch (stepError) {
                    this.logger.error(`Step failed: ${step.description}`, stepError);
                    results.push({
                        step: step.description,
                        success: false,
                        error: stepError.message
                    });
                    
                    // Decide whether to continue or abort based on step criticality
                    if (step.critical) {
                        throw new Error(`Critical step failed: ${step.description}`);
                    }
                }
            }
            
            const summary = `Completed ${results.filter(r => r.success).length}/${results.length} steps successfully`;
            
            return {
                taskDescription,
                success: true,
                results,
                summary,
                finalUrl: this.page.url(),
                screenshot: await this.takeScreenshot()
            };
            
        } catch (error) {
            this.logger.error('Task execution failed:', error);
            return {
                taskDescription,
                success: false,
                error: error.message,
                finalUrl: this.page?.url(),
                screenshot: await this.takeScreenshot()
            };
        }
    }

    async executeStep(step) {
        switch (step.action) {
            case 'navigate':
                return await this.navigate(step.target);
                
            case 'click':
                return await this.click(step.selector);
                
            case 'type':
                return await this.type(step.selector, step.text);
                
            case 'wait':
                return await this.wait(step.condition, step.timeout);
                
            case 'extract':
                return await this.extractData(step.selector, step.attribute);
                
            case 'scroll':
                return await this.scroll(step.direction, step.amount);
                
            case 'analyze':
                return await this.analyzePage();
                
            default:
                throw new Error(`Unknown action: ${step.action}`);
        }
    }

    async navigateTo(url) {
        return await this.navigate(url);
    }

    async navigate(url) {
        this.logger.info(`Navigating to: ${url}`);
        await this.page.goto(url, { 
            waitUntil: 'networkidle2',
            timeout: this.config.timeout 
        });
        return { url: this.page.url() };
    }

    async click(selector) {
        this.logger.info(`Clicking element: ${selector}`);
        
        // If selector is not provided, analyze page to find clickable element
        if (!selector) {
            const analysis = await this.analyzePage();
            selector = await this.openaiService.findBestSelector(analysis, 'clickable element');
        }
        
        await this.page.waitForSelector(selector, { timeout: this.config.timeout });
        await this.page.click(selector);
        
        return { clicked: selector };
    }

    async type(selector, text) {
        this.logger.info(`Typing "${text}" into: ${selector}`);
        
        await this.page.waitForSelector(selector, { timeout: this.config.timeout });
        await this.page.focus(selector);
        await this.page.keyboard.type(text, { delay: 100 });
        
        return { typed: text, into: selector };
    }

    async wait(condition, timeout = 5000) {
        this.logger.info(`Waiting for condition: ${condition}`);
        
        if (condition.startsWith('selector:')) {
            const selector = condition.replace('selector:', '');
            await this.page.waitForSelector(selector, { timeout });
        } else if (condition === 'load') {
            await this.page.waitForLoadState('networkidle');
        } else {
            await this.page.waitForTimeout(timeout);
        }
        
        return { waited: condition };
    }

    async extractData(selector, attribute = 'textContent') {
        this.logger.info(`Extracting data from: ${selector}`);
        
        const data = await this.page.evaluate((sel, attr) => {
            const elements = document.querySelectorAll(sel);
            return Array.from(elements).map(el => {
                if (attr === 'textContent') return el.textContent?.trim();
                if (attr === 'innerHTML') return el.innerHTML;
                if (attr === 'href') return el.href;
                if (attr === 'src') return el.src;
                return el.getAttribute(attr);
            });
        }, selector, attribute);
        
        return { extracted: data, from: selector };
    }

    async scroll(direction = 'down', amount = 500) {
        this.logger.info(`Scrolling ${direction} by ${amount}px`);
        
        const scrollY = direction === 'down' ? amount : -amount;
        await this.page.evaluate((y) => {
            window.scrollBy(0, y);
        }, scrollY);
        
        return { scrolled: direction, amount };
    }

    async analyzePage() {
        this.logger.info('Analyzing current page...');
        
        const pageInfo = await this.page.evaluate(() => {
            return {
                url: window.location.href,
                title: document.title,
                html: document.documentElement.outerHTML
            };
        });
        
        const analysis = await this.pageAnalyzer.analyze(pageInfo);
        return analysis;
    }

    async takeScreenshot() {
        try {
            const screenshot = await this.page.screenshot({ 
                encoding: 'base64',
                fullPage: false 
            });
            return screenshot;
        } catch (error) {
            this.logger.error('Failed to take screenshot:', error);
            return null;
        }
    }

    async close() {
        try {
            if (this.page) {
                await this.page.close();
            }
            if (this.browser) {
                await this.browser.close();
            }
            this.logger.info('Browser closed successfully');
        } catch (error) {
            this.logger.error('Error closing browser:', error);
        }
    }

    // Utility methods
    async getCurrentUrl() {
        return this.page?.url();
    }

    async getPageTitle() {
        return await this.page?.title();
    }

    async isElementVisible(selector) {
        try {
            const element = await this.page.$(selector);
            return element !== null;
        } catch {
            return false;
        }
    }

    async waitForNavigation(options = {}) {
        return await this.page.waitForNavigation({
            waitUntil: 'networkidle2',
            timeout: this.config.timeout,
            ...options
        });
    }
}
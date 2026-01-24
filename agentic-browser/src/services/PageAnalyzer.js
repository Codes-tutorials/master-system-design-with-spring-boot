import * as cheerio from 'cheerio';
import { Logger } from '../utils/Logger.js';

export class PageAnalyzer {
    constructor() {
        this.logger = new Logger('PageAnalyzer');
    }

    async analyze(pageInfo) {
        try {
            const $ = cheerio.load(pageInfo.html);
            
            const analysis = {
                url: pageInfo.url,
                title: pageInfo.title,
                elements: this.extractElements($),
                forms: this.extractForms($),
                links: this.extractLinks($),
                images: this.extractImages($),
                scripts: this.extractScripts($),
                meta: this.extractMeta($),
                structure: this.analyzeStructure($),
                interactiveElements: this.findInteractiveElements($)
            };

            this.logger.info(`Analyzed page: ${pageInfo.title}`);
            return analysis;
            
        } catch (error) {
            this.logger.error('Error analyzing page:', error);
            throw error;
        }
    }

    extractElements($) {
        const elements = [];
        
        // Common interactive elements
        const selectors = [
            'button',
            'input',
            'select',
            'textarea',
            'a[href]',
            '[onclick]',
            '[role="button"]',
            '.btn',
            '.button'
        ];

        selectors.forEach(selector => {
            $(selector).each((i, el) => {
                const $el = $(el);
                elements.push({
                    tag: el.tagName.toLowerCase(),
                    selector: this.generateSelector($, el),
                    text: $el.text().trim().substring(0, 100),
                    attributes: this.getAttributes(el),
                    position: this.getElementPosition($el),
                    visible: this.isElementVisible($el)
                });
            });
        });

        return elements;
    }

    extractForms($) {
        const forms = [];
        
        $('form').each((i, form) => {
            const $form = $(form);
            const inputs = [];
            
            $form.find('input, select, textarea').each((j, input) => {
                const $input = $(input);
                inputs.push({
                    type: $input.attr('type') || input.tagName.toLowerCase(),
                    name: $input.attr('name'),
                    id: $input.attr('id'),
                    placeholder: $input.attr('placeholder'),
                    required: $input.attr('required') !== undefined,
                    selector: this.generateSelector($, input)
                });
            });

            forms.push({
                action: $form.attr('action'),
                method: $form.attr('method') || 'GET',
                selector: this.generateSelector($, form),
                inputs: inputs,
                submitButton: this.findSubmitButton($form)
            });
        });

        return forms;
    }

    extractLinks($) {
        const links = [];
        
        $('a[href]').each((i, link) => {
            const $link = $(link);
            const href = $link.attr('href');
            
            if (href && !href.startsWith('#')) {
                links.push({
                    href: href,
                    text: $link.text().trim(),
                    title: $link.attr('title'),
                    selector: this.generateSelector($, link),
                    external: href.startsWith('http') && !href.includes(new URL(pageInfo.url).hostname)
                });
            }
        });

        return links;
    }

    extractImages($) {
        const images = [];
        
        $('img').each((i, img) => {
            const $img = $(img);
            images.push({
                src: $img.attr('src'),
                alt: $img.attr('alt'),
                title: $img.attr('title'),
                selector: this.generateSelector($, img)
            });
        });

        return images;
    }

    extractScripts($) {
        const scripts = [];
        
        $('script').each((i, script) => {
            const $script = $(script);
            const src = $script.attr('src');
            
            if (src) {
                scripts.push({
                    src: src,
                    type: $script.attr('type') || 'text/javascript'
                });
            }
        });

        return scripts;
    }

    extractMeta($) {
        const meta = {};
        
        $('meta').each((i, metaEl) => {
            const $meta = $(metaEl);
            const name = $meta.attr('name') || $meta.attr('property');
            const content = $meta.attr('content');
            
            if (name && content) {
                meta[name] = content;
            }
        });

        return meta;
    }

    analyzeStructure($) {
        return {
            hasHeader: $('header, .header, #header').length > 0,
            hasNavigation: $('nav, .nav, .navigation').length > 0,
            hasMain: $('main, .main, #main').length > 0,
            hasFooter: $('footer, .footer, #footer').length > 0,
            hasSidebar: $('aside, .sidebar, .side-bar').length > 0,
            totalElements: $('*').length,
            textNodes: this.countTextNodes($),
            headingStructure: this.analyzeHeadings($)
        };
    }

    findInteractiveElements($) {
        const interactive = [];
        
        // Elements that can be clicked or interacted with
        const interactiveSelectors = [
            'button:not([disabled])',
            'input:not([disabled])',
            'select:not([disabled])',
            'textarea:not([disabled])',
            'a[href]:not([href="#"])',
            '[onclick]',
            '[role="button"]',
            '[tabindex]:not([tabindex="-1"])',
            '.clickable',
            '.btn:not(.disabled)',
            '.button:not(.disabled)'
        ];

        interactiveSelectors.forEach(selector => {
            $(selector).each((i, el) => {
                const $el = $(el);
                if (this.isElementVisible($el)) {
                    interactive.push({
                        selector: this.generateSelector($, el),
                        type: this.getInteractionType(el),
                        text: $el.text().trim().substring(0, 50),
                        ariaLabel: $el.attr('aria-label'),
                        title: $el.attr('title')
                    });
                }
            });
        });

        return interactive;
    }

    generateSelector($, element) {
        const $el = $(element);
        
        // Try ID first
        const id = $el.attr('id');
        if (id && /^[a-zA-Z][\w-]*$/.test(id)) {
            return `#${id}`;
        }

        // Try unique class combinations
        const classes = $el.attr('class');
        if (classes) {
            const classArray = classes.split(/\s+/).filter(c => c.length > 0);
            for (const cls of classArray) {
                if (/^[a-zA-Z][\w-]*$/.test(cls)) {
                    const selector = `.${cls}`;
                    if ($(selector).length === 1) {
                        return selector;
                    }
                }
            }
        }

        // Try name attribute
        const name = $el.attr('name');
        if (name) {
            const selector = `[name="${name}"]`;
            if ($(selector).length === 1) {
                return selector;
            }
        }

        // Try data attributes
        const dataAttrs = Object.keys($el.get(0).attribs || {})
            .filter(attr => attr.startsWith('data-'));
        
        for (const attr of dataAttrs) {
            const value = $el.attr(attr);
            const selector = `[${attr}="${value}"]`;
            if ($(selector).length === 1) {
                return selector;
            }
        }

        // Fall back to tag + text content for unique elements
        const tag = element.tagName.toLowerCase();
        const text = $el.text().trim();
        if (text.length > 0 && text.length < 50) {
            const selector = `${tag}:contains("${text}")`;
            if ($(selector).length === 1) {
                return selector;
            }
        }

        // Generate path-based selector as last resort
        return this.generatePathSelector($, element);
    }

    generatePathSelector($, element) {
        const path = [];
        let current = element;

        while (current && current.tagName) {
            const tag = current.tagName.toLowerCase();
            const $current = $(current);
            const siblings = $current.siblings(tag);
            
            if (siblings.length > 0) {
                const index = siblings.addBack().index(current) + 1;
                path.unshift(`${tag}:nth-child(${index})`);
            } else {
                path.unshift(tag);
            }
            
            current = current.parent?.[0];
            
            // Stop at body or after 5 levels to avoid overly long selectors
            if (!current || tag === 'body' || path.length >= 5) {
                break;
            }
        }

        return path.join(' > ');
    }

    getAttributes(element) {
        const attrs = {};
        if (element.attribs) {
            Object.keys(element.attribs).forEach(key => {
                attrs[key] = element.attribs[key];
            });
        }
        return attrs;
    }

    getElementPosition($el) {
        // This would need to be implemented with actual DOM measurements
        // For now, return placeholder data
        return { x: 0, y: 0, width: 0, height: 0 };
    }

    isElementVisible($el) {
        // Basic visibility check - in real implementation, this would check
        // computed styles, display, visibility, opacity, etc.
        const style = $el.attr('style') || '';
        return !style.includes('display:none') && !style.includes('visibility:hidden');
    }

    findSubmitButton($form) {
        const submitBtn = $form.find('input[type="submit"], button[type="submit"], button:not([type])').first();
        if (submitBtn.length > 0) {
            return {
                selector: this.generateSelector($form.parent(), submitBtn[0]),
                text: submitBtn.val() || submitBtn.text().trim()
            };
        }
        return null;
    }

    getInteractionType(element) {
        const tag = element.tagName.toLowerCase();
        const type = element.attribs?.type;
        
        if (tag === 'button' || type === 'button' || type === 'submit') return 'click';
        if (tag === 'input' && ['text', 'email', 'password', 'search'].includes(type)) return 'type';
        if (tag === 'textarea') return 'type';
        if (tag === 'select') return 'select';
        if (tag === 'a') return 'click';
        if (element.attribs?.onclick) return 'click';
        
        return 'click'; // default
    }

    countTextNodes($) {
        let count = 0;
        $('*').contents().each((i, node) => {
            if (node.type === 'text' && node.data.trim().length > 0) {
                count++;
            }
        });
        return count;
    }

    analyzeHeadings($) {
        const headings = [];
        $('h1, h2, h3, h4, h5, h6').each((i, heading) => {
            const $heading = $(heading);
            headings.push({
                level: parseInt(heading.tagName.charAt(1)),
                text: $heading.text().trim(),
                selector: this.generateSelector($, heading)
            });
        });
        return headings;
    }
}
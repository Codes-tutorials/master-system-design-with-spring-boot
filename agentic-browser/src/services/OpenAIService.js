import OpenAI from 'openai';
import { Logger } from '../utils/Logger.js';

export class OpenAIService {
    constructor(apiKey) {
        if (!apiKey) {
            throw new Error('OpenAI API key is required');
        }
        
        this.client = new OpenAI({ apiKey });
        this.logger = new Logger('OpenAIService');
        this.model = process.env.OPENAI_MODEL || 'gpt-4-turbo-preview';
    }

    async analyzePageForActions(pageContent, task) {
        try {
            const prompt = `
You are an AI browser automation expert. Analyze the following webpage content and determine what actions need to be taken to complete the task.

Task: ${task}

Page Content:
${pageContent}

Please provide a JSON response with the following structure:
{
    "actions": [
        {
            "action": "navigate|click|type|wait|extract|scroll",
            "selector": "CSS selector (if applicable)",
            "text": "text to type (if applicable)",
            "target": "URL or element description",
            "description": "Human readable description of the action",
            "critical": true/false
        }
    ],
    "reasoning": "Explanation of why these actions were chosen"
}

Focus on:
1. Finding the most reliable CSS selectors
2. Handling dynamic content
3. Waiting for elements to load
4. Error handling and fallbacks
`;

            const response = await this.client.chat.completions.create({
                model: this.model,
                messages: [
                    {
                        role: 'system',
                        content: 'You are an expert web automation AI that provides precise, actionable instructions for browser automation.'
                    },
                    {
                        role: 'user',
                        content: prompt
                    }
                ],
                temperature: 0.1,
                max_tokens: 2000
            });

            const content = response.choices[0].message.content;
            return JSON.parse(content);
            
        } catch (error) {
            this.logger.error('Error analyzing page for actions:', error);
            throw error;
        }
    }

    async findBestSelector(pageAnalysis, elementDescription) {
        try {
            const prompt = `
Given the following page analysis, find the best CSS selector for: ${elementDescription}

Page Analysis:
${JSON.stringify(pageAnalysis, null, 2)}

Return only the CSS selector string, nothing else. Choose the most specific and reliable selector.
Examples of good selectors:
- button[type="submit"]
- input[name="search"]
- a[href*="login"]
- .search-button
- #submit-btn

Avoid generic selectors like div, span, or nth-child unless absolutely necessary.
`;

            const response = await this.client.chat.completions.create({
                model: this.model,
                messages: [
                    {
                        role: 'system',
                        content: 'You are a CSS selector expert. Provide only the most reliable CSS selector.'
                    },
                    {
                        role: 'user',
                        content: prompt
                    }
                ],
                temperature: 0,
                max_tokens: 100
            });

            return response.choices[0].message.content.trim();
            
        } catch (error) {
            this.logger.error('Error finding selector:', error);
            throw error;
        }
    }

    async extractInformation(pageContent, extractionQuery) {
        try {
            const prompt = `
Extract the following information from the webpage content:

Query: ${extractionQuery}

Page Content:
${pageContent}

Please provide a JSON response with the extracted information:
{
    "extracted_data": "the requested information",
    "confidence": 0.0-1.0,
    "source_location": "description of where the data was found"
}
`;

            const response = await this.client.chat.completions.create({
                model: this.model,
                messages: [
                    {
                        role: 'system',
                        content: 'You are an expert at extracting specific information from web pages.'
                    },
                    {
                        role: 'user',
                        content: prompt
                    }
                ],
                temperature: 0.1,
                max_tokens: 1000
            });

            const content = response.choices[0].message.content;
            return JSON.parse(content);
            
        } catch (error) {
            this.logger.error('Error extracting information:', error);
            throw error;
        }
    }

    async analyzeScreenshot(screenshot, task) {
        try {
            const response = await this.client.chat.completions.create({
                model: 'gpt-4-vision-preview',
                messages: [
                    {
                        role: 'user',
                        content: [
                            {
                                type: 'text',
                                text: `Analyze this screenshot and determine what actions should be taken to complete the task: ${task}
                                
                                Provide a JSON response with:
                                {
                                    "visible_elements": ["list of important UI elements"],
                                    "suggested_actions": ["list of actions to take"],
                                    "current_state": "description of current page state"
                                }`
                            },
                            {
                                type: 'image_url',
                                image_url: {
                                    url: `data:image/png;base64,${screenshot}`
                                }
                            }
                        ]
                    }
                ],
                max_tokens: 1000
            });

            const content = response.choices[0].message.content;
            return JSON.parse(content);
            
        } catch (error) {
            this.logger.error('Error analyzing screenshot:', error);
            throw error;
        }
    }

    async generateSearchQuery(task) {
        try {
            const prompt = `
Convert the following task into an effective search query:

Task: ${task}

Return only the search query string, optimized for search engines.
`;

            const response = await this.client.chat.completions.create({
                model: this.model,
                messages: [
                    {
                        role: 'system',
                        content: 'You are an expert at creating effective search queries.'
                    },
                    {
                        role: 'user',
                        content: prompt
                    }
                ],
                temperature: 0.3,
                max_tokens: 100
            });

            return response.choices[0].message.content.trim();
            
        } catch (error) {
            this.logger.error('Error generating search query:', error);
            throw error;
        }
    }

    async shouldContinueTask(currentState, originalTask, stepResults) {
        try {
            const prompt = `
Analyze whether the task has been completed or should continue:

Original Task: ${originalTask}
Current State: ${JSON.stringify(currentState)}
Step Results: ${JSON.stringify(stepResults)}

Respond with JSON:
{
    "should_continue": true/false,
    "completion_percentage": 0-100,
    "next_action": "description of what should happen next",
    "reasoning": "explanation of the decision"
}
`;

            const response = await this.client.chat.completions.create({
                model: this.model,
                messages: [
                    {
                        role: 'system',
                        content: 'You are an expert at evaluating task completion in web automation.'
                    },
                    {
                        role: 'user',
                        content: prompt
                    }
                ],
                temperature: 0.1,
                max_tokens: 500
            });

            const content = response.choices[0].message.content;
            return JSON.parse(content);
            
        } catch (error) {
            this.logger.error('Error evaluating task continuation:', error);
            throw error;
        }
    }
}
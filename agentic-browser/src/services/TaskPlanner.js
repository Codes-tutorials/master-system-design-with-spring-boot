import { Logger } from '../utils/Logger.js';

export class TaskPlanner {
    constructor(openaiService) {
        this.openaiService = openaiService;
        this.logger = new Logger('TaskPlanner');
    }

    async createPlan(taskDescription, options = {}) {
        try {
            this.logger.info(`Creating plan for task: ${taskDescription}`);
            
            const { maxSteps = 10 } = options;
            
            const prompt = `
You are an expert web automation planner. Break down the following task into specific, actionable steps.

Task: ${taskDescription}

Create a detailed plan with the following JSON structure:
{
    "task": "${taskDescription}",
    "steps": [
        {
            "id": 1,
            "action": "navigate|click|type|wait|extract|scroll|analyze",
            "description": "Human readable description",
            "target": "URL or element description",
            "selector": "CSS selector (if applicable)",
            "text": "text to type (if applicable)",
            "timeout": 5000,
            "critical": true/false,
            "fallback": "alternative action if this fails"
        }
    ],
    "success_criteria": "How to determine if the task is complete",
    "estimated_duration": "estimated time in seconds"
}

IMPORTANT: Limit the plan to a maximum of ${maxSteps} steps. Focus on the most essential actions.

Guidelines:
1. Start with navigation if a URL is mentioned or implied
2. Include wait steps after navigation and before interactions
3. Use analyze steps to understand page content when needed
4. Mark critical steps that would cause task failure
5. Include fallback strategies for important steps
6. Be specific with selectors when possible
7. Consider common web patterns (search, login, forms, etc.)
8. Keep the plan concise and focused on the main objective

Common task patterns:
- Search: navigate → wait → type in search → click search button → wait → extract results
- Login: navigate → wait → type username → type password → click login → wait
- Form filling: navigate → wait → fill fields → submit → wait for confirmation
- Data extraction: navigate → wait → analyze → extract specific data
`;

            const response = await this.openaiService.client.chat.completions.create({
                model: this.openaiService.model,
                messages: [
                    {
                        role: 'system',
                        content: 'You are an expert web automation planner. Create detailed, executable plans for web tasks.'
                    },
                    {
                        role: 'user',
                        content: prompt
                    }
                ],
                temperature: 0.1,
                max_tokens: 2000
            });

            const plan = JSON.parse(response.choices[0].message.content);
            
            // Validate and enhance the plan
            this.validatePlan(plan);
            this.enhancePlan(plan);
            
            this.logger.info(`Created plan with ${plan.steps.length} steps`);
            return plan;
            
        } catch (error) {
            this.logger.error('Error creating task plan:', error);
            throw error;
        }
    }

    validatePlan(plan) {
        if (!plan.steps || !Array.isArray(plan.steps)) {
            throw new Error('Plan must contain a steps array');
        }

        plan.steps.forEach((step, index) => {
            if (!step.action) {
                throw new Error(`Step ${index + 1} missing action`);
            }
            
            if (!step.description) {
                throw new Error(`Step ${index + 1} missing description`);
            }

            // Validate action types
            const validActions = ['navigate', 'click', 'type', 'wait', 'extract', 'scroll', 'analyze'];
            if (!validActions.includes(step.action)) {
                throw new Error(`Step ${index + 1} has invalid action: ${step.action}`);
            }

            // Ensure required fields for specific actions
            if (step.action === 'navigate' && !step.target) {
                throw new Error(`Navigate step ${index + 1} missing target URL`);
            }
            
            if (step.action === 'type' && !step.text) {
                throw new Error(`Type step ${index + 1} missing text`);
            }
        });
    }

    enhancePlan(plan) {
        // Add default timeouts
        plan.steps.forEach(step => {
            if (!step.timeout) {
                step.timeout = this.getDefaultTimeout(step.action);
            }
            
            if (step.critical === undefined) {
                step.critical = this.isCriticalAction(step.action);
            }
            
            // Add step IDs if missing
            if (!step.id) {
                step.id = plan.steps.indexOf(step) + 1;
            }
        });

        // Add implicit wait steps after navigation
        const enhancedSteps = [];
        plan.steps.forEach((step, index) => {
            enhancedSteps.push(step);
            
            // Add wait after navigation
            if (step.action === 'navigate') {
                enhancedSteps.push({
                    id: `${step.id}_wait`,
                    action: 'wait',
                    description: 'Wait for page to load',
                    condition: 'load',
                    timeout: 10000,
                    critical: true
                });
            }
            
            // Add analyze step if we need to find elements
            if (step.action === 'click' && !step.selector) {
                enhancedSteps.push({
                    id: `${step.id}_analyze`,
                    action: 'analyze',
                    description: 'Analyze page to find clickable elements',
                    timeout: 5000,
                    critical: false
                });
            }
        });

        plan.steps = enhancedSteps;
    }

    getDefaultTimeout(action) {
        const timeouts = {
            navigate: 30000,
            click: 5000,
            type: 3000,
            wait: 5000,
            extract: 3000,
            scroll: 1000,
            analyze: 10000
        };
        
        return timeouts[action] || 5000;
    }

    isCriticalAction(action) {
        // Navigation and major interactions are typically critical
        const criticalActions = ['navigate', 'click', 'type'];
        return criticalActions.includes(action);
    }

    async adaptPlan(originalPlan, currentState, error) {
        try {
            this.logger.info('Adapting plan due to error or changed state');
            
            const prompt = `
The original plan encountered an issue. Please adapt the plan based on the current state.

Original Plan: ${JSON.stringify(originalPlan, null, 2)}
Current State: ${JSON.stringify(currentState, null, 2)}
Error: ${error?.message || 'No specific error'}

Provide an adapted plan that:
1. Accounts for the current state
2. Provides alternative approaches
3. Includes error recovery steps
4. Maintains the original task objective

Return the same JSON structure as the original plan.
`;

            const response = await this.openaiService.client.chat.completions.create({
                model: this.openaiService.model,
                messages: [
                    {
                        role: 'system',
                        content: 'You are an expert at adapting web automation plans when things go wrong.'
                    },
                    {
                        role: 'user',
                        content: prompt
                    }
                ],
                temperature: 0.2,
                max_tokens: 2000
            });

            const adaptedPlan = JSON.parse(response.choices[0].message.content);
            this.validatePlan(adaptedPlan);
            
            this.logger.info('Plan adapted successfully');
            return adaptedPlan;
            
        } catch (error) {
            this.logger.error('Error adapting plan:', error);
            throw error;
        }
    }

    async optimizePlan(plan, pageAnalysis) {
        try {
            this.logger.info('Optimizing plan based on page analysis');
            
            // Find better selectors based on actual page content
            for (const step of plan.steps) {
                if ((step.action === 'click' || step.action === 'type') && !step.selector) {
                    step.selector = await this.findOptimalSelector(step, pageAnalysis);
                }
            }

            // Remove unnecessary steps
            plan.steps = plan.steps.filter(step => this.isStepNecessary(step, pageAnalysis));
            
            // Reorder steps for better efficiency
            plan.steps = this.reorderSteps(plan.steps);
            
            this.logger.info('Plan optimized');
            return plan;
            
        } catch (error) {
            this.logger.error('Error optimizing plan:', error);
            return plan; // Return original plan if optimization fails
        }
    }

    async findOptimalSelector(step, pageAnalysis) {
        // Look for the best selector based on step description and page content
        const relevantElements = pageAnalysis.interactiveElements.filter(el => 
            el.text.toLowerCase().includes(step.description.toLowerCase()) ||
            step.description.toLowerCase().includes(el.text.toLowerCase())
        );

        if (relevantElements.length > 0) {
            return relevantElements[0].selector;
        }

        // Fallback to OpenAI selector finding
        return await this.openaiService.findBestSelector(pageAnalysis, step.description);
    }

    isStepNecessary(step, pageAnalysis) {
        // Remove redundant analyze steps if we already have page analysis
        if (step.action === 'analyze' && pageAnalysis) {
            return false;
        }
        
        // Remove wait steps if the target element is already visible
        if (step.action === 'wait' && step.condition?.startsWith('selector:')) {
            const selector = step.condition.replace('selector:', '');
            const elementExists = pageAnalysis.elements.some(el => el.selector === selector);
            if (elementExists) {
                return false;
            }
        }
        
        return true;
    }

    reorderSteps(steps) {
        // Keep the original order for now, but this could be enhanced
        // to optimize for performance (e.g., batch similar operations)
        return steps;
    }

    async createSubPlan(parentTask, subTaskDescription) {
        try {
            this.logger.info(`Creating sub-plan for: ${subTaskDescription}`);
            
            const prompt = `
Create a focused sub-plan for the following sub-task, which is part of a larger task.

Parent Task: ${parentTask}
Sub-task: ${subTaskDescription}

This sub-plan should be concise and focused only on completing the specific sub-task.
Use the same JSON structure as a regular plan but with fewer steps.
`;

            const response = await this.openaiService.client.chat.completions.create({
                model: this.openaiService.model,
                messages: [
                    {
                        role: 'system',
                        content: 'You are creating a focused sub-plan for a specific part of a larger web automation task.'
                    },
                    {
                        role: 'user',
                        content: prompt
                    }
                ],
                temperature: 0.1,
                max_tokens: 1000
            });

            const subPlan = JSON.parse(response.choices[0].message.content);
            this.validatePlan(subPlan);
            
            return subPlan;
            
        } catch (error) {
            this.logger.error('Error creating sub-plan:', error);
            throw error;
        }
    }
}
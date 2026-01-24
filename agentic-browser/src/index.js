import { AgenticBrowser } from './core/AgenticBrowser.js';
import { Logger } from './utils/Logger.js';
import dotenv from 'dotenv';

dotenv.config();

const logger = new Logger('Main');

async function main() {
    try {
        logger.info('Starting Agentic Browser...');
        
        const browser = new AgenticBrowser({
            openaiApiKey: process.env.OPENAI_API_KEY,
            headless: process.env.HEADLESS === 'true',
            viewport: {
                width: parseInt(process.env.BROWSER_WIDTH) || 1920,
                height: parseInt(process.env.BROWSER_HEIGHT) || 1080
            }
        });

        await browser.initialize();
        
        // Example usage
        const task = "Go to Google, search for 'OpenAI GPT-4', and click on the first result";
        const result = await browser.executeTask(task);
        
        logger.info('Task completed:', result);
        
        await browser.close();
        
    } catch (error) {
        logger.error('Error in main:', error);
        process.exit(1);
    }
}

// Handle graceful shutdown
process.on('SIGINT', async () => {
    logger.info('Received SIGINT, shutting down gracefully...');
    process.exit(0);
});

process.on('SIGTERM', async () => {
    logger.info('Received SIGTERM, shutting down gracefully...');
    process.exit(0);
});

if (import.meta.url === `file://${process.argv[1]}`) {
    main();
}
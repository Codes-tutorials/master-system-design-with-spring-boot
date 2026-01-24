#!/usr/bin/env node

/**
 * Example tasks for Agentic Browser
 * Demonstrates various use cases and capabilities
 */

import { AgenticBrowser } from '../src/core/AgenticBrowser.js';
import dotenv from 'dotenv';

dotenv.config();

const EXAMPLE_TASKS = [
    {
        name: 'Google Search',
        description: 'Search for "OpenAI GPT-4" on Google and show the first few results',
        maxSteps: 8
    },
    {
        name: 'Wikipedia Research',
        description: 'Go to Wikipedia and search for "Artificial Intelligence", then read the introduction',
        maxSteps: 10
    },
    {
        name: 'GitHub Exploration',
        description: 'Navigate to GitHub.com and search for "puppeteer" repositories',
        maxSteps: 8
    },
    {
        name: 'News Headlines',
        description: 'Go to BBC News and find the top 3 headlines',
        maxSteps: 6
    },
    {
        name: 'Weather Check',
        description: 'Check the weather forecast for New York on weather.com',
        maxSteps: 8
    }
];

async function runExamples() {
    console.log('🎭 Agentic Browser - Example Tasks\n');

    if (!process.env.OPENAI_API_KEY) {
        console.error('❌ OPENAI_API_KEY not found in environment variables');
        console.log('Please set your OpenAI API key in the .env file');
        process.exit(1);
    }

    // Show available examples
    console.log('Available examples:');
    EXAMPLE_TASKS.forEach((task, index) => {
        console.log(`${index + 1}. ${task.name}: ${task.description}`);
    });
    console.log('');

    // Get user selection
    const args = process.argv.slice(2);
    let selectedIndex = 0;

    if (args.length > 0) {
        const input = parseInt(args[0]) - 1;
        if (input >= 0 && input < EXAMPLE_TASKS.length) {
            selectedIndex = input;
        } else {
            console.log('Invalid selection. Using first example.');
        }
    } else {
        console.log('No selection provided. Using first example.');
        console.log('Usage: node run-examples.js [1-5]');
    }

    const selectedTask = EXAMPLE_TASKS[selectedIndex];
    console.log(`\n🎯 Running: ${selectedTask.name}`);
    console.log(`📝 Task: ${selectedTask.description}\n`);

    const browser = new AgenticBrowser({
        openaiApiKey: process.env.OPENAI_API_KEY,
        headless: false, // Set to true for headless mode
        viewport: { width: 1366, height: 768 }
    });

    try {
        console.log('🚀 Initializing browser...');
        await browser.initialize();
        console.log('✅ Browser initialized\n');

        const startTime = Date.now();

        const result = await browser.executeTask(
            selectedTask.description,
            {
                maxSteps: selectedTask.maxSteps,
                onProgress: (step, total, message) => {
                    const timestamp = new Date().toLocaleTimeString();
                    console.log(`[${timestamp}] 📊 Step ${step}/${total}: ${message}`);
                },
                onAction: (action) => {
                    const timestamp = new Date().toLocaleTimeString();
                    console.log(`[${timestamp}] 🎬 Action: ${action}`);
                },
                onAnalysis: (analysis) => {
                    const timestamp = new Date().toLocaleTimeString();
                    console.log(`[${timestamp}] 🔍 Analysis: ${analysis}`);
                }
            }
        );

        const endTime = Date.now();
        const duration = ((endTime - startTime) / 1000).toFixed(2);

        console.log('\n' + '='.repeat(60));
        console.log('📋 TASK EXECUTION SUMMARY');
        console.log('='.repeat(60));
        console.log(`Task: ${selectedTask.name}`);
        console.log(`Status: ${result.success ? '✅ SUCCESS' : '❌ FAILED'}`);
        console.log(`Duration: ${duration} seconds`);
        console.log(`Final URL: ${result.finalUrl}`);
        
        if (result.error) {
            console.log(`Error: ${result.error}`);
        }

        if (result.results && result.results.length > 0) {
            console.log('\nStep Results:');
            result.results.forEach((stepResult, index) => {
                const status = stepResult.success ? '✅' : '❌';
                console.log(`  ${index + 1}. ${status} ${stepResult.step}`);
                if (stepResult.error) {
                    console.log(`     Error: ${stepResult.error}`);
                }
            });
        }

        if (result.summary) {
            console.log(`\nSummary: ${result.summary}`);
        }

        console.log('\n📸 Taking final screenshot...');
        const screenshot = await browser.takeScreenshot();
        if (screenshot) {
            console.log('✅ Screenshot captured successfully');
        }

        console.log('\n🎉 Example completed successfully!');

    } catch (error) {
        console.error('\n❌ Example failed:', error.message);
        console.error('Stack trace:', error.stack);
    } finally {
        console.log('\n🔄 Closing browser...');
        await browser.close();
        console.log('✅ Browser closed');
    }
}

// Handle graceful shutdown
process.on('SIGINT', async () => {
    console.log('\n🛑 Received interrupt signal, shutting down gracefully...');
    process.exit(0);
});

process.on('unhandledRejection', (reason, promise) => {
    console.error('❌ Unhandled Rejection at:', promise, 'reason:', reason);
    process.exit(1);
});

// Show help if requested
if (process.argv.includes('--help') || process.argv.includes('-h')) {
    console.log('🎭 Agentic Browser - Example Tasks');
    console.log('');
    console.log('Usage: node run-examples.js [example-number]');
    console.log('');
    console.log('Available examples:');
    EXAMPLE_TASKS.forEach((task, index) => {
        console.log(`  ${index + 1}. ${task.name}`);
        console.log(`     ${task.description}`);
        console.log('');
    });
    console.log('Examples:');
    console.log('  node run-examples.js 1    # Run Google Search example');
    console.log('  node run-examples.js 3    # Run GitHub Exploration example');
    console.log('');
    process.exit(0);
}

// Run the examples
runExamples().catch(console.error);
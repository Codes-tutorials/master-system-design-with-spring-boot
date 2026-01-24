#!/usr/bin/env node

/**
 * Basic test script for Agentic Browser
 * Tests core functionality with simple tasks
 */

import { AgenticBrowser } from '../src/core/AgenticBrowser.js';
import dotenv from 'dotenv';

dotenv.config();

async function runBasicTests() {
    console.log('🤖 Starting Agentic Browser Basic Tests\n');

    if (!process.env.OPENAI_API_KEY) {
        console.error('❌ OPENAI_API_KEY not found in environment variables');
        console.log('Please set your OpenAI API key in the .env file');
        process.exit(1);
    }

    const browser = new AgenticBrowser({
        openaiApiKey: process.env.OPENAI_API_KEY,
        headless: false, // Set to true for headless mode
        viewport: { width: 1280, height: 720 }
    });

    try {
        console.log('🚀 Initializing browser...');
        await browser.initialize();
        console.log('✅ Browser initialized successfully\n');

        // Test 1: Simple navigation
        console.log('📍 Test 1: Navigation Test');
        console.log('Task: Navigate to Google homepage');
        
        const result1 = await browser.executeTask(
            'Navigate to Google homepage',
            {
                onProgress: (step, total, message) => {
                    console.log(`   Progress: ${step}/${total} - ${message}`);
                },
                onAction: (action) => {
                    console.log(`   Action: ${action}`);
                },
                maxSteps: 5
            }
        );
        
        console.log('Result:', result1.success ? '✅ Success' : '❌ Failed');
        if (result1.error) console.log('Error:', result1.error);
        console.log('Final URL:', result1.finalUrl);
        console.log('');

        // Test 2: Search task
        console.log('🔍 Test 2: Search Test');
        console.log('Task: Search for "artificial intelligence" on Google');
        
        const result2 = await browser.executeTask(
            'Search for "artificial intelligence" on Google and show me the first few results',
            {
                onProgress: (step, total, message) => {
                    console.log(`   Progress: ${step}/${total} - ${message}`);
                },
                onAction: (action) => {
                    console.log(`   Action: ${action}`);
                },
                maxSteps: 8
            }
        );
        
        console.log('Result:', result2.success ? '✅ Success' : '❌ Failed');
        if (result2.error) console.log('Error:', result2.error);
        console.log('Final URL:', result2.finalUrl);
        console.log('');

        // Test 3: Page analysis
        console.log('🔍 Test 3: Page Analysis Test');
        console.log('Task: Analyze the current page structure');
        
        const analysis = await browser.analyzePage();
        console.log('Page Analysis:');
        console.log('- Title:', analysis.title);
        console.log('- Interactive Elements:', analysis.interactiveElements?.length || 0);
        console.log('- Forms:', analysis.forms?.length || 0);
        console.log('- Links:', analysis.links?.length || 0);
        console.log('');

        // Test 4: Screenshot
        console.log('📸 Test 4: Screenshot Test');
        const screenshot = await browser.takeScreenshot();
        console.log('Screenshot captured:', screenshot ? '✅ Success' : '❌ Failed');
        console.log('Screenshot size:', screenshot ? `${screenshot.length} characters` : 'N/A');
        console.log('');

        console.log('🎉 All basic tests completed!');

    } catch (error) {
        console.error('❌ Test failed:', error.message);
        console.error('Stack trace:', error.stack);
    } finally {
        console.log('🔄 Closing browser...');
        await browser.close();
        console.log('✅ Browser closed successfully');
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

// Run the tests
runBasicTests().catch(console.error);
#!/usr/bin/env node

/**
 * API test script for Agentic Browser
 * Tests the REST API endpoints
 */

import fetch from 'node-fetch';
import { EventSource } from 'eventsource';

const BASE_URL = 'http://localhost:3000';

async function testAPI() {
    console.log('🌐 Starting Agentic Browser API Tests\n');

    try {
        // Test 1: Health check
        console.log('🏥 Test 1: Health Check');
        const healthResponse = await fetch(`${BASE_URL}/`);
        const healthData = await healthResponse.json();
        console.log('Status:', healthResponse.status);
        console.log('Response:', healthData);
        console.log('');

        // Test 2: Execute task
        console.log('🎯 Test 2: Execute Task');
        const taskResponse = await fetch(`${BASE_URL}/api/execute-task`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            },
            body: JSON.stringify({
                task: 'Navigate to Google and search for "Node.js"',
                options: {
                    headless: true,
                    maxSteps: 8,
                    viewport: { width: 1280, height: 720 }
                }
            })
        });

        const taskData = await taskResponse.json();
        console.log('Status:', taskResponse.status);
        console.log('Response:', taskData);

        if (taskData.success && taskData.taskId) {
            console.log('✅ Task started successfully');
            console.log('Task ID:', taskData.taskId);

            // Test 3: Monitor progress
            console.log('\n📊 Test 3: Monitor Progress');
            await monitorTaskProgress(taskData.taskId);

        } else {
            console.log('❌ Task failed to start');
        }

        // Test 4: Session management
        console.log('\n🔗 Test 4: Session Management');
        
        // Create session
        const sessionResponse = await fetch(`${BASE_URL}/api/session/create`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            },
            body: JSON.stringify({
                options: {
                    headless: true,
                    viewport: { width: 1280, height: 720 }
                }
            })
        });

        const sessionData = await sessionResponse.json();
        console.log('Create Session Status:', sessionResponse.status);
        console.log('Session Response:', sessionData);

        if (sessionData.success && sessionData.sessionId) {
            const sessionId = sessionData.sessionId;
            console.log('✅ Session created:', sessionId);

            // List sessions
            const listResponse = await fetch(`${BASE_URL}/api/sessions`);
            const listData = await listResponse.json();
            console.log('Active Sessions:', listData.count);

            // Take screenshot
            const screenshotResponse = await fetch(`${BASE_URL}/api/session/${sessionId}/screenshot`);
            const screenshotData = await screenshotResponse.json();
            console.log('Screenshot Status:', screenshotResponse.status);
            console.log('Screenshot Available:', screenshotData.success);

            // Close session
            const closeResponse = await fetch(`${BASE_URL}/api/session/${sessionId}`, {
                method: 'DELETE'
            });
            const closeData = await closeResponse.json();
            console.log('Close Session Status:', closeResponse.status);
            console.log('Close Response:', closeData);
        }

        console.log('\n🎉 All API tests completed!');

    } catch (error) {
        console.error('❌ API test failed:', error.message);
        console.error('Make sure the server is running on', BASE_URL);
    }
}

function monitorTaskProgress(taskId) {
    return new Promise((resolve, reject) => {
        console.log(`Monitoring task progress for: ${taskId}`);
        
        const eventSource = new EventSource(`${BASE_URL}/api/task-progress/${taskId}`);
        
        eventSource.onmessage = (event) => {
            try {
                const data = JSON.parse(event.data);
                console.log(`[${data.type}] ${data.message}`);
                
                if (data.step && data.totalSteps) {
                    console.log(`Progress: ${data.step}/${data.totalSteps}`);
                }
                
                if (data.type === 'success' || data.type === 'error') {
                    eventSource.close();
                    resolve();
                }
            } catch (error) {
                console.error('Error parsing progress data:', error);
            }
        };
        
        eventSource.onerror = (error) => {
            console.error('EventSource error:', error);
            eventSource.close();
            reject(error);
        };
        
        // Timeout after 2 minutes
        setTimeout(() => {
            console.log('⏰ Progress monitoring timeout');
            eventSource.close();
            resolve();
        }, 120000);
    });
}

// Handle graceful shutdown
process.on('SIGINT', () => {
    console.log('\n🛑 Received interrupt signal, shutting down...');
    process.exit(0);
});

// Run the tests
testAPI().catch(console.error);
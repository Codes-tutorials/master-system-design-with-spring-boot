import express from 'express';
import cors from 'cors';
import { createServer } from 'http';
import { Server } from 'socket.io';
import { AgenticBrowser } from './core/AgenticBrowser.js';
import { Logger } from './utils/Logger.js';
import dotenv from 'dotenv';

dotenv.config();

const app = express();
const server = createServer(app);
const io = new Server(server, {
    cors: {
        origin: "*",
        methods: ["GET", "POST"]
    }
});

const logger = new Logger('Server');
const PORT = process.env.PORT || 3000;

// Middleware
app.use(cors());
app.use(express.json({ limit: '10mb' }));
app.use(express.static('public'));

// Store active browser sessions and tasks
const browserSessions = new Map();
const activeTasks = new Map();
const taskProgress = new Map();

// Routes
app.get('/', (req, res) => {
    res.json({
        name: 'Agentic Browser API',
        version: '1.0.0',
        status: 'running',
        endpoints: {
            'POST /api/execute': 'Execute a browser task',
            'POST /api/session/create': 'Create a new browser session',
            'DELETE /api/session/:id': 'Close a browser session',
            'GET /api/session/:id/screenshot': 'Get current screenshot',
            'GET /api/sessions': 'List active sessions'
        }
    });
});

app.post('/api/execute-task', async (req, res) => {
    try {
        const { task, startUrl, options = {} } = req.body;
        
        if (!task) {
            return res.status(400).json({ error: 'Task description is required' });
        }

        const taskId = generateSessionId();
        logger.info(`Starting task ${taskId}: ${task}`);
        
        // Initialize task progress
        taskProgress.set(taskId, {
            status: 'starting',
            step: 0,
            totalSteps: options.maxSteps || 10,
            messages: [],
            startTime: new Date()
        });

        // Start task execution asynchronously
        executeTaskAsync(taskId, task, startUrl, options);
        
        res.json({
            success: true,
            taskId: taskId,
            message: 'Task started successfully'
        });
        
    } catch (error) {
        logger.error('Error starting task:', error);
        res.status(500).json({
            success: false,
            error: error.message
        });
    }
});

app.get('/api/task-progress/:taskId', (req, res) => {
    const taskId = req.params.taskId;
    
    if (!taskProgress.has(taskId)) {
        return res.status(404).json({ error: 'Task not found' });
    }

    // Set up Server-Sent Events
    res.writeHead(200, {
        'Content-Type': 'text/event-stream',
        'Cache-Control': 'no-cache',
        'Connection': 'keep-alive',
        'Access-Control-Allow-Origin': '*',
        'Access-Control-Allow-Headers': 'Cache-Control'
    });

    const sendUpdate = (data) => {
        res.write(`data: ${JSON.stringify(data)}\n\n`);
    };

    // Send initial status
    const progress = taskProgress.get(taskId);
    sendUpdate({
        type: 'progress',
        message: 'Task initialized',
        step: progress.step,
        totalSteps: progress.totalSteps,
        status: progress.status
    });

    // Set up interval to send progress updates
    const progressInterval = setInterval(() => {
        const currentProgress = taskProgress.get(taskId);
        if (!currentProgress) {
            clearInterval(progressInterval);
            res.end();
            return;
        }

        // Send any new messages
        if (currentProgress.messages.length > 0) {
            const message = currentProgress.messages.shift();
            sendUpdate(message);
        }

        // Check if task is completed
        if (currentProgress.status === 'completed' || currentProgress.status === 'failed') {
            clearInterval(progressInterval);
            setTimeout(() => res.end(), 1000);
        }
    }, 1000);

    // Clean up on client disconnect
    req.on('close', () => {
        clearInterval(progressInterval);
    });
});

app.post('/api/stop-task/:taskId', async (req, res) => {
    try {
        const taskId = req.params.taskId;
        
        if (!activeTasks.has(taskId)) {
            return res.status(404).json({ error: 'Task not found' });
        }

        const task = activeTasks.get(taskId);
        if (task.browser) {
            await task.browser.close();
        }
        
        activeTasks.delete(taskId);
        
        // Update progress
        if (taskProgress.has(taskId)) {
            const progress = taskProgress.get(taskId);
            progress.status = 'stopped';
            progress.messages.push({
                type: 'warning',
                message: 'Task stopped by user'
            });
        }

        logger.info(`Stopped task: ${taskId}`);
        
        res.json({
            success: true,
            message: 'Task stopped'
        });
        
    } catch (error) {
        logger.error('Error stopping task:', error);
        res.status(500).json({
            success: false,
            error: error.message
        });
    }
});

async function executeTaskAsync(taskId, task, startUrl, options) {
    let browser = null;
    
    try {
        // Update progress
        const progress = taskProgress.get(taskId);
        progress.status = 'initializing';
        progress.messages.push({
            type: 'info',
            message: 'Initializing browser...'
        });

        browser = new AgenticBrowser({
            openaiApiKey: process.env.OPENAI_API_KEY,
            headless: options.headless ?? true,
            viewport: options.viewport || { width: 1920, height: 1080 }
        });

        await browser.initialize();
        
        // Store active task
        activeTasks.set(taskId, { browser, startTime: new Date() });
        
        progress.status = 'running';
        progress.messages.push({
            type: 'info',
            message: 'Browser initialized, starting task execution...'
        });

        // Navigate to start URL if provided
        if (startUrl) {
            progress.messages.push({
                type: 'action',
                message: `Navigating to ${startUrl}`
            });
            await browser.navigateTo(startUrl);
        }

        // Execute the task with progress updates
        const result = await browser.executeTask(task, {
            ...options,
            onProgress: (step, totalSteps, message) => {
                progress.step = step;
                progress.totalSteps = totalSteps;
                progress.messages.push({
                    type: 'progress',
                    message: message,
                    step: step,
                    totalSteps: totalSteps
                });
            },
            onAction: (action) => {
                progress.messages.push({
                    type: 'action',
                    message: action
                });
            },
            onAnalysis: (analysis) => {
                progress.messages.push({
                    type: 'analysis',
                    message: analysis
                });
            }
        });
        
        progress.status = 'completed';
        progress.messages.push({
            type: 'success',
            message: `Task completed successfully: ${result.summary || 'Task finished'}`
        });

        await browser.close();
        activeTasks.delete(taskId);
        
        // Clean up progress after 5 minutes
        setTimeout(() => {
            taskProgress.delete(taskId);
        }, 5 * 60 * 1000);
        
    } catch (error) {
        logger.error(`Task ${taskId} failed:`, error);
        
        const progress = taskProgress.get(taskId);
        if (progress) {
            progress.status = 'failed';
            progress.messages.push({
                type: 'error',
                message: `Task failed: ${error.message}`
            });
        }

        if (browser) {
            try {
                await browser.close();
            } catch (closeError) {
                logger.error('Error closing browser after task failure:', closeError);
            }
        }
        
        activeTasks.delete(taskId);
    }
}
    try {
        const { task, options = {} } = req.body;
        
        if (!task) {
            return res.status(400).json({ error: 'Task description is required' });
        }

        logger.info(`Executing task: ${task}`);
        
        const browser = new AgenticBrowser({
            openaiApiKey: process.env.OPENAI_API_KEY,
            headless: options.headless ?? true,
            viewport: options.viewport || { width: 1920, height: 1080 }
        });

        await browser.initialize();
        
        const result = await browser.executeTask(task, options);
        
        await browser.close();
        
        res.json({
            success: true,
            result: result
        });
        
    } catch (error) {
        logger.error('Error executing task:', error);
        res.status(500).json({
            success: false,
            error: error.message
app.post('/api/session/create', async (req, res) => {
    try {
        const { options = {} } = req.body;
        const sessionId = generateSessionId();
        
        const browser = new AgenticBrowser({
            openaiApiKey: process.env.OPENAI_API_KEY,
            headless: options.headless ?? false,
            viewport: options.viewport || { width: 1920, height: 1080 }
        });

        await browser.initialize();
        
        browserSessions.set(sessionId, {
            browser: browser,
            createdAt: new Date(),
            lastActivity: new Date()
        });

        logger.info(`Created browser session: ${sessionId}`);
        
        res.json({
            success: true,
            sessionId: sessionId,
            message: 'Browser session created'
        });
        
    } catch (error) {
        logger.error('Error creating session:', error);
        res.status(500).json({
            success: false,
            error: error.message
        });
    }
});

app.delete('/api/session/:id', async (req, res) => {
    try {
        const sessionId = req.params.id;
        const session = browserSessions.get(sessionId);
        
        if (!session) {
            return res.status(404).json({
                success: false,
                error: 'Session not found'
            });
        }

        await session.browser.close();
        browserSessions.delete(sessionId);
        
        logger.info(`Closed browser session: ${sessionId}`);
        
        res.json({
            success: true,
            message: 'Session closed'
        });
        
    } catch (error) {
        logger.error('Error closing session:', error);
        res.status(500).json({
            success: false,
            error: error.message
        });
    }
});

app.get('/api/session/:id/screenshot', async (req, res) => {
    try {
        const sessionId = req.params.id;
        const session = browserSessions.get(sessionId);
        
        if (!session) {
            return res.status(404).json({
                success: false,
                error: 'Session not found'
            });
        }

        const screenshot = await session.browser.takeScreenshot();
        session.lastActivity = new Date();
        
        res.json({
            success: true,
            screenshot: screenshot,
            url: await session.browser.getCurrentUrl(),
            title: await session.browser.getPageTitle()
        });
        
    } catch (error) {
        logger.error('Error taking screenshot:', error);
        res.status(500).json({
            success: false,
            error: error.message
        });
    }
});

app.get('/api/sessions', (req, res) => {
    const sessions = Array.from(browserSessions.entries()).map(([id, session]) => ({
        id: id,
        createdAt: session.createdAt,
        lastActivity: session.lastActivity
    }));
    
    res.json({
        success: true,
        sessions: sessions,
        count: sessions.length
    });
});

app.post('/api/session/:id/execute', async (req, res) => {
    try {
        const sessionId = req.params.id;
        const { task, options = {} } = req.body;
        
        const session = browserSessions.get(sessionId);
        if (!session) {
            return res.status(404).json({
                success: false,
                error: 'Session not found'
            });
        }

        if (!task) {
            return res.status(400).json({ error: 'Task description is required' });
        }

        logger.info(`Executing task in session ${sessionId}: ${task}`);
        
        const result = await session.browser.executeTask(task, options);
        session.lastActivity = new Date();
        
        res.json({
            success: true,
            result: result,
            sessionId: sessionId
        });
        
    } catch (error) {
        logger.error('Error executing task in session:', error);
        res.status(500).json({
            success: false,
            error: error.message
        });
    }
});

// WebSocket handling for real-time updates
io.on('connection', (socket) => {
    logger.info(`Client connected: ${socket.id}`);
    
    socket.on('execute_task', async (data) => {
        try {
            const { task, options = {} } = data;
            
            socket.emit('task_started', { task });
            
            const browser = new AgenticBrowser({
                openaiApiKey: process.env.OPENAI_API_KEY,
                headless: options.headless ?? true,
                viewport: options.viewport || { width: 1920, height: 1080 }
            });

            await browser.initialize();
            
            // Send periodic updates
            const updateInterval = setInterval(async () => {
                try {
                    const screenshot = await browser.takeScreenshot();
                    const url = await browser.getCurrentUrl();
                    
                    socket.emit('task_update', {
                        screenshot: screenshot,
                        url: url,
                        timestamp: new Date()
                    });
                } catch (error) {
                    logger.warn('Error sending update:', error.message);
                }
            }, 2000);
            
            const result = await browser.executeTask(task, options);
            
            clearInterval(updateInterval);
            await browser.close();
            
            socket.emit('task_completed', { result });
            
        } catch (error) {
            logger.error('WebSocket task error:', error);
            socket.emit('task_error', { error: error.message });
        }
    });
    
    socket.on('disconnect', () => {
        logger.info(`Client disconnected: ${socket.id}`);
    });
});

// Cleanup inactive sessions
setInterval(() => {
    const now = new Date();
    const maxInactivity = 30 * 60 * 1000; // 30 minutes
    
    for (const [sessionId, session] of browserSessions.entries()) {
        if (now - session.lastActivity > maxInactivity) {
            logger.info(`Cleaning up inactive session: ${sessionId}`);
            session.browser.close().catch(err => 
                logger.error('Error closing inactive session:', err)
            );
            browserSessions.delete(sessionId);
        }
    }
}, 5 * 60 * 1000); // Check every 5 minutes

// Graceful shutdown
process.on('SIGINT', async () => {
    logger.info('Shutting down server...');
    
    // Close all browser sessions
    for (const [sessionId, session] of browserSessions.entries()) {
        try {
            await session.browser.close();
            logger.info(`Closed session: ${sessionId}`);
        } catch (error) {
            logger.error(`Error closing session ${sessionId}:`, error);
        }
    }
    
    server.close(() => {
        logger.info('Server closed');
        process.exit(0);
    });
});

function generateSessionId() {
    return Math.random().toString(36).substring(2, 15) + 
           Math.random().toString(36).substring(2, 15);
}

server.listen(PORT, () => {
    logger.info(`Agentic Browser server running on port ${PORT}`);
    logger.info(`API documentation available at http://localhost:${PORT}`);
});

export default app;
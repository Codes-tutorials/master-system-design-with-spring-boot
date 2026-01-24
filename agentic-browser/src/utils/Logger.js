import winston from 'winston';
import path from 'path';
import { fileURLToPath } from 'url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

// Create logs directory if it doesn't exist
import fs from 'fs';
const logsDir = path.join(__dirname, '../../logs');
if (!fs.existsSync(logsDir)) {
    fs.mkdirSync(logsDir, { recursive: true });
}

export class Logger {
    constructor(component = 'App') {
        this.component = component;
        this.logger = winston.createLogger({
            level: process.env.LOG_LEVEL || 'info',
            format: winston.format.combine(
                winston.format.timestamp(),
                winston.format.errors({ stack: true }),
                winston.format.json()
            ),
            defaultMeta: { component: this.component },
            transports: [
                // Write all logs to console
                new winston.transports.Console({
                    format: winston.format.combine(
                        winston.format.colorize(),
                        winston.format.timestamp({ format: 'YYYY-MM-DD HH:mm:ss' }),
                        winston.format.printf(({ timestamp, level, message, component, ...meta }) => {
                            let log = `${timestamp} [${component}] ${level}: ${message}`;
                            
                            // Add metadata if present
                            const metaStr = Object.keys(meta).length > 0 ? 
                                JSON.stringify(meta, null, 2) : '';
                            if (metaStr) {
                                log += `\n${metaStr}`;
                            }
                            
                            return log;
                        })
                    )
                }),
                
                // Write all logs to file
                new winston.transports.File({
                    filename: path.join(logsDir, 'agentic-browser.log'),
                    maxsize: 10 * 1024 * 1024, // 10MB
                    maxFiles: 5,
                    tailable: true
                }),
                
                // Write errors to separate file
                new winston.transports.File({
                    filename: path.join(logsDir, 'error.log'),
                    level: 'error',
                    maxsize: 10 * 1024 * 1024, // 10MB
                    maxFiles: 5,
                    tailable: true
                })
            ]
        });
    }

    info(message, meta = {}) {
        this.logger.info(message, meta);
    }

    warn(message, meta = {}) {
        this.logger.warn(message, meta);
    }

    error(message, meta = {}) {
        this.logger.error(message, meta);
    }

    debug(message, meta = {}) {
        this.logger.debug(message, meta);
    }

    verbose(message, meta = {}) {
        this.logger.verbose(message, meta);
    }

    // Utility method for logging function entry/exit
    logFunction(functionName, args = {}) {
        this.debug(`Entering function: ${functionName}`, { args });
        
        return {
            exit: (result = {}) => {
                this.debug(`Exiting function: ${functionName}`, { result });
            },
            error: (error) => {
                this.error(`Error in function: ${functionName}`, { error: error.message, stack: error.stack });
            }
        };
    }

    // Utility method for logging HTTP requests
    logRequest(req, res, next) {
        const start = Date.now();
        
        this.info('HTTP Request', {
            method: req.method,
            url: req.url,
            userAgent: req.get('User-Agent'),
            ip: req.ip
        });

        res.on('finish', () => {
            const duration = Date.now() - start;
            this.info('HTTP Response', {
                method: req.method,
                url: req.url,
                statusCode: res.statusCode,
                duration: `${duration}ms`
            });
        });

        if (next) next();
    }

    // Utility method for logging performance
    time(label) {
        const start = Date.now();
        
        return {
            end: () => {
                const duration = Date.now() - start;
                this.info(`Performance: ${label}`, { duration: `${duration}ms` });
                return duration;
            }
        };
    }

    // Create child logger with additional context
    child(additionalMeta = {}) {
        const childLogger = Object.create(this);
        childLogger.logger = this.logger.child(additionalMeta);
        return childLogger;
    }
}
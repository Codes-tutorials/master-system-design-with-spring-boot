# 🚀 Agentic Browser Setup Guide

Complete setup instructions for the Agentic Browser project.

## 📋 Prerequisites

Before you begin, ensure you have the following installed:

- **Node.js 18+** - [Download here](https://nodejs.org/)
- **npm** or **yarn** - Comes with Node.js
- **OpenAI API Key** - [Get one here](https://platform.openai.com/api-keys)
- **Chrome/Chromium** - Automatically installed with Puppeteer

## 🔧 Installation

### 1. Clone the Repository

```bash
git clone <repository-url>
cd agentic-browser
```

### 2. Install Dependencies

```bash
npm install
```

This will install all required packages including:
- Puppeteer (browser automation)
- OpenAI SDK (AI integration)
- Express (web server)
- And other dependencies

### 3. Environment Configuration

Copy the example environment file:

```bash
cp .env.example .env
```

Edit the `.env` file and add your configuration:

```bash
# Required - Get from https://platform.openai.com/api-keys
OPENAI_API_KEY=your-openai-api-key-here

# Optional - Customize as needed
OPENAI_MODEL=gpt-4-vision-preview
PORT=3000
NODE_ENV=development
HEADLESS=false
BROWSER_WIDTH=1920
BROWSER_HEIGHT=1080
DEFAULT_TIMEOUT=30000
LOG_LEVEL=info
```

### 4. Verify Installation

Test that everything is working:

```bash
npm run test:basic
```

This will run a basic test to ensure the browser can initialize and perform simple tasks.

## 🎯 Quick Start

### Option 1: Web Interface (Recommended)

1. **Start the server:**
   ```bash
   npm run serve
   ```

2. **Open your browser:**
   ```
   http://localhost:3000
   ```

3. **Try a simple task:**
   - Enter: "Search for 'artificial intelligence' on Google"
   - Click "Start Task"
   - Watch the AI execute the task in real-time

### Option 2: Command Line Interface

1. **Run example tasks:**
   ```bash
   npm run examples
   ```

2. **Run specific examples:**
   ```bash
   npm run examples 1  # Google Search
   npm run examples 2  # Wikipedia Research
   npm run examples 3  # GitHub Exploration
   ```

### Option 3: API Integration

1. **Start the server:**
   ```bash
   npm run serve
   ```

2. **Test the API:**
   ```bash
   npm run test:api
   ```

3. **Use the API in your code:**
   ```javascript
   const response = await fetch('http://localhost:3000/api/execute-task', {
     method: 'POST',
     headers: { 'Content-Type': 'application/json' },
     body: JSON.stringify({
       task: 'Navigate to Google and search for Node.js',
       options: { headless: true, maxSteps: 8 }
     })
   });
   ```

## 🛠 Development Setup

### Running in Development Mode

```bash
npm run dev
```

This starts the server with auto-reload on file changes.

### Project Structure

```
agentic-browser/
├── src/
│   ├── core/
│   │   └── AgenticBrowser.js      # Main browser controller
│   ├── services/
│   │   ├── OpenAIService.js       # AI integration
│   │   ├── PageAnalyzer.js        # Web page analysis
│   │   ├── ActionExecutor.js      # Browser actions
│   │   └── TaskPlanner.js         # Task planning
│   ├── utils/
│   │   └── Logger.js              # Logging utility
│   ├── server.js                  # Express server
│   └── index.js                   # CLI interface
├── public/
│   └── index.html                 # Web interface
├── demo-scripts/
│   ├── test-basic.js              # Basic functionality tests
│   ├── test-api.js                # API endpoint tests
│   └── run-examples.js            # Example tasks
└── package.json
```

### Available Scripts

```bash
npm start          # Start CLI interface
npm run serve      # Start web server
npm run dev        # Development mode with auto-reload
npm run test:basic # Run basic functionality tests
npm run test:api   # Test API endpoints
npm run examples   # Run example tasks
npm test           # Run Jest tests (if configured)
```

## 🔍 Testing & Validation

### 1. Basic Functionality Test

```bash
npm run test:basic
```

This test will:
- Initialize the browser
- Navigate to Google
- Perform a search
- Analyze the page
- Take a screenshot
- Close the browser

### 2. API Endpoint Test

```bash
npm run test:api
```

This test will:
- Check server health
- Execute a task via API
- Monitor progress with Server-Sent Events
- Test session management
- Verify all endpoints work

### 3. Example Tasks

```bash
npm run examples
```

Choose from various example tasks:
1. Google Search
2. Wikipedia Research
3. GitHub Exploration
4. News Headlines
5. Weather Check

## 🚨 Troubleshooting

### Common Issues

#### 1. OpenAI API Key Error
```
Error: OpenAI API key not found
```
**Solution:** Ensure your `.env` file contains a valid `OPENAI_API_KEY`

#### 2. Browser Launch Failed
```
Error: Failed to launch the browser process
```
**Solutions:**
- Install Chrome/Chromium manually
- Run with `--no-sandbox` flag
- Check system dependencies

#### 3. Port Already in Use
```
Error: listen EADDRINUSE :::3000
```
**Solution:** Change the port in `.env` file or kill the process using port 3000

#### 4. Task Execution Timeout
```
Error: Task execution timeout
```
**Solutions:**
- Increase `DEFAULT_TIMEOUT` in `.env`
- Simplify the task description
- Check internet connection

#### 5. Element Not Found
```
Error: Element not found
```
**Solutions:**
- Run with `headless: false` to debug visually
- Website structure may have changed
- Try a different selector strategy

### Debug Mode

Enable detailed logging:

```bash
LOG_LEVEL=debug npm run serve
```

### Visual Debugging

Set `headless: false` in your configuration to see the browser in action:

```javascript
const browser = new AgenticBrowser({
  headless: false,  // Shows browser window
  // ... other options
});
```

### Network Issues

If you're behind a corporate firewall:

1. Configure proxy settings
2. Add necessary domains to allowlist
3. Check OpenAI API accessibility

## 🔒 Security Considerations

### API Key Security

- Never commit `.env` files to version control
- Use environment variables in production
- Rotate API keys regularly
- Monitor API usage and costs

### Browser Security

- Run in sandboxed environment for production
- Limit allowed domains if needed
- Monitor resource usage
- Implement rate limiting

### Network Security

- Use HTTPS in production
- Implement proper CORS policies
- Add authentication for sensitive operations
- Monitor for unusual activity

## 📊 Performance Optimization

### Browser Performance

```javascript
const browser = new AgenticBrowser({
  headless: true,           // Faster execution
  viewport: { width: 1280, height: 720 }, // Smaller viewport
  timeout: 15000,           // Shorter timeouts
});
```

### API Performance

- Use connection pooling
- Implement caching for repeated tasks
- Optimize task planning prompts
- Monitor OpenAI API usage

### System Resources

- Limit concurrent browser instances
- Clean up inactive sessions
- Monitor memory usage
- Implement resource limits

## 🚀 Production Deployment

### Environment Variables

```bash
NODE_ENV=production
OPENAI_API_KEY=your-production-key
PORT=80
HEADLESS=true
LOG_LEVEL=warn
```

### Process Management

Use PM2 for production:

```bash
npm install -g pm2
pm2 start src/server.js --name agentic-browser
pm2 startup
pm2 save
```

### Docker Deployment

```dockerfile
FROM node:18-alpine
WORKDIR /app
COPY package*.json ./
RUN npm ci --only=production
COPY . .
EXPOSE 3000
CMD ["npm", "run", "serve"]
```

### Health Monitoring

- Monitor API response times
- Track task success rates
- Monitor resource usage
- Set up alerting for failures

## 📚 Additional Resources

- [Puppeteer Documentation](https://pptr.dev/)
- [OpenAI API Documentation](https://platform.openai.com/docs)
- [Express.js Guide](https://expressjs.com/)
- [Node.js Best Practices](https://github.com/goldbergyoni/nodebestpractices)

## 🆘 Getting Help

If you encounter issues:

1. Check the troubleshooting section above
2. Review the logs for detailed error messages
3. Try running with debug mode enabled
4. Test with simpler tasks first
5. Check the GitHub issues page

## 🎉 You're Ready!

Your Agentic Browser is now set up and ready to use. Start with simple tasks and gradually work up to more complex automation scenarios.

Happy automating! 🤖
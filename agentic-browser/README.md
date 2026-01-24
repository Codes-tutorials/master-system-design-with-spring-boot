# 🤖 Agentic Browser

An AI-powered autonomous browser that can navigate and interact with websites using natural language instructions. Built with Node.js, Puppeteer, and OpenAI's GPT models.

## ✨ Features

- **Natural Language Task Execution**: Describe what you want to do in plain English
- **Intelligent Page Analysis**: AI analyzes web pages to understand structure and content
- **Autonomous Navigation**: Automatically navigates websites to complete tasks
- **Real-time Progress Tracking**: Monitor task execution with live updates
- **Smart Error Recovery**: Adapts plans when encountering errors
- **Screenshot Capture**: Visual feedback of browser actions
- **Session Management**: Persistent browser sessions for complex workflows
- **Web Interface**: Beautiful, responsive UI for easy interaction

## 🚀 Quick Start

### Prerequisites

- Node.js 18+ 
- OpenAI API Key
- Chrome/Chromium browser (installed automatically with Puppeteer)

### Installation

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd agentic-browser
   ```

2. **Install dependencies**
   ```bash
   npm install
   ```

3. **Set up environment variables**
   ```bash
   cp .env.example .env
   # Edit .env and add your OpenAI API key
   ```

4. **Start the server**
   ```bash
   npm start
   ```

5. **Open the web interface**
   ```
   http://localhost:3000
   ```

## 🎯 Usage Examples

### Basic Task Execution

```javascript
// Via API
POST /api/execute-task
{
  "task": "Search for the latest iPhone price on Amazon",
  "options": {
    "headless": false,
    "maxSteps": 10
  }
}
```

### Web Interface

1. Open http://localhost:3000
2. Enter your task description: "Find the weather forecast for New York"
3. Configure browser settings (optional)
4. Click "Start Task"
5. Watch real-time progress and logs

### Example Tasks

- **E-commerce**: "Compare prices of iPhone 15 on Amazon and Best Buy"
- **Research**: "Find the latest news about artificial intelligence"
- **Social Media**: "Check trending topics on Twitter"
- **Forms**: "Fill out a contact form with sample data"
- **Data Extraction**: "Extract all product names from this catalog page"

## 🏗 Architecture

```
agentic-browser/
├── src/
│   ├── core/
│   │   └── AgenticBrowser.js      # Main browser controller
│   ├── services/
│   │   ├── OpenAIService.js       # AI integration
│   │   ├── PageAnalyzer.js        # Web page analysis
│   │   ├── ActionExecutor.js      # Browser action execution
│   │   └── TaskPlanner.js         # Task planning and decomposition
│   ├── utils/
│   │   └── Logger.js              # Logging utility
│   ├── server.js                  # Express server
│   └── index.js                   # CLI interface
├── public/
│   └── index.html                 # Web interface
└── package.json
```

## 🔧 Configuration

### Environment Variables

```bash
# Required
OPENAI_API_KEY=your-openai-api-key-here

# Optional
PORT=3000
LOG_LEVEL=info
BROWSER_HEADLESS=true
BROWSER_TIMEOUT=30000
```

### Browser Options

```javascript
{
  headless: true,           // Run browser in background
  viewport: {               // Browser window size
    width: 1920,
    height: 1080
  },
  timeout: 30000,          // Page load timeout
  maxSteps: 10             // Maximum task steps
}
```

## 📡 API Reference

### Execute Task
```http
POST /api/execute-task
Content-Type: application/json

{
  "task": "Task description",
  "startUrl": "https://example.com",
  "options": {
    "headless": true,
    "maxSteps": 10,
    "viewport": { "width": 1920, "height": 1080 }
  }
}
```

### Task Progress (Server-Sent Events)
```http
GET /api/task-progress/{taskId}
```

### Stop Task
```http
POST /api/stop-task/{taskId}
```

### Session Management
```http
POST /api/session/create
DELETE /api/session/{sessionId}
GET /api/session/{sessionId}/screenshot
```

## 🧠 How It Works

1. **Task Planning**: AI breaks down natural language tasks into actionable steps
2. **Page Analysis**: Analyzes web page structure and interactive elements
3. **Action Execution**: Performs browser actions (click, type, navigate, etc.)
4. **Progress Monitoring**: Tracks execution and provides real-time updates
5. **Error Recovery**: Adapts plan when encountering issues
6. **Result Compilation**: Aggregates results and provides summary

### Task Planning Process

```mermaid
graph TD
    A[Natural Language Task] --> B[AI Task Planner]
    B --> C[Step-by-Step Plan]
    C --> D[Page Analysis]
    D --> E[Action Execution]
    E --> F[Progress Update]
    F --> G{More Steps?}
    G -->|Yes| D
    G -->|No| H[Task Complete]
    E --> I{Error?}
    I -->|Yes| J[Plan Adaptation]
    J --> D
    I -->|No| F
```

## 🎨 Web Interface Features

- **Task Configuration**: Easy-to-use form for task setup
- **Real-time Progress**: Live progress bar and step tracking
- **Execution Logs**: Detailed logs with timestamps and status
- **Browser Settings**: Configure headless mode, viewport, timeouts
- **Visual Feedback**: Screenshots and status updates
- **Responsive Design**: Works on desktop and mobile devices

## 🔍 Advanced Usage

### Custom Action Execution

```javascript
import { AgenticBrowser } from './src/core/AgenticBrowser.js';

const browser = new AgenticBrowser({
  openaiApiKey: process.env.OPENAI_API_KEY,
  headless: false
});

await browser.initialize();

// Execute custom actions
await browser.navigateTo('https://example.com');
await browser.click('button[type="submit"]');
await browser.type('input[name="search"]', 'AI automation');

const results = await browser.extractData('.results', 'textContent');
console.log(results);

await browser.close();
```

### Session-based Workflow

```javascript
// Create persistent session
const sessionResponse = await fetch('/api/session/create', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ options: { headless: false } })
});

const { sessionId } = await sessionResponse.json();

// Execute multiple tasks in same session
await fetch(`/api/session/${sessionId}/execute`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ task: 'Login to the website' })
});

await fetch(`/api/session/${sessionId}/execute`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ task: 'Navigate to dashboard' })
});
```

## 🛠 Development

### Running in Development Mode

```bash
npm run dev
```

### Testing

```bash
npm test
```

### Building for Production

```bash
npm run build
```

## 🚨 Limitations & Considerations

- **Rate Limits**: OpenAI API has rate limits
- **Complex Sites**: May struggle with heavily dynamic or protected sites
- **CAPTCHA**: Cannot solve CAPTCHAs automatically
- **Authentication**: Limited support for complex auth flows
- **Performance**: AI planning adds latency compared to direct automation

## 🔒 Security & Ethics

- **Responsible Use**: Only automate tasks you have permission to perform
- **Rate Limiting**: Built-in delays to avoid overwhelming websites
- **User Agent**: Uses standard browser user agent
- **No Malicious Use**: Designed for legitimate automation tasks only

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests if applicable
5. Submit a pull request

## 📄 License

MIT License - see LICENSE file for details

## 🆘 Troubleshooting

### Common Issues

1. **OpenAI API Key Error**
   - Ensure your API key is valid and has credits
   - Check the `.env` file configuration

2. **Browser Launch Failed**
   - Install Chrome/Chromium manually if needed
   - Check system dependencies for Puppeteer

3. **Task Execution Timeout**
   - Increase timeout in browser options
   - Simplify the task description

4. **Element Not Found**
   - Website structure may have changed
   - Try with headless: false to debug visually

### Debug Mode

Run with debug logging:
```bash
LOG_LEVEL=debug npm start
```

### Getting Help

- Check the logs for detailed error messages
- Use headless: false to see browser actions
- Simplify tasks to isolate issues
- Review the task plan in logs

## 🌟 Roadmap

- [ ] Plugin system for custom actions
- [ ] Visual task recording
- [ ] Multi-browser support
- [ ] Cloud deployment options
- [ ] Advanced error recovery
- [ ] Task scheduling
- [ ] Performance optimizations
- [ ] Mobile browser support

---

**Built with ❤️ using Node.js, Puppeteer, and OpenAI**
# Spring Boot Interview Questions - Professional JavaScript Converter
# PowerShell version for better Windows compatibility

Write-Host "Spring Boot Interview Questions - Professional JavaScript Converter" -ForegroundColor Blue
Write-Host "================================================================" -ForegroundColor Blue
Write-Host ""

# Check Node.js installation
Write-Host "Checking Node.js installation..." -ForegroundColor Yellow
try {
    $nodeVersion = node --version 2>$null
    if ($LASTEXITCODE -eq 0) {
        Write-Host "✅ Node.js found: $nodeVersion" -ForegroundColor Green
    } else {
        throw "Node.js not found"
    }
} catch {
    Write-Host "❌ Node.js is not installed or not in PATH" -ForegroundColor Red
    Write-Host "Please install Node.js from https://nodejs.org/" -ForegroundColor Yellow
    Write-Host ""
    Read-Host "Press Enter to exit"
    exit 1
}

Write-Host ""
Write-Host "Installing required dependencies..." -ForegroundColor Yellow
Write-Host "This may take a few minutes on first run..." -ForegroundColor Gray

try {
    npm install
    if ($LASTEXITCODE -ne 0) {
        throw "npm install failed"
    }
    Write-Host "✅ Dependencies installed successfully!" -ForegroundColor Green
} catch {
    Write-Host "❌ Failed to install dependencies" -ForegroundColor Red
    Write-Host "Please check your internet connection and try again" -ForegroundColor Yellow
    Read-Host "Press Enter to exit"
    exit 1
}

Write-Host ""
Write-Host "🚀 Starting professional Word conversion..." -ForegroundColor Cyan
Write-Host ""

try {
    node js-converter.js
    if ($LASTEXITCODE -ne 0) {
        throw "Conversion failed"
    }
} catch {
    Write-Host "❌ Conversion failed" -ForegroundColor Red
    Read-Host "Press Enter to exit"
    exit 1
}

Write-Host ""
Write-Host "================================================================" -ForegroundColor Blue
Write-Host "🎉 Professional Word document created successfully!" -ForegroundColor Green
Write-Host ""
Write-Host "📁 Output location: professional-output\" -ForegroundColor Cyan
Write-Host "📄 File: Spring-Boot-Interview-Questions-Professional.docx" -ForegroundColor Cyan
Write-Host ""
Write-Host "Features included:" -ForegroundColor Yellow
Write-Host "✅ Professional title page with branding" -ForegroundColor Green
Write-Host "✅ Copyright and licensing information" -ForegroundColor Green
Write-Host "✅ Comprehensive preface with usage guide" -ForegroundColor Green
Write-Host "✅ Detailed table of contents with page numbers" -ForegroundColor Green
Write-Host "✅ Technical writing formatting and alignment" -ForegroundColor Green
Write-Host "✅ Syntax-highlighted code examples" -ForegroundColor Green
Write-Host "✅ Color-coded difficulty levels" -ForegroundColor Green
Write-Host "✅ Professional typography and spacing" -ForegroundColor Green
Write-Host ""
Write-Host "The document is ready for:" -ForegroundColor Yellow
Write-Host "• Technical interviews preparation" -ForegroundColor White
Write-Host "• Professional presentations" -ForegroundColor White
Write-Host "• Training materials" -ForegroundColor White
Write-Host "• Reference documentation" -ForegroundColor White
Write-Host ""

Read-Host "Press Enter to exit"
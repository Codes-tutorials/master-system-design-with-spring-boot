@echo off
echo Spring Boot Interview Questions - Professional JavaScript Converter
echo ================================================================

echo.
echo Checking Node.js installation...
node --version >nul 2>&1
if errorlevel 1 (
    echo ❌ Node.js is not installed or not in PATH
    echo Please install Node.js from https://nodejs.org/
    echo.
    pause
    exit /b 1
)

echo ✅ Node.js found: 
node --version

echo.
echo Installing required dependencies...
echo This may take a few minutes on first run...

npm install

if errorlevel 1 (
    echo ❌ Failed to install dependencies
    echo Please check your internet connection and try again
    pause
    exit /b 1
)

echo.
echo ✅ Dependencies installed successfully!
echo.
echo 🚀 Starting professional Word conversion...
echo.

node js-converter.js

if errorlevel 1 (
    echo ❌ Conversion failed
    pause
    exit /b 1
)

echo.
echo ================================================================
echo 🎉 Professional Word document created successfully!
echo.
echo 📁 Output location: professional-output\
echo 📄 File: Spring-Boot-Interview-Questions-Professional.docx
echo.
echo Features included:
echo ✅ Professional title page with branding
echo ✅ Copyright and licensing information  
echo ✅ Comprehensive preface with usage guide
echo ✅ Detailed table of contents with page numbers
echo ✅ Technical writing formatting and alignment
echo ✅ Syntax-highlighted code examples
echo ✅ Color-coded difficulty levels
echo ✅ Professional typography and spacing
echo.
echo The document is ready for:
echo • Technical interviews preparation
echo • Professional presentations
echo • Training materials
echo • Reference documentation
echo.

pause
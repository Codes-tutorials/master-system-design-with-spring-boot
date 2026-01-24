@echo off
echo Spring Boot Interview Questions - Professional TOC Converter
echo ==========================================================

echo.
echo 🚀 Converting Table of Contents to Professional Word Document...
echo.

node toc-converter.js

if errorlevel 1 (
    echo ❌ TOC Conversion failed
    pause
    exit /b 1
)

echo.
echo ==========================================================
echo 🎉 Professional Table of Contents created successfully!
echo.
echo 📁 Output location: toc-output\
echo 📄 File: Spring-Boot-Interview-Questions-TOC-Professional.docx
echo.
echo Professional Features:
echo ✅ Executive title page with branding
echo ✅ Comprehensive book information table
echo ✅ Detailed chapter listings with page numbers
echo ✅ Professional color scheme and typography
echo ✅ Appendices and usage guide sections
echo ✅ Difficulty level indicators
echo ✅ Corporate-grade formatting and alignment
echo.
echo Perfect for:
echo • Executive presentations
echo • Course curriculum overview
echo • Training program outline
echo • Professional documentation
echo • Interview preparation guide
echo.

pause
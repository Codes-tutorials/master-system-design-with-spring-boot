@echo off
REM Spring Boot Interview Questions - Word Export Script for Windows
REM This script converts markdown files to Word (.docx) using pandoc

setlocal enabledelayedexpansion

REM Configuration
set CHAPTERS_DIR=chapters
set OUTPUT_DIR=word-output
set TEMP_DIR=temp
set BOOK_TITLE=Spring Boot Interview Questions ^& Answers
set AUTHOR=Technical Interview Preparation Series

REM Get current date
for /f "tokens=2 delims==" %%a in ('wmic OS Get localdatetime /value') do set "dt=%%a"
set "YY=%dt:~2,2%" & set "YYYY=%dt:~0,4%" & set "MM=%dt:~4,2%" & set "DD=%dt:~6,2%"
set "DATE=%MM%/%DD%/%YYYY%"

REM Create output directories
if not exist "%OUTPUT_DIR%" mkdir "%OUTPUT_DIR%"
if not exist "%TEMP_DIR%" mkdir "%TEMP_DIR%"

echo Spring Boot Interview Questions - Word Export
echo ==============================================

REM Check if pandoc is installed
pandoc --version >nul 2>&1
if errorlevel 1 (
    echo Error: pandoc is not installed
    echo Please install pandoc to convert markdown to Word
    echo Download from: https://pandoc.org/installing.html
    pause
    exit /b 1
)

REM Parse command line arguments
if "%1"=="" goto show_usage
if "%1"=="-h" goto show_usage
if "%1"=="--help" goto show_usage
if "%1"=="-a" goto export_all
if "%1"=="--all" goto export_all
if "%1"=="-c" goto export_chapter
if "%1"=="--chapter" goto export_chapter
if "%1"=="-b" goto export_book
if "%1"=="--book" goto export_book

echo Error: Unknown option: %1
goto show_usage

:export_all
echo Exporting all chapters and complete book...
for %%f in ("%CHAPTERS_DIR%\*.md") do (
    call :export_single_chapter "%%f"
)
call :export_complete_book
goto end

:export_chapter
if "%2"=="" (
    echo Error: Chapter name required
    goto show_usage
)
set chapter_file=%CHAPTERS_DIR%\%2.md
if not exist "%chapter_file%" (
    echo Error: Chapter file not found: %chapter_file%
    exit /b 1
)
call :export_single_chapter "%chapter_file%"
goto end

:export_book
call :export_complete_book
goto end

:export_single_chapter
set chapter_file=%~1
for %%f in ("%chapter_file%") do set chapter_name=%%~nf
set output_file=%OUTPUT_DIR%\%chapter_name%.docx

echo Exporting: %chapter_name%

pandoc "%chapter_file%" ^
    --from markdown ^
    --to docx ^
    --output "%output_file%" ^
    --toc ^
    --toc-depth=3 ^
    --number-sections ^
    --highlight-style=github ^
    --metadata title="%BOOK_TITLE% - %chapter_name%" ^
    --metadata author="%AUTHOR%" ^
    --metadata date="%DATE%"

if errorlevel 1 (
    echo Failed to export: %chapter_name%
) else (
    echo Successfully exported: %output_file%
)
goto :eof

:export_complete_book
echo Creating complete book Word document...

set combined_file=%TEMP_DIR%\complete-book.md

REM Create title page
(
echo ---
echo title: "%BOOK_TITLE%"
echo subtitle: "A Comprehensive Guide for Technical Interviews"
echo author: "%AUTHOR%"
echo date: "%DATE%"
echo toc: true
echo toc-depth: 3
echo numbersections: true
echo ---
echo.
) > "%combined_file%"

REM Add table of contents if it exists
if exist "%CHAPTERS_DIR%\00-table-of-contents.md" (
    echo Adding table of contents...
    REM Skip first line and append the rest
    more +1 "%CHAPTERS_DIR%\00-table-of-contents.md" >> "%combined_file%"
    echo. >> "%combined_file%"
    echo --- >> "%combined_file%"
    echo. >> "%combined_file%"
)

REM Add all chapters
for %%f in ("%CHAPTERS_DIR%\*.md") do (
    set filename=%%~nxf
    if not "!filename!"=="00-table-of-contents.md" (
        echo Adding chapter: %%~nxf
        echo. >> "%combined_file%"
        echo --- >> "%combined_file%"
        echo. >> "%combined_file%"
        more +1 "%%f" >> "%combined_file%"
    )
)

REM Export to Word
set output_file=%OUTPUT_DIR%\Spring-Boot-Interview-Questions-Complete-Book.docx

pandoc "%combined_file%" ^
    --from markdown ^
    --to docx ^
    --output "%output_file%" ^
    --toc ^
    --toc-depth=3 ^
    --number-sections ^
    --highlight-style=github

if errorlevel 1 (
    echo Failed to export complete book
) else (
    echo Complete book exported: %output_file%
)

REM Clean up temporary file
del "%combined_file%" 2>nul
goto :eof

:show_usage
echo Usage: %0 [OPTIONS]
echo.
echo Options:
echo   -a, --all           Export all chapters and complete book
echo   -c, --chapter NAME  Export specific chapter (e.g., 01-introduction-and-basics^)
echo   -b, --book          Export complete book only
echo   -h, --help          Show this help message
echo.
echo Examples:
echo   %0 --all                                    # Export everything
echo   %0 --chapter 01-introduction-and-basics    # Export specific chapter
echo   %0 --book                                   # Export complete book only
goto end

:end
echo.
echo Word export completed!
echo Output directory: %OUTPUT_DIR%
echo.
echo Generated files:
dir "%OUTPUT_DIR%\*.docx" /b 2>nul || echo No Word files found

REM Clean up temporary directory
if exist "%TEMP_DIR%" rmdir /s /q "%TEMP_DIR%"

pause
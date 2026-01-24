@echo off
cd /d "%~dp0"
echo Spring Boot Interview Questions - Direct Converter
echo =================================================
echo Current directory: %CD%

REM Create output directory
if not exist "doc-output" mkdir "doc-output"

echo.
echo Converting markdown files to text format first...
echo.

REM Convert each chapter to plain text
for %%f in (chapters\*.md) do (
    echo Processing: %%f
    copy "%%f" "doc-output\%%~nf.txt" >nul
    echo Created: doc-output\%%~nf.txt
)

echo.
echo Creating combined book...

REM Combine all chapters into one file
type nul > "doc-output\Spring-Boot-Complete-Book.txt"

if exist "chapters\00-table-of-contents.md" (
    echo Adding table of contents...
    type "chapters\00-table-of-contents.md" >> "doc-output\Spring-Boot-Complete-Book.txt"
    echo. >> "doc-output\Spring-Boot-Complete-Book.txt"
    echo ---------------------------------------- >> "doc-output\Spring-Boot-Complete-Book.txt"
    echo. >> "doc-output\Spring-Boot-Complete-Book.txt"
)

for %%f in (chapters\*.md) do (
    if not "%%~nxf"=="00-table-of-contents.md" (
        echo Adding: %%f
        echo. >> "doc-output\Spring-Boot-Complete-Book.txt"
        echo ======================================== >> "doc-output\Spring-Boot-Complete-Book.txt"
        echo. >> "doc-output\Spring-Boot-Complete-Book.txt"
        type "%%f" >> "doc-output\Spring-Boot-Complete-Book.txt"
        echo. >> "doc-output\Spring-Boot-Complete-Book.txt"
    )
)

echo.
echo Attempting Word automation...

powershell -Command "& { try { $word = New-Object -ComObject Word.Application; $word.Visible = $false; $doc = $word.Documents.Open('%CD%\doc-output\Spring-Boot-Complete-Book.txt'); $doc.SaveAs2('%CD%\doc-output\Spring-Boot-Complete-Book.docx', 16); $doc.Close(); $word.Quit(); Write-Host 'Successfully created Word document!' } catch { Write-Host 'Word automation failed. Use manual conversion.' } }"

echo.
echo =================================================
echo Conversion completed!
echo.
echo Generated files:
dir doc-output

echo.
echo To convert to Word format:
echo 1. Open Spring-Boot-Complete-Book.txt in Microsoft Word
echo 2. Go to File ^> Save As
echo 3. Choose Word Document (*.docx) format
echo 4. Click Save
echo.
echo The text file contains all chapters with markdown formatting
echo that Word can interpret when you save it as a .docx file.

pause
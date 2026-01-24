@echo off
echo Spring Boot Interview Questions - Word Converter
echo ================================================

REM Create output directory
if not exist "word-output" mkdir "word-output"

echo Converting markdown files to HTML format...
echo.

REM Convert each chapter
for %%f in (chapters\*.md) do (
    echo Converting: %%f
    powershell -Command "& {
        $content = Get-Content '%%f' -Raw -Encoding UTF8;
        $html = $content -replace '# (.*)', '<h1>$1</h1>' -replace '## (.*)', '<h2>$1</h2>' -replace '### (.*)', '<h3>$1</h3>' -replace '#### (.*)', '<h4>$1</h4>' -replace '\*\*(.*?)\*\*', '<strong>$1</strong>' -replace '\*(.*?)\*', '<em>$1</em>' -replace '`([^`]+)`', '<code>$1</code>' -replace '```([^`]*)```', '<pre><code>$1</code></pre>' -replace '\n\n', '</p><p>' -replace '\n', '<br>';
        $doc = '<!DOCTYPE html><html><head><meta charset=\"UTF-8\"><title>Spring Boot Interview Questions</title><style>body{font-family:Arial,sans-serif;line-height:1.6;margin:40px}h1{color:#2c3e50;border-bottom:2px solid #3498db}h2{color:#34495e;border-bottom:1px solid #bdc3c7}h3{color:#7f8c8d}code{background-color:#f8f9fa;padding:2px 4px;border-radius:3px}pre{background-color:#f8f9fa;padding:10px;border-radius:5px;overflow-x:auto}</style></head><body><p>' + $html + '</p></body></html>';
        $outputFile = 'word-output\' + [System.IO.Path]::GetFileNameWithoutExtension('%%f') + '.html';
        $doc | Out-File -FilePath $outputFile -Encoding UTF8;
        Write-Host 'Created: ' $outputFile
    }"
)

echo.
echo Creating combined book...

REM Create combined book
powershell -Command "& {
    $combined = '# Spring Boot Interview Questions & Answers`n## A Comprehensive Guide for Technical Interviews`n`n---`n`n';
    if (Test-Path 'chapters\00-table-of-contents.md') {
        $toc = Get-Content 'chapters\00-table-of-contents.md' -Raw -Encoding UTF8;
        $combined += $toc + '`n`n---`n`n';
    }
    Get-ChildItem 'chapters\*.md' | Where-Object { $_.Name -ne '00-table-of-contents.md' } | Sort-Object Name | ForEach-Object {
        $content = Get-Content $_.FullName -Raw -Encoding UTF8;
        $combined += '`n`n---`n`n' + $content;
    };
    $combined | Out-File -FilePath 'word-output\Spring-Boot-Interview-Questions-Complete-Book.md' -Encoding UTF8;
    $html = $combined -replace '# (.*)', '<h1>$1</h1>' -replace '## (.*)', '<h2>$1</h2>' -replace '### (.*)', '<h3>$1</h3>' -replace '#### (.*)', '<h4>$1</h4>' -replace '\*\*(.*?)\*\*', '<strong>$1</strong>' -replace '\*(.*?)\*', '<em>$1</em>' -replace '`([^`]+)`', '<code>$1</code>' -replace '```([^`]*)```', '<pre><code>$1</code></pre>' -replace '\n\n', '</p><p>' -replace '\n', '<br>';
    $doc = '<!DOCTYPE html><html><head><meta charset=\"UTF-8\"><title>Spring Boot Interview Questions - Complete Book</title><style>body{font-family:Arial,sans-serif;line-height:1.6;margin:40px}h1{color:#2c3e50;border-bottom:2px solid #3498db}h2{color:#34495e;border-bottom:1px solid #bdc3c7}h3{color:#7f8c8d}code{background-color:#f8f9fa;padding:2px 4px;border-radius:3px}pre{background-color:#f8f9fa;padding:10px;border-radius:5px;overflow-x:auto}</style></head><body><p>' + $html + '</p></body></html>';
    $doc | Out-File -FilePath 'word-output\Spring-Boot-Interview-Questions-Complete-Book.html' -Encoding UTF8;
    Write-Host 'Created complete book HTML file'
}"

echo.
echo Conversion completed!
echo Output directory: word-output
echo.
echo Generated files:
dir word-output\*.html /b

echo.
echo To convert to Word (.docx):
echo 1. Open each HTML file in Microsoft Word
echo 2. Go to File ^> Save As
echo 3. Choose 'Word Document (*.docx)' as the format
echo 4. Save the file

pause
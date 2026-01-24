@echo off
echo Spring Boot Interview Questions - MD to DOC Converter
echo ====================================================

REM Create output directory
if not exist "doc-output" mkdir "doc-output"

echo.
echo Converting markdown files to Word-compatible format...
echo.

REM Method 1: Try using Word COM automation via VBScript
echo Creating VBScript converter...

REM Create VBScript file for Word automation
echo Set objWord = CreateObject("Word.Application") > convert.vbs
echo objWord.Visible = False >> convert.vbs
echo Set objDoc = objWord.Documents.Add() >> convert.vbs
echo objDoc.Range.Text = WScript.Arguments(1) >> convert.vbs
echo objDoc.SaveAs2 WScript.Arguments(0), 16 >> convert.vbs
echo objDoc.Close >> convert.vbs
echo objWord.Quit >> convert.vbs
echo Set objWord = Nothing >> convert.vbs

REM Convert each markdown file
for %%f in (chapters\*.md) do (
    echo Converting: %%f
    set "filename=%%~nf"
    set "outputfile=doc-output\!filename!.docx"
    
    REM Read markdown content and convert basic formatting
    powershell -Command "& { $content = Get-Content '%%f' -Raw; $content = $content -replace '# (.*)', '$1' -replace '## (.*)', '$1' -replace '### (.*)', '$1' -replace '\*\*(.*?)\*\*', '$1' -replace '\*(.*?)\*', '$1' -replace '`([^`]+)`', '$1'; try { cscript //nologo convert.vbs 'doc-output\!filename!.docx' \"$content\" } catch { Write-Host 'Failed to convert %%f' } }"
)

REM Clean up VBScript file
del convert.vbs 2>nul

echo.
echo Trying alternative method using PowerShell and Word COM...

REM Method 2: Direct PowerShell with Word COM
powershell -Command "& {
    try {
        $word = New-Object -ComObject Word.Application
        $word.Visible = $false
        
        Get-ChildItem 'chapters\*.md' | ForEach-Object {
            Write-Host 'Converting:' $_.Name
            $content = Get-Content $_.FullName -Raw -Encoding UTF8
            
            # Basic markdown to text conversion
            $content = $content -replace '# (.*)', '$1'
            $content = $content -replace '## (.*)', '$1' 
            $content = $content -replace '### (.*)', '$1'
            $content = $content -replace '#### (.*)', '$1'
            $content = $content -replace '\*\*(.*?)\*\*', '$1'
            $content = $content -replace '\*(.*?)\*', '$1'
            $content = $content -replace '`([^`]+)`', '$1'
            $content = $content -replace '```[^`]*```', ''
            
            $doc = $word.Documents.Add()
            $doc.Range().Text = $content
            
            $outputPath = Join-Path (Get-Location) ('doc-output\' + $_.BaseName + '.docx')
            $doc.SaveAs2($outputPath, 16)  # 16 = wdFormatDocumentDefault
            $doc.Close()
            
            Write-Host 'Created:' $outputPath
        }
        
        $word.Quit()
        [System.Runtime.Interopservices.Marshal]::ReleaseComObject($word) | Out-Null
        Write-Host 'Word conversion completed successfully!'
        
    } catch {
        Write-Host 'Word COM automation failed:' $_.Exception.Message
        Write-Host 'Trying RTF format instead...'
        
        # Fallback: Create RTF files (Rich Text Format - Word compatible)
        Get-ChildItem 'chapters\*.md' | ForEach-Object {
            $content = Get-Content $_.FullName -Raw -Encoding UTF8
            
            # Convert to RTF format
            $rtfContent = '{\rtf1\ansi\deff0 {\fonttbl {\f0 Times New Roman;}}' + [char]10
            $rtfContent += '\f0\fs24 ' + [char]10
            
            # Basic markdown to RTF conversion
            $content = $content -replace '# (.*)', '\b\fs32 $1\b0\fs24\par'
            $content = $content -replace '## (.*)', '\b\fs28 $1\b0\fs24\par'
            $content = $content -replace '### (.*)', '\b\fs26 $1\b0\fs24\par'
            $content = $content -replace '#### (.*)', '\b\fs24 $1\b0\fs24\par'
            $content = $content -replace '\*\*(.*?)\*\*', '\b $1\b0'
            $content = $content -replace '\*(.*?)\*', '\i $1\i0'
            $content = $content -replace '`([^`]+)`', '\f1 $1\f0'
            $content = $content -replace '\n', '\par' + [char]10
            
            $rtfContent += $content + [char]10 + '}'
            
            $outputPath = 'doc-output\' + $_.BaseName + '.rtf'
            $rtfContent | Out-File -FilePath $outputPath -Encoding ASCII
            
            Write-Host 'Created RTF:' $outputPath
        }
        
        Write-Host 'RTF files created. These can be opened in Word and saved as .docx'
    }
}"

echo.
echo Creating combined book...

REM Create combined markdown file first
powershell -Command "& {
    $combined = '# Spring Boot Interview Questions & Answers' + [char]10 + '## A Comprehensive Guide for Technical Interviews' + [char]10 + [char]10
    
    if (Test-Path 'chapters\00-table-of-contents.md') {
        $toc = Get-Content 'chapters\00-table-of-contents.md' -Raw -Encoding UTF8
        $combined += $toc + [char]10 + [char]10
    }
    
    Get-ChildItem 'chapters\*.md' | Where-Object { $_.Name -ne '00-table-of-contents.md' } | Sort-Object Name | ForEach-Object {
        $content = Get-Content $_.FullName -Raw -Encoding UTF8
        $combined += [char]10 + [char]10 + '---' + [char]10 + [char]10 + $content
    }
    
    $combined | Out-File -FilePath 'doc-output\Complete-Book.md' -Encoding UTF8
    Write-Host 'Combined markdown created: doc-output\Complete-Book.md'
    
    # Try to convert combined book to Word
    try {
        $word = New-Object -ComObject Word.Application
        $word.Visible = $false
        
        $content = $combined
        $content = $content -replace '# (.*)', '$1'
        $content = $content -replace '## (.*)', '$1'
        $content = $content -replace '### (.*)', '$1'
        $content = $content -replace '#### (.*)', '$1'
        $content = $content -replace '\*\*(.*?)\*\*', '$1'
        $content = $content -replace '\*(.*?)\*', '$1'
        $content = $content -replace '`([^`]+)`', '$1'
        
        $doc = $word.Documents.Add()
        $doc.Range().Text = $content
        
        $outputPath = Join-Path (Get-Location) 'doc-output\Spring-Boot-Interview-Questions-Complete-Book.docx'
        $doc.SaveAs2($outputPath, 16)
        $doc.Close()
        
        $word.Quit()
        [System.Runtime.Interopservices.Marshal]::ReleaseComObject($word) | Out-Null
        
        Write-Host 'Complete book created:' $outputPath
        
    } catch {
        Write-Host 'Word automation failed for combined book, creating RTF instead...'
        
        $rtfContent = '{\rtf1\ansi\deff0 {\fonttbl {\f0 Times New Roman;}}' + [char]10
        $rtfContent += '\f0\fs24 ' + [char]10
        
        $content = $combined
        $content = $content -replace '# (.*)', '\b\fs32 $1\b0\fs24\par'
        $content = $content -replace '## (.*)', '\b\fs28 $1\b0\fs24\par'
        $content = $content -replace '### (.*)', '\b\fs26 $1\b0\fs24\par'
        $content = $content -replace '#### (.*)', '\b\fs24 $1\b0\fs24\par'
        $content = $content -replace '\*\*(.*?)\*\*', '\b $1\b0'
        $content = $content -replace '\*(.*?)\*', '\i $1\i0'
        $content = $content -replace '`([^`]+)`', '\f1 $1\f0'
        $content = $content -replace '\n', '\par' + [char]10
        
        $rtfContent += $content + [char]10 + '}'
        
        $rtfContent | Out-File -FilePath 'doc-output\Spring-Boot-Interview-Questions-Complete-Book.rtf' -Encoding ASCII
        Write-Host 'Complete book RTF created: doc-output\Spring-Boot-Interview-Questions-Complete-Book.rtf'
    }
}"

echo.
echo ====================================================
echo Conversion completed!
echo Output directory: doc-output
echo.
echo Generated files:
dir doc-output /b

echo.
echo Notes:
echo - .docx files can be opened directly in Microsoft Word
echo - .rtf files can be opened in Word and saved as .docx
echo - .md files are the original markdown for reference
echo.
echo If Word automation failed, you can:
echo 1. Open the .rtf files in Microsoft Word
echo 2. Save them as .docx format
echo 3. Or use the HTML files from word-output directory

pause
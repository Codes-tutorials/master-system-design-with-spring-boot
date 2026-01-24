@echo off
echo Spring Boot Interview Questions - Simple MD to DOC Converter
echo ===========================================================

REM Create output directory
if not exist "doc-output" mkdir "doc-output"

echo.
echo Converting markdown files using Word COM automation...
echo.

REM Create a simple PowerShell script file
echo $word = New-Object -ComObject Word.Application > temp-convert.ps1
echo $word.Visible = $false >> temp-convert.ps1
echo try { >> temp-convert.ps1
echo   Get-ChildItem 'chapters\*.md' ^| ForEach-Object { >> temp-convert.ps1
echo     Write-Host "Converting: $_" >> temp-convert.ps1
echo     $content = Get-Content $_.FullName -Raw -Encoding UTF8 >> temp-convert.ps1
echo     $doc = $word.Documents.Add() >> temp-convert.ps1
echo     $doc.Range().Text = $content >> temp-convert.ps1
echo     $outputPath = "doc-output\" + $_.BaseName + ".docx" >> temp-convert.ps1
echo     $doc.SaveAs2((Resolve-Path $outputPath).Path, 16) >> temp-convert.ps1
echo     $doc.Close() >> temp-convert.ps1
echo     Write-Host "Created: $outputPath" >> temp-convert.ps1
echo   } >> temp-convert.ps1
echo   Write-Host "Conversion completed!" >> temp-convert.ps1
echo } catch { >> temp-convert.ps1
echo   Write-Host "Word automation failed: $_" >> temp-convert.ps1
echo } finally { >> temp-convert.ps1
echo   $word.Quit() >> temp-convert.ps1
echo   [System.Runtime.Interopservices.Marshal]::ReleaseComObject($word) ^| Out-Null >> temp-convert.ps1
echo } >> temp-convert.ps1

REM Run the PowerShell script
powershell -ExecutionPolicy Bypass -File temp-convert.ps1

REM Clean up
del temp-convert.ps1

echo.
echo Creating combined book...

REM Create combined book PowerShell script
echo $combined = "" > temp-combine.ps1
echo if (Test-Path 'chapters\00-table-of-contents.md') { >> temp-combine.ps1
echo   $combined += Get-Content 'chapters\00-table-of-contents.md' -Raw >> temp-combine.ps1
echo   $combined += "`n`n" >> temp-combine.ps1
echo } >> temp-combine.ps1
echo Get-ChildItem 'chapters\*.md' ^| Where-Object { $_.Name -ne '00-table-of-contents.md' } ^| Sort-Object Name ^| ForEach-Object { >> temp-combine.ps1
echo   $content = Get-Content $_.FullName -Raw >> temp-combine.ps1
echo   $combined += "`n`n--- `n`n" + $content >> temp-combine.ps1
echo } >> temp-combine.ps1
echo $combined ^| Out-File -FilePath 'doc-output\Complete-Book.txt' -Encoding UTF8 >> temp-combine.ps1
echo Write-Host "Combined book created as text file" >> temp-combine.ps1

powershell -ExecutionPolicy Bypass -File temp-combine.ps1
del temp-combine.ps1

echo.
echo ====================================================
echo Conversion completed!
echo Output directory: doc-output
echo.
echo Generated files:
dir doc-output

echo.
echo Instructions:
echo 1. Open the .docx files directly in Microsoft Word
echo 2. If .docx files weren't created, open Complete-Book.txt in Word
echo 3. Save as .docx format from Word
echo.

pause
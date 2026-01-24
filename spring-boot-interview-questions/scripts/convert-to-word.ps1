# Spring Boot Interview Questions - Word Converter
# This script converts markdown files to Word format without requiring pandoc

param(
    [string]$Mode = "all"
)

$ChaptersDir = "chapters"
$OutputDir = "word-output"

# Create output directory
if (!(Test-Path $OutputDir)) {
    New-Item -ItemType Directory -Path $OutputDir -Force | Out-Null
}

Write-Host "Spring Boot Interview Questions - Word Converter" -ForegroundColor Blue
Write-Host "=================================================" -ForegroundColor Blue

# Function to convert markdown to basic HTML then to Word-compatible format
function Convert-MarkdownToWord {
    param(
        [string]$InputFile,
        [string]$OutputFile
    )
    
    Write-Host "Converting: $(Split-Path $InputFile -Leaf)" -ForegroundColor Yellow
    
    try {
        # Read markdown content
        $content = Get-Content $InputFile -Raw -Encoding UTF8
        
        # Basic markdown to HTML conversion
        $htmlContent = $content `
            -replace '# (.*)', '<h1>$1</h1>' `
            -replace '## (.*)', '<h2>$1</h2>' `
            -replace '### (.*)', '<h3>$1</h3>' `
            -replace '#### (.*)', '<h4>$1</h4>' `
            -replace '\*\*(.*?)\*\*', '<strong>$1</strong>' `
            -replace '\*(.*?)\*', '<em>$1</em>' `
            -replace '`([^`]+)`', '<code>$1</code>' `
            -replace '```([^`]*)```', '<pre><code>$1</code></pre>' `
            -replace '\n\n', '</p><p>' `
            -replace '\n', '<br>'
        
        # Wrap in basic HTML structure
        $htmlDocument = @"
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>Spring Boot Interview Questions</title>
    <style>
        body { font-family: Arial, sans-serif; line-height: 1.6; margin: 40px; }
        h1 { color: #2c3e50; border-bottom: 2px solid #3498db; }
        h2 { color: #34495e; border-bottom: 1px solid #bdc3c7; }
        h3 { color: #7f8c8d; }
        code { background-color: #f8f9fa; padding: 2px 4px; border-radius: 3px; }
        pre { background-color: #f8f9fa; padding: 10px; border-radius: 5px; overflow-x: auto; }
        .difficulty-beginner { color: #27ae60; font-weight: bold; }
        .difficulty-intermediate { color: #f39c12; font-weight: bold; }
        .difficulty-advanced { color: #e74c3c; font-weight: bold; }
    </style>
</head>
<body>
<p>$htmlContent</p>
</body>
</html>
"@
        
        # Save as HTML file (which can be opened in Word)
        $htmlFile = $OutputFile -replace '\.docx$', '.html'
        $htmlDocument | Out-File -FilePath $htmlFile -Encoding UTF8
        
        Write-Host "✓ Converted to HTML: $htmlFile" -ForegroundColor Green
        Write-Host "  Note: Open this HTML file in Microsoft Word and save as .docx" -ForegroundColor Cyan
        
        return $true
    }
    catch {
        Write-Host "✗ Failed to convert: $InputFile" -ForegroundColor Red
        Write-Host "  Error: $($_.Exception.Message)" -ForegroundColor Red
        return $false
    }
}

# Function to create combined book
function Create-CombinedBook {
    Write-Host "Creating combined book..." -ForegroundColor Yellow
    
    $combinedContent = @"
# Spring Boot Interview Questions & Answers
## A Comprehensive Guide for Technical Interviews

---

"@
    
    # Add table of contents if exists
    $tocFile = Join-Path $ChaptersDir "00-table-of-contents.md"
    if (Test-Path $tocFile) {
        $tocContent = Get-Content $tocFile -Raw -Encoding UTF8
        $combinedContent += "`n$tocContent`n`n---`n`n"
    }
    
    # Add all chapters
    $chapters = Get-ChildItem -Path $ChaptersDir -Filter "*.md" | Where-Object { $_.Name -ne "00-table-of-contents.md" } | Sort-Object Name
    
    foreach ($chapter in $chapters) {
        Write-Host "Adding chapter: $($chapter.Name)" -ForegroundColor Gray
        $chapterContent = Get-Content $chapter.FullName -Raw -Encoding UTF8
        $combinedContent += "`n`n---`n`n$chapterContent"
    }
    
    # Save combined markdown
    $combinedFile = Join-Path $OutputDir "Spring-Boot-Interview-Questions-Complete-Book.md"
    $combinedContent | Out-File -FilePath $combinedFile -Encoding UTF8
    
    # Convert to HTML
    $outputHtml = Join-Path $OutputDir "Spring-Boot-Interview-Questions-Complete-Book.html"
    Convert-MarkdownToWord -InputFile $combinedFile -OutputFile $outputHtml
}

# Main execution
switch ($Mode.ToLower()) {
    "all" {
        Write-Host "Converting all chapters..." -ForegroundColor Green
        
        $chapters = Get-ChildItem -Path $ChaptersDir -Filter "*.md"
        foreach ($chapter in $chapters) {
            $outputFile = Join-Path $OutputDir "$($chapter.BaseName).html"
            Convert-MarkdownToWord -InputFile $chapter.FullName -OutputFile $outputFile
        }
        
        Create-CombinedBook
    }
    "book" {
        Create-CombinedBook
    }
    default {
        $chapterFile = Join-Path $ChaptersDir "$Mode.md"
        if (Test-Path $chapterFile) {
            $outputFile = Join-Path $OutputDir "$Mode.html"
            Convert-MarkdownToWord -InputFile $chapterFile -OutputFile $outputFile
        } else {
            Write-Host "Chapter not found: $chapterFile" -ForegroundColor Red
        }
    }
}

Write-Host "`nConversion completed!" -ForegroundColor Green
Write-Host "Output directory: $OutputDir" -ForegroundColor Blue
Write-Host "`nGenerated files:" -ForegroundColor Blue
Get-ChildItem -Path $OutputDir -Filter "*.html" | ForEach-Object { Write-Host "  $($_.Name)" -ForegroundColor Gray }

Write-Host "`nTo convert to Word (.docx):" -ForegroundColor Yellow
Write-Host "1. Open each HTML file in Microsoft Word" -ForegroundColor Gray
Write-Host "2. Go to File > Save As" -ForegroundColor Gray
Write-Host "3. Choose 'Word Document (*.docx)' as the format" -ForegroundColor Gray
Write-Host "4. Save the file" -ForegroundColor Gray
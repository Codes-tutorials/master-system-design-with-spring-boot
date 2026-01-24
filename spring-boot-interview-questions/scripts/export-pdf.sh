#!/bin/bash

# Spring Boot Interview Questions - Word Export Script
# This script converts markdown files to Word (.docx) using pandoc

set -e

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Configuration
CHAPTERS_DIR="chapters"
OUTPUT_DIR="word-output"
TEMP_DIR="temp"
BOOK_TITLE="Spring Boot Interview Questions & Answers"
AUTHOR="Technical Interview Preparation Series"
DATE=$(date +"%B %Y")

# Create output directories
mkdir -p "$OUTPUT_DIR"
mkdir -p "$TEMP_DIR"

echo -e "${BLUE}Spring Boot Interview Questions - Word Export${NC}"
echo "=============================================="

# Check if pandoc is installed
if ! command -v pandoc &> /dev/null; then
    echo -e "${RED}Error: pandoc is not installed${NC}"
    echo "Please install pandoc to convert markdown to Word"
    echo "Ubuntu/Debian: sudo apt-get install pandoc"
    echo "macOS: brew install pandoc"
    echo "Windows: Download from https://pandoc.org/installing.html"
    exit 1
fi

# Function to export single chapter
export_chapter() {
    local chapter_file="$1"
    local chapter_name=$(basename "$chapter_file" .md)
    local output_file="$OUTPUT_DIR/${chapter_name}.docx"
    
    echo -e "${YELLOW}Exporting: $chapter_name${NC}"
    
    pandoc "$chapter_file" \
        --from markdown \
        --to docx \
        --output "$output_file" \
        --toc \
        --toc-depth=3 \
        --number-sections \
        --highlight-style=github \
        --metadata title="$BOOK_TITLE - $(echo $chapter_name | sed 's/-/ /g' | sed 's/\b\w/\U&/g')" \
        --metadata author="$AUTHOR" \
        --metadata date="$DATE"
    
    if [ $? -eq 0 ]; then
        echo -e "${GREEN}✓ Successfully exported: $output_file${NC}"
    else
        echo -e "${RED}✗ Failed to export: $chapter_name${NC}"
    fi
}

# Function to export complete book
export_complete_book() {
    echo -e "${YELLOW}Creating complete book Word document...${NC}"
    
    # Combine all chapters into one file
    local combined_file="$TEMP_DIR/complete-book.md"
    
    # Add title page
    cat > "$combined_file" << EOF
---
title: "$BOOK_TITLE"
subtitle: "A Comprehensive Guide for Technical Interviews"
author: "$AUTHOR"
date: "$DATE"
toc: true
toc-depth: 3
numbersections: true
---

EOF
    
    # Add table of contents if it exists
    if [ -f "$CHAPTERS_DIR/00-table-of-contents.md" ]; then
        echo "Adding table of contents..."
        tail -n +2 "$CHAPTERS_DIR/00-table-of-contents.md" >> "$combined_file"
        echo -e "\n---\n" >> "$combined_file"
    fi
    
    # Add all chapters
    for chapter in "$CHAPTERS_DIR"/*.md; do
        if [[ $(basename "$chapter") != "00-table-of-contents.md" ]]; then
            echo "Adding chapter: $(basename "$chapter")"
            echo -e "\n---\n" >> "$combined_file"
            tail -n +2 "$chapter" >> "$combined_file"
        fi
    done
    
    # Export to Word
    local output_file="$OUTPUT_DIR/Spring-Boot-Interview-Questions-Complete-Book.docx"
    
    pandoc "$combined_file" \
        --from markdown \
        --to docx \
        --output "$output_file" \
        --toc \
        --toc-depth=3 \
        --number-sections \
        --highlight-style=github
    
    if [ $? -eq 0 ]; then
        echo -e "${GREEN}✓ Complete book exported: $output_file${NC}"
    else
        echo -e "${RED}✗ Failed to export complete book${NC}"
    fi
    
    # Clean up temporary file
    rm -f "$combined_file"
}

# Function to show usage
show_usage() {
    echo "Usage: $0 [OPTIONS]"
    echo ""
    echo "Options:"
    echo "  -a, --all           Export all chapters and complete book"
    echo "  -c, --chapter NAME  Export specific chapter (e.g., 01-introduction-and-basics)"
    echo "  -b, --book          Export complete book only"
    echo "  -h, --help          Show this help message"
    echo ""
    echo "Examples:"
    echo "  $0 --all                                    # Export everything"
    echo "  $0 --chapter 01-introduction-and-basics    # Export specific chapter"
    echo "  $0 --book                                   # Export complete book only"
}

# Parse command line arguments
case "${1:-}" in
    -a|--all)
        echo -e "${BLUE}Exporting all chapters and complete book...${NC}"
        for chapter in "$CHAPTERS_DIR"/*.md; do
            if [ -f "$chapter" ]; then
                export_chapter "$chapter"
            fi
        done
        export_complete_book
        ;;
    -c|--chapter)
        if [ -z "${2:-}" ]; then
            echo -e "${RED}Error: Chapter name required${NC}"
            show_usage
            exit 1
        fi
        chapter_file="$CHAPTERS_DIR/$2.md"
        if [ -f "$chapter_file" ]; then
            export_chapter "$chapter_file"
        else
            echo -e "${RED}Error: Chapter file not found: $chapter_file${NC}"
            exit 1
        fi
        ;;
    -b|--book)
        export_complete_book
        ;;
    -h|--help)
        show_usage
        ;;
    "")
        echo -e "${YELLOW}No options specified. Use --help for usage information.${NC}"
        show_usage
        ;;
    *)
        echo -e "${RED}Error: Unknown option: $1${NC}"
        show_usage
        exit 1
        ;;
esac

echo ""
echo -e "${GREEN}Word export completed!${NC}"
echo -e "Output directory: ${BLUE}$OUTPUT_DIR${NC}"
echo ""
echo "Generated files:"
ls -la "$OUTPUT_DIR"/*.docx 2>/dev/null || echo "No Word files found"

# Clean up temporary directory
rm -rf "$TEMP_DIR"
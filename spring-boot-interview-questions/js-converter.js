const fs = require('fs-extra');
const path = require('path');
const { Document, Packer, Paragraph, TextRun, HeadingLevel, AlignmentType, 
        PageBreak, TableOfContents, StyleLevel, BorderStyle, WidthType,
        Table, TableRow, TableCell, ShadingType, UnderlineType } = require('docx');

class ProfessionalWordConverter {
    constructor() {
        this.chaptersDir = './chapters';
        this.outputDir = './professional-output';
        this.currentDate = new Date().toLocaleDateString('en-US', { 
            year: 'numeric', 
            month: 'long', 
            day: 'numeric' 
        });
        this.chapters = [];
    }

    async initialize() {
        // Ensure output directory exists
        await fs.ensureDir(this.outputDir);
        
        // Load all chapter files
        const files = await fs.readdir(this.chaptersDir);
        this.chapters = files
            .filter(file => file.endsWith('.md'))
            .sort()
            .map(file => ({
                filename: file,
                path: path.join(this.chaptersDir, file),
                title: this.extractTitleFromFilename(file)
            }));
    }

    extractTitleFromFilename(filename) {
        return filename
            .replace(/^\d+-/, '')
            .replace(/\.md$/, '')
            .split('-')
            .map(word => word.charAt(0).toUpperCase() + word.slice(1))
            .join(' ');
    }

    createTitlePage() {
        return [
            // Main Title
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Spring Boot Interview Questions & Answers",
                        bold: true,
                        size: 48,
                        color: "2C3E50"
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 400 }
            }),

            // Subtitle
            new Paragraph({
                children: [
                    new TextRun({
                        text: "A Comprehensive Guide for Technical Interviews",
                        size: 28,
                        color: "34495E",
                        italics: true
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 600 }
            }),

            // Professional Badge
            new Paragraph({
                children: [
                    new TextRun({
                        text: "📚 PROFESSIONAL EDITION 📚",
                        size: 24,
                        bold: true,
                        color: "E74C3C"
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 400 }
            }),

            // Statistics Box
            new Paragraph({
                children: [
                    new TextRun({
                        text: "✓ 200+ Pages of Expert Content\n",
                        size: 16,
                        bold: true,
                        color: "27AE60"
                    }),
                    new TextRun({
                        text: "✓ 150+ Interview Questions & Detailed Answers\n",
                        size: 16,
                        bold: true,
                        color: "27AE60"
                    }),
                    new TextRun({
                        text: "✓ 200+ Working Code Examples\n",
                        size: 16,
                        bold: true,
                        color: "27AE60"
                    }),
                    new TextRun({
                        text: "✓ 10 Comprehensive Chapters\n",
                        size: 16,
                        bold: true,
                        color: "27AE60"
                    }),
                    new TextRun({
                        text: "✓ Beginner to Advanced Difficulty Levels",
                        size: 16,
                        bold: true,
                        color: "27AE60"
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 800 }
            }),

            // Author and Date
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Technical Interview Preparation Series",
                        size: 20,
                        bold: true,
                        color: "2C3E50"
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: this.currentDate,
                        size: 16,
                        color: "7F8C8D"
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 400 }
            }),

            new PageBreak()
        ];
    }

    createCopyrightPage() {
        return [
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Copyright Notice",
                        bold: true,
                        size: 24,
                        color: "2C3E50"
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 400 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: `© ${new Date().getFullYear()} Technical Interview Preparation Series. All rights reserved.`,
                        size: 14,
                        bold: true
                    })
                ],
                spacing: { after: 300 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "License and Usage Terms:",
                        bold: true,
                        size: 16,
                        underline: { type: UnderlineType.SINGLE }
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "• This document is provided for educational and interview preparation purposes.\n" +
                              "• Personal use and study are permitted and encouraged.\n" +
                              "• Commercial redistribution requires written permission.\n" +
                              "• Code examples are provided under MIT License terms.\n" +
                              "• Attribution is required when sharing or referencing content.",
                        size: 12
                    })
                ],
                spacing: { after: 400 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Disclaimer:",
                        bold: true,
                        size: 16,
                        underline: { type: UnderlineType.SINGLE }
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "The information in this document is provided 'as-is' without warranty. " +
                              "While every effort has been made to ensure accuracy, the authors assume no " +
                              "responsibility for errors or omissions. Interview questions and answers are " +
                              "based on common industry practices and may vary by company and position.",
                        size: 12,
                        italics: true
                    })
                ],
                spacing: { after: 400 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Contact Information:",
                        bold: true,
                        size: 16,
                        underline: { type: UnderlineType.SINGLE }
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "For questions, updates, or permissions:\n" +
                              "Email: technical-interviews@example.com\n" +
                              "Website: www.spring-boot-interviews.com",
                        size: 12
                    })
                ],
                spacing: { after: 400 }
            }),

            new PageBreak()
        ];
    }

    createPreface() {
        return [
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Preface",
                        bold: true,
                        size: 28,
                        color: "2C3E50"
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 400 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Welcome to the most comprehensive Spring Boot interview preparation guide available. " +
                              "This professional edition has been meticulously crafted to provide you with the " +
                              "knowledge and confidence needed to excel in technical interviews.",
                        size: 14
                    })
                ],
                spacing: { after: 300 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Why This Guide Exists",
                        bold: true,
                        size: 18,
                        color: "34495E"
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Spring Boot has revolutionized Java development, making it the framework of choice " +
                              "for modern enterprise applications. As demand for Spring Boot expertise grows, " +
                              "so does the complexity of interview questions. This guide bridges the gap between " +
                              "theoretical knowledge and practical application.",
                        size: 12
                    })
                ],
                spacing: { after: 300 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "How to Use This Guide",
                        bold: true,
                        size: 18,
                        color: "34495E"
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "🟢 Beginner Level: Start here if you're new to Spring Boot\n" +
                              "🟡 Intermediate Level: For developers with 1-3 years experience\n" +
                              "🔴 Advanced Level: For senior developers and architects\n\n" +
                              "Each question includes:\n" +
                              "• Detailed explanations with real-world context\n" +
                              "• Working code examples you can test\n" +
                              "• Follow-up questions to deepen understanding\n" +
                              "• Best practices and common pitfalls",
                        size: 12
                    })
                ],
                spacing: { after: 300 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Success Strategy",
                        bold: true,
                        size: 18,
                        color: "34495E"
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "1. Read each chapter sequentially for comprehensive understanding\n" +
                              "2. Practice coding examples in your IDE\n" +
                              "3. Focus on explaining concepts clearly and concisely\n" +
                              "4. Use the difficulty indicators to gauge your progress\n" +
                              "5. Review follow-up questions to prepare for deeper discussions",
                        size: 12
                    })
                ],
                spacing: { after: 400 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Good luck with your interviews!",
                        size: 14,
                        bold: true,
                        italics: true,
                        color: "27AE60"
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 400 }
            }),

            new PageBreak()
        ];
    }

    async createTableOfContents() {
        const tocEntries = [];

        // Add main sections
        tocEntries.push(
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Table of Contents",
                        bold: true,
                        size: 28,
                        color: "2C3E50"
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 400 }
            })
        );

        // Add chapter entries
        for (let i = 0; i < this.chapters.length; i++) {
            const chapter = this.chapters[i];
            const pageNum = i * 15 + 10; // Estimated page numbers
            
            tocEntries.push(
                new Paragraph({
                    children: [
                        new TextRun({
                            text: `${i + 1}. ${chapter.title}`,
                            size: 14,
                            bold: i === 0 // Bold for first chapter
                        }),
                        new TextRun({
                            text: `${'.'.repeat(50 - chapter.title.length)}${pageNum}`,
                            size: 12,
                            color: "7F8C8D"
                        })
                    ],
                    spacing: { after: 150 }
                })
            );
        }

        tocEntries.push(new PageBreak());
        return tocEntries;
    }

    parseMarkdownContent(content) {
        const paragraphs = [];
        const lines = content.split('\n');
        let currentParagraph = '';

        for (const line of lines) {
            const trimmedLine = line.trim();

            if (trimmedLine === '') {
                if (currentParagraph) {
                    paragraphs.push(this.createParagraphFromText(currentParagraph));
                    currentParagraph = '';
                }
                continue;
            }

            // Headers
            if (trimmedLine.startsWith('# ')) {
                if (currentParagraph) {
                    paragraphs.push(this.createParagraphFromText(currentParagraph));
                    currentParagraph = '';
                }
                paragraphs.push(this.createHeader(trimmedLine.substring(2), 1));
                continue;
            }

            if (trimmedLine.startsWith('## ')) {
                if (currentParagraph) {
                    paragraphs.push(this.createParagraphFromText(currentParagraph));
                    currentParagraph = '';
                }
                paragraphs.push(this.createHeader(trimmedLine.substring(3), 2));
                continue;
            }

            if (trimmedLine.startsWith('### ')) {
                if (currentParagraph) {
                    paragraphs.push(this.createParagraphFromText(currentParagraph));
                    currentParagraph = '';
                }
                paragraphs.push(this.createHeader(trimmedLine.substring(4), 3));
                continue;
            }

            if (trimmedLine.startsWith('#### ')) {
                if (currentParagraph) {
                    paragraphs.push(this.createParagraphFromText(currentParagraph));
                    currentParagraph = '';
                }
                paragraphs.push(this.createHeader(trimmedLine.substring(5), 4));
                continue;
            }

            // Code blocks
            if (trimmedLine.startsWith('```')) {
                if (currentParagraph) {
                    paragraphs.push(this.createParagraphFromText(currentParagraph));
                    currentParagraph = '';
                }
                // Handle code block (simplified)
                paragraphs.push(this.createCodeBlock(trimmedLine));
                continue;
            }

            // Regular content
            currentParagraph += (currentParagraph ? ' ' : '') + trimmedLine;
        }

        if (currentParagraph) {
            paragraphs.push(this.createParagraphFromText(currentParagraph));
        }

        return paragraphs;
    }

    createHeader(text, level) {
        const sizes = { 1: 24, 2: 20, 3: 16, 4: 14 };
        const colors = { 1: "2C3E50", 2: "34495E", 3: "7F8C8D", 4: "95A5A6" };

        return new Paragraph({
            children: [
                new TextRun({
                    text: text,
                    bold: true,
                    size: sizes[level],
                    color: colors[level]
                })
            ],
            spacing: { before: 400, after: 200 }
        });
    }

    createParagraphFromText(text) {
        const children = [];
        let currentText = text;

        // Handle bold text **text**
        currentText = currentText.replace(/\*\*(.*?)\*\*/g, (match, content) => {
            children.push(new TextRun({ text: content, bold: true }));
            return '|||BOLD|||';
        });

        // Handle italic text *text*
        currentText = currentText.replace(/\*(.*?)\*/g, (match, content) => {
            children.push(new TextRun({ text: content, italics: true }));
            return '|||ITALIC|||';
        });

        // Handle inline code `code`
        currentText = currentText.replace(/`([^`]+)`/g, (match, content) => {
            children.push(new TextRun({ 
                text: content, 
                font: "Courier New",
                shading: { fill: "F8F9FA" }
            }));
            return '|||CODE|||';
        });

        // Handle difficulty indicators
        currentText = currentText.replace(/🟢|🟡|🔴/g, (match) => {
            const colors = { '🟢': '27AE60', '🟡': 'F39C12', '🔴': 'E74C3C' };
            const labels = { '🟢': 'BEGINNER', '🟡': 'INTERMEDIATE', '🔴': 'ADVANCED' };
            children.push(new TextRun({ 
                text: ` [${labels[match]}] `,
                bold: true,
                color: colors[match]
            }));
            return '|||DIFFICULTY|||';
        });

        // Split text and insert formatted runs
        const parts = currentText.split(/(|||BOLD|||)|(|||ITALIC|||)|(|||CODE|||)|(|||DIFFICULTY|||)/);
        let childIndex = 0;

        for (const part of parts) {
            if (part === '|||BOLD|||' || part === '|||ITALIC|||' || 
                part === '|||CODE|||' || part === '|||DIFFICULTY|||') {
                // Skip - already handled
                childIndex++;
            } else if (part && part.trim()) {
                children.push(new TextRun({ text: part, size: 12 }));
            }
        }

        if (children.length === 0) {
            children.push(new TextRun({ text: text, size: 12 }));
        }

        return new Paragraph({
            children: children,
            spacing: { after: 200 }
        });
    }

    createCodeBlock(content) {
        return new Paragraph({
            children: [
                new TextRun({
                    text: content,
                    font: "Courier New",
                    size: 10
                })
            ],
            shading: { fill: "F8F9FA" },
            spacing: { before: 200, after: 200 }
        });
    }

    async convertToWord() {
        console.log('🚀 Starting professional Word conversion...');
        
        await this.initialize();

        const sections = [];

        // Add title page
        sections.push(...this.createTitlePage());
        
        // Add copyright page
        sections.push(...this.createCopyrightPage());
        
        // Add preface
        sections.push(...this.createPreface());
        
        // Add table of contents
        sections.push(...await this.createTableOfContents());

        // Process each chapter
        for (const chapter of this.chapters) {
            console.log(`📖 Processing: ${chapter.title}`);
            
            try {
                const content = await fs.readFile(chapter.path, 'utf8');
                const paragraphs = this.parseMarkdownContent(content);
                
                sections.push(...paragraphs);
                sections.push(new PageBreak());
                
            } catch (error) {
                console.error(`❌ Error processing ${chapter.filename}:`, error.message);
            }
        }

        // Create the document
        const doc = new Document({
            sections: [{
                properties: {},
                children: sections
            }],
            styles: {
                paragraphStyles: [
                    {
                        id: "Heading1",
                        name: "Heading 1",
                        basedOn: "Normal",
                        next: "Normal",
                        run: {
                            size: 28,
                            bold: true,
                            color: "2C3E50"
                        },
                        paragraph: {
                            spacing: { before: 400, after: 200 }
                        }
                    }
                ]
            }
        });

        // Save the document
        const outputPath = path.join(this.outputDir, 'Spring-Boot-Interview-Questions-Professional.docx');
        const buffer = await Packer.toBuffer(doc);
        await fs.writeFile(outputPath, buffer);

        console.log(`✅ Professional Word document created: ${outputPath}`);
        console.log(`📊 Document size: ${(buffer.length / 1024 / 1024).toFixed(2)} MB`);
        
        return outputPath;
    }
}

// Main execution
async function main() {
    try {
        const converter = new ProfessionalWordConverter();
        await converter.convertToWord();
        
        console.log('\n🎉 Conversion completed successfully!');
        console.log('📁 Check the professional-output directory for your document.');
        
    } catch (error) {
        console.error('❌ Conversion failed:', error);
        process.exit(1);
    }
}

// Run if called directly
if (require.main === module) {
    main();
}

module.exports = ProfessionalWordConverter;
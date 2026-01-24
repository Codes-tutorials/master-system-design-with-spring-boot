const fs = require('fs-extra');
const path = require('path');
const { Document, Packer, Paragraph, TextRun, AlignmentType, PageBreak } = require('docx');

class FixedTOCConverter {
    constructor() {
        this.tocFile = './chapters/00-table-of-contents.md';
        this.outputDir = './toc-output';
        this.currentDate = new Date().toLocaleDateString('en-US', { 
            year: 'numeric', 
            month: 'long', 
            day: 'numeric' 
        });
    }

    async initialize() {
        await fs.ensureDir(this.outputDir);
    }

    createSimpleTitlePage() {
        return [
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Spring Boot Interview Questions & Answers",
                        bold: true,
                        size: 32
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 400 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Table of Contents",
                        size: 24,
                        italics: true
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 600 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Professional Edition",
                        size: 18,
                        bold: true
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 400 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "✓ 200+ Pages of Expert Content\n✓ 10 Comprehensive Chapters\n✓ 150+ Interview Questions\n✓ Beginner to Advanced Levels",
                        size: 14
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 600 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Technical Interview Preparation Series",
                        size: 16,
                        bold: true
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: this.currentDate,
                        size: 12
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 400 }
            }),

            new PageBreak()
        ];
    }

    createSimpleBookInfo() {
        return [
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Book Information",
                        bold: true,
                        size: 20
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 400 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Title: Spring Boot Interview Questions & Answers",
                        size: 12,
                        bold: true
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Subtitle: A Comprehensive Guide for Technical Interviews",
                        size: 12
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Author: Technical Interview Preparation Series",
                        size: 12
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Version: 1.0",
                        size: 12
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Total Pages: 200+",
                        size: 12,
                        bold: true
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Last Updated: January 2026",
                        size: 12
                    })
                ],
                spacing: { after: 400 }
            }),

            new PageBreak()
        ];
    }

    createSimpleTOC() {
        const sections = [];

        sections.push(
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Table of Contents",
                        bold: true,
                        size: 24
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 600 }
            })
        );

        const chapters = [
            { num: 1, title: "Introduction & Spring Boot Basics", pages: "1-20" },
            { num: 2, title: "Core Spring Boot Concepts", pages: "21-40" },
            { num: 3, title: "Auto-Configuration Deep Dive", pages: "41-60" },
            { num: 4, title: "Data Access & JPA", pages: "61-80" },
            { num: 5, title: "Web Development with Spring Boot", pages: "81-100" },
            { num: 6, title: "Spring Security Integration", pages: "101-120" },
            { num: 7, title: "Testing in Spring Boot", pages: "121-140" },
            { num: 8, title: "Actuator & Monitoring", pages: "141-160" },
            { num: 9, title: "Microservices with Spring Boot", pages: "161-180" },
            { num: 10, title: "Advanced Topics & Production", pages: "181-200" }
        ];

        chapters.forEach(chapter => {
            sections.push(
                new Paragraph({
                    children: [
                        new TextRun({
                            text: `Chapter ${chapter.num}: ${chapter.title}`,
                            bold: true,
                            size: 14
                        }),
                        new TextRun({
                            text: ` (Pages ${chapter.pages})`,
                            size: 12,
                            italics: true
                        })
                    ],
                    spacing: { after: 300 }
                })
            );

            // Add some subsections for first 3 chapters
            if (chapter.num <= 3) {
                const subsections = this.getChapterSubsections(chapter.num);
                subsections.slice(0, 3).forEach(subsection => {
                    sections.push(
                        new Paragraph({
                            children: [
                                new TextRun({
                                    text: `    ${subsection}`,
                                    size: 11
                                })
                            ],
                            spacing: { after: 100 }
                        })
                    );
                });
                sections.push(new Paragraph({ children: [], spacing: { after: 200 } }));
            }
        });

        return sections;
    }

    getChapterSubsections(chapterNum) {
        const subsections = {
            1: [
                "1.1 What is Spring Boot and why use it?",
                "1.2 Spring Boot vs Spring Framework",
                "1.3 Key features and advantages",
                "1.4 Spring Boot architecture overview",
                "1.5 Creating your first Spring Boot application"
            ],
            2: [
                "2.1 Dependency Injection in Spring Boot",
                "2.2 Inversion of Control (IoC) container",
                "2.3 Bean lifecycle and scopes",
                "2.4 Component scanning and stereotypes",
                "2.5 Configuration classes and @Bean"
            ],
            3: [
                "3.1 How auto-configuration works",
                "3.2 @EnableAutoConfiguration explained",
                "3.3 Creating custom auto-configuration",
                "3.4 Conditional auto-configuration",
                "3.5 Auto-configuration classes overview"
            ]
        };
        return subsections[chapterNum] || [];
    }

    createAppendicesSection() {
        return [
            new PageBreak(),
            
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Appendices",
                        bold: true,
                        size: 20
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 400 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Appendix A: Common Spring Boot Annotations",
                        bold: true,
                        size: 14
                    })
                ],
                spacing: { after: 100 }
            }),
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Complete reference of frequently used annotations and usage examples",
                        size: 11
                    })
                ],
                spacing: { after: 300 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Appendix B: Configuration Properties Reference",
                        bold: true,
                        size: 14
                    })
                ],
                spacing: { after: 100 }
            }),
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Comprehensive list of application properties and configurations",
                        size: 11
                    })
                ],
                spacing: { after: 300 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Appendix C: Troubleshooting Guide",
                        bold: true,
                        size: 14
                    })
                ],
                spacing: { after: 100 }
            }),
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Common issues, solutions, and debugging techniques",
                        size: 11
                    })
                ],
                spacing: { after: 300 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Appendix D: Code Examples Repository",
                        bold: true,
                        size: 14
                    })
                ],
                spacing: { after: 100 }
            }),
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Links to complete working examples and sample projects",
                        size: 11
                    })
                ],
                spacing: { after: 400 }
            })
        ];
    }

    createUsageGuide() {
        return [
            new PageBreak(),
            
            new Paragraph({
                children: [
                    new TextRun({
                        text: "How to Use This Book",
                        bold: true,
                        size: 18
                    })
                ],
                spacing: { after: 300 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "1. Sequential Reading: Start from Chapter 1 for comprehensive understanding",
                        size: 12
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "2. Topic-Specific: Jump to specific chapters based on interview focus",
                        size: 12
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "3. Quick Reference: Use appendices for quick lookups",
                        size: 12
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "4. Practice: Implement code examples in your development environment",
                        size: 12
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "5. Review: Use questions as flashcards for interview preparation",
                        size: 12
                    })
                ],
                spacing: { after: 400 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Difficulty Levels",
                        bold: true,
                        size: 16
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "🟢 Beginner: Basic concepts and fundamental questions",
                        size: 12
                    })
                ],
                spacing: { after: 150 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "🟡 Intermediate: Practical implementation and configuration",
                        size: 12
                    })
                ],
                spacing: { after: 150 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "🔴 Advanced: Complex scenarios and optimization techniques",
                        size: 12
                    })
                ],
                spacing: { after: 400 }
            })
        ];
    }

    async createHTMLVersion() {
        const htmlContent = `
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <title>Spring Boot Interview Questions - Table of Contents</title>
    <style>
        body { font-family: Arial, sans-serif; line-height: 1.6; margin: 40px; }
        .title { text-align: center; color: #2c3e50; font-size: 28px; font-weight: bold; }
        .subtitle { text-align: center; color: #34495e; font-size: 20px; font-style: italic; }
        .chapter { font-weight: bold; color: #2980b9; margin: 20px 0 10px 0; }
        .subsection { margin-left: 30px; color: #555; font-size: 14px; }
        .info-table { width: 100%; border-collapse: collapse; margin: 20px 0; }
        .info-table th, .info-table td { border: 1px solid #ddd; padding: 8px; text-align: left; }
        .info-table th { background-color: #f2f2f2; }
        .section-header { color: #2c3e50; font-size: 18px; font-weight: bold; margin: 30px 0 15px 0; }
    </style>
</head>
<body>
    <div class="title">Spring Boot Interview Questions & Answers</div>
    <div class="subtitle">Table of Contents - Professional Edition</div>
    
    <h2>Book Information</h2>
    <table class="info-table">
        <tr><th>Title</th><td>Spring Boot Interview Questions & Answers</td></tr>
        <tr><th>Subtitle</th><td>A Comprehensive Guide for Technical Interviews</td></tr>
        <tr><th>Author</th><td>Technical Interview Preparation Series</td></tr>
        <tr><th>Version</th><td>1.0</td></tr>
        <tr><th>Total Pages</th><td>200+</td></tr>
        <tr><th>Last Updated</th><td>January 2026</td></tr>
    </table>

    <h2>Table of Contents</h2>
    
    <div class="chapter">Chapter 1: Introduction & Spring Boot Basics (Pages 1-20)</div>
    <div class="subsection">1.1 What is Spring Boot and why use it?</div>
    <div class="subsection">1.2 Spring Boot vs Spring Framework</div>
    <div class="subsection">1.3 Key features and advantages</div>
    
    <div class="chapter">Chapter 2: Core Spring Boot Concepts (Pages 21-40)</div>
    <div class="subsection">2.1 Dependency Injection in Spring Boot</div>
    <div class="subsection">2.2 Inversion of Control (IoC) container</div>
    <div class="subsection">2.3 Bean lifecycle and scopes</div>
    
    <div class="chapter">Chapter 3: Auto-Configuration Deep Dive (Pages 41-60)</div>
    <div class="chapter">Chapter 4: Data Access & JPA (Pages 61-80)</div>
    <div class="chapter">Chapter 5: Web Development with Spring Boot (Pages 81-100)</div>
    <div class="chapter">Chapter 6: Spring Security Integration (Pages 101-120)</div>
    <div class="chapter">Chapter 7: Testing in Spring Boot (Pages 121-140)</div>
    <div class="chapter">Chapter 8: Actuator & Monitoring (Pages 141-160)</div>
    <div class="chapter">Chapter 9: Microservices with Spring Boot (Pages 161-180)</div>
    <div class="chapter">Chapter 10: Advanced Topics & Production (Pages 181-200)</div>

    <div class="section-header">Appendices</div>
    <div class="chapter">Appendix A: Common Spring Boot Annotations</div>
    <div class="chapter">Appendix B: Configuration Properties Reference</div>
    <div class="chapter">Appendix C: Troubleshooting Guide</div>
    <div class="chapter">Appendix D: Code Examples Repository</div>

    <div class="section-header">How to Use This Book</div>
    <p>1. <strong>Sequential Reading:</strong> Start from Chapter 1 for comprehensive understanding</p>
    <p>2. <strong>Topic-Specific:</strong> Jump to specific chapters based on interview focus</p>
    <p>3. <strong>Quick Reference:</strong> Use appendices for quick lookups</p>
    <p>4. <strong>Practice:</strong> Implement code examples in your development environment</p>
    <p>5. <strong>Review:</strong> Use questions as flashcards for interview preparation</p>

    <div class="section-header">Difficulty Levels</div>
    <p>🟢 <strong>Beginner:</strong> Basic concepts and fundamental questions</p>
    <p>🟡 <strong>Intermediate:</strong> Practical implementation and configuration</p>
    <p>🔴 <strong>Advanced:</strong> Complex scenarios and optimization techniques</p>
</body>
</html>`;

        const htmlPath = path.join(this.outputDir, 'Spring-Boot-TOC-Professional.html');
        await fs.writeFile(htmlPath, htmlContent, 'utf8');
        return htmlPath;
    }

    async convertTOC() {
        console.log('🚀 Starting fixed Table of Contents conversion...');
        
        await this.initialize();

        const sections = [];

        // Add all sections with simplified formatting
        sections.push(...this.createSimpleTitlePage());
        sections.push(...this.createSimpleBookInfo());
        sections.push(...this.createSimpleTOC());
        sections.push(...this.createAppendicesSection());
        sections.push(...this.createUsageGuide());

        // Create the document with minimal styling
        const doc = new Document({
            sections: [{
                properties: {},
                children: sections
            }]
        });

        // Save the Word document
        const outputPath = path.join(this.outputDir, 'Spring-Boot-TOC-Fixed.docx');
        const buffer = await Packer.toBuffer(doc);
        await fs.writeFile(outputPath, buffer);

        // Also create HTML version
        const htmlPath = await this.createHTMLVersion();

        console.log(`✅ Fixed Word document created: ${outputPath}`);
        console.log(`✅ HTML version created: ${htmlPath}`);
        console.log(`📊 Word document size: ${(buffer.length / 1024).toFixed(2)} KB`);
        
        return { wordPath: outputPath, htmlPath };
    }
}

// Main execution
async function main() {
    try {
        const converter = new FixedTOCConverter();
        const result = await converter.convertTOC();
        
        console.log('\n🎉 Fixed Table of Contents conversion completed successfully!');
        console.log('📁 Check the toc-output directory for both Word and HTML versions.');
        console.log('\n📄 Files created:');
        console.log(`  • ${path.basename(result.wordPath)} (Word document)`);
        console.log(`  • ${path.basename(result.htmlPath)} (HTML version)`);
        console.log('\n💡 If Word document still has issues, use the HTML version which can be opened in Word and saved as .docx');
        
    } catch (error) {
        console.error('❌ Conversion failed:', error);
        process.exit(1);
    }
}

// Run if called directly
if (require.main === module) {
    main();
}

module.exports = FixedTOCConverter;
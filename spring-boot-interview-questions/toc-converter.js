const fs = require('fs-extra');
const path = require('path');
const { Document, Packer, Paragraph, TextRun, HeadingLevel, AlignmentType, 
        PageBreak, BorderStyle, WidthType, Table, TableRow, TableCell, 
        ShadingType, UnderlineType, TabStopPosition, TabStopType } = require('docx');

class ProfessionalTOCConverter {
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

    createTitlePage() {
        return [
            // Main Title
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Spring Boot Interview Questions & Answers",
                        bold: true,
                        size: 44,
                        color: "1B365D"
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 300 }
            }),

            // Subtitle
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Table of Contents",
                        size: 32,
                        color: "2E86AB",
                        italics: true
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 400 }
            }),

            // Professional Badge
            new Paragraph({
                children: [
                    new TextRun({
                        text: "📚 PROFESSIONAL EDITION 📚",
                        size: 20,
                        bold: true,
                        color: "A23B72"
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 600 }
            }),

            // Book Information Box
            new Paragraph({
                children: [
                    new TextRun({
                        text: "COMPREHENSIVE INTERVIEW GUIDE",
                        size: 16,
                        bold: true,
                        color: "FFFFFF"
                    })
                ],
                alignment: AlignmentType.CENTER,
                shading: { fill: "1B365D" },
                spacing: { before: 200, after: 200 },
                border: {
                    top: { style: BorderStyle.SINGLE, size: 2, color: "2E86AB" },
                    bottom: { style: BorderStyle.SINGLE, size: 2, color: "2E86AB" },
                    left: { style: BorderStyle.SINGLE, size: 2, color: "2E86AB" },
                    right: { style: BorderStyle.SINGLE, size: 2, color: "2E86AB" }
                }
            }),

            // Statistics
            new Paragraph({
                children: [
                    new TextRun({
                        text: "✓ 200+ Pages of Expert Content\n",
                        size: 14,
                        bold: true,
                        color: "0F7B0F"
                    }),
                    new TextRun({
                        text: "✓ 10 Comprehensive Chapters\n",
                        size: 14,
                        bold: true,
                        color: "0F7B0F"
                    }),
                    new TextRun({
                        text: "✓ 150+ Interview Questions\n",
                        size: 14,
                        bold: true,
                        color: "0F7B0F"
                    }),
                    new TextRun({
                        text: "✓ Beginner to Advanced Levels",
                        size: 14,
                        bold: true,
                        color: "0F7B0F"
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 600 }
            }),

            // Publication Info
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Technical Interview Preparation Series",
                        size: 16,
                        bold: true,
                        color: "1B365D"
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 100 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: `Version 1.0 • ${this.currentDate}`,
                        size: 12,
                        color: "666666"
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 400 }
            }),

            new PageBreak()
        ];
    }

    createBookInformation() {
        return [
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Book Information",
                        bold: true,
                        size: 24,
                        color: "1B365D"
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 400 }
            }),

            // Information Table
            new Table({
                width: { size: 100, type: WidthType.PERCENTAGE },
                rows: [
                    new TableRow({
                        children: [
                            new TableCell({
                                children: [new Paragraph({
                                    children: [new TextRun({ text: "Title", bold: true, size: 12 })]
                                })],
                                shading: { fill: "E8F4FD" },
                                width: { size: 30, type: WidthType.PERCENTAGE }
                            }),
                            new TableCell({
                                children: [new Paragraph({
                                    children: [new TextRun({ text: "Spring Boot Interview Questions & Answers", size: 12 })]
                                })],
                                width: { size: 70, type: WidthType.PERCENTAGE }
                            })
                        ]
                    }),
                    new TableRow({
                        children: [
                            new TableCell({
                                children: [new Paragraph({
                                    children: [new TextRun({ text: "Subtitle", bold: true, size: 12 })]
                                })],
                                shading: { fill: "E8F4FD" }
                            }),
                            new TableCell({
                                children: [new Paragraph({
                                    children: [new TextRun({ text: "A Comprehensive Guide for Technical Interviews", size: 12 })]
                                })]
                            })
                        ]
                    }),
                    new TableRow({
                        children: [
                            new TableCell({
                                children: [new Paragraph({
                                    children: [new TextRun({ text: "Author", bold: true, size: 12 })]
                                })],
                                shading: { fill: "E8F4FD" }
                            }),
                            new TableCell({
                                children: [new Paragraph({
                                    children: [new TextRun({ text: "Technical Interview Preparation Series", size: 12 })]
                                })]
                            })
                        ]
                    }),
                    new TableRow({
                        children: [
                            new TableCell({
                                children: [new Paragraph({
                                    children: [new TextRun({ text: "Version", bold: true, size: 12 })]
                                })],
                                shading: { fill: "E8F4FD" }
                            }),
                            new TableCell({
                                children: [new Paragraph({
                                    children: [new TextRun({ text: "1.0", size: 12 })]
                                })]
                            })
                        ]
                    }),
                    new TableRow({
                        children: [
                            new TableCell({
                                children: [new Paragraph({
                                    children: [new TextRun({ text: "Total Pages", bold: true, size: 12 })]
                                })],
                                shading: { fill: "E8F4FD" }
                            }),
                            new TableCell({
                                children: [new Paragraph({
                                    children: [new TextRun({ text: "200+", size: 12, bold: true, color: "A23B72" })]
                                })]
                            })
                        ]
                    }),
                    new TableRow({
                        children: [
                            new TableCell({
                                children: [new Paragraph({
                                    children: [new TextRun({ text: "Last Updated", bold: true, size: 12 })]
                                })],
                                shading: { fill: "E8F4FD" }
                            }),
                            new TableCell({
                                children: [new Paragraph({
                                    children: [new TextRun({ text: "January 2026", size: 12 })]
                                })]
                            })
                        ]
                    })
                ]
            }),

            new Paragraph({ children: [], spacing: { after: 400 } }),
            new PageBreak()
        ];
    }

    createTableOfContents() {
        const sections = [];

        // TOC Header
        sections.push(
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Table of Contents",
                        bold: true,
                        size: 28,
                        color: "1B365D"
                    })
                ],
                alignment: AlignmentType.CENTER,
                spacing: { after: 600 }
            })
        );

        // Chapter entries with professional formatting
        const chapters = [
            { num: 1, title: "Introduction & Spring Boot Basics", pages: "1-20", status: "" },
            { num: 2, title: "Core Spring Boot Concepts", pages: "21-40", status: "" },
            { num: 3, title: "Auto-Configuration Deep Dive", pages: "41-60", status: "" },
            { num: 4, title: "Data Access & JPA", pages: "61-80", status: "" },
            { num: 5, title: "Web Development with Spring Boot", pages: "81-100", status: "" },
            { num: 6, title: "Spring Security Integration", pages: "101-120", status: "✅ COMPLETE" },
            { num: 7, title: "Testing in Spring Boot", pages: "121-140", status: "✅ COMPLETE" },
            { num: 8, title: "Actuator & Monitoring", pages: "141-160", status: "✅ COMPLETE" },
            { num: 9, title: "Microservices with Spring Boot", pages: "161-180", status: "✅ COMPLETE" },
            { num: 10, title: "Advanced Topics & Production", pages: "181-200", status: "✅ COMPLETE" }
        ];

        chapters.forEach(chapter => {
            sections.push(
                new Paragraph({
                    children: [
                        new TextRun({
                            text: `Chapter ${chapter.num}: `,
                            bold: true,
                            size: 16,
                            color: "1B365D"
                        }),
                        new TextRun({
                            text: chapter.title,
                            bold: true,
                            size: 16,
                            color: "2E86AB"
                        }),
                        new TextRun({
                            text: ` (Pages ${chapter.pages})`,
                            size: 12,
                            color: "666666",
                            italics: true
                        }),
                        ...(chapter.status ? [
                            new TextRun({
                                text: ` ${chapter.status}`,
                                size: 12,
                                bold: true,
                                color: "0F7B0F"
                            })
                        ] : [])
                    ],
                    spacing: { after: 200 },
                    tabStops: [
                        {
                            type: TabStopType.RIGHT,
                            position: 8000
                        }
                    ]
                })
            );

            // Add chapter subsections for first few chapters as examples
            if (chapter.num <= 3) {
                const subsections = this.getChapterSubsections(chapter.num);
                subsections.forEach(subsection => {
                    sections.push(
                        new Paragraph({
                            children: [
                                new TextRun({
                                    text: `    ${subsection}`,
                                    size: 11,
                                    color: "555555"
                                })
                            ],
                            spacing: { after: 100 }
                        })
                    );
                });
            }

            sections.push(new Paragraph({ children: [], spacing: { after: 100 } }));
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

    createAppendices() {
        return [
            new PageBreak(),
            
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Appendices",
                        bold: true,
                        size: 24,
                        color: "1B365D"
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
                        size: 14,
                        color: "2E86AB"
                    })
                ],
                spacing: { after: 100 }
            }),
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Complete reference of frequently used annotations and usage examples",
                        size: 11,
                        color: "666666"
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Appendix B: Configuration Properties Reference",
                        bold: true,
                        size: 14,
                        color: "2E86AB"
                    })
                ],
                spacing: { after: 100 }
            }),
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Comprehensive list of application properties and configurations",
                        size: 11,
                        color: "666666"
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Appendix C: Troubleshooting Guide",
                        bold: true,
                        size: 14,
                        color: "2E86AB"
                    })
                ],
                spacing: { after: 100 }
            }),
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Common issues, solutions, and debugging techniques",
                        size: 11,
                        color: "666666"
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "Appendix D: Code Examples Repository",
                        bold: true,
                        size: 14,
                        color: "2E86AB"
                    })
                ],
                spacing: { after: 100 }
            }),
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Links to complete working examples and sample projects",
                        size: 11,
                        color: "666666"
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
                        size: 20,
                        color: "1B365D"
                    })
                ],
                spacing: { after: 300 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "1. Sequential Reading: ",
                        bold: true,
                        size: 12,
                        color: "2E86AB"
                    }),
                    new TextRun({
                        text: "Start from Chapter 1 for comprehensive understanding",
                        size: 12
                    })
                ],
                spacing: { after: 150 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "2. Topic-Specific: ",
                        bold: true,
                        size: 12,
                        color: "2E86AB"
                    }),
                    new TextRun({
                        text: "Jump to specific chapters based on interview focus",
                        size: 12
                    })
                ],
                spacing: { after: 150 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "3. Quick Reference: ",
                        bold: true,
                        size: 12,
                        color: "2E86AB"
                    }),
                    new TextRun({
                        text: "Use appendices for quick lookups",
                        size: 12
                    })
                ],
                spacing: { after: 150 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "4. Practice: ",
                        bold: true,
                        size: 12,
                        color: "2E86AB"
                    }),
                    new TextRun({
                        text: "Implement code examples in your development environment",
                        size: 12
                    })
                ],
                spacing: { after: 150 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "5. Review: ",
                        bold: true,
                        size: 12,
                        color: "2E86AB"
                    }),
                    new TextRun({
                        text: "Use questions as flashcards for interview preparation",
                        size: 12
                    })
                ],
                spacing: { after: 400 }
            }),

            // Difficulty Levels
            new Paragraph({
                children: [
                    new TextRun({
                        text: "Difficulty Levels",
                        bold: true,
                        size: 18,
                        color: "1B365D"
                    })
                ],
                spacing: { after: 200 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "🟢 Beginner: ",
                        bold: true,
                        size: 12,
                        color: "0F7B0F"
                    }),
                    new TextRun({
                        text: "Basic concepts and fundamental questions",
                        size: 12
                    })
                ],
                spacing: { after: 150 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "🟡 Intermediate: ",
                        bold: true,
                        size: 12,
                        color: "DAA520"
                    }),
                    new TextRun({
                        text: "Practical implementation and configuration",
                        size: 12
                    })
                ],
                spacing: { after: 150 }
            }),

            new Paragraph({
                children: [
                    new TextRun({
                        text: "🔴 Advanced: ",
                        bold: true,
                        size: 12,
                        color: "DC143C"
                    }),
                    new TextRun({
                        text: "Complex scenarios and optimization techniques",
                        size: 12
                    })
                ],
                spacing: { after: 400 }
            })
        ];
    }

    async convertTOC() {
        console.log('🚀 Starting professional Table of Contents conversion...');
        
        await this.initialize();

        const sections = [];

        // Add all sections
        sections.push(...this.createTitlePage());
        sections.push(...this.createBookInformation());
        sections.push(...this.createTableOfContents());
        sections.push(...this.createAppendices());
        sections.push(...this.createUsageGuide());

        // Create the document
        const doc = new Document({
            sections: [{
                properties: {},
                children: sections
            }],
            styles: {
                paragraphStyles: [
                    {
                        id: "TOCHeading",
                        name: "TOC Heading",
                        basedOn: "Normal",
                        next: "Normal",
                        run: {
                            size: 28,
                            bold: true,
                            color: "1B365D"
                        },
                        paragraph: {
                            spacing: { before: 400, after: 200 }
                        }
                    }
                ]
            }
        });

        // Save the document
        const outputPath = path.join(this.outputDir, 'Spring-Boot-Interview-Questions-TOC-Professional.docx');
        const buffer = await Packer.toBuffer(doc);
        await fs.writeFile(outputPath, buffer);

        console.log(`✅ Professional Table of Contents created: ${outputPath}`);
        console.log(`📊 Document size: ${(buffer.length / 1024).toFixed(2)} KB`);
        
        return outputPath;
    }
}

// Main execution
async function main() {
    try {
        const converter = new ProfessionalTOCConverter();
        await converter.convertTOC();
        
        console.log('\n🎉 Table of Contents conversion completed successfully!');
        console.log('📁 Check the toc-output directory for your professional TOC document.');
        
    } catch (error) {
        console.error('❌ Conversion failed:', error);
        process.exit(1);
    }
}

// Run if called directly
if (require.main === module) {
    main();
}

module.exports = ProfessionalTOCConverter;
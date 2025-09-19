package com.docgen.docgen_cli.commands;

import com.docgen.docgen_cli.core.ProjectAnalyzer;
import com.docgen.docgen_cli.exporters.MarkdownExporter;
import com.docgen.docgen_cli.models.ProjectInfo;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.Callable;

@Command(
        name = "docgen",
        description = "🚀 DocGen CLI - AI-Powered Documentation Generator",
        version = "DocGen CLI 1.0.0",
        mixinStandardHelpOptions = true,
        headerHeading = "🚀 DocGen CLI - AI-Powered Documentation Generator%n%n",
        descriptionHeading = "📋 Description:%n",
        parameterListHeading = "%n📂 Parameters:%n",
        optionListHeading = "%n⚙️ Options:%n",
        commandListHeading = "%n🎯 Commands:%n",
        footerHeading = "%n💡 Examples:%n",
        footer = {
                "  docgen /path/to/java/project",
                "  docgen . --output docs --format markdown",
                "  docgen src/main/java --project-name MyAPI --version 2.0",
                "",
                "🌐 For more info: https://github.com/your-org/docgen-cli"
        }
)
public class DocGenCommand implements Callable<Integer> {

    @Parameters(
            index = "0",
            description = "📁 Path to the Java project directory to analyze",
            defaultValue = "."
    )
    private File projectPath = new File("."); // FIXED: Initialize with default value

    @Option(
            names = {"-o", "--output"},
            description = "📄 Output directory for generated documentation (default: docs)",
            defaultValue = "docs"
    )
    private String outputDir = "docs";

    @Option(
            names = {"-f", "--format"},
            description = "📝 Output format: markdown, html, pdf (default: markdown)",
            defaultValue = "markdown"
    )
    private String format = "markdown";

    @Option(
            names = {"-n", "--project-name"},
            description = "🏷️ Custom project name (default: auto-detected from directory)"
    )
    private String projectName;

    @Option(
            names = {"-v", "--project-version"},
            description = "🔢 Project version (default: 1.0.0)",
            defaultValue = "1.0.0"
    )
    private String projectVersion = "1.0.0";

    @Option(
            names = {"-d", "--description"},
            description = "📝 Project description"
    )
    private String projectDescription;

    @Option(
            names = {"--verbose"},
            description = "🔍 Enable verbose output"
    )
    private boolean verbose = false;

    @Option(
            names = {"--skip-validation"},
            description = "⚡ Skip project validation checks"
    )
    private boolean skipValidation = false;

    @Override
    public Integer call() { // FIXED: Removed throws Exception to handle internally
        printHeader();

        try {
            // Step 1: Validate input
            if (!skipValidation && !validateInput()) {
                return 1;
            }

            // Step 2: Set up project name
            String finalProjectName = projectName != null ? projectName :
                    projectPath.getName().equals(".") ? new File(System.getProperty("user.dir")).getName() :
                            projectPath.getName();

            // Step 3: Analyze project
            System.out.println("🔍 Analyzing Java project...");
            if (verbose) {
                System.out.println("   📁 Project Path: " + projectPath.getAbsolutePath());
                System.out.println("   🏷️ Project Name: " + finalProjectName);
                System.out.println("   📄 Output Directory: " + outputDir);
                System.out.println("   📝 Format: " + format);
            }

            ProjectAnalyzer analyzer = new ProjectAnalyzer();
            ProjectInfo project = analyzer.analyzeProject(projectPath.toPath(), finalProjectName);

            // Set metadata
            project.setVersion(projectVersion);
            if (projectDescription != null) {
                project.setDescription(projectDescription);
            }

            // Step 4: Generate documentation
            System.out.println("📝 Generating documentation...");
            String documentation = generateDocumentation(project, format);

            // Step 5: Save output
            System.out.println("💾 Saving documentation...");
            Path outputPath = saveDocumentation(documentation, format);

            // Step 6: Show results
            printResults(project, outputPath);

            return 0;

        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
            if (verbose) {
                e.printStackTrace();
            }
            return 1;
        }
    }

    private void printHeader() {
        System.out.println("🚀 DocGen CLI - AI-Powered Documentation Generator");
        System.out.println("=".repeat(55));
    }

    private boolean validateInput() {
        try {
            // Check if project path exists
            if (!projectPath.exists()) {
                System.err.println("❌ Error: Project path does not exist: " + projectPath.getAbsolutePath());
                return false;
            }

            // Check if it's a directory
            if (!projectPath.isDirectory()) {
                System.err.println("❌ Error: Project path must be a directory: " + projectPath.getAbsolutePath());
                return false;
            }

            // Check if it contains Java files (basic validation)
            int javaFileCount = findJavaFilesCount(projectPath.toPath());
            if (javaFileCount == 0) {
                System.err.println("⚠️ Warning: No Java files found in: " + projectPath.getAbsolutePath());
                System.out.println("   Continuing anyway... (use --skip-validation to hide this warning)");
            } else {
                if (verbose) {
                    System.out.println("   ✅ Found " + javaFileCount + " Java files");
                }
            }

            // Validate format
            if (!format.matches("markdown|html|pdf")) {
                System.err.println("❌ Error: Unsupported format '" + format + "'. Supported: markdown, html, pdf");
                return false;
            }

            return true;
        } catch (Exception e) {
            System.err.println("❌ Validation error: " + e.getMessage());
            return false;
        }
    }

    private String generateDocumentation(ProjectInfo project, String format) {
        switch (format.toLowerCase()) {
            case "markdown":
                MarkdownExporter markdownExporter = new MarkdownExporter();
                return markdownExporter.exportToMarkdown(project);

            case "html":
                // TODO: Implement HTML exporter
                System.out.println("⚠️ HTML format not yet implemented, generating Markdown instead");
                MarkdownExporter htmlFallback = new MarkdownExporter();
                return htmlFallback.exportToMarkdown(project);

            case "pdf":
                // TODO: Implement PDF exporter
                System.out.println("⚠️ PDF format not yet implemented, generating Markdown instead");
                MarkdownExporter pdfFallback = new MarkdownExporter();
                return pdfFallback.exportToMarkdown(project);

            default:
                throw new IllegalArgumentException("Unsupported format: " + format);
        }
    }

    private Path saveDocumentation(String documentation, String format) throws Exception {
        // Create output directory
        Path outputPath = Paths.get(outputDir);
        if (!Files.exists(outputPath)) {
            Files.createDirectories(outputPath);
            System.out.println("📁 Created output directory: " + outputDir);
        }

        // Determine file name and extension
        String fileName;
        switch (format.toLowerCase()) {
            case "html":
                fileName = "API-Documentation.html";
                break;
            case "pdf":
                fileName = "API-Documentation.pdf";
                break;
            default:
                fileName = "API-Documentation.md";
                break;
        }

        Path outputFile = outputPath.resolve(fileName);
        Files.write(outputFile, documentation.getBytes());

        return outputFile;
    }

    private void printResults(ProjectInfo project, Path outputFile) {
        try {
            System.out.println("\n🎉 DOCUMENTATION GENERATION COMPLETE!");
            System.out.println("=".repeat(45));

            System.out.println("📊 Analysis Results:");
            System.out.println("   📁 Project: " + project.getName());
            System.out.println("   🏗️ Total Classes: " + project.getTotalClassCount());
            System.out.println("   🎮 Controllers: " + project.getControllerCount());
            System.out.println("   ⚙️ Services: " + project.getServiceCount());
            System.out.println("   📋 Entities: " + project.getEntityCount());
            System.out.println("   🌐 REST Endpoints: " + project.getEndpointCount());
            System.out.println("   🍃 Spring Boot: " + (project.isSpringBootProject() ? "✅ Yes" : "❌ No"));

            System.out.println("\n📄 Documentation Output:");
            System.out.println("   📍 File: " + outputFile.toAbsolutePath());

            // FIXED: Safe file size calculation
            try {
                long fileSize = Files.size(outputFile);
                System.out.println("   📏 Size: " + String.format("%.1f KB", fileSize / 1024.0));
            } catch (Exception e) {
                System.out.println("   📏 Size: Unknown");
            }

            System.out.println("\n✨ SUCCESS!");
            System.out.println("   📖 Open the generated file to view your documentation");
            System.out.println("   🔗 Share it with your team or deploy to production");
        } catch (Exception e) {
            System.err.println("Warning: Could not print all results - " + e.getMessage());
        }
    }

    private int findJavaFilesCount(Path directory) {
        try {
            return (int) Files.walk(directory)
                    .filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> !path.toString().contains("target")) // Skip build directories
                    .filter(path -> !path.toString().contains("build"))
                    .count();
        } catch (Exception e) {
            return 0;
        }
    }
}

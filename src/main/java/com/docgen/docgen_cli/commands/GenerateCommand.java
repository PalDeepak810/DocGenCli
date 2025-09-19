package com.docgen.docgen_cli.commands;


import com.docgen.docgen_cli.template.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;

/**
 * Comprehensive documentation generation command for DocGenCLI.
 * This command orchestrates all the template utilities to provide a unified
 * documentation generation experience with support for multiple output formats,
 * templates, and project types.
 *
 * Features:
 * - Multi-format output (HTML, Markdown, OpenAPI, PDF)
 * - Template-based generation with custom templates
 * - Project type auto-detection (Spring Boot, Node.js, etc.)
 * - Batch processing and parallel generation
 * - Advanced configuration and customization
 * - Interactive mode for guided generation
 * - Plugin system for extensibility
 * - Performance monitoring and statistics
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
@Command(
        name = "generate",
        description = "Generate comprehensive documentation from project sources",
        mixinStandardHelpOptions = true,
        subcommands = {
                GenerateCommand.ApiDocsCommand.class,
                GenerateCommand.WebsiteCommand.class,
                GenerateCommand.MarkdownCommand.class,
                GenerateCommand.TemplateCommand.class
        }
)
public class GenerateCommand implements Callable<Integer> {

    private static final Logger logger = LoggerFactory.getLogger(GenerateCommand.class);

    // === MAIN COMMAND OPTIONS ===

    @Parameters(
            index = "0",
            paramLabel = "PROJECT_PATH",
            description = "Path to the project root directory"
    )
    private Path projectPath;

    @Option(
            names = {"-o", "--output"},
            paramLabel = "OUTPUT_DIR",
            description = "Output directory for generated documentation (default: ./docs)",
            defaultValue = "docs"
    )
    private Path outputDir;

    @Option(
            names = {"-t", "--template"},
            paramLabel = "TEMPLATE",
            description = "Template to use for generation (default: auto-detect)"
    )
    private String templateName;

    @Option(
            names = {"-f", "--format"},
            paramLabel = "FORMAT",
            description = "Output format: ${COMPLETION-CANDIDATES} (default: html)",
            defaultValue = "html"
    )
    private OutputFormat format;

    @Option(
            names = {"--project-type"},
            paramLabel = "TYPE",
            description = "Project type: ${COMPLETION-CANDIDATES} (default: auto-detect)"
    )
    private ProjectType projectType;

    @Option(
            names = {"-c", "--config"},
            paramLabel = "CONFIG_FILE",
            description = "Configuration file path (JSON/YAML)"
    )
    private Path configFile;

    @Option(
            names = {"--theme"},
            paramLabel = "THEME",
            description = "Documentation theme (default: default)",
            defaultValue = "default"
    )
    private String theme;

    @Option(
            names = {"--title"},
            paramLabel = "TITLE",
            description = "Documentation title (default: auto-detect from project)"
    )
    private String title;

    @Option(
            names = {"--description"},
            paramLabel = "DESCRIPTION",
            description = "Project description"
    )
    private String description;

    @Option(
            names = {"--author"},
            paramLabel = "AUTHOR",
            description = "Documentation author"
    )
    private String author;

    @Option(
            names = {"--version"},
            paramLabel = "VERSION",
            description = "Project version (default: auto-detect)"
    )
    private String version;

    @Option(
            names = {"--include-private"},
            description = "Include private/internal APIs and components",
            defaultValue = "false"
    )
    private boolean includePrivate;

    @Option(
            names = {"--include-tests"},
            description = "Include test files in documentation",
            defaultValue = "false"
    )
    private boolean includeTests;

    @Option(
            names = {"--include-examples"},
            description = "Generate code examples and usage snippets",
            defaultValue = "true"
    )
    private boolean includeExamples;

    @Option(
            names = {"--interactive"},
            description = "Interactive mode for guided documentation generation",
            defaultValue = "false"
    )
    private boolean interactive;

    @Option(
            names = {"--watch"},
            description = "Watch for changes and regenerate automatically",
            defaultValue = "false"
    )
    private boolean watch;

    @Option(
            names = {"--serve"},
            description = "Start local development server after generation",
            defaultValue = "false"
    )
    private boolean serve;

    @Option(
            names = {"--port"},
            paramLabel = "PORT",
            description = "Port for development server (default: 8080)",
            defaultValue = "8080"
    )
    private int port;

    @Option(
            names = {"--parallel"},
            description = "Enable parallel processing for faster generation",
            defaultValue = "true"
    )
    private boolean parallel;

    @Option(
            names = {"--validate"},
            description = "Validate generated documentation",
            defaultValue = "true"
    )
    private boolean validate;

    @Option(
            names = {"--stats"},
            description = "Show generation statistics",
            defaultValue = "false"
    )
    private boolean showStats;

    @Option(
            names = {"-v", "--verbose"},
            description = "Verbose output",
            defaultValue = "false"
    )
    private boolean verbose;

    @Option(
            names = {"--dry-run"},
            description = "Dry run - show what would be generated without creating files",
            defaultValue = "false"
    )
    private boolean dryRun;

    // === MAIN EXECUTION ===

    @Override
    public Integer call() throws Exception {
        try {
            logger.info("Starting documentation generation with DocGenCLI v3.0.0");

            // Validate inputs
            validateInputs();

            // Load configuration
            GenerationConfig config = loadConfiguration();

            // Interactive mode
            if (interactive) {
                config = runInteractiveMode(config);
            }

            // Auto-detect project if needed
            if (projectType == null) {
                projectType = detectProjectType();
                if (verbose) {
                    System.out.println("🔍 Detected project type: " + projectType);
                }
            }

            // Create generation context
            GenerationContext context = createGenerationContext(config);

            // Generate documentation
            GenerationResult result = generateDocumentation(context);

            // Validate if requested
            if (validate) {
                validateGeneration(result);
            }

            // Show statistics
            if (showStats) {
                displayStatistics(result);
            }

            // Start development server if requested
            if (serve) {
                startDevelopmentServer();
            }

            // Watch for changes if requested
            if (watch) {
                startWatchMode(context);
            }

            logger.info("Documentation generation completed successfully");
            System.out.println("✅ Documentation generated successfully!");
            System.out.println("📁 Output: " + outputDir.toAbsolutePath());

            return 0;

        } catch (Exception e) {
            logger.error("Documentation generation failed", e);
            System.err.println("❌ Generation failed: " + e.getMessage());
            if (verbose) {
                e.printStackTrace();
            }
            return 1;
        }
    }

    // === VALIDATION AND SETUP ===

    private void validateInputs() {
        if (projectPath == null) {
            throw new IllegalArgumentException("Project path is required");
        }

        if (!Files.exists(projectPath)) {
            throw new IllegalArgumentException("Project path does not exist: " + projectPath);
        }

        if (!Files.isDirectory(projectPath)) {
            throw new IllegalArgumentException("Project path must be a directory: " + projectPath);
        }

        if (outputDir == null) {
            outputDir = Paths.get("docs");
        }
    }

    private GenerationConfig loadConfiguration() throws IOException {
        GenerationConfig config = new GenerationConfig();

        // Load from config file if provided
        if (configFile != null && Files.exists(configFile)) {
            config = loadConfigFromFile(configFile);
            if (verbose) {
                System.out.println("📋 Loaded configuration from: " + configFile);
            }
        }

        // Override with command line options
        applyCommandLineOptions(config);

        return config;
    }

    private GenerationConfig loadConfigFromFile(Path configPath) throws IOException {
        String content = Files.readString(configPath);
        String extension = getFileExtension(configPath.getFileName().toString());

        if ("json".equalsIgnoreCase(extension)) {
            return JsonUtils.parseJson(content, GenerationConfig.class);
        } else if ("yaml".equalsIgnoreCase(extension) || "yml".equalsIgnoreCase(extension)) {
            return YamlUtils.parseYaml(content, GenerationConfig.class);
        } else {
            throw new IllegalArgumentException("Unsupported config file format: " + extension);
        }
    }

    private void applyCommandLineOptions(GenerationConfig config) {
        if (templateName != null) config.setTemplateName(templateName);
        if (title != null) config.setTitle(title);
        if (description != null) config.setDescription(description);
        if (author != null) config.setAuthor(author);
        if (version != null) config.setVersion(version);
        if (theme != null) config.setTheme(theme);

        config.setIncludePrivate(includePrivate);
        config.setIncludeTests(includeTests);
        config.setIncludeExamples(includeExamples);
        config.setParallel(parallel);
        config.setValidate(validate);
        config.setVerbose(verbose);
    }

    // === PROJECT DETECTION ===

    private ProjectType detectProjectType() {
        if (Files.exists(projectPath.resolve("pom.xml"))) {
            return ProjectType.MAVEN_JAVA;
        }
        if (Files.exists(projectPath.resolve("build.gradle"))) {
            return ProjectType.GRADLE_JAVA;
        }
        if (Files.exists(projectPath.resolve("package.json"))) {
            return ProjectType.NODE_JS;
        }
        if (Files.exists(projectPath.resolve("requirements.txt")) || Files.exists(projectPath.resolve("pyproject.toml"))) {
            return ProjectType.PYTHON;
        }
        if (Files.exists(projectPath.resolve("Cargo.toml"))) {
            return ProjectType.RUST;
        }
        if (Files.exists(projectPath.resolve("go.mod"))) {
            return ProjectType.GO;
        }
        if (Files.exists(projectPath.resolve("composer.json"))) {
            return ProjectType.PHP;
        }

        return ProjectType.GENERIC;
    }

    // === GENERATION ORCHESTRATION ===

    private GenerationContext createGenerationContext(GenerationConfig config) {
        GenerationContext context = new GenerationContext();
        context.setProjectPath(projectPath);
        context.setOutputDir(outputDir);
        context.setProjectType(projectType);
        context.setFormat(format);
        context.setConfig(config);

        // Auto-detect project information if not provided
        if (config.getTitle() == null) {
            config.setTitle(detectProjectTitle());
        }
        if (config.getVersion() == null) {
            config.setVersion(detectProjectVersion());
        }
        if (config.getDescription() == null) {
            config.setDescription(detectProjectDescription());
        }

        return context;
    }

    private GenerationResult generateDocumentation(GenerationContext context) throws Exception {
        GenerationResult result = new GenerationResult();
        result.setStartTime(LocalDateTime.now());

        if (verbose) {
            System.out.println("🚀 Starting documentation generation...");
            System.out.println("📁 Project: " + context.getProjectPath());
            System.out.println("📝 Format: " + context.getFormat());
            System.out.println("🎨 Template: " + context.getConfig().getTemplateName());
        }

        // Create output directory
        if (!dryRun) {
            Files.createDirectories(outputDir);
        }

        switch (format) {
            case HTML:
                result = generateHtmlDocumentation(context);
                break;
            case MARKDOWN:
                result = generateMarkdownDocumentation(context);
                break;
            case OPENAPI:
                result = generateOpenApiDocumentation(context);
                break;
            case PDF:
                result = generatePdfDocumentation(context);
                break;
            case WEBSITE:
                result = generateWebsiteDocumentation(context);
                break;
            default:
                throw new IllegalArgumentException("Unsupported format: " + format);
        }

        result.setEndTime(LocalDateTime.now());
        return result;
    }

    // === FORMAT-SPECIFIC GENERATION ===

    private GenerationResult generateHtmlDocumentation(GenerationContext context) throws Exception {
        GenerationResult result = new GenerationResult();

        // Parse project structure
        ProjectStructure projectStructure = ProjectParser.parseProject(context.getProjectPath(), context.getProjectType());

        // Create template context
        Map<String, Object> templateContext = createTemplateContext(context, projectStructure);

        // Generate HTML pages
        List<GeneratedFile> files = new ArrayList<>();

        // Main index page
        String indexTemplate = loadTemplate("html/index.html", context.getConfig().getTemplateName());
        String indexHtml = HTMLTemplate.process(indexTemplate, templateContext);
        files.add(saveFile("index.html", indexHtml, result));

        // API documentation if available
        if (projectStructure.hasApiEndpoints()) {
            String apiTemplate = loadTemplate("html/api.html", context.getConfig().getTemplateName());
            Map<String, Object> apiContext = new HashMap<>(templateContext);
            apiContext.put("endpoints", projectStructure.getApiEndpoints());
            String apiHtml = HTMLTemplate.process(apiTemplate, apiContext);
            files.add(saveFile("api.html", apiHtml, result));
        }

        // Components documentation
        if (projectStructure.hasComponents()) {
            String componentsTemplate = loadTemplate("html/components.html", context.getConfig().getTemplateName());
            Map<String, Object> compContext = new HashMap<>(templateContext);
            compContext.put("components", projectStructure.getComponents());
            String componentsHtml = HTMLTemplate.process(componentsTemplate, compContext);
            files.add(saveFile("components.html", componentsHtml, result));
        }

        // Copy static assets
        copyStaticAssets(context, result);

        result.setGeneratedFiles(files);
        return result;
    }

    private GenerationResult generateMarkdownDocumentation(GenerationContext context) throws Exception {
        GenerationResult result = new GenerationResult();

        // Parse project structure
        ProjectStructure projectStructure = ProjectParser.parseProject(context.getProjectPath(), context.getProjectType());

        // Create template context
        Map<String, Object> templateContext = createTemplateContext(context, projectStructure);

        List<GeneratedFile> files = new ArrayList<>();

        // Main README
        String readmeTemplate = loadTemplate("markdown/README.md", context.getConfig().getTemplateName());
        String readmeMd = MarkdownTemplate.process(readmeTemplate, templateContext);
        files.add(saveFile("README.md", readmeMd, result));

        // API documentation
        if (projectStructure.hasApiEndpoints()) {
            List<MarkdownTemplate.ApiEndpoint> endpoints = convertToMarkdownEndpoints(projectStructure.getApiEndpoints());
            MarkdownTemplate.ApiDocConfig apiConfig = new MarkdownTemplate.ApiDocConfig();
            apiConfig.setTitle("API Documentation");
            apiConfig.setIncludeToc(true);
            String apiDocs = MarkdownTemplate.generateApiDocumentation(endpoints, apiConfig);
            files.add(saveFile("API.md", apiDocs, result));
        }

        // Architecture documentation
        String archTemplate = loadTemplate("markdown/ARCHITECTURE.md", context.getConfig().getTemplateName());
        String archMd = MarkdownTemplate.process(archTemplate, templateContext);
        files.add(saveFile("ARCHITECTURE.md", archMd, result));

        // Changelog if available
        if (projectStructure.hasChangelog()) {
            List<MarkdownTemplate.ChangelogEntry> entries = convertToChangelogEntries(projectStructure.getChangelogEntries());
            MarkdownTemplate.ChangelogConfig changelogConfig = new MarkdownTemplate.ChangelogConfig();
            changelogConfig.setTitle("Changelog");
            String changelog = MarkdownTemplate.generateChangelog(entries, changelogConfig);
            files.add(saveFile("CHANGELOG.md", changelog, result));
        }

        result.setGeneratedFiles(files);
        return result;
    }

    private GenerationResult generateOpenApiDocumentation(GenerationContext context) throws Exception {
        GenerationResult result = new GenerationResult();

        // Parse project structure
        ProjectStructure projectStructure = ProjectParser.parseProject(context.getProjectPath(), context.getProjectType());

        if (!projectStructure.hasApiEndpoints()) {
            throw new IllegalStateException("No API endpoints found for OpenAPI documentation");
        }

        // Generate OpenAPI specification
        OpenAPITemplate.OpenAPISpec spec = convertToOpenApiSpec(projectStructure, context.getConfig());

        // Generate Swagger UI
        OpenAPITemplate.SwaggerUIConfig swaggerConfig = new OpenAPITemplate.SwaggerUIConfig();
        swaggerConfig.setSpecUrl("openapi.json");
        String swaggerHtml = OpenAPITemplate.generateSwaggerUI(spec, swaggerConfig);

        // Generate ReDoc
        OpenAPITemplate.ReDocConfig redocConfig = new OpenAPITemplate.ReDocConfig();
        redocConfig.setSpecUrl("openapi.json");
        String redocHtml = OpenAPITemplate.generateReDoc(spec, redocConfig);

        List<GeneratedFile> files = Arrays.asList(
                saveFile("openapi.json", JsonUtils.toJson(spec), result),
                saveFile("swagger-ui.html", swaggerHtml, result),
                saveFile("redoc.html", redocHtml, result)
        );

        result.setGeneratedFiles(files);
        return result;
    }

    private GenerationResult generatePdfDocumentation(GenerationContext context) throws Exception {
        // First generate markdown documentation
        GenerationContext markdownContext = context.copy();
        markdownContext.setFormat(OutputFormat.MARKDOWN);
        GenerationResult markdownResult = generateMarkdownDocumentation(markdownContext);

        GenerationResult result = new GenerationResult();
        List<GeneratedFile> files = new ArrayList<>();

        // Convert each markdown file to PDF
        for (GeneratedFile mdFile : markdownResult.getGeneratedFiles()) {
            if (mdFile.getPath().endsWith(".md")) {
                String pdfName = mdFile.getPath().replace(".md", ".pdf");
                String content = Files.readString(outputDir.resolve(mdFile.getPath()));

                // Use PDF generator utility (would need to be implemented)
                String pdfPath = PdfGenerator.generateFromMarkdown(content, outputDir.resolve(pdfName));
                files.add(new GeneratedFile(pdfName, "PDF", Files.size(Paths.get(pdfPath))));
            }
        }

        result.setGeneratedFiles(files);
        return result;
    }

    private GenerationResult generateWebsiteDocumentation(GenerationContext context) throws Exception {
        // Generate comprehensive website with multiple pages
        GenerationResult result = generateHtmlDocumentation(context);

        // Add additional website features
        generateSitemap(context, result);
        generateRobotsTxt(context, result);
        generateWebManifest(context, result);

        return result;
    }

    // === INTERACTIVE MODE ===

    private GenerationConfig runInteractiveMode(GenerationConfig config) {
        System.out.println("🎯 Interactive Documentation Generation");
        System.out.println("=====================================");

        Scanner scanner = new Scanner(System.in);

        // Project title
        if (config.getTitle() == null) {
            System.out.print("📝 Project title: ");
            String inputTitle = scanner.nextLine().trim();
            if (!inputTitle.isEmpty()) {
                config.setTitle(inputTitle);
            }
        }

        // Description
        if (config.getDescription() == null) {
            System.out.print("📄 Project description: ");
            String inputDesc = scanner.nextLine().trim();
            if (!inputDesc.isEmpty()) {
                config.setDescription(inputDesc);
            }
        }

        // Format selection
        System.out.println("\n📋 Available output formats:");
        OutputFormat[] formats = OutputFormat.values();
        for (int i = 0; i < formats.length; i++) {
            System.out.println((i + 1) + ". " + formats[i]);
        }
        System.out.print("Select format (1-" + formats.length + "): ");
        try {
            int choice = Integer.parseInt(scanner.nextLine().trim());
            if (choice >= 1 && choice <= formats.length) {
                format = formats[choice - 1];
            }
        } catch (NumberFormatException e) {
            // Keep default
        }

        // Template selection
        System.out.println("\n🎨 Available themes:");
        String[] themes = {"default", "modern", "minimal", "corporate", "docs"};
        for (int i = 0; i < themes.length; i++) {
            System.out.println((i + 1) + ". " + themes[i]);
        }
        System.out.print("Select theme (1-" + themes.length + "): ");
        try {
            int choice = Integer.parseInt(scanner.nextLine().trim());
            if (choice >= 1 && choice <= themes.length) {
                config.setTheme(themes[choice - 1]);
            }
        } catch (NumberFormatException e) {
            // Keep default
        }

        // Additional options
        System.out.print("\n🔒 Include private APIs? (y/N): ");
        String includePrivateInput = scanner.nextLine().trim().toLowerCase();
        config.setIncludePrivate(includePrivateInput.equals("y") || includePrivateInput.equals("yes"));

        System.out.print("🧪 Include test documentation? (y/N): ");
        String includeTestsInput = scanner.nextLine().trim().toLowerCase();
        config.setIncludeTests(includeTestsInput.equals("y") || includeTestsInput.equals("yes"));

        System.out.print("📝 Generate code examples? (Y/n): ");
        String includeExamplesInput = scanner.nextLine().trim().toLowerCase();
        config.setIncludeExamples(!includeExamplesInput.equals("n") && !includeExamplesInput.equals("no"));

        return config;
    }

    // === HELPER METHODS ===

    private Map<String, Object> createTemplateContext(GenerationContext context, ProjectStructure structure) {
        Map<String, Object> templateContext = new HashMap<>();

        // Basic project information
        templateContext.put("title", context.getConfig().getTitle());
        templateContext.put("description", context.getConfig().getDescription());
        templateContext.put("author", context.getConfig().getAuthor());
        templateContext.put("version", context.getConfig().getVersion());
        templateContext.put("projectType", context.getProjectType());
        templateContext.put("generatedAt", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        templateContext.put("generatedBy", "DocGenCLI v3.0.0");

        // Project structure
        templateContext.put("structure", structure);
        templateContext.put("hasApi", structure.hasApiEndpoints());
        templateContext.put("hasComponents", structure.hasComponents());
        templateContext.put("hasDatabases", structure.hasDatabases());
        templateContext.put("hasTests", structure.hasTests());

        // Configuration
        templateContext.put("config", context.getConfig());
        templateContext.put("theme", context.getConfig().getTheme());
        templateContext.put("includePrivate", context.getConfig().isIncludePrivate());
        templateContext.put("includeTests", context.getConfig().isIncludeTests());
        templateContext.put("includeExamples", context.getConfig().isIncludeExamples());

        return templateContext;
    }

    private String loadTemplate(String templatePath, String templateName) throws IOException {
        // Load template from resources or custom template directory
        String basePath = templateName != null ? "templates/" + templateName + "/" : "templates/default/";

        try {
            return ResourceUtils.loadResource(basePath + templatePath);
        } catch (Exception e) {
            // Fall back to default template
            return ResourceUtils.loadResource("templates/default/" + templatePath);
        }
    }

    private GeneratedFile saveFile(String fileName, String content, GenerationResult result) throws IOException {
        Path filePath = outputDir.resolve(fileName);

        if (!dryRun) {
            Files.createDirectories(filePath.getParent());
            Files.writeString(filePath, content);
        }

        GeneratedFile file = new GeneratedFile(fileName, detectFileType(fileName), content.length());

        if (verbose) {
            System.out.println("📄 Generated: " + fileName + " (" + FileUtils.humanReadableByteCount(content.length()) + ")");
        }

        return file;
    }

    private void copyStaticAssets(GenerationContext context, GenerationResult result) throws IOException {
        // Copy CSS, JS, images, etc.
        String themePath = "themes/" + context.getConfig().getTheme() + "/assets";

        try {
            ResourceUtils.copyResourceDirectory(themePath, outputDir.resolve("assets"));
        } catch (Exception e) {
            // Fall back to default theme
            ResourceUtils.copyResourceDirectory("themes/default/assets", outputDir.resolve("assets"));
        }
    }

    private String detectProjectTitle() {
        // Try to detect from various project files
        try {
            if (Files.exists(projectPath.resolve("package.json"))) {
                return JsonUtils.extractField(Files.readString(projectPath.resolve("package.json")), "name");
            }
            if (Files.exists(projectPath.resolve("pom.xml"))) {
                return XmlUtils.extractXmlValue(Files.readString(projectPath.resolve("pom.xml")), "//project/artifactId");
            }
            // Fall back to directory name
            return projectPath.getFileName().toString();
        } catch (Exception e) {
            return "Documentation";
        }
    }

    private String detectProjectVersion() {
        try {
            if (Files.exists(projectPath.resolve("package.json"))) {
                return JsonUtils.extractField(Files.readString(projectPath.resolve("package.json")), "version");
            }
            if (Files.exists(projectPath.resolve("pom.xml"))) {
                return XmlUtils.extractXmlValue(Files.readString(projectPath.resolve("pom.xml")), "//project/version");
            }
            return "1.0.0";
        } catch (Exception e) {
            return "1.0.0";
        }
    }

    private String detectProjectDescription() {
        try {
            if (Files.exists(projectPath.resolve("package.json"))) {
                return JsonUtils.extractField(Files.readString(projectPath.resolve("package.json")), "description");
            }
            if (Files.exists(projectPath.resolve("README.md"))) {
                String readme = Files.readString(projectPath.resolve("README.md"));
                // Extract first paragraph as description
                String[] lines = readme.split("\n");
                for (String line : lines) {
                    line = line.trim();
                    if (!line.isEmpty() && !line.startsWith("#") && !line.startsWith("![")) {
                        return line;
                    }
                }
            }
            return "";
        } catch (Exception e) {
            return "";
        }
    }

    private void validateGeneration(GenerationResult result) {
        System.out.println("🔍 Validating generated documentation...");

        for (GeneratedFile file : result.getGeneratedFiles()) {
            try {
                Path filePath = outputDir.resolve(file.getPath());
                if (!Files.exists(filePath)) {
                    System.err.println("⚠️ Missing file: " + file.getPath());
                    continue;
                }

                String content = Files.readString(filePath);

                // Validate based on file type
                if (file.getPath().endsWith(".html")) {
                    HTMLTemplate.HTMLValidationResult validation = HTMLTemplate.validate(content);
                    if (!validation.isValid()) {
                        System.err.println("⚠️ HTML validation errors in " + file.getPath() + ":");
                        validation.getErrors().forEach(error -> System.err.println("  - " + error));
                    }
                }

                if (file.getPath().endsWith(".md")) {
                    MarkdownTemplate.ValidationResult validation = MarkdownTemplate.validateTemplate(content);
                    if (!validation.isValid()) {
                        System.err.println("⚠️ Markdown validation errors in " + file.getPath() + ":");
                        validation.getErrors().forEach(error -> System.err.println("  - " + error));
                    }
                }

            } catch (Exception e) {
                System.err.println("⚠️ Validation error for " + file.getPath() + ": " + e.getMessage());
            }
        }
    }

    private void displayStatistics(GenerationResult result) {
        System.out.println("\n📊 Generation Statistics");
        System.out.println("========================");
        System.out.println("📁 Files generated: " + result.getGeneratedFiles().size());

        long totalSize = result.getGeneratedFiles().stream().mapToLong(GeneratedFile::getSize).sum();
        System.out.println("💾 Total size: " + FileUtils.humanReadableByteCount(totalSize));

        long duration = java.time.Duration.between(result.getStartTime(), result.getEndTime()).toMillis();
        System.out.println("⏱️ Generation time: " + duration + "ms");

        // File type breakdown
        Map<String, Long> typeCount = result.getGeneratedFiles().stream()
                .collect(Collectors.groupingBy(GeneratedFile::getType, Collectors.counting()));

        System.out.println("\n📋 File breakdown:");
        typeCount.forEach((type, count) ->
                System.out.println("  " + type + ": " + count));

        // Template engine statistics
        Map<String, Integer> templateStats = TemplateEngine.getCacheStatistics();
        if (!templateStats.isEmpty()) {
            System.out.println("\n🎨 Template statistics:");
            templateStats.forEach((key, value) ->
                    System.out.println("  " + key + ": " + value));
        }
    }

    private void startDevelopmentServer() {
        System.out.println("🌐 Starting development server on port " + port + "...");
        System.out.println("📂 Serving: " + outputDir.toAbsolutePath());
        System.out.println("🔗 Open: http://localhost:" + port);

        // Simple development server implementation
        DevServer.start(outputDir, port);
    }

    private void startWatchMode(GenerationContext context) {
        System.out.println("👀 Watching for changes...");
        FileWatcher watcher = new FileWatcher(projectPath);
        watcher.onFileChanged(changedFile -> {
            try {
                System.out.println("🔄 File changed: " + changedFile + " - Regenerating...");
                generateDocumentation(context);
                System.out.println("✅ Documentation updated!");
            } catch (Exception e) {
                System.err.println("❌ Regeneration failed: " + e.getMessage());
            }
        });
        watcher.start();
    }

    private String getFileExtension(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        return lastDot > 0 ? fileName.substring(lastDot + 1) : "";
    }

    private String detectFileType(String fileName) {
        String extension = getFileExtension(fileName).toLowerCase();
        switch (extension) {
            case "html": return "HTML";
            case "md": return "Markdown";
            case "json": return "JSON";
            case "pdf": return "PDF";
            case "css": return "CSS";
            case "js": return "JavaScript";
            default: return "Text";
        }
    }

    // === CONVERSION HELPERS ===

    private List<MarkdownTemplate.ApiEndpoint> convertToMarkdownEndpoints(List<ApiEndpoint> endpoints) {
        // Convert internal ApiEndpoint objects to MarkdownTemplate.ApiEndpoint
        return endpoints.stream()
                .map(this::convertEndpoint)
                .collect(Collectors.toList());
    }

    private MarkdownTemplate.ApiEndpoint convertEndpoint(ApiEndpoint endpoint) {
        // Implementation would convert between endpoint types
        return new MarkdownTemplate.ApiEndpoint(
                endpoint.getMethod(),
                endpoint.getPath(),
                endpoint.getDescription(),
                Collections.emptyList(), // parameters
                Collections.emptyList()  // responses
        );
    }

    private List<MarkdownTemplate.ChangelogEntry> convertToChangelogEntries(List<ChangelogEntry> entries) {
        // Convert internal ChangelogEntry objects to MarkdownTemplate.ChangelogEntry
        return entries.stream()
                .map(this::convertChangelogEntry)
                .collect(Collectors.toList());
    }

    private MarkdownTemplate.ChangelogEntry convertChangelogEntry(ChangelogEntry entry) {
        return new MarkdownTemplate.ChangelogEntry(
                entry.getVersion(),
                entry.getDate(),
                entry.getDescription(),
                entry.getAdded(),
                entry.getChanged(),
                entry.getDeprecated(),
                entry.getRemoved(),
                entry.getFixed(),
                entry.getSecurity()
        );
    }

    private OpenAPITemplate.OpenAPISpec convertToOpenApiSpec(ProjectStructure structure, GenerationConfig config) {
        OpenAPITemplate.OpenAPISpec spec = new OpenAPITemplate.OpenAPISpec();
        spec.setOpenApi("3.0.3");

        // Info
        OpenAPITemplate.Info info = new OpenAPITemplate.Info();
        info.setTitle(config.getTitle());
        info.setVersion(config.getVersion());
        info.setDescription(config.getDescription());
        spec.setInfo(info);

        // Convert endpoints to OpenAPI format
        // Implementation would convert internal endpoints to OpenAPI paths

        return spec;
    }

    private void generateSitemap(GenerationContext context, GenerationResult result) throws IOException {
        StringBuilder sitemap = new StringBuilder();
        sitemap.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sitemap.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");

        for (GeneratedFile file : result.getGeneratedFiles()) {
            if (file.getType().equals("HTML")) {
                sitemap.append("  <url>\n");
                sitemap.append("    <loc>").append(file.getPath()).append("</loc>\n");
                sitemap.append("    <lastmod>").append(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE)).append("</lastmod>\n");
                sitemap.append("  </url>\n");
            }
        }

        sitemap.append("</urlset>");

        saveFile("sitemap.xml", sitemap.toString(), result);
    }

    private void generateRobotsTxt(GenerationContext context, GenerationResult result) throws IOException {
        String robots = """
            User-agent: *
            Allow: /
            
            Sitemap: sitemap.xml
            """;

        saveFile("robots.txt", robots, result);
    }

    private void generateWebManifest(GenerationContext context, GenerationResult result) throws IOException {
        Map<String, Object> manifest = new HashMap<>();
        manifest.put("name", context.getConfig().getTitle());
        manifest.put("short_name", context.getConfig().getTitle());
        manifest.put("description", context.getConfig().getDescription());
        manifest.put("start_url", "/");
        manifest.put("display", "standalone");
        manifest.put("theme_color", "#007bff");
        manifest.put("background_color", "#ffffff");

        saveFile("manifest.json", JsonUtils.toJson(manifest), result);
    }

    // === SUBCOMMANDS ===

    @Command(name = "api", description = "Generate API documentation specifically")
    static class ApiDocsCommand implements Callable<Integer> {
        @Parameters(index = "0", description = "Project path")
        private Path projectPath;

        @Option(names = {"-o", "--output"}, defaultValue = "api-docs")
        private Path outputDir;

        @Option(names = {"--format"}, defaultValue = "swagger-ui")
        private String format;

        @Override
        public Integer call() throws Exception {
            GenerateCommand parent = new GenerateCommand();
            parent.projectPath = projectPath;
            parent.outputDir = outputDir;
            parent.format = OutputFormat.OPENAPI;
            return parent.call();
        }
    }

    @Command(name = "website", description = "Generate a complete documentation website")
    static class WebsiteCommand implements Callable<Integer> {
        @Parameters(index = "0", description = "Project path")
        private Path projectPath;

        @Option(names = {"-o", "--output"}, defaultValue = "website")
        private Path outputDir;

        @Option(names = {"--theme"}, defaultValue = "modern")
        private String theme;

        @Option(names = {"--serve"}, defaultValue = "true")
        private boolean serve;

        @Override
        public Integer call() throws Exception {
            GenerateCommand parent = new GenerateCommand();
            parent.projectPath = projectPath;
            parent.outputDir = outputDir;
            parent.format = OutputFormat.WEBSITE;
            parent.theme = theme;
            parent.serve = serve;
            return parent.call();
        }
    }

    @Command(name = "markdown", description = "Generate Markdown documentation")
    static class MarkdownCommand implements Callable<Integer> {
        @Parameters(index = "0", description = "Project path")
        private Path projectPath;

        @Option(names = {"-o", "--output"}, defaultValue = "docs")
        private Path outputDir;

        @Override
        public Integer call() throws Exception {
            GenerateCommand parent = new GenerateCommand();
            parent.projectPath = projectPath;
            parent.outputDir = outputDir;
            parent.format = OutputFormat.MARKDOWN;
            return parent.call();
        }
    }

    @Command(name = "template", description = "Generate documentation from custom template")
    static class TemplateCommand implements Callable<Integer> {
        @Parameters(index = "0", description = "Project path")
        private Path projectPath;

        @Parameters(index = "1", description = "Template name or path")
        private String templateName;

        @Option(names = {"-o", "--output"}, defaultValue = "docs")
        private Path outputDir;

        @Override
        public Integer call() throws Exception {
            GenerateCommand parent = new GenerateCommand();
            parent.projectPath = projectPath;
            parent.outputDir = outputDir;
            parent.templateName = templateName;
            parent.format = OutputFormat.HTML;
            return parent.call();
        }
    }

    // === DATA CLASSES ===

    public enum OutputFormat {
        HTML, MARKDOWN, OPENAPI, PDF, WEBSITE
    }

    public enum ProjectType {
        MAVEN_JAVA, GRADLE_JAVA, NODE_JS, PYTHON, RUST, GO, PHP, GENERIC
    }

    public static class GenerationConfig {
        private String templateName;
        private String title;
        private String description;
        private String author;
        private String version;
        private String theme = "default";
        private boolean includePrivate = false;
        private boolean includeTests = false;
        private boolean includeExamples = true;
        private boolean parallel = true;
        private boolean validate = true;
        private boolean verbose = false;

        // Getters and setters
        public String getTemplateName() { return templateName; }
        public void setTemplateName(String templateName) { this.templateName = templateName; }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getAuthor() { return author; }
        public void setAuthor(String author) { this.author = author; }

        public String getVersion() { return version; }
        public void setVersion(String version) { this.version = version; }

        public String getTheme() { return theme; }
        public void setTheme(String theme) { this.theme = theme; }

        public boolean isIncludePrivate() { return includePrivate; }
        public void setIncludePrivate(boolean includePrivate) { this.includePrivate = includePrivate; }

        public boolean isIncludeTests() { return includeTests; }
        public void setIncludeTests(boolean includeTests) { this.includeTests = includeTests; }

        public boolean isIncludeExamples() { return includeExamples; }
        public void setIncludeExamples(boolean includeExamples) { this.includeExamples = includeExamples; }

        public boolean isParallel() { return parallel; }
        public void setParallel(boolean parallel) { this.parallel = parallel; }

        public boolean isValidate() { return validate; }
        public void setValidate(boolean validate) { this.validate = validate; }

        public boolean isVerbose() { return verbose; }
        public void setVerbose(boolean verbose) { this.verbose = verbose; }
    }

    public static class GenerationContext {
        private Path projectPath;
        private Path outputDir;
        private ProjectType projectType;
        private OutputFormat format;
        private GenerationConfig config;

        public GenerationContext copy() {
            GenerationContext copy = new GenerationContext();
            copy.projectPath = this.projectPath;
            copy.outputDir = this.outputDir;
            copy.projectType = this.projectType;
            copy.format = this.format;
            copy.config = this.config;
            return copy;
        }

        // Getters and setters
        public Path getProjectPath() { return projectPath; }
        public void setProjectPath(Path projectPath) { this.projectPath = projectPath; }

        public Path getOutputDir() { return outputDir; }
        public void setOutputDir(Path outputDir) { this.outputDir = outputDir; }

        public ProjectType getProjectType() { return projectType; }
        public void setProjectType(ProjectType projectType) { this.projectType = projectType; }

        public OutputFormat getFormat() { return format; }
        public void setFormat(OutputFormat format) { this.format = format; }

        public GenerationConfig getConfig() { return config; }
        public void setConfig(GenerationConfig config) { this.config = config; }
    }

    public static class GenerationResult {
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private List<GeneratedFile> generatedFiles = new ArrayList<>();

        // Getters and setters
        public LocalDateTime getStartTime() { return startTime; }
        public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

        public LocalDateTime getEndTime() { return endTime; }
        public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

        public List<GeneratedFile> getGeneratedFiles() { return generatedFiles; }
        public void setGeneratedFiles(List<GeneratedFile> generatedFiles) { this.generatedFiles = generatedFiles; }
    }

    public static class GeneratedFile {
        private final String path;
        private final String type;
        private final long size;

        public GeneratedFile(String path, String type, long size) {
            this.path = path;
            this.type = type;
            this.size = size;
        }

        public String getPath() { return path; }
        public String getType() { return type; }
        public long getSize() { return size; }
    }

    // === PLACEHOLDER CLASSES (would be implemented separately) ===

    public static class ProjectStructure {
        // Implementation would contain parsed project structure
        public boolean hasApiEndpoints() { return false; }
        public boolean hasComponents() { return false; }
        public boolean hasDatabases() { return false; }
        public boolean hasTests() { return false; }
        public boolean hasChangelog() { return false; }
        public List<ApiEndpoint> getApiEndpoints() { return Collections.emptyList(); }
        public List<Component> getComponents() { return Collections.emptyList(); }
        public List<ChangelogEntry> getChangelogEntries() { return Collections.emptyList(); }
    }

    public static class ApiEndpoint {
        private String method;
        private String path;
        private String description;

        public String getMethod() { return method; }
        public String getPath() { return path; }
        public String getDescription() { return description; }
    }

    public static class Component {
        private String name;
        private String description;

        public String getName() { return name; }
        public String getDescription() { return description; }
    }

    public static class ChangelogEntry {
        private String version;
        private LocalDateTime date;
        private String description;
        private List<String> added;
        private List<String> changed;
        private List<String> deprecated;
        private List<String> removed;
        private List<String> fixed;
        private List<String> security;

        // Getters
        public String getVersion() { return version; }
        public LocalDateTime getDate() { return date; }
        public String getDescription() { return description; }
        public List<String> getAdded() { return added; }
        public List<String> getChanged() { return changed; }
        public List<String> getDeprecated() { return deprecated; }
        public List<String> getRemoved() { return removed; }
        public List<String> getFixed() { return fixed; }
        public List<String> getSecurity() { return security; }
    }

    // Utility classes (would be implemented)
    private static class JsonUtils {
        public static <T> T parseJson(String json, Class<T> type) { return null; }
        public static String extractField(String json, String field) { return null; }
        public static String toJson(Object obj) { return "{}"; }
    }

    private static class YamlUtils {
        public static <T> T parseYaml(String yaml, Class<T> type) { return null; }
    }

    private static class XmlUtils {
        public static String extractXmlValue(String xml, String xpath) { return null; }
    }

    private static class ResourceUtils {
        public static String loadResource(String path) { return ""; }
        public static void copyResourceDirectory(String src, Path dest) {}
    }

    private static class FileUtils {
        public static String humanReadableByteCount(long bytes) {
            return bytes + " bytes";
        }
    }

    private static class PdfGenerator {
        public static String generateFromMarkdown(String markdown, Path outputPath) { return ""; }
    }

    private static class DevServer {
        public static void start(Path root, int port) {}
    }

    private static class FileWatcher {
        public FileWatcher(Path path) {}
        public void onFileChanged(java.util.function.Consumer<String> callback) {}
        public void start() {}
    }
}
package com.docgen.docgen_cli.services;



import com.docgen.docgen_cli.modals.*;
import com.docgen.docgen_cli.config.DocGenConfig;
import com.docgen.docgen_cli.config.TemplateConfig;
import com.docgen.docgen_cli.exception.*;
import com.docgen.docgen_cli.util.PerformanceTimer;

import freemarker.template.*;
import freemarker.cache.*;
import freemarker.core.Environment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

/**
 * FreeMarker template processing service for documentation generation.
 * Provides comprehensive template-based content generation with:
 * - Multiple template formats (Markdown, HTML, OpenAPI, PDF)
 * - Custom template engine with project-specific directives
 * - Theme system with customizable layouts
 * - Advanced data model preparation
 * - Template inheritance and composition
 * - Custom function library for documentation
 * - Performance optimization and caching
 * - Multi-language template support
 * - Template validation and error handling
 *
 * Features:
 * - Built-in templates for common documentation patterns
 * - Custom template support with validation
 * - Advanced data model with helper functions
 * - Template fragment composition
 * - Conditional content generation
 * - Loop optimization for large datasets
 * - Template debugging and profiling
 * - Hot template reloading for development
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
@Service
public class TemplateService {

    private static final Logger logger = LoggerFactory.getLogger(TemplateService.class);

    @Autowired
    private TemplateConfig templateConfig;

    // FreeMarker configuration
    private final Configuration freemarkerConfig;
    private final Map<String, Template> templateCache = new ConcurrentHashMap<>();
    private final ExecutorService executorService;

    // Built-in template paths
    private static final Map<ExportFormat, String> DEFAULT_TEMPLATES = Map.of(
            ExportFormat.MARKDOWN, "templates/markdown/main.ftl",
            ExportFormat.HTML, "templates/html/index.ftl",
            ExportFormat.OPENAPI, "templates/openapi/specification.ftl",
            ExportFormat.PDF, "templates/pdf/document.ftl",
            ExportFormat.CONFLUENCE, "templates/confluence/page.ftl"
    );

    // Template fragment library
    private static final Map<String, String> TEMPLATE_FRAGMENTS = Map.of(
            "class_summary", "fragments/class_summary.ftl",
            "method_details", "fragments/method_details.ftl",
            "api_endpoints", "fragments/api_endpoints.ftl",
            "architecture_overview", "fragments/architecture_overview.ftl",
            "quality_metrics", "fragments/quality_metrics.ftl",
            "table_of_contents", "fragments/table_of_contents.ftl"
    );

    public TemplateService() {
        this.executorService = Executors.newFixedThreadPool(
                Math.max(2, Runtime.getRuntime().availableProcessors())
        );
        this.freemarkerConfig = initializeFreemarkerConfiguration();
    }

    /**
     * Process template with project data to generate content
     */
    public String processTemplate(ProjectInfo projectInfo, ExportFormat format,
                                  DocGenConfig config,
                                  AIEnhancementService.AIEnhancementResult aiResult) throws TemplateException, DocGenException {

        logger.info("Processing {} template for project: {}",
                format.getDisplayName(), projectInfo.getProjectName());

        PerformanceTimer timer = PerformanceTimer.start();

        try {
            // Get template for format
            Template template = getTemplate(format, config);

            // Prepare data model
            Map<String, Object> dataModel = prepareDataModel(projectInfo, config, aiResult);

            // Add format-specific data
            addFormatSpecificData(dataModel, format, config);

            // Process template
            StringWriter output = new StringWriter();
            Environment env = template.createProcessingEnvironment(dataModel, output);

            // Configure environment
            configureEnvironment(env, config);

            // Process template
            env.process();

            String result = output.toString();
            long processingTime = timer.stop();

            logger.info("Template processing completed in {}ms - Generated {} characters",
                    processingTime, result.length());

            // Post-process result
            result = postProcessTemplate(result, format, config);

            return result;

        } catch (TemplateException e) {
            logger.error("Template processing failed for format {}", format.getDisplayName(), e);
            throw new DocGenException("Template processing failed: " + e.getMessage(), e);

        } catch (IOException e) {
            logger.error("Template I/O error for format {}", format.getDisplayName(), e);
            throw new DocGenException("Template I/O error: " + e.getMessage(), e);

        } catch (Exception e) {
            logger.error("Unexpected template processing error", e);
            throw new DocGenException("Unexpected template error: " + e.getMessage(), e);
        }
    }

    /**
     * Process custom template with data
     */
    public String processCustomTemplate(String templatePath, Map<String, Object> dataModel,
                                        DocGenConfig config) throws TemplateException {

        logger.info("Processing custom template: {}", templatePath);
        PerformanceTimer timer = PerformanceTimer.start();

        try {
            Template template = loadCustomTemplate(templatePath);

            // Enhance data model with utility functions
            dataModel = enhanceDataModel(dataModel, config);

            StringWriter output = new StringWriter();
            Environment env = template.createProcessingEnvironment(dataModel, output);
            configureEnvironment(env, config);
            env.process();

            long processingTime = timer.stop();
            logger.info("Custom template processing completed in {}ms", processingTime);

            return output.toString();

        } catch (Exception e) {
            logger.error("Custom template processing failed: {}", templatePath, e);
            throw new TemplateException("Failed to process custom template: " + templatePath, e, null);
        }
    }

    /**
     * Process template fragment
     */
    public String processFragment(String fragmentName, Map<String, Object> dataModel,
                                  DocGenConfig config) throws TemplateException {

        String fragmentPath = TEMPLATE_FRAGMENTS.get(fragmentName);
        if (fragmentPath == null) {
            throw new TemplateException("Unknown template fragment: " + fragmentName, null, null);
        }

        logger.debug("Processing template fragment: {}", fragmentName);

        try {
            Template fragment = freemarkerConfig.getTemplate(fragmentPath);

            StringWriter output = new StringWriter();
            Environment env = fragment.createProcessingEnvironment(dataModel, output);
            configureEnvironment(env, config);
            env.process();

            return output.toString();

        } catch (Exception e) {
            logger.error("Fragment processing failed: {}", fragmentName, e);
            throw new TemplateException("Failed to process fragment: " + fragmentName, e, null);
        }
    }

    /**
     * Validate template syntax and requirements
     */
    public TemplateValidationResult validateTemplate(String templatePath, ExportFormat format) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        try {
            // Load and parse template
            Template template = loadCustomTemplate(templatePath);

            // Validate template structure
            validateTemplateStructure(template, format, errors, warnings);

            // Test template with sample data
            testTemplateWithSampleData(template, format, errors, warnings);

            return new TemplateValidationResult(
                    errors.isEmpty(),
                    errors.size(),
                    warnings.size(),
                    errors,
                    warnings
            );

        } catch (Exception e) {
            errors.add("Template parsing failed: " + e.getMessage());
            return new TemplateValidationResult(false, 1, 0, errors, warnings);
        }
    }

    /**
     * Get available templates for format
     */
    public List<TemplateInfo> getAvailableTemplates(ExportFormat format) {
        List<TemplateInfo> templates = new ArrayList<>();

        // Add built-in template
        String defaultPath = DEFAULT_TEMPLATES.get(format);
        if (defaultPath != null) {
            templates.add(new TemplateInfo(
                    "default",
                    defaultPath,
                    "Built-in default template",
                    TemplateType.BUILT_IN,
                    true
            ));
        }

        // Add custom templates
        try {
            Path customTemplatesDir = getCustomTemplatesDirectory(format);
            if (Files.exists(customTemplatesDir)) {
                try (var paths = Files.walk(customTemplatesDir)) {
                    paths.filter(path -> path.toString().endsWith(".ftl"))
                            .forEach(path -> {
                                String name = path.getFileName().toString().replace(".ftl", "");
                                templates.add(new TemplateInfo(
                                        name,
                                        path.toString(),
                                        "Custom template",
                                        TemplateType.CUSTOM,
                                        isTemplateValid(path.toString())
                                ));
                            });
                }
            }
        } catch (IOException e) {
            logger.warn("Failed to scan custom templates directory", e);
        }

        return templates;
    }

    /**
     * Create template from content
     */
    public void createCustomTemplate(String name, String content, ExportFormat format,
                                     DocGenConfig config) throws TemplateException {

        logger.info("Creating custom template: {} for format: {}", name, format.getDisplayName());

        try {
            // Validate template content
            validateTemplateContent(content);

            // Determine output path
            Path customTemplatesDir = getCustomTemplatesDirectory(format);
            Files.createDirectories(customTemplatesDir);

            Path templatePath = customTemplatesDir.resolve(name + ".ftl");

            // Write template content
            Files.writeString(templatePath, content, StandardCharsets.UTF_8);

            // Clear cache to force reload
            templateCache.remove(templatePath.toString());

            logger.info("Custom template created: {}", templatePath);

        } catch (IOException e) {
            throw new TemplateException("Failed to create custom template: " + name, e, null);
        }
    }

    /**
     * Generate template documentation
     */
    public String generateTemplateDocumentation(ExportFormat format) throws TemplateException {
        logger.info("Generating template documentation for format: {}", format.getDisplayName());

        try {
            Map<String, Object> dataModel = new HashMap<>();
            dataModel.put("format", format);
            dataModel.put("availableVariables", getAvailableVariables());
            dataModel.put("availableFunctions", getAvailableFunctions());
            dataModel.put("fragments", TEMPLATE_FRAGMENTS.keySet());
            dataModel.put("examples", getTemplateExamples(format));

            Template docTemplate = freemarkerConfig.getTemplate("templates/documentation/template_guide.ftl");

            StringWriter output = new StringWriter();
            Environment env = docTemplate.createProcessingEnvironment(dataModel, output);
            env.process();

            return output.toString();

        } catch (Exception e) {
            throw new TemplateException("Failed to generate template documentation", e, null);
        }
    }

    // === PRIVATE IMPLEMENTATION METHODS ===

    /**
     * Initialize FreeMarker configuration
     */
    private Configuration initializeFreemarkerConfiguration() {
        Configuration config = new Configuration(Configuration.VERSION_2_3_32);

        try {
            // Set up template loading
            TemplateLoader[] loaders = {
                    new ClassTemplateLoader(getClass(), "/"),
                    new FileTemplateLoader(getCustomTemplatesRoot().toFile())
            };
            config.setTemplateLoader(new MultiTemplateLoader(loaders));

            // Configure encoding and locale
            config.setDefaultEncoding("UTF-8");
            config.setLocale(Locale.ENGLISH);

            // Configure error handling
            config.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
            config.setLogTemplateExceptions(false);
            config.setWrapUncheckedExceptions(true);
            config.setFallbackOnNullLoopVariable(false);

            // Configure object wrapper for better Java integration
            config.setObjectWrapper(new DefaultObjectWrapperBuilder(Configuration.VERSION_2_3_32).build());

            // Configure caching
            config.setCacheStorage(new StrongCacheStorage());
            config.setTemplateUpdateDelayMilliseconds(templateConfig.getCacheUpdateDelay());

            // Add custom directives and functions
            addCustomDirectives(config);
            addCustomFunctions(config);

            logger.info("FreeMarker configuration initialized successfully");

        } catch (Exception e) {
            logger.error("Failed to initialize FreeMarker configuration", e);
            throw new RuntimeException("FreeMarker initialization failed", e);
        }

        return config;
    }

    /**
     * Get template for export format
     */
    private Template getTemplate(ExportFormat format, DocGenConfig config) throws IOException, TemplateException {
        String templatePath;

        // Use custom template if specified
        if (config.getCustomTemplates() != null && config.getCustomTemplates().containsKey(format)) {
            templatePath = config.getCustomTemplates().get(format);
        } else {
            templatePath = DEFAULT_TEMPLATES.get(format);
        }

        if (templatePath == null) {
            throw new TemplateException("No template available for format: " + format.getDisplayName(), null, null);
        }

        // Check cache first
        Template cached = templateCache.get(templatePath);
        if (cached != null && !templateConfig.isHotReload()) {
            return cached;
        }

        // Load template
        Template template = freemarkerConfig.getTemplate(templatePath);

        // Cache if not in hot reload mode
        if (!templateConfig.isHotReload()) {
            templateCache.put(templatePath, template);
        }

        return template;
    }

    /**
     * Prepare comprehensive data model for template processing
     */
    private Map<String, Object> prepareDataModel(ProjectInfo projectInfo, DocGenConfig config,
                                                 AIEnhancementService.AIEnhancementResult aiResult) {

        Map<String, Object> dataModel = new HashMap<>();

        // Core project data
        dataModel.put("project", projectInfo);
        dataModel.put("config", config);
        dataModel.put("timestamp", LocalDateTime.now());
        dataModel.put("generatedBy", "DocGenCLI v3.0.0");

        // AI enhancement results
        if (aiResult != null) {
            dataModel.put("aiResult", aiResult);
            dataModel.put("hasAiEnhancements", true);
        } else {
            dataModel.put("hasAiEnhancements", false);
        }

        // Categorized data for easy template access
        dataModel.put("controllers", projectInfo.getControllers());
        dataModel.put("services", projectInfo.getServices());
        dataModel.put("repositories", projectInfo.getRepositories());
        dataModel.put("entities", projectInfo.getEntities());
        dataModel.put("configurations", projectInfo.getConfigurations());
        dataModel.put("endpoints", projectInfo.getEndpoints());

        // Statistics and metrics
        dataModel.put("totalClasses", projectInfo.getTotalClassCount());
        dataModel.put("totalMethods", projectInfo.getTotalMethods());
        dataModel.put("totalEndpoints", projectInfo.getTotalEndpoints());
        dataModel.put("packageCount", projectInfo.getPackages().size());

        // Groupings for template convenience
        dataModel.put("classesByPackage", groupClassesByPackage(projectInfo.getAllClasses()));
        dataModel.put("endpointsByController", groupEndpointsByController(projectInfo.getEndpoints()));
        dataModel.put("methodsByClass", groupMethodsByClass(projectInfo.getAllClasses()));

        // Utility functions
        dataModel.put("utils", new TemplateUtilities());
        dataModel.put("formatter", new ContentFormatter());
        dataModel.put("helper", new DocumentationHelper());

        return dataModel;
    }

    /**
     * Add format-specific data to model
     */
    private void addFormatSpecificData(Map<String, Object> dataModel, ExportFormat format, DocGenConfig config) {
        switch (format) {
            case MARKDOWN -> addMarkdownSpecificData(dataModel, config);
            case HTML -> addHtmlSpecificData(dataModel, config);
            case OPENAPI -> addOpenApiSpecificData(dataModel, config);
            case PDF -> addPdfSpecificData(dataModel, config);
            case CONFLUENCE -> addConfluenceSpecificData(dataModel, config);
        }
    }

    /**
     * Configure FreeMarker environment
     */
    private void configureEnvironment(Environment env, DocGenConfig config) {
        // Set custom number and date formats
        env.setNumberFormat("#,##0.##");
        env.setDateFormat("yyyy-MM-dd");
        env.setTimeFormat("HH:mm:ss");
        env.setDateTimeFormat("yyyy-MM-dd HH:mm:ss");

        // Configure Boolean format
        env.setBooleanFormat("true,false");

        // Set locale if specified
        if (config.getLocale() != null) {
            env.setLocale(config.getLocale());
        }

        // Enable auto-escaping for HTML format
        if (config.getFormats().contains(ExportFormat.HTML)) {
            env.setAutoEscapingPolicy(Environment.ENABLE_IF_SUPPORTED_AUTO_ESCAPING_POLICY);
        }
    }

    /**
     * Post-process template output
     */
    private String postProcessTemplate(String content, ExportFormat format, DocGenConfig config) {
        String processed = content;

        // Remove excessive whitespace
        if (config.isMinimizeOutput()) {
            processed = minimizeContent(processed, format);
        }

        // Fix common formatting issues
        processed = fixCommonIssues(processed, format);

        // Apply format-specific post-processing
        processed = applyFormatSpecificPostProcessing(processed, format, config);

        return processed;
    }

    /**
     * Load custom template from path
     */
    private Template loadCustomTemplate(String templatePath) throws IOException {
        Path templateFile = Paths.get(templatePath);

        if (!Files.exists(templateFile)) {
            throw new IOException("Template file not found: " + templatePath);
        }

        // Read template content
        String templateContent = Files.readString(templateFile, StandardCharsets.UTF_8);

        // Create template from string
        return new Template(templateFile.getFileName().toString(), templateContent, freemarkerConfig);
    }

    /**
     * Enhance data model with utility functions
     */
    private Map<String, Object> enhanceDataModel(Map<String, Object> dataModel, DocGenConfig config) {
        Map<String, Object> enhanced = new HashMap<>(dataModel);

        // Add utility objects
        enhanced.put("utils", new TemplateUtilities());
        enhanced.put("formatter", new ContentFormatter());
        enhanced.put("helper", new DocumentationHelper());
        enhanced.put("config", config);
        enhanced.put("timestamp", LocalDateTime.now());

        return enhanced;
    }

    // === TEMPLATE VALIDATION METHODS ===

    /**
     * Validate template structure for format
     */
    private void validateTemplateStructure(Template template, ExportFormat format,
                                           List<String> errors, List<String> warnings) {

        // Check for required sections based on format
        String templateSource = template.getSource();

        switch (format) {
            case MARKDOWN -> validateMarkdownTemplate(templateSource, errors, warnings);
            case HTML -> validateHtmlTemplate(templateSource, errors, warnings);
            case OPENAPI -> validateOpenApiTemplate(templateSource, errors, warnings);
            case PDF -> validatePdfTemplate(templateSource, errors, warnings);
        }
    }

    /**
     * Test template with sample data
     */
    private void testTemplateWithSampleData(Template template, ExportFormat format,
                                            List<String> errors, List<String> warnings) {
        try {
            // Create minimal sample data
            Map<String, Object> sampleData = createSampleDataModel();

            // Process template
            StringWriter output = new StringWriter();
            Environment env = template.createProcessingEnvironment(sampleData, output);
            env.process();

            // Validate output
            String result = output.toString();
            if (result.trim().isEmpty()) {
                warnings.add("Template produces empty output with sample data");
            }

            // Format-specific validation
            validateTemplateOutput(result, format, errors, warnings);

        } catch (Exception e) {
            errors.add("Template processing failed with sample data: " + e.getMessage());
        }
    }

    // === FORMAT-SPECIFIC DATA METHODS ===

    private void addMarkdownSpecificData(Map<String, Object> dataModel, DocGenConfig config) {
        dataModel.put("includeTableOfContents", config.isIncludeTableOfContents());
        dataModel.put("includeBackToTop", config.isIncludeBackToTop());
        dataModel.put("markdownFlavor", "github");
        dataModel.put("codeHighlighting", true);
    }

    private void addHtmlSpecificData(Map<String, Object> dataModel, DocGenConfig config) {
        dataModel.put("theme", config.getTheme());
        dataModel.put("includeSyntaxHighlighting", true);
        dataModel.put("includeSearchBox", config.isIncludeSearchBox());
        dataModel.put("responsiveDesign", true);
        dataModel.put("cssFramework", "bootstrap");
    }

    private void addOpenApiSpecificData(Map<String, Object> dataModel, DocGenConfig config) {
        dataModel.put("openApiVersion", "3.0.3");
        dataModel.put("includeExamples", config.isIncludeExamples());
        dataModel.put("includeSchemas", true);
        dataModel.put("serverUrl", config.getServerUrl());
    }

    private void addPdfSpecificData(Map<String, Object> dataModel, DocGenConfig config) {
        dataModel.put("pageFormat", "A4");
        dataModel.put("includePageNumbers", true);
        dataModel.put("includeHeader", true);
        dataModel.put("includeFooter", true);
        dataModel.put("fontSize", "12pt");
    }

    private void addConfluenceSpecificData(Map<String, Object> dataModel, DocGenConfig config) {
        dataModel.put("includeInfoMacros", true);
        dataModel.put("includeCodeMacros", true);
        dataModel.put("includeTableMacros", true);
        dataModel.put("pageTitle", dataModel.get("project") + " Documentation");
    }

    // === GROUPING METHODS ===

    private Map<String, List<ClassInfo>> groupClassesByPackage(List<ClassInfo> classes) {
        return classes.stream()
                .collect(Collectors.groupingBy(ClassInfo::getPackageName));
    }

    private Map<String, List<EndpointInfo>> groupEndpointsByController(List<EndpointInfo> endpoints) {
        return endpoints.stream()
                .collect(Collectors.groupingBy(EndpointInfo::getControllerName));
    }

    private Map<String, List<MethodInfo>> groupMethodsByClass(List<ClassInfo> classes) {
        Map<String, List<MethodInfo>> result = new HashMap<>();
        for (ClassInfo classInfo : classes) {
            result.put(classInfo.getName(), classInfo.getMethods());
        }
        return result;
    }

    // === UTILITY METHODS ===

    private String minimizeContent(String content, ExportFormat format) {
        // Remove excessive whitespace while preserving format structure
        String minimized = content.replaceAll("\\n\\s*\\n\\s*\\n", "\n\n"); // Multiple blank lines to double
        minimized = minimized.replaceAll("[ \\t]+\\n", "\n"); // Trailing whitespace

        // Format-specific minimization
        if (format == ExportFormat.HTML) {
            minimized = minimized.replaceAll(">\\s+<", "><"); // Between tags
        }

        return minimized.trim();
    }

    private String fixCommonIssues(String content, ExportFormat format) {
        String fixed = content;

        // Fix common markdown issues
        if (format == ExportFormat.MARKDOWN) {
            fixed = fixed.replaceAll("\\n#{1,6}([^\\s#])", "\n# $1"); // Space after headers
            fixed = fixed.replaceAll("\\*\\*([^*]+)\\*\\*", "**$1**"); // Bold formatting
        }

        // Fix HTML issues
        if (format == ExportFormat.HTML) {
            fixed = fixed.replaceAll("<([^>]+)\\s+>", "<$1>"); // Remove trailing spaces in tags
        }

        return fixed;
    }

    private String applyFormatSpecificPostProcessing(String content, ExportFormat format, DocGenConfig config) {
        return switch (format) {
            case MARKDOWN -> postProcessMarkdown(content, config);
            case HTML -> postProcessHtml(content, config);
            case OPENAPI -> postProcessOpenApi(content, config);
            default -> content;
        };
    }

    private String postProcessMarkdown(String content, DocGenConfig config) {
        String processed = content;

        // Add table of contents if requested
        if (config.isIncludeTableOfContents() && !processed.contains("## Table of Contents")) {
            processed = generateMarkdownToc(processed) + "\n\n" + processed;
        }

        return processed;
    }

    private String postProcessHtml(String content, DocGenConfig config) {
        // Add responsive meta tags if missing
        if (!content.contains("viewport")) {
            content = content.replace("<head>",
                    "<head>\n    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">");
        }

        return content;
    }

    private String postProcessOpenApi(String content, DocGenConfig config) {
        // Validate YAML structure
        String[] lines = content.split("\n");
        StringBuilder processed = new StringBuilder();

        for (String line : lines) {
            // Ensure proper YAML indentation
            if (line.trim().startsWith("-") && !line.startsWith("  -")) {
                processed.append("  ").append(line.trim()).append("\n");
            } else {
                processed.append(line).append("\n");
            }
        }

        return processed.toString();
    }

    private String generateMarkdownToc(String content) {
        StringBuilder toc = new StringBuilder();
        toc.append("## Table of Contents\n\n");

        String[] lines = content.split("\n");
        for (String line : lines) {
            if (line.matches("^#{1,6}\\s+.+")) {
                int level = 0;
                while (level < line.length() && line.charAt(level) == '#') {
                    level++;
                }

                String heading = line.substring(level).trim();
                String anchor = heading.toLowerCase()
                        .replaceAll("[^a-z0-9\\s-]", "")
                        .replaceAll("\\s+", "-");

                toc.append("  ".repeat(Math.max(0, level - 2)))
                        .append("- [").append(heading).append("](#").append(anchor).append(")\n");
            }
        }

        return toc.toString();
    }

    // === TEMPLATE VALIDATION METHODS ===

    private void validateMarkdownTemplate(String templateSource, List<String> errors, List<String> warnings) {
        if (!templateSource.contains("${project.projectName}")) {
            warnings.add("Template does not reference project name");
        }

        if (!templateSource.contains("<#list") && !templateSource.contains("<#if")) {
            warnings.add("Template appears to be static (no dynamic content)");
        }
    }

    private void validateHtmlTemplate(String templateSource, List<String> errors, List<String> warnings) {
        if (!templateSource.contains("<!DOCTYPE html>")) {
            errors.add("HTML template missing DOCTYPE declaration");
        }

        if (!templateSource.contains("<title>")) {
            warnings.add("HTML template missing title element");
        }

        if (!templateSource.contains("${project")) {
            warnings.add("Template does not reference project data");
        }
    }

    private void validateOpenApiTemplate(String templateSource, List<String> errors, List<String> warnings) {
        if (!templateSource.contains("openapi:")) {
            errors.add("OpenAPI template missing version declaration");
        }

        if (!templateSource.contains("info:")) {
            errors.add("OpenAPI template missing info section");
        }

        if (!templateSource.contains("paths:")) {
            warnings.add("OpenAPI template missing paths section");
        }
    }

    private void validatePdfTemplate(String templateSource, List<String> errors, List<String> warnings) {
        if (templateSource.length() > 100000) { // 100KB
            warnings.add("PDF template is very large and may cause performance issues");
        }

        if (templateSource.contains("<script")) {
            warnings.add("PDF template contains JavaScript which will not work in PDF");
        }
    }

    private void validateTemplateOutput(String output, ExportFormat format,
                                        List<String> errors, List<String> warnings) {
        switch (format) {
            case HTML -> {
                if (!output.contains("<html>") && !output.contains("<!DOCTYPE")) {
                    warnings.add("HTML output does not appear to be valid HTML");
                }
            }
            case OPENAPI -> {
                if (!output.contains("openapi:") && !output.contains("swagger:")) {
                    errors.add("OpenAPI output does not contain version declaration");
                }
            }
        }
    }

    private void validateTemplateContent(String content) throws TemplateException {
        if (content == null || content.trim().isEmpty()) {
            throw new TemplateException("Template content cannot be empty", null, null);
        }

        // Basic FreeMarker syntax validation
        try {
            new Template("validation", content, freemarkerConfig);
        } catch (IOException e) {
            throw new TemplateException("Invalid FreeMarker syntax: " + e.getMessage(), e, null);
        }
    }

    // === HELPER METHODS ===

    private Path getCustomTemplatesRoot() {
        return templateConfig.getCustomTemplatesPath() != null ?
                templateConfig.getCustomTemplatesPath() :
                Paths.get(System.getProperty("user.dir"), "templates");
    }

    private Path getCustomTemplatesDirectory(ExportFormat format) {
        return getCustomTemplatesRoot().resolve(format.getName());
    }

    private boolean isTemplateValid(String templatePath) {
        try {
            loadCustomTemplate(templatePath);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private Map<String, Object> createSampleDataModel() {
        Map<String, Object> sampleData = new HashMap<>();

        // Create minimal project info
        ProjectInfo.Builder projectBuilder = ProjectInfo.builder();
        projectBuilder.projectName("SampleProject")
                .version("1.0.0")
                .description("Sample project for template testing")
                .springBootProject(true);

        sampleData.put("project", projectBuilder.build());
        sampleData.put("timestamp", LocalDateTime.now());
        sampleData.put("generatedBy", "DocGenCLI v3.0.0");
        sampleData.put("hasAiEnhancements", false);

        return sampleData;
    }

    private Map<String, String> getAvailableVariables() {
        Map<String, String> variables = new HashMap<>();
        variables.put("project", "ProjectInfo - Main project information");
        variables.put("config", "DocGenConfig - Configuration settings");
        variables.put("controllers", "List<ClassInfo> - Controller classes");
        variables.put("services", "List<ClassInfo> - Service classes");
        variables.put("repositories", "List<ClassInfo> - Repository classes");
        variables.put("entities", "List<ClassInfo> - Entity classes");
        variables.put("endpoints", "List<EndpointInfo> - REST endpoints");
        variables.put("timestamp", "LocalDateTime - Generation timestamp");
        variables.put("generatedBy", "String - Generator name and version");
        variables.put("aiResult", "AIEnhancementResult - AI enhancement results (if enabled)");
        return variables;
    }

    private Map<String, String> getAvailableFunctions() {
        Map<String, String> functions = new HashMap<>();
        functions.put("utils.capitalize(string)", "Capitalize first letter");
        functions.put("utils.pluralize(word)", "Convert to plural form");
        functions.put("utils.camelToWords(string)", "Convert camelCase to words");
        functions.put("formatter.formatDate(date)", "Format date for display");
        functions.put("formatter.formatCode(code)", "Format code snippet");
        functions.put("helper.generateAnchor(text)", "Generate HTML anchor ID");
        functions.put("helper.escapeHtml(text)", "Escape HTML entities");
        return functions;
    }

    private Map<String, String> getTemplateExamples(ExportFormat format) {
        Map<String, String> examples = new HashMap<>();

        switch (format) {
            case MARKDOWN -> {
                examples.put("Basic Project Info", "# ${project.projectName}\n\n${project.description}");
                examples.put("Class List", "<#list controllers as controller>\n- ${controller.name}\n</#list>");
                examples.put("Conditional Content", "<#if hasAiEnhancements>\n## AI Enhancements\n</#if>");
            }
            case HTML -> {
                examples.put("Basic Structure", "<!DOCTYPE html>\n<html>\n<head><title>${project.projectName}</title></head>");
                examples.put("Navigation", "<nav><ul><#list controllers as ctrl><li>${ctrl.name}</li></#list></ul></nav>");
            }
        }

        return examples;
    }

    // === CUSTOM DIRECTIVES AND FUNCTIONS ===

    /**
     * Add custom FreeMarker directives
     */
    private void addCustomDirectives(Configuration config) {
        // Add code formatting directive
        config.setSharedVariable("formatCode", new CodeFormattingDirective());

        // Add table generation directive
        config.setSharedVariable("generateTable", new TableGenerationDirective());

        // Add diagram embedding directive
        config.setSharedVariable("embedDiagram", new DiagramEmbeddingDirective());
    }

    /**
     * Add custom FreeMarker functions
     */
    private void addCustomFunctions(Configuration config) {
        // Add string utilities
        config.setSharedVariable("stringUtils", new StringUtilityMethods());

        // Add date formatting
        config.setSharedVariable("dateUtils", new DateUtilityMethods());

        // Add collection utilities
        config.setSharedVariable("collectionUtils", new CollectionUtilityMethods());
    }

    // === UTILITY CLASSES ===

    /**
     * Template utility functions
     */
    public static class TemplateUtilities {
        public String capitalize(String str) {
            if (str == null || str.isEmpty()) return str;
            return str.substring(0, 1).toUpperCase() + str.substring(1);
        }

        public String camelToWords(String camelCase) {
            if (camelCase == null) return "";
            return camelCase.replaceAll("([a-z])([A-Z])", "$1 $2");
        }

        public String pluralize(String word) {
            if (word == null || word.isEmpty()) return word;
            if (word.endsWith("y")) return word.substring(0, word.length() - 1) + "ies";
            if (word.endsWith("s") || word.endsWith("x") || word.endsWith("ch") || word.endsWith("sh")) {
                return word + "es";
            }
            return word + "s";
        }

        public String generateSlug(String text) {
            if (text == null) return "";
            return text.toLowerCase()
                    .replaceAll("[^a-z0-9\\s-]", "")
                    .replaceAll("\\s+", "-")
                    .replaceAll("-+", "-")
                    .replaceAll("^-|-$", "");
        }
    }

    /**
     * Content formatting utilities
     */
    public static class ContentFormatter {
        private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("MMMM d, yyyy");
        private final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("h:mm a");

        public String formatDate(LocalDateTime dateTime) {
            return dateTime != null ? dateTime.format(dateFormatter) : "";
        }

        public String formatTime(LocalDateTime dateTime) {
            return dateTime != null ? dateTime.format(timeFormatter) : "";
        }

        public String formatCode(String code, String language) {
            if (code == null) return "";
            return "```" + (language != null ? language : "") + "\n" + code + "\n```";
        }

        public String escapeMarkdown(String text) {
            if (text == null) return "";
            return text.replaceAll("([*_`\\[\\]()#+-.])", "\\\\$1");
        }

        public String limitLength(String text, int maxLength) {
            if (text == null || text.length() <= maxLength) return text;
            return text.substring(0, maxLength - 3) + "...";
        }
    }

    /**
     * Documentation-specific helper functions
     */
    public static class DocumentationHelper {
        public String generateAnchor(String text) {
            if (text == null) return "";
            return text.toLowerCase()
                    .replaceAll("[^a-z0-9\\s-]", "")
                    .replaceAll("\\s+", "-")
                    .replaceAll("-+", "-")
                    .replaceAll("^-|-$", "");
        }

        public String escapeHtml(String text) {
            if (text == null) return "";
            return text.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;")
                    .replace("'", "&#x27;");
        }

        public String generateBreadcrumb(String... parts) {
            return String.join(" > ", parts);
        }

        public boolean hasContent(Object obj) {
            if (obj == null) return false;
            if (obj instanceof String) return !((String) obj).trim().isEmpty();
            if (obj instanceof Collection) return !((Collection<?>) obj).isEmpty();
            if (obj instanceof Map) return !((Map<?, ?>) obj).isEmpty();
            return true;
        }
    }

    // === CUSTOM DIRECTIVES (Simplified implementations) ===

    private static class CodeFormattingDirective implements TemplateDirectiveModel {
        @Override
        public void execute(Environment env, Map params, TemplateModel[] loopVars, TemplateDirectiveBody body)
                throws TemplateException, IOException {
            // Implementation for code formatting directive
            if (body != null) {
                StringWriter sw = new StringWriter();
                body.render(sw);
                String code = sw.toString();

                String language = params.get("lang") != null ? params.get("lang").toString() : "";
                env.getOut().write("```" + language + "\n" + code + "\n```");
            }
        }
    }

    private static class TableGenerationDirective implements TemplateDirectiveModel {
        @Override
        public void execute(Environment env, Map params, TemplateModel[] loopVars, TemplateDirectiveBody body)
                throws TemplateException, IOException {
            // Implementation for table generation directive
            env.getOut().write("<!-- Table generation directive -->");
        }
    }

    private static class DiagramEmbeddingDirective implements TemplateDirectiveModel {
        @Override
        public void execute(Environment env, Map params, TemplateModel[] loopVars, TemplateDirectiveBody body)
                throws TemplateException, IOException {
            // Implementation for diagram embedding directive
            String diagramPath = params.get("path") != null ? params.get("path").toString() : "";
            env.getOut().write("![Diagram](" + diagramPath + ")");
        }
    }

    // === METHOD IMPLEMENTATIONS FOR UTILITY CLASSES ===

    private static class StringUtilityMethods implements TemplateMethodModelEx {
        @Override
        public Object exec(List arguments) throws TemplateModelException {
            // Implementation for string utility methods
            return new TemplateUtilities();
        }
    }

    private static class DateUtilityMethods implements TemplateMethodModelEx {
        @Override
        public Object exec(List arguments) throws TemplateModelException {
            // Implementation for date utility methods
            return new ContentFormatter();
        }
    }

    private static class CollectionUtilityMethods implements TemplateMethodModelEx {
        @Override
        public Object exec(List arguments) throws TemplateModelException {
            // Implementation for collection utility methods
            return Collections.emptyMap();
        }
    }

    // === RESULT CLASSES ===

    public static class TemplateValidationResult {
        private final boolean valid;
        private final int errorCount;
        private final int warningCount;
        private final List<String> errors;
        private final List<String> warnings;

        public TemplateValidationResult(boolean valid, int errorCount, int warningCount,
                                        List<String> errors, List<String> warnings) {
            this.valid = valid;
            this.errorCount = errorCount;
            this.warningCount = warningCount;
            this.errors = List.copyOf(errors);
            this.warnings = List.copyOf(warnings);
        }

        public boolean isValid() { return valid; }
        public int getErrorCount() { return errorCount; }
        public int getWarningCount() { return warningCount; }
        public List<String> getErrors() { return errors; }
        public List<String> getWarnings() { return warnings; }
    }

    public static class TemplateInfo {
        private final String name;
        private final String path;
        private final String description;
        private final TemplateType type;
        private final boolean valid;

        public TemplateInfo(String name, String path, String description, TemplateType type, boolean valid) {
            this.name = name;
            this.path = path;
            this.description = description;
            this.type = type;
            this.valid = valid;
        }

        public String getName() { return name; }
        public String getPath() { return path; }
        public String getDescription() { return description; }
        public TemplateType getType() { return type; }
        public boolean isValid() { return valid; }
    }

    public enum TemplateType {
        BUILT_IN, CUSTOM, THEME
    }

    /**
     * Cleanup resources
     */
    public void shutdown() {
        logger.info("Shutting down TemplateService...");
        executorService.shutdown();

        try {
            if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }

        // Clear template cache
        templateCache.clear();
    }
}

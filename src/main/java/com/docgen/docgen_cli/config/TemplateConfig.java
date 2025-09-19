package com.docgen.docgen_cli.config;



import com.docgen.docgen_cli.modals.ExportFormat;


import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Comprehensive template configuration for DocGenCLI FreeMarker template processing.
 * This specialized configuration class manages all aspects of template processing including:
 * - FreeMarker engine configuration and optimization
 * - Built-in template library management
 * - Custom template development and deployment
 * - Template fragment system and composition
 * - Multi-format template processing
 * - Template caching and performance optimization
 * - Hot-reloading for development workflows
 * - Template validation and error handling
 * - Global variables and utility functions
 * - Template inheritance and extension
 *
 * Features:
 * - Advanced FreeMarker 2.3.32+ integration
 * - Built-in templates for all export formats
 * - Custom template authoring with validation
 * - Fragment-based template composition
 * - Hot-reload development support
 * - Template performance monitoring
 * - Multi-loader template resolution
 * - Comprehensive error handling and debugging
 * - Template versioning and migration
 * - Integration with theme systems
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
@Configuration
@ConfigurationProperties(prefix = "docgen.template")
@Validated
public class TemplateConfig {

    // === CORE TEMPLATE SETTINGS ===

    private boolean enabled = true;
    private String templateEngine = "freemarker";
    private String templateVersion = "2.3.32";

    @NotNull(message = "Built-in templates path cannot be null")
    private Path builtInTemplatesPath = Paths.get("classpath:/templates");

    @NotNull(message = "Custom templates path cannot be null")
    private Path customTemplatesPath = Paths.get("templates");

    private boolean enableCustomTemplates = true;
    private boolean enableBuiltInTemplates = true;
    private boolean preferCustomOverBuiltIn = true;

    // === FREEMARKER ENGINE CONFIGURATION ===

    @Valid
    private FreemarkerConfig freemarker = new FreemarkerConfig();

    public static class FreemarkerConfig {
        @NotBlank(message = "FreeMarker version cannot be blank")
        private String version = "2.3.32";

        @NotBlank(message = "Default encoding cannot be blank")
        private String defaultEncoding = "UTF-8";

        @NotBlank(message = "Output encoding cannot be blank")
        private String outputEncoding = "UTF-8";

        @NotBlank(message = "Locale cannot be blank")
        private String locale = "en_US";

        @NotBlank(message = "Time zone cannot be blank")
        private String timeZone = "UTC";

        // Template processing settings
        private boolean whitespaceStripping = true;
        private boolean tagSyntax = true; // <#if> vs [#if]
        private boolean squareBracketTagSyntax = false;
        private boolean autoImportCommonMacros = true;
        private boolean autoIncludeCommonIncludes = true;

        // Number and date formatting
        private String numberFormat = "0.##";
        private String dateFormat = "yyyy-MM-dd";
        private String timeFormat = "HH:mm:ss";
        private String dateTimeFormat = "yyyy-MM-dd HH:mm:ss";

        // Boolean formatting
        private String booleanFormat = "true,false";

        // Error handling
        @NotBlank(message = "Template exception handler cannot be blank")
        private String templateExceptionHandler = "RETHROW"; // RETHROW, DEBUG, IGNORE

        private boolean logTemplateExceptions = true;
        private boolean attemptExceptionReporter = true;
        private boolean fallbackOnNullLoopVariable = false;

        // Performance settings
        private boolean enableCaching = true;

        @Min(value = 0, message = "Cache update delay cannot be negative")
        @Max(value = 300000, message = "Cache update delay cannot exceed 5 minutes")
        private long cacheUpdateDelayMs = 5000;

        @Min(value = 1, message = "Cache size must be at least 1")
        @Max(value = 10000, message = "Cache size cannot exceed 10000")
        private int cacheSize = 1000;

        private String cacheStorage = "STRONG"; // STRONG, SOFT, WEAK

        // Template loading
        private boolean enableMultipleLoaders = true;
        private List<String> templateLoaderPaths = Arrays.asList(
                "classpath:/templates/",
                "file:templates/",
                "file:custom-templates/"
        );

        // Security settings
        private boolean restrictTemplateAccess = true;
        private List<String> allowedTemplatePaths = Arrays.asList(
                "/templates/",
                "/custom-templates/",
                "/user-templates/"
        );

        private List<String> forbiddenTemplatePaths = Arrays.asList(
                "/system/",
                "/config/",
                "/WEB-INF/",
                "/.."
        );

        // Getters and setters
        public String getVersion() { return version; }
        public void setVersion(String version) { this.version = version; }

        public String getDefaultEncoding() { return defaultEncoding; }
        public void setDefaultEncoding(String defaultEncoding) { this.defaultEncoding = defaultEncoding; }

        public String getOutputEncoding() { return outputEncoding; }
        public void setOutputEncoding(String outputEncoding) { this.outputEncoding = outputEncoding; }

        public String getLocale() { return locale; }
        public void setLocale(String locale) { this.locale = locale; }

        public String getTimeZone() { return timeZone; }
        public void setTimeZone(String timeZone) { this.timeZone = timeZone; }

        public boolean isWhitespaceStripping() { return whitespaceStripping; }
        public void setWhitespaceStripping(boolean whitespaceStripping) { this.whitespaceStripping = whitespaceStripping; }

        public boolean isTagSyntax() { return tagSyntax; }
        public void setTagSyntax(boolean tagSyntax) { this.tagSyntax = tagSyntax; }

        public boolean isSquareBracketTagSyntax() { return squareBracketTagSyntax; }
        public void setSquareBracketTagSyntax(boolean squareBracketTagSyntax) { this.squareBracketTagSyntax = squareBracketTagSyntax; }

        public boolean isAutoImportCommonMacros() { return autoImportCommonMacros; }
        public void setAutoImportCommonMacros(boolean autoImportCommonMacros) { this.autoImportCommonMacros = autoImportCommonMacros; }

        public boolean isAutoIncludeCommonIncludes() { return autoIncludeCommonIncludes; }
        public void setAutoIncludeCommonIncludes(boolean autoIncludeCommonIncludes) { this.autoIncludeCommonIncludes = autoIncludeCommonIncludes; }

        public String getNumberFormat() { return numberFormat; }
        public void setNumberFormat(String numberFormat) { this.numberFormat = numberFormat; }

        public String getDateFormat() { return dateFormat; }
        public void setDateFormat(String dateFormat) { this.dateFormat = dateFormat; }

        public String getTimeFormat() { return timeFormat; }
        public void setTimeFormat(String timeFormat) { this.timeFormat = timeFormat; }

        public String getDateTimeFormat() { return dateTimeFormat; }
        public void setDateTimeFormat(String dateTimeFormat) { this.dateTimeFormat = dateTimeFormat; }

        public String getBooleanFormat() { return booleanFormat; }
        public void setBooleanFormat(String booleanFormat) { this.booleanFormat = booleanFormat; }

        public String getTemplateExceptionHandler() { return templateExceptionHandler; }
        public void setTemplateExceptionHandler(String templateExceptionHandler) { this.templateExceptionHandler = templateExceptionHandler; }

        public boolean isLogTemplateExceptions() { return logTemplateExceptions; }
        public void setLogTemplateExceptions(boolean logTemplateExceptions) { this.logTemplateExceptions = logTemplateExceptions; }

        public boolean isAttemptExceptionReporter() { return attemptExceptionReporter; }
        public void setAttemptExceptionReporter(boolean attemptExceptionReporter) { this.attemptExceptionReporter = attemptExceptionReporter; }

        public boolean isFallbackOnNullLoopVariable() { return fallbackOnNullLoopVariable; }
        public void setFallbackOnNullLoopVariable(boolean fallbackOnNullLoopVariable) { this.fallbackOnNullLoopVariable = fallbackOnNullLoopVariable; }

        public boolean isEnableCaching() { return enableCaching; }
        public void setEnableCaching(boolean enableCaching) { this.enableCaching = enableCaching; }

        public long getCacheUpdateDelayMs() { return cacheUpdateDelayMs; }
        public void setCacheUpdateDelayMs(long cacheUpdateDelayMs) { this.cacheUpdateDelayMs = cacheUpdateDelayMs; }

        public int getCacheSize() { return cacheSize; }
        public void setCacheSize(int cacheSize) { this.cacheSize = cacheSize; }

        public String getCacheStorage() { return cacheStorage; }
        public void setCacheStorage(String cacheStorage) { this.cacheStorage = cacheStorage; }

        public boolean isEnableMultipleLoaders() { return enableMultipleLoaders; }
        public void setEnableMultipleLoaders(boolean enableMultipleLoaders) { this.enableMultipleLoaders = enableMultipleLoaders; }

        public List<String> getTemplateLoaderPaths() { return templateLoaderPaths; }
        public void setTemplateLoaderPaths(List<String> templateLoaderPaths) { this.templateLoaderPaths = templateLoaderPaths; }

        public boolean isRestrictTemplateAccess() { return restrictTemplateAccess; }
        public void setRestrictTemplateAccess(boolean restrictTemplateAccess) { this.restrictTemplateAccess = restrictTemplateAccess; }

        public List<String> getAllowedTemplatePaths() { return allowedTemplatePaths; }
        public void setAllowedTemplatePaths(List<String> allowedTemplatePaths) { this.allowedTemplatePaths = allowedTemplatePaths; }

        public List<String> getForbiddenTemplatePaths() { return forbiddenTemplatePaths; }
        public void setForbiddenTemplatePaths(List<String> forbiddenTemplatePaths) { this.forbiddenTemplatePaths = forbiddenTemplatePaths; }
    }

    // === TEMPLATE LIBRARY CONFIGURATION ===

    @Valid
    private TemplateLibraryConfig library = new TemplateLibraryConfig();

    public static class TemplateLibraryConfig {
        // Built-in template mappings
        private Map<ExportFormat, String> builtInTemplates = new HashMap<>(Map.of(
                ExportFormat.MARKDOWN, "markdown/main.ftl",
                ExportFormat.HTML, "html/index.ftl",
                ExportFormat.PDF, "pdf/document.ftl",
                ExportFormat.OPENAPI, "openapi/specification.ftl",
                ExportFormat.JSON, "json/schema.ftl",
                ExportFormat.CONFLUENCE, "confluence/page.ftl",
                ExportFormat.ASCIIDOC, "asciidoc/document.ftl"
        ));

        // Custom template mappings
        private Map<ExportFormat, String> customTemplates = new HashMap<>();

        // Template fragments
        private Map<String, String> templateFragments = new HashMap<>(Map.of(
                "class_summary", "fragments/class_summary.ftl",
                "method_details", "fragments/method_details.ftl",
                "api_endpoints", "fragments/api_endpoints.ftl",
                "architecture_overview", "fragments/architecture_overview.ftl",
                "quality_metrics", "fragments/quality_metrics.ftl",
                "table_of_contents", "fragments/table_of_contents.ftl",
                "footer", "fragments/footer.ftl",
                "header", "fragments/header.ftl",
                "navigation", "fragments/navigation.ftl",
                "sidebar", "fragments/sidebar.ftl"
        ));

        // Template layouts (for template inheritance)
        private Map<String, String> templateLayouts = new HashMap<>(Map.of(
                "base", "layouts/base.ftl",
                "document", "layouts/document.ftl",
                "api", "layouts/api.ftl",
                "report", "layouts/report.ftl",
                "dashboard", "layouts/dashboard.ftl"
        ));

        // Macro libraries
        private Map<String, String> macroLibraries = new HashMap<>(Map.of(
                "common", "macros/common.ftl",
                "formatting", "macros/formatting.ftl",
                "html", "macros/html.ftl",
                "markdown", "macros/markdown.ftl",
                "utilities", "macros/utilities.ftl"
        ));

        // Template includes (auto-imported)
        private List<String> autoIncludes = Arrays.asList(
                "macros/common.ftl",
                "macros/formatting.ftl"
        );

        // Template imports (namespace-based)
        private Map<String, String> autoImports = new HashMap<>(Map.of(
                "h", "macros/html.ftl",
                "m", "macros/markdown.ftl",
                "u", "macros/utilities.ftl",
                "f", "macros/formatting.ftl"
        ));

        // Getters and setters
        public Map<ExportFormat, String> getBuiltInTemplates() { return builtInTemplates; }
        public void setBuiltInTemplates(Map<ExportFormat, String> builtInTemplates) { this.builtInTemplates = builtInTemplates; }

        public Map<ExportFormat, String> getCustomTemplates() { return customTemplates; }
        public void setCustomTemplates(Map<ExportFormat, String> customTemplates) { this.customTemplates = customTemplates; }

        public Map<String, String> getTemplateFragments() { return templateFragments; }
        public void setTemplateFragments(Map<String, String> templateFragments) { this.templateFragments = templateFragments; }

        public Map<String, String> getTemplateLayouts() { return templateLayouts; }
        public void setTemplateLayouts(Map<String, String> templateLayouts) { this.templateLayouts = templateLayouts; }

        public Map<String, String> getMacroLibraries() { return macroLibraries; }
        public void setMacroLibraries(Map<String, String> macroLibraries) { this.macroLibraries = macroLibraries; }

        public List<String> getAutoIncludes() { return autoIncludes; }
        public void setAutoIncludes(List<String> autoIncludes) { this.autoIncludes = autoIncludes; }

        public Map<String, String> getAutoImports() { return autoImports; }
        public void setAutoImports(Map<String, String> autoImports) { this.autoImports = autoImports; }
    }

    // === DEVELOPMENT CONFIGURATION ===

    @Valid
    private DevelopmentConfig development = new DevelopmentConfig();

    public static class DevelopmentConfig {
        private boolean enableHotReload = false;
        private boolean enableTemplateDebugging = false;
        private boolean enableDetailedErrorMessages = true;
        private boolean enableTemplateProfiler = false;

        @Min(value = 100, message = "Hot reload check interval must be at least 100ms")
        @Max(value = 10000, message = "Hot reload check interval cannot exceed 10 seconds")
        private long hotReloadCheckIntervalMs = 1000;

        private boolean enableTemplateEditor = false;
        private String templateEditorPath = "/template-editor";

        // Template validation during development
        private boolean enableLiveValidation = true;
        private boolean enableSyntaxHighlighting = true;
        private boolean enableAutoCompletion = true;

        // Development helpers
        private boolean enableTemplateComments = true;
        private boolean enablePerformanceMetrics = true;
        private boolean enableDataModelInspection = false;

        @Min(value = 1, message = "Max template depth must be at least 1")
        @Max(value = 50, message = "Max template depth cannot exceed 50")
        private int maxTemplateIncludeDepth = 20;

        // Template backup and versioning
        private boolean enableAutoBackup = true;
        private String backupDirectory = "template-backups";

        @Min(value = 1, message = "Max backups must be at least 1")
        @Max(value = 100, message = "Max backups cannot exceed 100")
        private int maxBackupsToKeep = 10;

        // Getters and setters
        public boolean isEnableHotReload() { return enableHotReload; }
        public void setEnableHotReload(boolean enableHotReload) { this.enableHotReload = enableHotReload; }

        public boolean isEnableTemplateDebugging() { return enableTemplateDebugging; }
        public void setEnableTemplateDebugging(boolean enableTemplateDebugging) { this.enableTemplateDebugging = enableTemplateDebugging; }

        public boolean isEnableDetailedErrorMessages() { return enableDetailedErrorMessages; }
        public void setEnableDetailedErrorMessages(boolean enableDetailedErrorMessages) { this.enableDetailedErrorMessages = enableDetailedErrorMessages; }

        public boolean isEnableTemplateProfiler() { return enableTemplateProfiler; }
        public void setEnableTemplateProfiler(boolean enableTemplateProfiler) { this.enableTemplateProfiler = enableTemplateProfiler; }

        public long getHotReloadCheckIntervalMs() { return hotReloadCheckIntervalMs; }
        public void setHotReloadCheckIntervalMs(long hotReloadCheckIntervalMs) { this.hotReloadCheckIntervalMs = hotReloadCheckIntervalMs; }

        public boolean isEnableTemplateEditor() { return enableTemplateEditor; }
        public void setEnableTemplateEditor(boolean enableTemplateEditor) { this.enableTemplateEditor = enableTemplateEditor; }

        public String getTemplateEditorPath() { return templateEditorPath; }
        public void setTemplateEditorPath(String templateEditorPath) { this.templateEditorPath = templateEditorPath; }

        public boolean isEnableLiveValidation() { return enableLiveValidation; }
        public void setEnableLiveValidation(boolean enableLiveValidation) { this.enableLiveValidation = enableLiveValidation; }

        public boolean isEnableSyntaxHighlighting() { return enableSyntaxHighlighting; }
        public void setEnableSyntaxHighlighting(boolean enableSyntaxHighlighting) { this.enableSyntaxHighlighting = enableSyntaxHighlighting; }

        public boolean isEnableAutoCompletion() { return enableAutoCompletion; }
        public void setEnableAutoCompletion(boolean enableAutoCompletion) { this.enableAutoCompletion = enableAutoCompletion; }

        public boolean isEnableTemplateComments() { return enableTemplateComments; }
        public void setEnableTemplateComments(boolean enableTemplateComments) { this.enableTemplateComments = enableTemplateComments; }

        public boolean isEnablePerformanceMetrics() { return enablePerformanceMetrics; }
        public void setEnablePerformanceMetrics(boolean enablePerformanceMetrics) { this.enablePerformanceMetrics = enablePerformanceMetrics; }

        public boolean isEnableDataModelInspection() { return enableDataModelInspection; }
        public void setEnableDataModelInspection(boolean enableDataModelInspection) { this.enableDataModelInspection = enableDataModelInspection; }

        public int getMaxTemplateIncludeDepth() { return maxTemplateIncludeDepth; }
        public void setMaxTemplateIncludeDepth(int maxTemplateIncludeDepth) { this.maxTemplateIncludeDepth = maxTemplateIncludeDepth; }

        public boolean isEnableAutoBackup() { return enableAutoBackup; }
        public void setEnableAutoBackup(boolean enableAutoBackup) { this.enableAutoBackup = enableAutoBackup; }

        public String getBackupDirectory() { return backupDirectory; }
        public void setBackupDirectory(String backupDirectory) { this.backupDirectory = backupDirectory; }

        public int getMaxBackupsToKeep() { return maxBackupsToKeep; }
        public void setMaxBackupsToKeep(int maxBackupsToKeep) { this.maxBackupsToKeep = maxBackupsToKeep; }
    }

    // === GLOBAL VARIABLES AND UTILITIES ===

    @Valid
    private GlobalConfig globals = new GlobalConfig();

    public static class GlobalConfig {
        // Global variables available to all templates
        private Map<String, Object> globalVariables = new HashMap<>(Map.of(
                "docgen_version", "3.0.0",
                "generation_timestamp", "${.now}",
                "template_engine", "FreeMarker",
                "current_year", "${.now?string('yyyy')}"
        ));

        // Utility classes available in templates
        private Map<String, String> utilityClasses = new HashMap<>(Map.of(
                "StringUtils", "com.docgencli.template.utils.StringUtils",
                "DateUtils", "com.docgencli.template.utils.DateUtils",
                "FileUtils", "com.docgencli.template.utils.FileUtils",
                "JsonUtils", "com.docgencli.template.utils.JsonUtils",
                "MarkdownUtils", "com.docgencli.template.utils.MarkdownUtils",
                "HtmlUtils", "com.docgencli.template.utils.HtmlUtils"
        ));

        // Custom functions available in templates
        private Map<String, String> customFunctions = new HashMap<>(Map.of(
                "formatCode", "formatCodeBlock",
                "generateId", "generateUniqueId",
                "slugify", "convertToSlug",
                "capitalize", "capitalizeFirstLetter",
                "pluralize", "pluralizeWord",
                "truncate", "truncateText"
        ));

        // Built-in directives
        private Map<String, String> customDirectives = new HashMap<>(Map.of(
                "code", "com.docgencli.template.directives.CodeDirective",
                "diagram", "com.docgencli.template.directives.DiagramDirective",
                "toc", "com.docgencli.template.directives.TableOfContentsDirective",
                "include_fragment", "com.docgencli.template.directives.IncludeFragmentDirective",
                "format_json", "com.docgencli.template.directives.FormatJsonDirective"
        ));

        // Shared data that persists across template processing
        private Map<String, Object> sharedData = new HashMap<>();

        // Template context modifiers
        private boolean enableAutoEscaping = true;
        private String defaultEscapeFormat = "html"; // html, xml, json, javascript, css

        // Getters and setters
        public Map<String, Object> getGlobalVariables() { return globalVariables; }
        public void setGlobalVariables(Map<String, Object> globalVariables) { this.globalVariables = globalVariables; }

        public Map<String, String> getUtilityClasses() { return utilityClasses; }
        public void setUtilityClasses(Map<String, String> utilityClasses) { this.utilityClasses = utilityClasses; }

        public Map<String, String> getCustomFunctions() { return customFunctions; }
        public void setCustomFunctions(Map<String, String> customFunctions) { this.customFunctions = customFunctions; }

        public Map<String, String> getCustomDirectives() { return customDirectives; }
        public void setCustomDirectives(Map<String, String> customDirectives) { this.customDirectives = customDirectives; }

        public Map<String, Object> getSharedData() { return sharedData; }
        public void setSharedData(Map<String, Object> sharedData) { this.sharedData = sharedData; }

        public boolean isEnableAutoEscaping() { return enableAutoEscaping; }
        public void setEnableAutoEscaping(boolean enableAutoEscaping) { this.enableAutoEscaping = enableAutoEscaping; }

        public String getDefaultEscapeFormat() { return defaultEscapeFormat; }
        public void setDefaultEscapeFormat(String defaultEscapeFormat) { this.defaultEscapeFormat = defaultEscapeFormat; }
    }

    // === VALIDATION CONFIGURATION ===

    @Valid
    private ValidationConfig validation = new ValidationConfig();

    public static class ValidationConfig {
        private boolean enableValidation = true;
        private boolean enableSyntaxValidation = true;
        private boolean enableSemanticValidation = true;
        private boolean enablePerformanceValidation = true;
        private boolean enableSecurityValidation = true;

        // Template quality rules
        private List<String> qualityRules = Arrays.asList(
                "no-empty-blocks",
                "consistent-indentation",
                "proper-closing-tags",
                "avoid-deep-nesting",
                "use-meaningful-variable-names",
                "avoid-inline-styles",
                "validate-includes"
        );

        // Performance thresholds
        @Min(value = 10, message = "Max processing time must be at least 10ms")
        @Max(value = 30000, message = "Max processing time cannot exceed 30 seconds")
        private long maxProcessingTimeMs = 5000;

        @Min(value = 1, message = "Max template size must be at least 1KB")
        @Max(value = 10240, message = "Max template size cannot exceed 10MB")
        private int maxTemplateSizeKb = 1024; // 1MB

        @Min(value = 1, message = "Max output size must be at least 1KB")
        @Max(value = 102400, message = "Max output size cannot exceed 100MB")
        private int maxOutputSizeKb = 51200; // 50MB

        // Security validation
        private List<String> forbiddenElements = Arrays.asList(
                "script", "iframe", "object", "embed", "form", "input"
        );

        private List<String> forbiddenAttributes = Arrays.asList(
                "onclick", "onload", "onerror", "onmouseover", "javascript:"
        );

        private List<String> allowedProtocols = Arrays.asList(
                "http", "https", "mailto", "ftp"
        );

        // Template complexity limits
        @Min(value = 1, message = "Max loop iterations must be at least 1")
        @Max(value = 100000, message = "Max loop iterations cannot exceed 100000")
        private int maxLoopIterations = 10000;

        @Min(value = 1, message = "Max recursion depth must be at least 1")
        @Max(value = 100, message = "Max recursion depth cannot exceed 100")
        private int maxRecursionDepth = 20;

        // Validation reporting
        private boolean generateValidationReport = true;
        private String validationReportPath = "template-validation-report.json";

        // Getters and setters
        public boolean isEnableValidation() { return enableValidation; }
        public void setEnableValidation(boolean enableValidation) { this.enableValidation = enableValidation; }

        public boolean isEnableSyntaxValidation() { return enableSyntaxValidation; }
        public void setEnableSyntaxValidation(boolean enableSyntaxValidation) { this.enableSyntaxValidation = enableSyntaxValidation; }

        public boolean isEnableSemanticValidation() { return enableSemanticValidation; }
        public void setEnableSemanticValidation(boolean enableSemanticValidation) { this.enableSemanticValidation = enableSemanticValidation; }

        public boolean isEnablePerformanceValidation() { return enablePerformanceValidation; }
        public void setEnablePerformanceValidation(boolean enablePerformanceValidation) { this.enablePerformanceValidation = enablePerformanceValidation; }

        public boolean isEnableSecurityValidation() { return enableSecurityValidation; }
        public void setEnableSecurityValidation(boolean enableSecurityValidation) { this.enableSecurityValidation = enableSecurityValidation; }

        public List<String> getQualityRules() { return qualityRules; }
        public void setQualityRules(List<String> qualityRules) { this.qualityRules = qualityRules; }

        public long getMaxProcessingTimeMs() { return maxProcessingTimeMs; }
        public void setMaxProcessingTimeMs(long maxProcessingTimeMs) { this.maxProcessingTimeMs = maxProcessingTimeMs; }

        public int getMaxTemplateSizeKb() { return maxTemplateSizeKb; }
        public void setMaxTemplateSizeKb(int maxTemplateSizeKb) { this.maxTemplateSizeKb = maxTemplateSizeKb; }

        public int getMaxOutputSizeKb() { return maxOutputSizeKb; }
        public void setMaxOutputSizeKb(int maxOutputSizeKb) { this.maxOutputSizeKb = maxOutputSizeKb; }

        public List<String> getForbiddenElements() { return forbiddenElements; }
        public void setForbiddenElements(List<String> forbiddenElements) { this.forbiddenElements = forbiddenElements; }

        public List<String> getForbiddenAttributes() { return forbiddenAttributes; }
        public void setForbiddenAttributes(List<String> forbiddenAttributes) { this.forbiddenAttributes = forbiddenAttributes; }

        public List<String> getAllowedProtocols() { return allowedProtocols; }
        public void setAllowedProtocols(List<String> allowedProtocols) { this.allowedProtocols = allowedProtocols; }

        public int getMaxLoopIterations() { return maxLoopIterations; }
        public void setMaxLoopIterations(int maxLoopIterations) { this.maxLoopIterations = maxLoopIterations; }

        public int getMaxRecursionDepth() { return maxRecursionDepth; }
        public void setMaxRecursionDepth(int maxRecursionDepth) { this.maxRecursionDepth = maxRecursionDepth; }

        public boolean isGenerateValidationReport() { return generateValidationReport; }
        public void setGenerateValidationReport(boolean generateValidationReport) { this.generateValidationReport = generateValidationReport; }

        public String getValidationReportPath() { return validationReportPath; }
        public void setValidationReportPath(String validationReportPath) { this.validationReportPath = validationReportPath; }
    }

    // === MAIN CONFIGURATION GETTERS AND SETTERS ===

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public String getTemplateEngine() { return templateEngine; }
    public void setTemplateEngine(String templateEngine) { this.templateEngine = templateEngine; }

    public String getTemplateVersion() { return templateVersion; }
    public void setTemplateVersion(String templateVersion) { this.templateVersion = templateVersion; }

    public Path getBuiltInTemplatesPath() { return builtInTemplatesPath; }
    public void setBuiltInTemplatesPath(Path builtInTemplatesPath) { this.builtInTemplatesPath = builtInTemplatesPath; }

    public Path getCustomTemplatesPath() { return customTemplatesPath; }
    public void setCustomTemplatesPath(Path customTemplatesPath) { this.customTemplatesPath = customTemplatesPath; }

    public boolean isEnableCustomTemplates() { return enableCustomTemplates; }
    public void setEnableCustomTemplates(boolean enableCustomTemplates) { this.enableCustomTemplates = enableCustomTemplates; }

    public boolean isEnableBuiltInTemplates() { return enableBuiltInTemplates; }
    public void setEnableBuiltInTemplates(boolean enableBuiltInTemplates) { this.enableBuiltInTemplates = enableBuiltInTemplates; }

    public boolean isPreferCustomOverBuiltIn() { return preferCustomOverBuiltIn; }
    public void setPreferCustomOverBuiltIn(boolean preferCustomOverBuiltIn) { this.preferCustomOverBuiltIn = preferCustomOverBuiltIn; }

    public FreemarkerConfig getFreemarker() { return freemarker; }
    public void setFreemarker(FreemarkerConfig freemarker) { this.freemarker = freemarker; }

    public TemplateLibraryConfig getLibrary() { return library; }
    public void setLibrary(TemplateLibraryConfig library) { this.library = library; }

    public DevelopmentConfig getDevelopment() { return development; }
    public void setDevelopment(DevelopmentConfig development) { this.development = development; }

    public GlobalConfig getGlobals() { return globals; }
    public void setGlobals(GlobalConfig globals) { this.globals = globals; }

    public ValidationConfig getValidation() { return validation; }
    public void setValidation(ValidationConfig validation) { this.validation = validation; }

    // === CONVENIENCE METHODS ===

    /**
     * Get template path for export format
     */
    public String getTemplateForFormat(ExportFormat format) {
        // Check custom templates first if preferred
        if (preferCustomOverBuiltIn && enableCustomTemplates) {
            String customTemplate = library.getCustomTemplates().get(format);
            if (customTemplate != null && !customTemplate.trim().isEmpty()) {
                return customTemplate;
            }
        }

        // Fall back to built-in template
        if (enableBuiltInTemplates) {
            String builtInTemplate = library.getBuiltInTemplates().get(format);
            if (builtInTemplate != null) {
                return builtInTemplate;
            }
        }

        // If built-in preference, check custom templates as fallback
        if (!preferCustomOverBuiltIn && enableCustomTemplates) {
            String customTemplate = library.getCustomTemplates().get(format);
            if (customTemplate != null && !customTemplate.trim().isEmpty()) {
                return customTemplate;
            }
        }

        // Default fallback
        return "default/document.ftl";
    }

    /**
     * Check if template exists for format
     */
    public boolean hasTemplateForFormat(ExportFormat format) {
        if (enableCustomTemplates && library.getCustomTemplates().containsKey(format)) {
            return true;
        }

        if (enableBuiltInTemplates && library.getBuiltInTemplates().containsKey(format)) {
            return true;
        }

        return false;
    }

    /**
     * Get all available template formats
     */
    public Set<ExportFormat> getAvailableTemplateFormats() {
        Set<ExportFormat> formats = new HashSet<>();

        if (enableBuiltInTemplates) {
            formats.addAll(library.getBuiltInTemplates().keySet());
        }

        if (enableCustomTemplates) {
            formats.addAll(library.getCustomTemplates().keySet());
        }

        return formats;
    }

    /**
     * Check if hot reload is enabled
     */
    public boolean isHotReloadEnabled() {
        return development.isEnableHotReload();
    }

    /**
     * Get hot reload check interval
     */
    public long getHotReloadCheckInterval() {
        return development.getHotReloadCheckIntervalMs();
    }

    /**
     * Check if template debugging is enabled
     */
    public boolean isTemplateDebuggingEnabled() {
        return development.isEnableTemplateDebugging();
    }

    /**
     * Get cache update delay
     */
    public long getCacheUpdateDelay() {
        return freemarker.getCacheUpdateDelayMs();
    }

    /**
     * Check if caching is enabled
     */
    public boolean isCachingEnabled() {
        return freemarker.isEnableCaching();
    }

    /**
     * Initialize default template library
     */
    public void initializeDefaultTemplateLibrary() {
        if (library.getBuiltInTemplates().isEmpty()) {
            // Initialize with comprehensive template mappings
            library.getBuiltInTemplates().putAll(Map.of(
                    ExportFormat.MARKDOWN, "markdown/main.ftl",
                    ExportFormat.HTML, "html/index.ftl",
                    ExportFormat.PDF, "pdf/document.ftl",
                    ExportFormat.OPENAPI, "openapi/specification.ftl",
                    ExportFormat.JSON, "json/schema.ftl",
                    ExportFormat.CONFLUENCE, "confluence/page.ftl",
                    ExportFormat.ASCIIDOC, "asciidoc/document.ftl"
            ));
        }

        if (library.getTemplateFragments().isEmpty()) {
            // Initialize fragment library
            library.getTemplateFragments().putAll(Map.of(
                    "class_summary", "fragments/class_summary.ftl",
                    "method_details", "fragments/method_details.ftl",
                    "api_endpoints", "fragments/api_endpoints.ftl",
                    "architecture_overview", "fragments/architecture_overview.ftl",
                    "quality_metrics", "fragments/quality_metrics.ftl",
                    "table_of_contents", "fragments/table_of_contents.ftl"
            ));
        }
    }

    /**
     * Validate template configuration
     */
    public List<String> validateConfiguration() {
        List<String> errors = new ArrayList<>();

        if (!enabled) {
            return errors; // No validation needed if disabled
        }

        // Basic validation
        if (!enableBuiltInTemplates && !enableCustomTemplates) {
            errors.add("Either built-in templates or custom templates must be enabled");
        }

        if (customTemplatesPath == null) {
            errors.add("Custom templates path cannot be null");
        }

        // FreeMarker validation
        if (freemarker.getCacheSize() <= 0) {
            errors.add("FreeMarker cache size must be greater than 0");
        }

        if (freemarker.getCacheUpdateDelayMs() < 0) {
            errors.add("FreeMarker cache update delay cannot be negative");
        }

        // Development validation
        if (development.isEnableHotReload() && development.getHotReloadCheckIntervalMs() < 100) {
            errors.add("Hot reload check interval must be at least 100ms");
        }

        // Validation rules validation
        if (validation.getMaxProcessingTimeMs() <= 0) {
            errors.add("Maximum processing time must be greater than 0");
        }

        if (validation.getMaxTemplateSizeKb() <= 0) {
            errors.add("Maximum template size must be greater than 0");
        }

        return errors;
    }

    /**
     * Create configuration summary
     */
    public String getConfigurationSummary() {
        StringBuilder summary = new StringBuilder();

        summary.append("Template Configuration Summary:\n");
        summary.append("==============================\n");
        summary.append("Engine: ").append(templateEngine).append(" ").append(templateVersion).append("\n");
        summary.append("Built-in Templates: ").append(enableBuiltInTemplates ? "Enabled" : "Disabled").append("\n");
        summary.append("Custom Templates: ").append(enableCustomTemplates ? "Enabled" : "Disabled").append("\n");
        summary.append("Custom Templates Path: ").append(customTemplatesPath).append("\n");
        summary.append("Hot Reload: ").append(development.isEnableHotReload() ? "Enabled" : "Disabled").append("\n");
        summary.append("Caching: ").append(freemarker.isEnableCaching() ?
                "Enabled (size=" + freemarker.getCacheSize() + ")" : "Disabled").append("\n");
        summary.append("Available Formats: ").append(getAvailableTemplateFormats().size()).append("\n");
        summary.append("Template Fragments: ").append(library.getTemplateFragments().size()).append("\n");
        summary.append("Global Variables: ").append(globals.getGlobalVariables().size()).append("\n");
        summary.append("Custom Directives: ").append(globals.getCustomDirectives().size()).append("\n");
        summary.append("Validation: ").append(validation.isEnableValidation() ? "Enabled" : "Disabled").append("\n");

        return summary.toString();
    }

    /**
     * Get estimated template processing performance
     */
    public String getPerformanceEstimate() {
        StringBuilder estimate = new StringBuilder();

        estimate.append("Template Performance Estimate:\n");
        estimate.append("- Cache Status: ").append(freemarker.isEnableCaching() ? "Optimized" : "Suboptimal").append("\n");
        estimate.append("- Hot Reload Impact: ").append(development.isEnableHotReload() ? "Development Mode" : "Production Mode").append("\n");
        estimate.append("- Template Complexity: ").append(library.getTemplateFragments().size() > 10 ? "High" : "Moderate").append("\n");
        estimate.append("- Processing Timeout: ").append(validation.getMaxProcessingTimeMs()).append("ms\n");

        return estimate.toString();
    }

    @Override
    public String toString() {
        return "TemplateConfig{" +
                "engine='" + templateEngine + '\'' +
                ", version='" + templateVersion + '\'' +
                ", customTemplates=" + enableCustomTemplates +
                ", hotReload=" + development.isEnableHotReload() +
                ", caching=" + freemarker.isEnableCaching() +
                ", validation=" + validation.isEnableValidation() +
                ", availableFormats=" + getAvailableTemplateFormats().size() +
                '}';
    }
}
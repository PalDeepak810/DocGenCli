package com.docgen.docgen_cli.config;

import com.docgen.docgen_cli.modals.ExportFormat;
import com.docgen.docgen_cli.modals.*;
import com.docgen.docgen_cli.services.ValidationService.*;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Comprehensive configuration for DocGenCLI documentation generation.
 * This central configuration class orchestrates all aspects of documentation generation including:
 * - Project analysis and parsing settings
 * - Content generation parameters
 * - AI enhancement configuration
 * - Multi-format export settings
 * - Template processing options
 * - Diagram generation preferences
 * - Validation and quality assurance rules
 * - Performance and optimization settings
 * - Integration and plugin configurations
 *
 * Features:
 * - Environment-based configuration profiles
 * - Validation with constraints and custom validators
 * - Configuration inheritance and overrides
 * - Dynamic configuration updates
 * - Integration with Spring Boot configuration
 * - YAML/Properties file support
 * - Environment variable binding
 * - Configuration validation and error reporting
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
@Configuration
@ConfigurationProperties(prefix = "docgen")
@Validated
public class DocGenConfig {

    // === CORE PROJECT SETTINGS ===

    @NotBlank(message = "Project name cannot be blank")
    @Size(min = 2, max = 100, message = "Project name must be between 2 and 100 characters")
    private String projectName;

    @Pattern(regexp = "^\\d+\\.\\d+\\.\\d+(-\\w+)?$", message = "Version must follow semantic versioning (e.g., 1.0.0, 1.0.0-SNAPSHOT)")
    private String projectVersion = "1.0.0";

    @Size(max = 500, message = "Project description cannot exceed 500 characters")
    private String projectDescription;

    @NotNull(message = "Project path cannot be null")
    private Path projectPath = Paths.get(".");

    @NotNull(message = "Output path cannot be null")
    private Path outputPath = Paths.get("docs");

    private boolean createBackups = true;
    private boolean overwriteExisting = false;
    private boolean createDirectoryStructure = true;

    // === ANALYSIS SETTINGS ===

    @Valid
    @NestedConfigurationProperty
    private AnalysisConfig analysis = new AnalysisConfig();

    public static class AnalysisConfig {
        private boolean includePrivate = false;
        private boolean includePackagePrivate = true;
        private boolean includeProtected = true;
        private boolean includeStatic = true;
        private boolean includeSynthetic = false;
        private boolean analyzeAnnotations = true;
        private boolean analyzeInheritance = true;
        private boolean analyzeDependencies = true;
        private boolean calculateComplexity = true;
        private boolean detectDesignPatterns = true;

        @Min(value = 1, message = "Minimum complexity threshold must be at least 1")
        @Max(value = 50, message = "Maximum complexity threshold cannot exceed 50")
        private int complexityThreshold = 10;

        private Set<String> excludePackages = new HashSet<>(Arrays.asList(
                "java.lang", "java.util", "org.springframework.boot"
        ));

        private Set<String> includeOnlyPackages = new HashSet<>();
        private Set<String> excludeClasses = new HashSet<>();
        private Set<String> excludeAnnotations = new HashSet<>(Arrays.asList(
                "Generated", "SuppressWarnings", "Override"
        ));

        // Getters and setters
        public boolean isIncludePrivate() { return includePrivate; }
        public void setIncludePrivate(boolean includePrivate) { this.includePrivate = includePrivate; }

        public boolean isIncludePackagePrivate() { return includePackagePrivate; }
        public void setIncludePackagePrivate(boolean includePackagePrivate) { this.includePackagePrivate = includePackagePrivate; }

        public boolean isIncludeProtected() { return includeProtected; }
        public void setIncludeProtected(boolean includeProtected) { this.includeProtected = includeProtected; }

        public boolean isIncludeStatic() { return includeStatic; }
        public void setIncludeStatic(boolean includeStatic) { this.includeStatic = includeStatic; }

        public boolean isIncludeSynthetic() { return includeSynthetic; }
        public void setIncludeSynthetic(boolean includeSynthetic) { this.includeSynthetic = includeSynthetic; }

        public boolean isAnalyzeAnnotations() { return analyzeAnnotations; }
        public void setAnalyzeAnnotations(boolean analyzeAnnotations) { this.analyzeAnnotations = analyzeAnnotations; }

        public boolean isAnalyzeInheritance() { return analyzeInheritance; }
        public void setAnalyzeInheritance(boolean analyzeInheritance) { this.analyzeInheritance = analyzeInheritance; }

        public boolean isAnalyzeDependencies() { return analyzeDependencies; }
        public void setAnalyzeDependencies(boolean analyzeDependencies) { this.analyzeDependencies = analyzeDependencies; }

        public boolean isCalculateComplexity() { return calculateComplexity; }
        public void setCalculateComplexity(boolean calculateComplexity) { this.calculateComplexity = calculateComplexity; }

        public boolean isDetectDesignPatterns() { return detectDesignPatterns; }
        public void setDetectDesignPatterns(boolean detectDesignPatterns) { this.detectDesignPatterns = detectDesignPatterns; }

        public int getComplexityThreshold() { return complexityThreshold; }
        public void setComplexityThreshold(int complexityThreshold) { this.complexityThreshold = complexityThreshold; }

        public Set<String> getExcludePackages() { return excludePackages; }
        public void setExcludePackages(Set<String> excludePackages) { this.excludePackages = excludePackages; }

        public Set<String> getIncludeOnlyPackages() { return includeOnlyPackages; }
        public void setIncludeOnlyPackages(Set<String> includeOnlyPackages) { this.includeOnlyPackages = includeOnlyPackages; }

        public Set<String> getExcludeClasses() { return excludeClasses; }
        public void setExcludeClasses(Set<String> excludeClasses) { this.excludeClasses = excludeClasses; }

        public Set<String> getExcludeAnnotations() { return excludeAnnotations; }
        public void setExcludeAnnotations(Set<String> excludeAnnotations) { this.excludeAnnotations = excludeAnnotations; }
    }

    // === CONTENT GENERATION SETTINGS ===

    @Valid
    @NestedConfigurationProperty
    private ContentConfig content = new ContentConfig();

    public static class ContentConfig {
        private boolean includeTableOfContents = true;
        private boolean includeIndex = true;
        private boolean includeFooter = true;
        private boolean includeTimestamp = true;
        private boolean includeMetadata = true;
        private boolean includeStatistics = true;
        private boolean includeExamples = true;
        private boolean includeCodeSnippets = true;
        private boolean includeUsageExamples = false;
        private boolean includeArchitectureOverview = true;
        private boolean includeTechnologyStack = true;
        private boolean includeGettingStarted = false;
        private boolean includeContributionGuide = false;
        private boolean includeChangelog = false;
        private boolean includeTroubleshooting = false;
        private boolean includeFAQ = false;
        private boolean includeGlossary = false;
        private boolean includeBackToTop = true;
        private boolean includeSearchBox = false;
        private boolean enableCodeHighlighting = true;
        private boolean enableMathSupport = false;
        private boolean enableMermaidDiagrams = false;
        private boolean minimizeOutput = false;

        @Min(value = 1, message = "Table of contents depth must be at least 1")
        @Max(value = 6, message = "Table of contents depth cannot exceed 6")
        private int tocDepth = 3;

        @Min(value = 50, message = "Maximum line length must be at least 50")
        @Max(value = 200, message = "Maximum line length cannot exceed 200")
        private int maxLineLength = 120;

        private String dateFormat = "MMMM d, yyyy";
        private String timeFormat = "h:mm a";
        private Locale locale = Locale.ENGLISH;

        private Map<String, String> customMetadata = new HashMap<>();

        // Getters and setters - implemented for all fields
        public boolean isIncludeTableOfContents() { return includeTableOfContents; }
        public void setIncludeTableOfContents(boolean includeTableOfContents) { this.includeTableOfContents = includeTableOfContents; }

        public boolean isIncludeIndex() { return includeIndex; }
        public void setIncludeIndex(boolean includeIndex) { this.includeIndex = includeIndex; }

        public boolean isIncludeFooter() { return includeFooter; }
        public void setIncludeFooter(boolean includeFooter) { this.includeFooter = includeFooter; }

        public boolean isIncludeTimestamp() { return includeTimestamp; }
        public void setIncludeTimestamp(boolean includeTimestamp) { this.includeTimestamp = includeTimestamp; }

        public boolean isIncludeMetadata() { return includeMetadata; }
        public void setIncludeMetadata(boolean includeMetadata) { this.includeMetadata = includeMetadata; }

        public boolean isIncludeStatistics() { return includeStatistics; }
        public void setIncludeStatistics(boolean includeStatistics) { this.includeStatistics = includeStatistics; }

        public boolean isIncludeExamples() { return includeExamples; }
        public void setIncludeExamples(boolean includeExamples) { this.includeExamples = includeExamples; }

        public boolean isIncludeCodeSnippets() { return includeCodeSnippets; }
        public void setIncludeCodeSnippets(boolean includeCodeSnippets) { this.includeCodeSnippets = includeCodeSnippets; }

        public boolean isIncludeUsageExamples() { return includeUsageExamples; }
        public void setIncludeUsageExamples(boolean includeUsageExamples) { this.includeUsageExamples = includeUsageExamples; }

        public boolean isIncludeArchitectureOverview() { return includeArchitectureOverview; }
        public void setIncludeArchitectureOverview(boolean includeArchitectureOverview) { this.includeArchitectureOverview = includeArchitectureOverview; }

        public boolean isIncludeTechnologyStack() { return includeTechnologyStack; }
        public void setIncludeTechnologyStack(boolean includeTechnologyStack) { this.includeTechnologyStack = includeTechnologyStack; }

        public boolean isIncludeGettingStarted() { return includeGettingStarted; }
        public void setIncludeGettingStarted(boolean includeGettingStarted) { this.includeGettingStarted = includeGettingStarted; }

        public boolean isIncludeContributionGuide() { return includeContributionGuide; }
        public void setIncludeContributionGuide(boolean includeContributionGuide) { this.includeContributionGuide = includeContributionGuide; }

        public boolean isIncludeChangelog() { return includeChangelog; }
        public void setIncludeChangelog(boolean includeChangelog) { this.includeChangelog = includeChangelog; }

        public boolean isIncludeTroubleshooting() { return includeTroubleshooting; }
        public void setIncludeTroubleshooting(boolean includeTroubleshooting) { this.includeTroubleshooting = includeTroubleshooting; }

        public boolean isIncludeFAQ() { return includeFAQ; }
        public void setIncludeFAQ(boolean includeFAQ) { this.includeFAQ = includeFAQ; }

        public boolean isIncludeGlossary() { return includeGlossary; }
        public void setIncludeGlossary(boolean includeGlossary) { this.includeGlossary = includeGlossary; }

        public boolean isIncludeBackToTop() { return includeBackToTop; }
        public void setIncludeBackToTop(boolean includeBackToTop) { this.includeBackToTop = includeBackToTop; }

        public boolean isIncludeSearchBox() { return includeSearchBox; }
        public void setIncludeSearchBox(boolean includeSearchBox) { this.includeSearchBox = includeSearchBox; }

        public boolean isEnableCodeHighlighting() { return enableCodeHighlighting; }
        public void setEnableCodeHighlighting(boolean enableCodeHighlighting) { this.enableCodeHighlighting = enableCodeHighlighting; }

        public boolean isEnableMathSupport() { return enableMathSupport; }
        public void setEnableMathSupport(boolean enableMathSupport) { this.enableMathSupport = enableMathSupport; }

        public boolean isEnableMermaidDiagrams() { return enableMermaidDiagrams; }
        public void setEnableMermaidDiagrams(boolean enableMermaidDiagrams) { this.enableMermaidDiagrams = enableMermaidDiagrams; }

        public boolean isMinimizeOutput() { return minimizeOutput; }
        public void setMinimizeOutput(boolean minimizeOutput) { this.minimizeOutput = minimizeOutput; }

        public int getTocDepth() { return tocDepth; }
        public void setTocDepth(int tocDepth) { this.tocDepth = tocDepth; }

        public int getMaxLineLength() { return maxLineLength; }
        public void setMaxLineLength(int maxLineLength) { this.maxLineLength = maxLineLength; }

        public String getDateFormat() { return dateFormat; }
        public void setDateFormat(String dateFormat) { this.dateFormat = dateFormat; }

        public String getTimeFormat() { return timeFormat; }
        public void setTimeFormat(String timeFormat) { this.timeFormat = timeFormat; }

        public Locale getLocale() { return locale; }
        public void setLocale(Locale locale) { this.locale = locale; }

        public Map<String, String> getCustomMetadata() { return customMetadata; }
        public void setCustomMetadata(Map<String, String> customMetadata) { this.customMetadata = customMetadata; }
    }

    // === AI ENHANCEMENT SETTINGS ===

    @Valid
    @NestedConfigurationProperty
    private AIConfig ai = new AIConfig();

    public static class AIConfig {
        private boolean enhance = false;
        private boolean enhanceMethods = true;
        private boolean enhanceClasses = true;
        private boolean enhanceEndpoints = true;
        private boolean enhanceAccessors = false;
        private boolean includeArchitectureAnalysis = true;
        private boolean includePerformanceRecommendations = false;
        private boolean includeSecurityAnalysis = false;
        private boolean includeBestPractices = true;

        @NotNull(message = "AI provider cannot be null when AI enhancement is enabled")
        private String provider = "openai-gpt4";

        private String apiKey;
        private String apiUrl;
        private String model;

        @DecimalMin(value = "0.0", message = "AI temperature must be between 0.0 and 2.0")
        @DecimalMax(value = "2.0", message = "AI temperature must be between 0.0 and 2.0")
        private double temperature = 0.3;

        @Min(value = 100, message = "Maximum tokens must be at least 100")
        @Max(value = 8000, message = "Maximum tokens cannot exceed 8000")
        private int maxTokens = 2000;

        @Min(value = 1, message = "Maximum retries must be at least 1")
        @Max(value = 10, message = "Maximum retries cannot exceed 10")
        private int maxRetries = 3;

        @Min(value = 1000, message = "Retry delay must be at least 1000ms")
        @Max(value = 60000, message = "Retry delay cannot exceed 60000ms")
        private long retryDelayMs = 5000;

        @Min(value = 1, message = "Batch size must be at least 1")
        @Max(value = 50, message = "Batch size cannot exceed 50")
        private int batchSize = 5;

        @DecimalMin(value = "0.01", message = "Cost limit must be at least $0.01")
        @DecimalMax(value = "100.00", message = "Cost limit cannot exceed $100.00")
        private double costLimitUsd = 10.0;

        private boolean enableCostTracking = true;
        private boolean enableTokenCounting = true;
        private boolean enableFallbackProviders = true;

        private Map<String, String> customPrompts = new HashMap<>();

        // Additional fields for compatibility with AIEnhancementService
        @Min(value = 1, message = "Max items must be at least 1")
        private int maxItems = 100;

        private boolean includeTests = false;

        // Getters and setters
        public boolean isEnhance() { return enhance; }
        public void setEnhance(boolean enhance) { this.enhance = enhance; }

        public boolean isEnhanceMethods() { return enhanceMethods; }
        public void setEnhanceMethods(boolean enhanceMethods) { this.enhanceMethods = enhanceMethods; }

        public boolean isEnhanceClasses() { return enhanceClasses; }
        public void setEnhanceClasses(boolean enhanceClasses) { this.enhanceClasses = enhanceClasses; }

        public boolean isEnhanceEndpoints() { return enhanceEndpoints; }
        public void setEnhanceEndpoints(boolean enhanceEndpoints) { this.enhanceEndpoints = enhanceEndpoints; }

        public boolean isEnhanceAccessors() { return enhanceAccessors; }
        public void setEnhanceAccessors(boolean enhanceAccessors) { this.enhanceAccessors = enhanceAccessors; }

        public boolean isIncludeArchitectureAnalysis() { return includeArchitectureAnalysis; }
        public void setIncludeArchitectureAnalysis(boolean includeArchitectureAnalysis) { this.includeArchitectureAnalysis = includeArchitectureAnalysis; }

        public boolean isIncludePerformanceRecommendations() { return includePerformanceRecommendations; }
        public void setIncludePerformanceRecommendations(boolean includePerformanceRecommendations) { this.includePerformanceRecommendations = includePerformanceRecommendations; }

        public boolean isIncludeSecurityAnalysis() { return includeSecurityAnalysis; }
        public void setIncludeSecurityAnalysis(boolean includeSecurityAnalysis) { this.includeSecurityAnalysis = includeSecurityAnalysis; }

        public boolean isIncludeBestPractices() { return includeBestPractices; }
        public void setIncludeBestPractices(boolean includeBestPractices) { this.includeBestPractices = includeBestPractices; }

        public String getProvider() { return provider; }
        public void setProvider(String provider) { this.provider = provider; }

        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }

        public String getApiUrl() { return apiUrl; }
        public void setApiUrl(String apiUrl) { this.apiUrl = apiUrl; }

        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }

        public double getTemperature() { return temperature; }
        public void setTemperature(double temperature) { this.temperature = temperature; }

        public int getMaxTokens() { return maxTokens; }
        public void setMaxTokens(int maxTokens) { this.maxTokens = maxTokens; }

        public int getMaxRetries() { return maxRetries; }
        public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }

        public long getRetryDelayMs() { return retryDelayMs; }
        public void setRetryDelayMs(long retryDelayMs) { this.retryDelayMs = retryDelayMs; }

        public int getBatchSize() { return batchSize; }
        public void setBatchSize(int batchSize) { this.batchSize = batchSize; }

        public double getCostLimitUsd() { return costLimitUsd; }
        public void setCostLimitUsd(double costLimitUsd) { this.costLimitUsd = costLimitUsd; }

        public boolean isEnableCostTracking() { return enableCostTracking; }
        public void setEnableCostTracking(boolean enableCostTracking) { this.enableCostTracking = enableCostTracking; }

        public boolean isEnableTokenCounting() { return enableTokenCounting; }
        public void setEnableTokenCounting(boolean enableTokenCounting) { this.enableTokenCounting = enableTokenCounting; }

        public boolean isEnableFallbackProviders() { return enableFallbackProviders; }
        public void setEnableFallbackProviders(boolean enableFallbackProviders) { this.enableFallbackProviders = enableFallbackProviders; }

        public Map<String, String> getCustomPrompts() { return customPrompts; }
        public void setCustomPrompts(Map<String, String> customPrompts) { this.customPrompts = customPrompts; }

        public int getMaxItems() { return maxItems; }
        public void setMaxItems(int maxItems) { this.maxItems = maxItems; }

        public boolean isIncludeTests() { return includeTests; }
        public void setIncludeTests(boolean includeTests) { this.includeTests = includeTests; }
    }

    // === EXPORT SETTINGS ===

    @NotEmpty(message = "At least one export format must be specified")
    private Set<ExportFormat> formats = new HashSet<>(Arrays.asList(
            ExportFormat.MARKDOWN, ExportFormat.HTML
    ));

    private String theme = "default";
    private boolean createBundles = false;
    private boolean optimizeImages = true;
    private boolean compressOutput = false;

    private List<Path> assetPaths = new ArrayList<>();

    // === TEMPLATE SETTINGS ===

    @Valid
    @NestedConfigurationProperty
    private TemplateConfig template = new TemplateConfig();

    public static class TemplateConfig {
        private boolean hotReload = false;
        private boolean enableCaching = true;

        @Min(value = 0, message = "Cache update delay cannot be negative")
        @Max(value = 300000, message = "Cache update delay cannot exceed 5 minutes")
        private long cacheUpdateDelay = 5000;

        private Path customTemplatesPath;
        private Map<ExportFormat, String> customTemplates = new HashMap<>();
        private Map<String, Object> globalVariables = new HashMap<>();

        // Getters and setters
        public boolean isHotReload() { return hotReload; }
        public void setHotReload(boolean hotReload) { this.hotReload = hotReload; }

        public boolean isEnableCaching() { return enableCaching; }
        public void setEnableCaching(boolean enableCaching) { this.enableCaching = enableCaching; }

        public long getCacheUpdateDelay() { return cacheUpdateDelay; }
        public void setCacheUpdateDelay(long cacheUpdateDelay) { this.cacheUpdateDelay = cacheUpdateDelay; }

        public Path getCustomTemplatesPath() { return customTemplatesPath; }
        public void setCustomTemplatesPath(Path customTemplatesPath) { this.customTemplatesPath = customTemplatesPath; }

        public Map<ExportFormat, String> getCustomTemplates() { return customTemplates; }
        public void setCustomTemplates(Map<ExportFormat, String> customTemplates) { this.customTemplates = customTemplates; }

        public Map<String, Object> getGlobalVariables() { return globalVariables; }
        public void setGlobalVariables(Map<String, Object> globalVariables) { this.globalVariables = globalVariables; }
    }

    // === DIAGRAM SETTINGS ===

    @Valid
    @NestedConfigurationProperty
    private DiagramConfig diagrams = new DiagramConfig();

    public static class DiagramConfig {
        private boolean enable = true;
        private boolean enableClassDiagrams = true;
        private boolean enableComponentDiagrams = true;
        private boolean enableSequenceDiagrams = true;
        private boolean enableDatabaseDiagrams = true;
        private boolean enablePackageDiagrams = true;
        private boolean enableArchitectureDiagrams = true;

        private List<String> formats = Arrays.asList("svg", "png");

        private boolean groupByPackage = true;
        private boolean showFields = true;
        private boolean showMethods = true;
        private boolean showAccessors = false;
        private boolean showStaticMembers = true;
        private boolean showRelationships = true;

        @Min(value = 5, message = "Maximum classes per diagram must be at least 5")
        @Max(value = 50, message = "Maximum classes per diagram cannot exceed 50")
        private int maxClassesPerDiagram = 15;

        @Min(value = 3, message = "Maximum endpoints per sequence must be at least 3")
        @Max(value = 15, message = "Maximum endpoints per sequence cannot exceed 15")
        private int maxEndpointsPerSequence = 6;

        private Map<String, String> customStyles = new HashMap<>();

        // Getters and setters
        public boolean isEnable() { return enable; }
        public void setEnable(boolean enable) { this.enable = enable; }

        public boolean isEnableClassDiagrams() { return enableClassDiagrams; }
        public void setEnableClassDiagrams(boolean enableClassDiagrams) { this.enableClassDiagrams = enableClassDiagrams; }

        public boolean isEnableComponentDiagrams() { return enableComponentDiagrams; }
        public void setEnableComponentDiagrams(boolean enableComponentDiagrams) { this.enableComponentDiagrams = enableComponentDiagrams; }

        public boolean isEnableSequenceDiagrams() { return enableSequenceDiagrams; }
        public void setEnableSequenceDiagrams(boolean enableSequenceDiagrams) { this.enableSequenceDiagrams = enableSequenceDiagrams; }

        public boolean isEnableDatabaseDiagrams() { return enableDatabaseDiagrams; }
        public void setEnableDatabaseDiagrams(boolean enableDatabaseDiagrams) { this.enableDatabaseDiagrams = enableDatabaseDiagrams; }

        public boolean isEnablePackageDiagrams() { return enablePackageDiagrams; }
        public void setEnablePackageDiagrams(boolean enablePackageDiagrams) { this.enablePackageDiagrams = enablePackageDiagrams; }

        public boolean isEnableArchitectureDiagrams() { return enableArchitectureDiagrams; }
        public void setEnableArchitectureDiagrams(boolean enableArchitectureDiagrams) { this.enableArchitectureDiagrams = enableArchitectureDiagrams; }

        public List<String> getFormats() { return formats; }
        public void setFormats(List<String> formats) { this.formats = formats; }

        public boolean isGroupByPackage() { return groupByPackage; }
        public void setGroupByPackage(boolean groupByPackage) { this.groupByPackage = groupByPackage; }

        public boolean isShowFields() { return showFields; }
        public void setShowFields(boolean showFields) { this.showFields = showFields; }

        public boolean isShowMethods() { return showMethods; }
        public void setShowMethods(boolean showMethods) { this.showMethods = showMethods; }

        public boolean isShowAccessors() { return showAccessors; }
        public void setShowAccessors(boolean showAccessors) { this.showAccessors = showAccessors; }

        public boolean isShowStaticMembers() { return showStaticMembers; }
        public void setShowStaticMembers(boolean showStaticMembers) { this.showStaticMembers = showStaticMembers; }

        public boolean isShowRelationships() { return showRelationships; }
        public void setShowRelationships(boolean showRelationships) { this.showRelationships = showRelationships; }

        public int getMaxClassesPerDiagram() { return maxClassesPerDiagram; }
        public void setMaxClassesPerDiagram(int maxClassesPerDiagram) { this.maxClassesPerDiagram = maxClassesPerDiagram; }

        public int getMaxEndpointsPerSequence() { return maxEndpointsPerSequence; }
        public void setMaxEndpointsPerSequence(int maxEndpointsPerSequence) { this.maxEndpointsPerSequence = maxEndpointsPerSequence; }

        public Map<String, String> getCustomStyles() { return customStyles; }
        public void setCustomStyles(Map<String, String> customStyles) { this.customStyles = customStyles; }
    }

    // === VALIDATION SETTINGS ===

    @Valid
    @NestedConfigurationProperty
    private ValidationConfig validation = new ValidationConfig();

    public static class ValidationConfig {
        private boolean enable = true;
        private boolean validateCompleteness = true;
        private boolean validateAccuracy = true;
        private boolean validateClarity = true;
        private boolean validateConsistency = true;
        private boolean validateAccessibility = true;
        private boolean validateSEO = true;
        private boolean validatePerformance = true;

        private Set<ComplianceStandard> complianceStandards = new HashSet<>(Arrays.asList(
                ComplianceStandard.WCAG_2_1,
                ComplianceStandard.MARKDOWN_COMMONMARK
        ));

        @DecimalMin(value = "0.0", message = "Quality threshold must be between 0.0 and 100.0")
        @DecimalMax(value = "100.0", message = "Quality threshold must be between 0.0 and 100.0")
        private double qualityThreshold = 70.0;

        @DecimalMin(value = "0.0", message = "Accessibility threshold must be between 0.0 and 100.0")
        @DecimalMax(value = "100.0", message = "Accessibility threshold must be between 0.0 and 100.0")
        private double accessibilityThreshold = 80.0;

        private boolean failOnCriticalIssues = false;
        private boolean generateDetailedReports = true;
        private boolean includeRecommendations = true;

        private Set<ValidationSeverity> reportedSeverities = new HashSet<>(Arrays.asList(
                ValidationSeverity.CRITICAL,
                ValidationSeverity.HIGH,
                ValidationSeverity.MEDIUM
        ));

        private Map<ValidationCategory, Double> categoryWeights = new HashMap<>();

        // Getters and setters
        public boolean isEnable() { return enable; }
        public void setEnable(boolean enable) { this.enable = enable; }

        public boolean isValidateCompleteness() { return validateCompleteness; }
        public void setValidateCompleteness(boolean validateCompleteness) { this.validateCompleteness = validateCompleteness; }

        public boolean isValidateAccuracy() { return validateAccuracy; }
        public void setValidateAccuracy(boolean validateAccuracy) { this.validateAccuracy = validateAccuracy; }

        public boolean isValidateClarity() { return validateClarity; }
        public void setValidateClarity(boolean validateClarity) { this.validateClarity = validateClarity; }

        public boolean isValidateConsistency() { return validateConsistency; }
        public void setValidateConsistency(boolean validateConsistency) { this.validateConsistency = validateConsistency; }

        public boolean isValidateAccessibility() { return validateAccessibility; }
        public void setValidateAccessibility(boolean validateAccessibility) { this.validateAccessibility = validateAccessibility; }

        public boolean isValidateSEO() { return validateSEO; }
        public void setValidateSEO(boolean validateSEO) { this.validateSEO = validateSEO; }

        public boolean isValidatePerformance() { return validatePerformance; }
        public void setValidatePerformance(boolean validatePerformance) { this.validatePerformance = validatePerformance; }

        public Set<ComplianceStandard> getComplianceStandards() { return complianceStandards; }
        public void setComplianceStandards(Set<ComplianceStandard> complianceStandards) { this.complianceStandards = complianceStandards; }

        public double getQualityThreshold() { return qualityThreshold; }
        public void setQualityThreshold(double qualityThreshold) { this.qualityThreshold = qualityThreshold; }

        public double getAccessibilityThreshold() { return accessibilityThreshold; }
        public void setAccessibilityThreshold(double accessibilityThreshold) { this.accessibilityThreshold = accessibilityThreshold; }

        public boolean isFailOnCriticalIssues() { return failOnCriticalIssues; }
        public void setFailOnCriticalIssues(boolean failOnCriticalIssues) { this.failOnCriticalIssues = failOnCriticalIssues; }

        public boolean isGenerateDetailedReports() { return generateDetailedReports; }
        public void setGenerateDetailedReports(boolean generateDetailedReports) { this.generateDetailedReports = generateDetailedReports; }

        public boolean isIncludeRecommendations() { return includeRecommendations; }
        public void setIncludeRecommendations(boolean includeRecommendations) { this.includeRecommendations = includeRecommendations; }

        public Set<ValidationSeverity> getReportedSeverities() { return reportedSeverities; }
        public void setReportedSeverities(Set<ValidationSeverity> reportedSeverities) { this.reportedSeverities = reportedSeverities; }

        public Map<ValidationCategory, Double> getCategoryWeights() { return categoryWeights; }
        public void setCategoryWeights(Map<ValidationCategory, Double> categoryWeights) { this.categoryWeights = categoryWeights; }
    }

    // === PERFORMANCE SETTINGS ===

    @Valid
    @NestedConfigurationProperty
    private PerformanceConfig performance = new PerformanceConfig();

    public static class PerformanceConfig {
        private boolean enableParallelProcessing = true;

        @Min(value = 1, message = "Thread pool size must be at least 1")
        @Max(value = 32, message = "Thread pool size cannot exceed 32")
        private int threadPoolSize = Math.min(8, Runtime.getRuntime().availableProcessors());

        @Min(value = 1, message = "Timeout must be at least 1 minute")
        @Max(value = 120, message = "Timeout cannot exceed 120 minutes")
        private int timeoutMinutes = 30;

        private boolean enableCaching = true;
        private boolean enableMemoryOptimization = true;
        private boolean enableProgressReporting = true;

        @Min(value = 1024, message = "Memory limit must be at least 1MB")
        @Max(value = 8192, message = "Memory limit cannot exceed 8GB")
        private int maxMemoryMb = 2048;

        // Getters and setters
        public boolean isEnableParallelProcessing() { return enableParallelProcessing; }
        public void setEnableParallelProcessing(boolean enableParallelProcessing) { this.enableParallelProcessing = enableParallelProcessing; }

        public int getThreadPoolSize() { return threadPoolSize; }
        public void setThreadPoolSize(int threadPoolSize) { this.threadPoolSize = threadPoolSize; }

        public int getTimeoutMinutes() { return timeoutMinutes; }
        public void setTimeoutMinutes(int timeoutMinutes) { this.timeoutMinutes = timeoutMinutes; }

        public boolean isEnableCaching() { return enableCaching; }
        public void setEnableCaching(boolean enableCaching) { this.enableCaching = enableCaching; }

        public boolean isEnableMemoryOptimization() { return enableMemoryOptimization; }
        public void setEnableMemoryOptimization(boolean enableMemoryOptimization) { this.enableMemoryOptimization = enableMemoryOptimization; }

        public boolean isEnableProgressReporting() { return enableProgressReporting; }
        public void setEnableProgressReporting(boolean enableProgressReporting) { this.enableProgressReporting = enableProgressReporting; }

        public int getMaxMemoryMb() { return maxMemoryMb; }
        public void setMaxMemoryMb(int maxMemoryMb) { this.maxMemoryMb = maxMemoryMb; }
    }

    // === INTEGRATION SETTINGS ===

    @Valid
    @NestedConfigurationProperty
    private IntegrationConfig integration = new IntegrationConfig();

    public static class IntegrationConfig {
        private boolean enableGitIntegration = false;
        private boolean enableJiraIntegration = false;
        private boolean enableConfluenceIntegration = false;
        private boolean enableSlackIntegration = false;

        private Map<String, String> integrationSettings = new HashMap<>();

        // Getters and setters
        public boolean isEnableGitIntegration() { return enableGitIntegration; }
        public void setEnableGitIntegration(boolean enableGitIntegration) { this.enableGitIntegration = enableGitIntegration; }

        public boolean isEnableJiraIntegration() { return enableJiraIntegration; }
        public void setEnableJiraIntegration(boolean enableJiraIntegration) { this.enableJiraIntegration = enableJiraIntegration; }

        public boolean isEnableConfluenceIntegration() { return enableConfluenceIntegration; }
        public void setEnableConfluenceIntegration(boolean enableConfluenceIntegration) { this.enableConfluenceIntegration = enableConfluenceIntegration; }

        public boolean isEnableSlackIntegration() { return enableSlackIntegration; }
        public void setEnableSlackIntegration(boolean enableSlackIntegration) { this.enableSlackIntegration = enableSlackIntegration; }

        public Map<String, String> getIntegrationSettings() { return integrationSettings; }
        public void setIntegrationSettings(Map<String, String> integrationSettings) { this.integrationSettings = integrationSettings; }
    }

    // === MAIN GETTERS AND SETTERS ===

    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }

    public String getProjectVersion() { return projectVersion; }
    public void setProjectVersion(String projectVersion) { this.projectVersion = projectVersion; }

    public String getProjectDescription() { return projectDescription; }
    public void setProjectDescription(String projectDescription) { this.projectDescription = projectDescription; }

    public Path getProjectPath() { return projectPath; }
    public void setProjectPath(Path projectPath) { this.projectPath = projectPath; }

    public Path getOutputPath() { return outputPath; }
    public void setOutputPath(Path outputPath) { this.outputPath = outputPath; }

    public boolean isCreateBackups() { return createBackups; }
    public void setCreateBackups(boolean createBackups) { this.createBackups = createBackups; }

    public boolean isOverwriteExisting() { return overwriteExisting; }
    public void setOverwriteExisting(boolean overwriteExisting) { this.overwriteExisting = overwriteExisting; }

    public boolean isCreateDirectoryStructure() { return createDirectoryStructure; }
    public void setCreateDirectoryStructure(boolean createDirectoryStructure) { this.createDirectoryStructure = createDirectoryStructure; }

    public AnalysisConfig getAnalysis() { return analysis; }
    public void setAnalysis(AnalysisConfig analysis) { this.analysis = analysis; }

    public ContentConfig getContent() { return content; }
    public void setContent(ContentConfig content) { this.content = content; }

    public AIConfig getAi() { return ai; }
    public void setAi(AIConfig ai) { this.ai = ai; }

    public Set<ExportFormat> getFormats() { return formats; }
    public void setFormats(Set<ExportFormat> formats) { this.formats = formats; }

    public String getTheme() { return theme; }
    public void setTheme(String theme) { this.theme = theme; }

    public boolean isCreateBundles() { return createBundles; }
    public void setCreateBundles(boolean createBundles) { this.createBundles = createBundles; }

    public boolean isOptimizeImages() { return optimizeImages; }
    public void setOptimizeImages(boolean optimizeImages) { this.optimizeImages = optimizeImages; }

    public boolean isCompressOutput() { return compressOutput; }
    public void setCompressOutput(boolean compressOutput) { this.compressOutput = compressOutput; }

    public List<Path> getAssetPaths() { return assetPaths; }
    public void setAssetPaths(List<Path> assetPaths) { this.assetPaths = assetPaths; }

    public TemplateConfig getTemplate() { return template; }
    public void setTemplate(TemplateConfig template) { this.template = template; }

    public DiagramConfig getDiagrams() { return diagrams; }
    public void setDiagrams(DiagramConfig diagrams) { this.diagrams = diagrams; }

    public ValidationConfig getValidation() { return validation; }
    public void setValidation(ValidationConfig validation) { this.validation = validation; }

    public PerformanceConfig getPerformance() { return performance; }
    public void setPerformance(PerformanceConfig performance) { this.performance = performance; }

    public IntegrationConfig getIntegration() { return integration; }
    public void setIntegration(IntegrationConfig integration) { this.integration = integration; }

    // === AI FORWARDING METHODS (FIXES THE MISSING METHOD ERRORS) ===

    /**
     * AI Enhancement enabled check - forwards to nested ai config
     */
    public boolean isAiEnhance() {
        return ai != null && ai.isEnhance();
    }

    /**
     * AI Provider name - forwards to nested ai config
     */
    public String getAiProvider() {
        return ai != null ? ai.getProvider() : null;
    }

    /**
     * AI API Key - forwards to nested ai config
     */
    public String getAiApiKey() {
        return ai != null ? ai.getApiKey() : null;
    }

    /**
     * AI API URL - forwards to nested ai config
     */
    public String getAiApiUrl() {
        return ai != null ? ai.getApiUrl() : null;
    }

    /**
     * AI Model name - forwards to nested ai config
     */
    public String getAiModel() {
        return ai != null ? ai.getModel() : null;
    }

    /**
     * AI Temperature - forwards to nested ai config
     */
    public double getAiTemperature() {
        return ai != null ? ai.getTemperature() : 0.7;
    }

    /**
     * AI Max Tokens - forwards to nested ai config
     */
    public int getAiMaxTokens() {
        return ai != null ? ai.getMaxTokens() : 2000;
    }

    /**
     * AI Max Retries - forwards to nested ai config
     */
    public int getAiMaxRetries() {
        return ai != null ? ai.getMaxRetries() : 3;
    }

    /**
     * AI Retry Delay - forwards to nested ai config
     */
    public long getAiRetryDelayMs() {
        return ai != null ? ai.getRetryDelayMs() : 1000;
    }

    /**
     * AI Batch Size - forwards to nested ai config
     */
    public int getAiBatchSize() {
        return ai != null ? ai.getBatchSize() : 5;
    }

    /**
     * AI Enhance Methods - forwards to nested ai config
     */
    public boolean isAiEnhanceMethods() {
        return ai != null && ai.isEnhanceMethods();
    }

    /**
     * AI Enhance Classes - forwards to nested ai config
     */
    public boolean isAiEnhanceClasses() {
        return ai != null && ai.isEnhanceClasses();
    }

    /**
     * AI Enhance Endpoints - forwards to nested ai config
     */
    public boolean isAiEnhanceEndpoints() {
        return ai != null && ai.isEnhanceEndpoints();
    }

    /**
     * AI Enhance Accessors - forwards to nested ai config
     */
    public boolean isAiEnhanceAccessors() {
        return ai != null && ai.isEnhanceAccessors();
    }

    /**
     * AI Include Architecture Analysis - forwards to nested ai config
     */
    public boolean isAiIncludeArchitectureAnalysis() {
        return ai != null && ai.isIncludeArchitectureAnalysis();
    }

    /**
     * AI Enable Cost Tracking - forwards to nested ai config
     */
    public boolean isAiEnableCostTracking() {
        return ai != null && ai.isEnableCostTracking();
    }

    /**
     * AI Enable Token Counting - forwards to nested ai config
     */
    public boolean isAiEnableTokenCounting() {
        return ai != null && ai.isEnableTokenCounting();
    }

    /**
     * AI Enable Fallback Providers - forwards to nested ai config
     */
    public boolean isAiEnableFallbackProviders() {
        return ai != null && ai.isEnableFallbackProviders();
    }

    /**
     * AI Max Items - forwards to nested ai config
     */
    public int getAiMaxItems() {
        return ai != null ? ai.getMaxItems() : 100;
    }

    /**
     * Include Private - forwards to nested analysis config
     */
    public boolean isIncludePrivate() {
        return analysis != null && analysis.isIncludePrivate();
    }

    /**
     * Include Tests - forwards to nested ai config
     */
    public boolean isIncludeTests() {
        return ai != null && ai.isIncludeTests();
    }

    // === CONVENIENCE METHODS ===

    /**
     * Check if AI enhancement is enabled and properly configured
     */
    public boolean isAiEnhanceEnabled() {
        return ai.isEnhance() && ai.getApiKey() != null && !ai.getApiKey().trim().isEmpty();
    }

    /**
     * Check if parallel processing should be used
     */
    public boolean isParallel() {
        return performance.isEnableParallelProcessing() && performance.getThreadPoolSize() > 1;
    }

    /**
     * Get timeout for operations in milliseconds
     */
    public long getTimeoutMs() {
        return performance.getTimeoutMinutes() * 60L * 1000L;
    }

    /**
     * Check if diagrams should be generated
     */
    public boolean shouldGenerateDiagrams() {
        return diagrams.isEnable() && (
                diagrams.isEnableClassDiagrams() ||
                        diagrams.isEnableComponentDiagrams() ||
                        diagrams.isEnableSequenceDiagrams() ||
                        diagrams.isEnableDatabaseDiagrams() ||
                        diagrams.isEnablePackageDiagrams() ||
                        diagrams.isEnableArchitectureDiagrams()
        );
    }

    /**
     * Get enabled diagram types
     */
    public Set<DiagramType> getEnabledDiagramTypes() {
        Set<DiagramType> enabled = new HashSet<>();

        if (diagrams.isEnableClassDiagrams()) enabled.add(DiagramType.CLASS);
        if (diagrams.isEnableComponentDiagrams()) enabled.add(DiagramType.COMPONENT);
        if (diagrams.isEnableSequenceDiagrams()) enabled.add(DiagramType.SEQUENCE);
        if (diagrams.isEnableDatabaseDiagrams()) enabled.add(DiagramType.DATABASE);
        if (diagrams.isEnablePackageDiagrams()) enabled.add(DiagramType.PACKAGE);
        if (diagrams.isEnableArchitectureDiagrams()) enabled.add(DiagramType.ARCHITECTURE);

        return enabled;
    }

    /**
     * Get enabled export formats as strings
     */
    public Set<String> getEnabledFormats() {
        return formats.stream()
                .map(ExportFormat::name)
                .collect(Collectors.toSet());
    }

    /**
     * Check if validation is enabled
     */
    public boolean isValidationEnabled() {
        return validation.isEnable();
    }

    /**
     * Validate configuration consistency
     */
    public List<String> validateConfiguration() {
        List<String> errors = new ArrayList<>();

        // Validate AI configuration if enabled
        if (isAiEnhance()) {
            if (getAiProvider() == null || getAiProvider().trim().isEmpty()) {
                errors.add("AI provider must be specified when AI enhancement is enabled");
            }
            if (getAiApiKey() == null || getAiApiKey().trim().isEmpty()) {
                errors.add("AI API key must be specified when AI enhancement is enabled");
            }
        }

        // Validate paths
        if (projectPath == null) {
            errors.add("Project path cannot be null");
        }
        if (outputPath == null) {
            errors.add("Output path cannot be null");
        }

        // Validate export formats
        if (formats.isEmpty()) {
            errors.add("At least one export format must be specified");
        }

        return errors;
    }
}
package com.docgen.docgen_cli.config;



import com.docgen.docgen_cli.modals.ExportFormat;
import com.docgen.docgen_cli.modals.DiagramType;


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
 * Comprehensive export configuration for DocGenCLI multi-format documentation generation.
 * This specialized configuration class manages all aspects of documentation export including:
 * - Multi-format export settings (Markdown, HTML, PDF, OpenAPI, etc.)
 * - Format-specific customization and optimization
 * - Theme and styling configuration
 * - Asset management and bundling
 * - File organization and naming strategies
 * - Compression and optimization settings
 * - Output validation and quality control
 * - Batch processing and parallel export
 * - Custom template integration
 * - Post-processing workflows
 *
 * Features:
 * - Support for 8+ export formats with extensible architecture
 * - Advanced theme system with custom styling
 * - Intelligent asset bundling and optimization
 * - Flexible file organization and naming
 * - Performance optimization with parallel processing
 * - Quality control with validation and post-processing
 * - Integration with external tools and services
 * - Comprehensive logging and monitoring
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
@Configuration
@ConfigurationProperties(prefix = "docgen.export")
@Validated
public class ExportConfig {

    // === CORE EXPORT SETTINGS ===

    @NotEmpty(message = "At least one export format must be specified")
    private Set<ExportFormat> formats = new HashSet<>(Arrays.asList(
            ExportFormat.MARKDOWN, ExportFormat.HTML
    ));

    @NotNull(message = "Output path cannot be null")
    private Path outputPath = Paths.get("docs");

    private boolean createBackups = true;
    private boolean overwriteExisting = false;
    private boolean createDirectoryStructure = true;
    private boolean generateIndex = true;
    private boolean includeDateInFilename = false;
    private boolean includeVersionInFilename = true;

    // File naming strategy
    @Pattern(regexp = "^[a-zA-Z0-9_-]+$", message = "File prefix must contain only alphanumeric characters, underscores, and hyphens")
    private String filePrefix = "";

    @Pattern(regexp = "^[a-zA-Z0-9_-]*$", message = "File suffix must contain only alphanumeric characters, underscores, and hyphens")
    private String fileSuffix = "";

    private String dateFormat = "yyyy-MM-dd";

    // === FORMAT-SPECIFIC CONFIGURATIONS ===

    @Valid
    private Map<ExportFormat, FormatConfig> formatConfigs = new ConcurrentHashMap<>();

    public static class FormatConfig {
        private boolean enabled = true;
        private String template;
        private String theme = "default";
        private String outputSubdirectory;
        private String fileExtension;

        @Min(value = 1, message = "Quality level must be at least 1")
        @Max(value = 10, message = "Quality level cannot exceed 10")
        private int qualityLevel = 8;

        private boolean compressOutput = false;
        private boolean optimizeImages = true;
        private boolean minifyContent = false;
        private boolean enableSyntaxHighlighting = true;

        // Format-specific options
        private Map<String, Object> customOptions = new HashMap<>();

        // Post-processing commands
        private List<String> postProcessingCommands = new ArrayList<>();

        // Validation rules
        private boolean enableValidation = true;
        private List<String> validationRules = new ArrayList<>();

        // Getters and setters
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }

        public String getTemplate() { return template; }
        public void setTemplate(String template) { this.template = template; }

        public String getTheme() { return theme; }
        public void setTheme(String theme) { this.theme = theme; }

        public String getOutputSubdirectory() { return outputSubdirectory; }
        public void setOutputSubdirectory(String outputSubdirectory) { this.outputSubdirectory = outputSubdirectory; }

        public String getFileExtension() { return fileExtension; }
        public void setFileExtension(String fileExtension) { this.fileExtension = fileExtension; }

        public int getQualityLevel() { return qualityLevel; }
        public void setQualityLevel(int qualityLevel) { this.qualityLevel = qualityLevel; }

        public boolean isCompressOutput() { return compressOutput; }
        public void setCompressOutput(boolean compressOutput) { this.compressOutput = compressOutput; }

        public boolean isOptimizeImages() { return optimizeImages; }
        public void setOptimizeImages(boolean optimizeImages) { this.optimizeImages = optimizeImages; }

        public boolean isMinifyContent() { return minifyContent; }
        public void setMinifyContent(boolean minifyContent) { this.minifyContent = minifyContent; }

        public boolean isEnableSyntaxHighlighting() { return enableSyntaxHighlighting; }
        public void setEnableSyntaxHighlighting(boolean enableSyntaxHighlighting) { this.enableSyntaxHighlighting = enableSyntaxHighlighting; }

        public Map<String, Object> getCustomOptions() { return customOptions; }
        public void setCustomOptions(Map<String, Object> customOptions) { this.customOptions = customOptions; }

        public List<String> getPostProcessingCommands() { return postProcessingCommands; }
        public void setPostProcessingCommands(List<String> postProcessingCommands) { this.postProcessingCommands = postProcessingCommands; }

        public boolean isEnableValidation() { return enableValidation; }
        public void setEnableValidation(boolean enableValidation) { this.enableValidation = enableValidation; }

        public List<String> getValidationRules() { return validationRules; }
        public void setValidationRules(List<String> validationRules) { this.validationRules = validationRules; }
    }

    // === THEME AND STYLING CONFIGURATION ===

    @Valid
    private ThemeConfig theme = new ThemeConfig();

    public static class ThemeConfig {
        @NotBlank(message = "Default theme name cannot be blank")
        private String defaultTheme = "modern";

        private boolean enableCustomThemes = true;
        private Path customThemesPath = Paths.get("themes");

        // Built-in themes
        private Map<String, BuiltInTheme> builtInThemes = new HashMap<>(Map.of(
                "default", new BuiltInTheme("Default", "Clean and simple documentation theme"),
                "modern", new BuiltInTheme("Modern", "Contemporary design with enhanced typography"),
                "minimal", new BuiltInTheme("Minimal", "Ultra-clean theme with focus on content"),
                "corporate", new BuiltInTheme("Corporate", "Professional theme for enterprise documentation"),
                "developer", new BuiltInTheme("Developer", "Code-focused theme with syntax highlighting"),
                "academic", new BuiltInTheme("Academic", "Scholarly theme with citations and references")
        ));

        // Global styling options
        private String primaryColor = "#007bff";
        private String secondaryColor = "#6c757d";
        private String accentColor = "#28a745";
        private String backgroundColor = "#ffffff";
        private String textColor = "#333333";

        private String fontFamily = "-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif";
        private String headingFontFamily = "inherit";
        private String codeFontFamily = "'SF Mono', 'Monaco', 'Inconsolata', monospace";

        @Min(value = 10, message = "Base font size must be at least 10px")
        @Max(value = 24, message = "Base font size cannot exceed 24px")
        private int baseFontSize = 14;

        @DecimalMin(value = "1.0", message = "Line height must be at least 1.0")
        @DecimalMax(value = "3.0", message = "Line height cannot exceed 3.0")
        private double lineHeight = 1.6;

        // Responsive design
        private boolean enableResponsiveDesign = true;
        private String mobileBreakpoint = "768px";
        private String tabletBreakpoint = "1024px";
        private String desktopBreakpoint = "1200px";

        // Custom CSS
        private String customCss = "";
        private List<String> customCssFiles = new ArrayList<>();

        // JavaScript enhancements
        private boolean enableJavaScript = true;
        private String customJavaScript = "";
        private List<String> customJavaScriptFiles = new ArrayList<>();

        // Theme-specific assets
        private Map<String, String> themeAssets = new HashMap<>();

        // Getters and setters
        public String getDefaultTheme() { return defaultTheme; }
        public void setDefaultTheme(String defaultTheme) { this.defaultTheme = defaultTheme; }

        public boolean isEnableCustomThemes() { return enableCustomThemes; }
        public void setEnableCustomThemes(boolean enableCustomThemes) { this.enableCustomThemes = enableCustomThemes; }

        public Path getCustomThemesPath() { return customThemesPath; }
        public void setCustomThemesPath(Path customThemesPath) { this.customThemesPath = customThemesPath; }

        public Map<String, BuiltInTheme> getBuiltInThemes() { return builtInThemes; }
        public void setBuiltInThemes(Map<String, BuiltInTheme> builtInThemes) { this.builtInThemes = builtInThemes; }

        public String getPrimaryColor() { return primaryColor; }
        public void setPrimaryColor(String primaryColor) { this.primaryColor = primaryColor; }

        public String getSecondaryColor() { return secondaryColor; }
        public void setSecondaryColor(String secondaryColor) { this.secondaryColor = secondaryColor; }

        public String getAccentColor() { return accentColor; }
        public void setAccentColor(String accentColor) { this.accentColor = accentColor; }

        public String getBackgroundColor() { return backgroundColor; }
        public void setBackgroundColor(String backgroundColor) { this.backgroundColor = backgroundColor; }

        public String getTextColor() { return textColor; }
        public void setTextColor(String textColor) { this.textColor = textColor; }

        public String getFontFamily() { return fontFamily; }
        public void setFontFamily(String fontFamily) { this.fontFamily = fontFamily; }

        public String getHeadingFontFamily() { return headingFontFamily; }
        public void setHeadingFontFamily(String headingFontFamily) { this.headingFontFamily = headingFontFamily; }

        public String getCodeFontFamily() { return codeFontFamily; }
        public void setCodeFontFamily(String codeFontFamily) { this.codeFontFamily = codeFontFamily; }

        public int getBaseFontSize() { return baseFontSize; }
        public void setBaseFontSize(int baseFontSize) { this.baseFontSize = baseFontSize; }

        public double getLineHeight() { return lineHeight; }
        public void setLineHeight(double lineHeight) { this.lineHeight = lineHeight; }

        public boolean isEnableResponsiveDesign() { return enableResponsiveDesign; }
        public void setEnableResponsiveDesign(boolean enableResponsiveDesign) { this.enableResponsiveDesign = enableResponsiveDesign; }

        public String getMobileBreakpoint() { return mobileBreakpoint; }
        public void setMobileBreakpoint(String mobileBreakpoint) { this.mobileBreakpoint = mobileBreakpoint; }

        public String getTabletBreakpoint() { return tabletBreakpoint; }
        public void setTabletBreakpoint(String tabletBreakpoint) { this.tabletBreakpoint = tabletBreakpoint; }

        public String getDesktopBreakpoint() { return desktopBreakpoint; }
        public void setDesktopBreakpoint(String desktopBreakpoint) { this.desktopBreakpoint = desktopBreakpoint; }

        public String getCustomCss() { return customCss; }
        public void setCustomCss(String customCss) { this.customCss = customCss; }

        public List<String> getCustomCssFiles() { return customCssFiles; }
        public void setCustomCssFiles(List<String> customCssFiles) { this.customCssFiles = customCssFiles; }

        public boolean isEnableJavaScript() { return enableJavaScript; }
        public void setEnableJavaScript(boolean enableJavaScript) { this.enableJavaScript = enableJavaScript; }

        public String getCustomJavaScript() { return customJavaScript; }
        public void setCustomJavaScript(String customJavaScript) { this.customJavaScript = customJavaScript; }

        public List<String> getCustomJavaScriptFiles() { return customJavaScriptFiles; }
        public void setCustomJavaScriptFiles(List<String> customJavaScriptFiles) { this.customJavaScriptFiles = customJavaScriptFiles; }

        public Map<String, String> getThemeAssets() { return themeAssets; }
        public void setThemeAssets(Map<String, String> themeAssets) { this.themeAssets = themeAssets; }
    }

    public static class BuiltInTheme {
        private final String displayName;
        private final String description;

        public BuiltInTheme(String displayName, String description) {
            this.displayName = displayName;
            this.description = description;
        }

        public String getDisplayName() { return displayName; }
        public String getDescription() { return description; }
    }

    // === ASSET MANAGEMENT CONFIGURATION ===

    @Valid
    private AssetConfig assets = new AssetConfig();

    public static class AssetConfig {
        private boolean enableAssetBundling = true;
        private boolean enableAssetOptimization = true;
        private boolean enableAssetCaching = true;

        private List<Path> assetPaths = Arrays.asList(
                Paths.get("assets"),
                Paths.get("images"),
                Paths.get("diagrams")
        );

        private Path assetsOutputDirectory = Paths.get("assets");

        // Image processing
        private boolean optimizeImages = true;
        private boolean generateImageVariants = false; // Responsive images

        @Min(value = 1, message = "Image quality must be at least 1")
        @Max(value = 100, message = "Image quality cannot exceed 100")
        private int imageQuality = 85;

        @Min(value = 100, message = "Maximum image width must be at least 100px")
        @Max(value = 8000, message = "Maximum image width cannot exceed 8000px")
        private int maxImageWidth = 1920;

        @Min(value = 100, message = "Maximum image height must be at least 100px")
        @Max(value = 8000, message = "Maximum image height cannot exceed 8000px")
        private int maxImageHeight = 1080;

        private List<String> supportedImageFormats = Arrays.asList("jpg", "jpeg", "png", "gif", "svg", "webp");

        // CSS and JavaScript processing
        private boolean minifyCss = true;
        private boolean minifyJavaScript = true;
        private boolean bundleCss = true;
        private boolean bundleJavaScript = true;

        // Font handling
        private boolean embedFonts = false;
        private boolean optimizeFonts = true;
        private List<String> supportedFontFormats = Arrays.asList("woff2", "woff", "ttf", "otf");

        // Asset versioning
        private boolean enableAssetVersioning = true;
        private String versioningStrategy = "hash"; // hash, timestamp, semantic

        // CDN and external assets
        private boolean enableCdnFallback = true;
        private Map<String, String> cdnUrls = new HashMap<>(Map.of(
                "bootstrap", "https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css",
                "highlight.js", "https://cdnjs.cloudflare.com/ajax/libs/highlight.js/11.8.0/highlight.min.js",
                "mermaid", "https://cdn.jsdelivr.net/npm/mermaid@10.0.0/dist/mermaid.min.js"
        ));

        // Getters and setters
        public boolean isEnableAssetBundling() { return enableAssetBundling; }
        public void setEnableAssetBundling(boolean enableAssetBundling) { this.enableAssetBundling = enableAssetBundling; }

        public boolean isEnableAssetOptimization() { return enableAssetOptimization; }
        public void setEnableAssetOptimization(boolean enableAssetOptimization) { this.enableAssetOptimization = enableAssetOptimization; }

        public boolean isEnableAssetCaching() { return enableAssetCaching; }
        public void setEnableAssetCaching(boolean enableAssetCaching) { this.enableAssetCaching = enableAssetCaching; }

        public List<Path> getAssetPaths() { return assetPaths; }
        public void setAssetPaths(List<Path> assetPaths) { this.assetPaths = assetPaths; }

        public Path getAssetsOutputDirectory() { return assetsOutputDirectory; }
        public void setAssetsOutputDirectory(Path assetsOutputDirectory) { this.assetsOutputDirectory = assetsOutputDirectory; }

        public boolean isOptimizeImages() { return optimizeImages; }
        public void setOptimizeImages(boolean optimizeImages) { this.optimizeImages = optimizeImages; }

        public boolean isGenerateImageVariants() { return generateImageVariants; }
        public void setGenerateImageVariants(boolean generateImageVariants) { this.generateImageVariants = generateImageVariants; }

        public int getImageQuality() { return imageQuality; }
        public void setImageQuality(int imageQuality) { this.imageQuality = imageQuality; }

        public int getMaxImageWidth() { return maxImageWidth; }
        public void setMaxImageWidth(int maxImageWidth) { this.maxImageWidth = maxImageWidth; }

        public int getMaxImageHeight() { return maxImageHeight; }
        public void setMaxImageHeight(int maxImageHeight) { this.maxImageHeight = maxImageHeight; }

        public List<String> getSupportedImageFormats() { return supportedImageFormats; }
        public void setSupportedImageFormats(List<String> supportedImageFormats) { this.supportedImageFormats = supportedImageFormats; }

        public boolean isMinifyCss() { return minifyCss; }
        public void setMinifyCss(boolean minifyCss) { this.minifyCss = minifyCss; }

        public boolean isMinifyJavaScript() { return minifyJavaScript; }
        public void setMinifyJavaScript(boolean minifyJavaScript) { this.minifyJavaScript = minifyJavaScript; }

        public boolean isBundleCss() { return bundleCss; }
        public void setBundleCss(boolean bundleCss) { this.bundleCss = bundleCss; }

        public boolean isBundleJavaScript() { return bundleJavaScript; }
        public void setBundleJavaScript(boolean bundleJavaScript) { this.bundleJavaScript = bundleJavaScript; }

        public boolean isEmbedFonts() { return embedFonts; }
        public void setEmbedFonts(boolean embedFonts) { this.embedFonts = embedFonts; }

        public boolean isOptimizeFonts() { return optimizeFonts; }
        public void setOptimizeFonts(boolean optimizeFonts) { this.optimizeFonts = optimizeFonts; }

        public List<String> getSupportedFontFormats() { return supportedFontFormats; }
        public void setSupportedFontFormats(List<String> supportedFontFormats) { this.supportedFontFormats = supportedFontFormats; }

        public boolean isEnableAssetVersioning() { return enableAssetVersioning; }
        public void setEnableAssetVersioning(boolean enableAssetVersioning) { this.enableAssetVersioning = enableAssetVersioning; }

        public String getVersioningStrategy() { return versioningStrategy; }
        public void setVersioningStrategy(String versioningStrategy) { this.versioningStrategy = versioningStrategy; }

        public boolean isEnableCdnFallback() { return enableCdnFallback; }
        public void setEnableCdnFallback(boolean enableCdnFallback) { this.enableCdnFallback = enableCdnFallback; }

        public Map<String, String> getCdnUrls() { return cdnUrls; }
        public void setCdnUrls(Map<String, String> cdnUrls) { this.cdnUrls = cdnUrls; }
    }

    // === BUNDLING AND PACKAGING CONFIGURATION ===

    @Valid
    private BundleConfig bundles = new BundleConfig();

    public static class BundleConfig {
        private boolean enableBundling = false;
        private boolean createZipBundles = true;
        private boolean createTarBundles = false;

        @Min(value = 0, message = "Compression level must be between 0 and 9")
        @Max(value = 9, message = "Compression level must be between 0 and 9")
        private int compressionLevel = 6;

        private boolean includeSourceFiles = false;
        private boolean includeDiagrams = true;
        private boolean includeAssets = true;
        private boolean includeMetadata = true;

        // Bundle naming
        private String bundlePrefix = "";
        private String bundleSuffix = "_docs";
        private boolean includeVersionInBundleName = true;
        private boolean includeDateInBundleName = false;

        // Bundle organization
        private Map<String, List<ExportFormat>> bundleGroups = new HashMap<>(Map.of(
                "complete", Arrays.asList(
                        ExportFormat.MARKDOWN,
                        ExportFormat.HTML,
                        ExportFormat.PDF
                ),
                "web", Arrays.asList(
                        ExportFormat.HTML,
                        ExportFormat.JSON
                ),
                "api", Arrays.asList(
                        ExportFormat.OPENAPI,
                        ExportFormat.JSON
                )
        ));

        // Bundle metadata
        private Map<String, String> bundleMetadata = new HashMap<>();

        // Getters and setters
        public boolean isEnableBundling() { return enableBundling; }
        public void setEnableBundling(boolean enableBundling) { this.enableBundling = enableBundling; }

        public boolean isCreateZipBundles() { return createZipBundles; }
        public void setCreateZipBundles(boolean createZipBundles) { this.createZipBundles = createZipBundles; }

        public boolean isCreateTarBundles() { return createTarBundles; }
        public void setCreateTarBundles(boolean createTarBundles) { this.createTarBundles = createTarBundles; }

        public int getCompressionLevel() { return compressionLevel; }
        public void setCompressionLevel(int compressionLevel) { this.compressionLevel = compressionLevel; }

        public boolean isIncludeSourceFiles() { return includeSourceFiles; }
        public void setIncludeSourceFiles(boolean includeSourceFiles) { this.includeSourceFiles = includeSourceFiles; }

        public boolean isIncludeDiagrams() { return includeDiagrams; }
        public void setIncludeDiagrams(boolean includeDiagrams) { this.includeDiagrams = includeDiagrams; }

        public boolean isIncludeAssets() { return includeAssets; }
        public void setIncludeAssets(boolean includeAssets) { this.includeAssets = includeAssets; }

        public boolean isIncludeMetadata() { return includeMetadata; }
        public void setIncludeMetadata(boolean includeMetadata) { this.includeMetadata = includeMetadata; }

        public String getBundlePrefix() { return bundlePrefix; }
        public void setBundlePrefix(String bundlePrefix) { this.bundlePrefix = bundlePrefix; }

        public String getBundleSuffix() { return bundleSuffix; }
        public void setBundleSuffix(String bundleSuffix) { this.bundleSuffix = bundleSuffix; }

        public boolean isIncludeVersionInBundleName() { return includeVersionInBundleName; }
        public void setIncludeVersionInBundleName(boolean includeVersionInBundleName) { this.includeVersionInBundleName = includeVersionInBundleName; }

        public boolean isIncludeDateInBundleName() { return includeDateInBundleName; }
        public void setIncludeDateInBundleName(boolean includeDateInBundleName) { this.includeDateInBundleName = includeDateInBundleName; }

        public Map<String, List<ExportFormat>> getBundleGroups() { return bundleGroups; }
        public void setBundleGroups(Map<String, List<ExportFormat>> bundleGroups) { this.bundleGroups = bundleGroups; }

        public Map<String, String> getBundleMetadata() { return bundleMetadata; }
        public void setBundleMetadata(Map<String, String> bundleMetadata) { this.bundleMetadata = bundleMetadata; }
    }

    // === PERFORMANCE CONFIGURATION ===

    @Valid
    private PerformanceConfig performance = new PerformanceConfig();

    public static class PerformanceConfig {
        private boolean enableParallelExport = true;

        @Min(value = 1, message = "Max concurrent exports must be at least 1")
        @Max(value = 16, message = "Max concurrent exports cannot exceed 16")
        private int maxConcurrentExports = 4;

        @Min(value = 1, message = "Export timeout must be at least 1 minute")
        @Max(value = 120, message = "Export timeout cannot exceed 120 minutes")
        private int exportTimeoutMinutes = 30;

        private boolean enableCaching = true;
        private boolean enableIncrementalExport = true;

        @Min(value = 1, message = "Cache size must be at least 1")
        @Max(value = 10000, message = "Cache size cannot exceed 10000")
        private int cacheSize = 1000;

        private Duration cacheTtl = Duration.ofHours(24);

        // Memory management
        @Min(value = 256, message = "Memory limit must be at least 256 MB")
        @Max(value = 8192, message = "Memory limit cannot exceed 8192 MB")
        private int memoryLimitMb = 1024;

        private boolean enableMemoryMonitoring = true;
        private boolean enableGarbageCollection = true;

        // Progress reporting
        private boolean enableProgressReporting = true;
        private boolean enableDetailedLogging = false;

        @Min(value = 1, message = "Progress update interval must be at least 1 second")
        @Max(value = 60, message = "Progress update interval cannot exceed 60 seconds")
        private int progressUpdateIntervalSeconds = 5;

        // Getters and setters
        public boolean isEnableParallelExport() { return enableParallelExport; }
        public void setEnableParallelExport(boolean enableParallelExport) { this.enableParallelExport = enableParallelExport; }

        public int getMaxConcurrentExports() { return maxConcurrentExports; }
        public void setMaxConcurrentExports(int maxConcurrentExports) { this.maxConcurrentExports = maxConcurrentExports; }

        public int getExportTimeoutMinutes() { return exportTimeoutMinutes; }
        public void setExportTimeoutMinutes(int exportTimeoutMinutes) { this.exportTimeoutMinutes = exportTimeoutMinutes; }

        public boolean isEnableCaching() { return enableCaching; }
        public void setEnableCaching(boolean enableCaching) { this.enableCaching = enableCaching; }

        public boolean isEnableIncrementalExport() { return enableIncrementalExport; }
        public void setEnableIncrementalExport(boolean enableIncrementalExport) { this.enableIncrementalExport = enableIncrementalExport; }

        public int getCacheSize() { return cacheSize; }
        public void setCacheSize(int cacheSize) { this.cacheSize = cacheSize; }

        public Duration getCacheTtl() { return cacheTtl; }
        public void setCacheTtl(Duration cacheTtl) { this.cacheTtl = cacheTtl; }

        public int getMemoryLimitMb() { return memoryLimitMb; }
        public void setMemoryLimitMb(int memoryLimitMb) { this.memoryLimitMb = memoryLimitMb; }

        public boolean isEnableMemoryMonitoring() { return enableMemoryMonitoring; }
        public void setEnableMemoryMonitoring(boolean enableMemoryMonitoring) { this.enableMemoryMonitoring = enableMemoryMonitoring; }

        public boolean isEnableGarbageCollection() { return enableGarbageCollection; }
        public void setEnableGarbageCollection(boolean enableGarbageCollection) { this.enableGarbageCollection = enableGarbageCollection; }

        public boolean isEnableProgressReporting() { return enableProgressReporting; }
        public void setEnableProgressReporting(boolean enableProgressReporting) { this.enableProgressReporting = enableProgressReporting; }

        public boolean isEnableDetailedLogging() { return enableDetailedLogging; }
        public void setEnableDetailedLogging(boolean enableDetailedLogging) { this.enableDetailedLogging = enableDetailedLogging; }

        public int getProgressUpdateIntervalSeconds() { return progressUpdateIntervalSeconds; }
        public void setProgressUpdateIntervalSeconds(int progressUpdateIntervalSeconds) { this.progressUpdateIntervalSeconds = progressUpdateIntervalSeconds; }
    }

    // === QUALITY CONTROL CONFIGURATION ===

    @Valid
    private QualityConfig quality = new QualityConfig();

    public static class QualityConfig {
        private boolean enableQualityControl = true;
        private boolean enablePostExportValidation = true;
        private boolean enableLinkValidation = true;
        private boolean enableImageValidation = true;
        private boolean enableContentValidation = true;

        // File size limits
        @Min(value = 1, message = "Maximum file size must be at least 1 KB")
        @Max(value = 1048576, message = "Maximum file size cannot exceed 1 GB")
        private int maxFileSizeKb = 51200; // 50 MB

        @Min(value = 1, message = "Maximum bundle size must be at least 1 MB")
        @Max(value = 10485760, message = "Maximum bundle size cannot exceed 10 GB")
        private int maxBundleSizeKb = 1048576; // 1 GB

        // Content quality thresholds
        @DecimalMin(value = "0.0", message = "Minimum content quality must be between 0.0 and 1.0")
        @DecimalMax(value = "1.0", message = "Maximum content quality must be between 0.0 and 1.0")
        private double minContentQuality = 0.7;

        // Validation rules
        private List<String> requiredSections = Arrays.asList(
                "overview", "getting-started", "api-reference"
        );

        private List<String> forbiddenContent = Arrays.asList(
                "TODO", "FIXME", "placeholder", "lorem ipsum"
        );

        // Error handling
        private boolean failOnValidationErrors = false;
        private boolean generateValidationReport = true;

        private String validationReportPath = "validation-report.json";

        // Getters and setters
        public boolean isEnableQualityControl() { return enableQualityControl; }
        public void setEnableQualityControl(boolean enableQualityControl) { this.enableQualityControl = enableQualityControl; }

        public boolean isEnablePostExportValidation() { return enablePostExportValidation; }
        public void setEnablePostExportValidation(boolean enablePostExportValidation) { this.enablePostExportValidation = enablePostExportValidation; }

        public boolean isEnableLinkValidation() { return enableLinkValidation; }
        public void setEnableLinkValidation(boolean enableLinkValidation) { this.enableLinkValidation = enableLinkValidation; }

        public boolean isEnableImageValidation() { return enableImageValidation; }
        public void setEnableImageValidation(boolean enableImageValidation) { this.enableImageValidation = enableImageValidation; }

        public boolean isEnableContentValidation() { return enableContentValidation; }
        public void setEnableContentValidation(boolean enableContentValidation) { this.enableContentValidation = enableContentValidation; }

        public int getMaxFileSizeKb() { return maxFileSizeKb; }
        public void setMaxFileSizeKb(int maxFileSizeKb) { this.maxFileSizeKb = maxFileSizeKb; }

        public int getMaxBundleSizeKb() { return maxBundleSizeKb; }
        public void setMaxBundleSizeKb(int maxBundleSizeKb) { this.maxBundleSizeKb = maxBundleSizeKb; }

        public double getMinContentQuality() { return minContentQuality; }
        public void setMinContentQuality(double minContentQuality) { this.minContentQuality = minContentQuality; }

        public List<String> getRequiredSections() { return requiredSections; }
        public void setRequiredSections(List<String> requiredSections) { this.requiredSections = requiredSections; }

        public List<String> getForbiddenContent() { return forbiddenContent; }
        public void setForbiddenContent(List<String> forbiddenContent) { this.forbiddenContent = forbiddenContent; }

        public boolean isFailOnValidationErrors() { return failOnValidationErrors; }
        public void setFailOnValidationErrors(boolean failOnValidationErrors) { this.failOnValidationErrors = failOnValidationErrors; }

        public boolean isGenerateValidationReport() { return generateValidationReport; }
        public void setGenerateValidationReport(boolean generateValidationReport) { this.generateValidationReport = generateValidationReport; }

        public String getValidationReportPath() { return validationReportPath; }
        public void setValidationReportPath(String validationReportPath) { this.validationReportPath = validationReportPath; }
    }

    // === MAIN CONFIGURATION GETTERS AND SETTERS ===

    public Set<ExportFormat> getFormats() { return formats; }
    public void setFormats(Set<ExportFormat> formats) { this.formats = formats; }

    public Path getOutputPath() { return outputPath; }
    public void setOutputPath(Path outputPath) { this.outputPath = outputPath; }

    public boolean isCreateBackups() { return createBackups; }
    public void setCreateBackups(boolean createBackups) { this.createBackups = createBackups; }

    public boolean isOverwriteExisting() { return overwriteExisting; }
    public void setOverwriteExisting(boolean overwriteExisting) { this.overwriteExisting = overwriteExisting; }

    public boolean isCreateDirectoryStructure() { return createDirectoryStructure; }
    public void setCreateDirectoryStructure(boolean createDirectoryStructure) { this.createDirectoryStructure = createDirectoryStructure; }

    public boolean isGenerateIndex() { return generateIndex; }
    public void setGenerateIndex(boolean generateIndex) { this.generateIndex = generateIndex; }

    public boolean isIncludeDateInFilename() { return includeDateInFilename; }
    public void setIncludeDateInFilename(boolean includeDateInFilename) { this.includeDateInFilename = includeDateInFilename; }

    public boolean isIncludeVersionInFilename() { return includeVersionInFilename; }
    public void setIncludeVersionInFilename(boolean includeVersionInFilename) { this.includeVersionInFilename = includeVersionInFilename; }

    public String getFilePrefix() { return filePrefix; }
    public void setFilePrefix(String filePrefix) { this.filePrefix = filePrefix; }

    public String getFileSuffix() { return fileSuffix; }
    public void setFileSuffix(String fileSuffix) { this.fileSuffix = fileSuffix; }

    public String getDateFormat() { return dateFormat; }
    public void setDateFormat(String dateFormat) { this.dateFormat = dateFormat; }

    public Map<ExportFormat, FormatConfig> getFormatConfigs() { return formatConfigs; }
    public void setFormatConfigs(Map<ExportFormat, FormatConfig> formatConfigs) { this.formatConfigs = formatConfigs; }

    public ThemeConfig getTheme() { return theme; }
    public void setTheme(ThemeConfig theme) { this.theme = theme; }

    public AssetConfig getAssets() { return assets; }
    public void setAssets(AssetConfig assets) { this.assets = assets; }

    public BundleConfig getBundles() { return bundles; }
    public void setBundles(BundleConfig bundles) { this.bundles = bundles; }

    public PerformanceConfig getPerformance() { return performance; }
    public void setPerformance(PerformanceConfig performance) { this.performance = performance; }

    public QualityConfig getQuality() { return quality; }
    public void setQuality(QualityConfig quality) { this.quality = quality; }

    // === CONVENIENCE METHODS ===

    /**
     * Get format configuration for specific export format
     */
    public FormatConfig getFormatConfig(ExportFormat format) {
        return formatConfigs.computeIfAbsent(format, k -> new FormatConfig());
    }

    /**
     * Check if format is enabled
     */
    public boolean isFormatEnabled(ExportFormat format) {
        return formats.contains(format) && getFormatConfig(format).isEnabled();
    }

    /**
     * Get enabled formats
     */
    public Set<ExportFormat> getEnabledFormats() {
        return formats.stream()
                .filter(this::isFormatEnabled)
                .collect(java.util.stream.Collectors.toSet());
    }

    /**
     * Check if bundling is enabled
     */
    public boolean isBundlingEnabled() {
        return bundles.isEnableBundling() &&
                (bundles.isCreateZipBundles() || bundles.isCreateTarBundles());
    }

    /**
     * Get bundle groups that contain the specified format
     */
    public Set<String> getBundleGroupsForFormat(ExportFormat format) {
        return bundles.getBundleGroups().entrySet().stream()
                .filter(entry -> entry.getValue().contains(format))
                .map(Map.Entry::getKey)
                .collect(java.util.stream.Collectors.toSet());
    }

    /**
     * Initialize default format configurations
     */
    public void initializeDefaultFormatConfigs() {
        if (formatConfigs.isEmpty()) {
            // Markdown configuration
            FormatConfig markdownConfig = new FormatConfig();
            markdownConfig.setTheme("github");
            markdownConfig.setEnableSyntaxHighlighting(true);
            markdownConfig.getValidationRules().addAll(Arrays.asList("check-links", "check-headers"));
            formatConfigs.put(ExportFormat.MARKDOWN, markdownConfig);

            // HTML configuration
            FormatConfig htmlConfig = new FormatConfig();
            htmlConfig.setTheme("modern");
            htmlConfig.setOptimizeImages(true);
            htmlConfig.setMinifyContent(false);
            htmlConfig.setCompressOutput(false);
            htmlConfig.getCustomOptions().put("responsive", true);
            htmlConfig.getCustomOptions().put("includeNavigation", true);
            formatConfigs.put(ExportFormat.HTML, htmlConfig);

            // PDF configuration
            FormatConfig pdfConfig = new FormatConfig();
            pdfConfig.setTheme("print");
            pdfConfig.setQualityLevel(9);
            pdfConfig.getCustomOptions().put("pageSize", "A4");
            pdfConfig.getCustomOptions().put("margins", "normal");
            pdfConfig.getCustomOptions().put("headerFooter", true);
            formatConfigs.put(ExportFormat.PDF, pdfConfig);

            // OpenAPI configuration
            FormatConfig openApiConfig = new FormatConfig();
            openApiConfig.setTheme("swagger");
            openApiConfig.getValidationRules().addAll(Arrays.asList("validate-schema", "check-examples"));
            openApiConfig.getCustomOptions().put("includeExamples", true);
            openApiConfig.getCustomOptions().put("validateSchema", true);
            formatConfigs.put(ExportFormat.OPENAPI, openApiConfig);
        }
    }

    /**
     * Get output file path for format
     */
    public Path getOutputFilePathForFormat(ExportFormat format, String baseFileName) {
        FormatConfig formatConfig = getFormatConfig(format);

        // Build filename
        StringBuilder filename = new StringBuilder();

        if (!filePrefix.isEmpty()) {
            filename.append(filePrefix).append("_");
        }

        filename.append(baseFileName);

        if (!fileSuffix.isEmpty()) {
            filename.append("_").append(fileSuffix);
        }

        if (includeVersionInFilename) {
            // Version would be provided by the calling context
            filename.append("_v1.0.0"); // Placeholder
        }

        if (includeDateInFilename) {
            filename.append("_").append(java.time.LocalDate.now().format(
                    java.time.format.DateTimeFormatter.ofPattern(dateFormat)));
        }

        // Add extension
        String extension = formatConfig.getFileExtension();
        if (extension == null || extension.isEmpty()) {
            extension = format.getDefaultExtension();
        }
        filename.append(".").append(extension);

        // Determine output directory
        Path outputDir = outputPath;
        if (formatConfig.getOutputSubdirectory() != null && !formatConfig.getOutputSubdirectory().isEmpty()) {
            outputDir = outputPath.resolve(formatConfig.getOutputSubdirectory());
        }

        return outputDir.resolve(filename.toString());
    }

    /**
     * Validate export configuration
     */
    public List<String> validateConfiguration() {
        List<String> errors = new ArrayList<>();

        if (formats.isEmpty()) {
            errors.add("At least one export format must be specified");
        }

        if (outputPath == null) {
            errors.add("Output path cannot be null");
        }

        // Validate format configurations
        for (Map.Entry<ExportFormat, FormatConfig> entry : formatConfigs.entrySet()) {
            FormatConfig config = entry.getValue();
            if (config.getQualityLevel() < 1 || config.getQualityLevel() > 10) {
                errors.add("Quality level for " + entry.getKey().getDisplayName() + " must be between 1 and 10");
            }
        }

        // Validate theme configuration
        if (theme.getBaseFontSize() < 10 || theme.getBaseFontSize() > 24) {
            errors.add("Base font size must be between 10 and 24 pixels");
        }

        // Validate asset configuration
        if (assets.getImageQuality() < 1 || assets.getImageQuality() > 100) {
            errors.add("Image quality must be between 1 and 100");
        }

        // Validate performance configuration
        if (performance.getMaxConcurrentExports() > Runtime.getRuntime().availableProcessors() * 2) {
            errors.add("Maximum concurrent exports should not exceed 2x available processors");
        }

        return errors;
    }

    /**
     * Create configuration summary
     */
    public String getConfigurationSummary() {
        StringBuilder summary = new StringBuilder();

        summary.append("Export Configuration Summary:\n");
        summary.append("============================\n");
        summary.append("Output Path: ").append(outputPath).append("\n");
        summary.append("Formats: ").append(formats.stream()
                .map(ExportFormat::getDisplayName)
                .collect(java.util.stream.Collectors.joining(", "))).append("\n");
        summary.append("Theme: ").append(theme.getDefaultTheme()).append("\n");
        summary.append("Bundling: ").append(isBundlingEnabled() ? "Enabled" : "Disabled").append("\n");
        summary.append("Parallel Export: ").append(performance.isEnableParallelExport() ?
                "Enabled (" + performance.getMaxConcurrentExports() + " threads)" : "Disabled").append("\n");
        summary.append("Quality Control: ").append(quality.isEnableQualityControl() ? "Enabled" : "Disabled").append("\n");
        summary.append("Asset Optimization: ").append(assets.isEnableAssetOptimization() ? "Enabled" : "Disabled").append("\n");

        return summary.toString();
    }

    /**
     * Get total estimated processing time in minutes
     */
    public int getEstimatedProcessingTimeMinutes() {
        int baseTime = formats.size() * 2; // 2 minutes per format base time

        if (assets.isEnableAssetOptimization()) {
            baseTime += 5; // Additional time for asset optimization
        }

        if (bundles.isEnableBundling()) {
            baseTime += 3; // Additional time for bundling
        }

        if (quality.isEnableQualityControl()) {
            baseTime += 2; // Additional time for quality control
        }

        // Adjust for parallel processing
        if (performance.isEnableParallelExport() && performance.getMaxConcurrentExports() > 1) {
            baseTime = (int) Math.ceil(baseTime / (double) performance.getMaxConcurrentExports());
        }

        return Math.max(baseTime, 1); // At least 1 minute
    }

    @Override
    public String toString() {
        return "ExportConfig{" +
                "formats=" + formats.size() +
                ", outputPath='" + outputPath + '\'' +
                ", theme='" + theme.getDefaultTheme() + '\'' +
                ", bundlingEnabled=" + isBundlingEnabled() +
                ", parallelExport=" + performance.isEnableParallelExport() +
                ", qualityControl=" + quality.isEnableQualityControl() +
                '}';
    }
}

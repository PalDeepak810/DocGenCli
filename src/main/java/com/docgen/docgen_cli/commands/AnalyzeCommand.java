package com.docgen.docgen_cli.commands;


import com.docgen.docgen_cli.util.*;
import com.docgen.docgen_cli.modals.ApiAnalysisResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import com.docgen.docgen_cli.template.*;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Comprehensive project analysis command for DocGenCLI.
 * This command provides deep insights into project structure, code quality,
 * documentation coverage, API analysis, dependencies, and architectural patterns
 * with advanced metrics, reporting, and recommendations.
 *
 * Features:
 * - Multi-language project analysis (Java, Node.js, Python, etc.)
 * - Code quality metrics and complexity analysis
 * - Documentation coverage assessment
 * - API endpoint discovery and analysis
 * - Dependency analysis and security scanning
 * - Architecture pattern detection
 * - Performance and maintainability insights
 * - Interactive reports with visualizations
 * - Export capabilities (JSON, HTML, Markdown)
 * - Trend analysis and historical comparisons
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
@Command(
        name = "analyze",
        description = "Analyze project structure, code quality, and documentation coverage",
        mixinStandardHelpOptions = true,
        subcommands = {
                AnalyzeCommand.CodeQualityCommand.class,
                AnalyzeCommand.ApiAnalysisCommand.class,
                AnalyzeCommand.DependencyCommand.class,
                AnalyzeCommand.DocumentationCommand.class,
                AnalyzeCommand.ArchitectureCommand.class
        }
)
public class AnalyzeCommand implements Callable<Integer> {

    private static final Logger logger = LoggerFactory.getLogger(AnalyzeCommand.class);

    // === MAIN COMMAND OPTIONS ===

    @Parameters(
            index = "0",
            paramLabel = "PROJECT_PATH",
            description = "Path to the project root directory"
    )
    private Path projectPath;

    @Option(
            names = {"-o", "--output"},
            paramLabel = "OUTPUT_FILE",
            description = "Output file for analysis report (default: analysis-report.html)"
    )
    private Path outputFile;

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
            names = {"--include-tests"},
            description = "Include test files in analysis",
            defaultValue = "true"
    )
    private boolean includeTests;

    @Option(
            names = {"--include-dependencies"},
            description = "Include dependency analysis",
            defaultValue = "true"
    )
    private boolean includeDependencies;

    @Option(
            names = {"--include-security"},
            description = "Include security vulnerability analysis",
            defaultValue = "true"
    )
    private boolean includeSecurity;

    @Option(
            names = {"--include-performance"},
            description = "Include performance analysis",
            defaultValue = "true"
    )
    private boolean includePerformance;

    @Option(
            names = {"--include-docs"},
            description = "Include documentation coverage analysis",
            defaultValue = "true"
    )
    private boolean includeDocumentation;

    @Option(
            names = {"--depth"},
            paramLabel = "DEPTH",
            description = "Analysis depth level (1-5, default: 3)",
            defaultValue = "3"
    )
    private int analysisDepth;

    @Option(
            names = {"--metrics"},
            split = ",",
            paramLabel = "METRICS",
            description = "Specific metrics to include: ${COMPLETION-CANDIDATES}"
    )
    private Set<AnalysisMetric> metrics = EnumSet.allOf(AnalysisMetric.class);

    @Option(
            names = {"--exclude"},
            split = ",",
            paramLabel = "PATTERNS",
            description = "Exclude patterns (glob patterns)"
    )
    private List<String> excludePatterns = new ArrayList<>();

    @Option(
            names = {"--baseline"},
            paramLabel = "BASELINE_FILE",
            description = "Baseline analysis file for comparison"
    )
    private Path baselineFile;

    @Option(
            names = {"--threshold"},
            paramLabel = "THRESHOLD",
            description = "Quality threshold (0-100, default: 80)",
            defaultValue = "80"
    )
    private int qualityThreshold;

    @Option(
            names = {"--interactive"},
            description = "Interactive analysis with recommendations",
            defaultValue = "false"
    )
    private boolean interactive;

    @Option(
            names = {"--watch"},
            description = "Watch for changes and re-analyze automatically",
            defaultValue = "false"
    )
    private boolean watch;

    @Option(
            names = {"--cache"},
            description = "Use cached analysis results when available",
            defaultValue = "true"
    )
    private boolean useCache;

    @Option(
            names = {"--parallel"},
            description = "Enable parallel analysis for faster processing",
            defaultValue = "true"
    )
    private boolean parallel;

    @Option(
            names = {"-v", "--verbose"},
            description = "Verbose output with detailed analysis steps",
            defaultValue = "false"
    )
    private boolean verbose;

    @Option(
            names = {"--export-data"},
            description = "Export raw analysis data in JSON format",
            defaultValue = "false"
    )
    private boolean exportData;

    // === MAIN EXECUTION ===

    @Override
    public Integer call() throws Exception {
        try {
            logger.info("Starting project analysis with DocGenCLI v3.0.0");

            // Validate inputs
            validateInputs();

            // Auto-detect project type if needed
            if (projectType == null) {
                projectType = detectProjectType();
                if (verbose) {
                    System.out.println("🔍 Detected project type: " + projectType);
                }
            }

            // Create analysis context
            AnalysisContext context = createAnalysisContext();

            // Load baseline if provided
            AnalysisResult baseline = loadBaseline();

            // Perform comprehensive analysis
            AnalysisResult result = performAnalysis(context);

            // Compare with baseline if available
            if (baseline != null) {
                result = compareWithBaseline(result, baseline);
            }

            // Generate report
            generateReport(result, context);

            // Interactive mode
            if (interactive) {
                runInteractiveAnalysis(result);
            }

            // Start watch mode if requested
            if (watch) {
                startWatchMode(context);
            }

            // Export data if requested
            if (exportData) {
                exportAnalysisData(result);
            }

            // Display summary
            displayAnalysisSummary(result);

            logger.info("Project analysis completed successfully");
            return determineExitCode(result);

        } catch (Exception e) {
            logger.error("Project analysis failed", e);
            System.err.println("❌ Analysis failed: " + e.getMessage());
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

        if (analysisDepth < 1 || analysisDepth > 5) {
            throw new IllegalArgumentException("Analysis depth must be between 1 and 5");
        }

        if (qualityThreshold < 0 || qualityThreshold > 100) {
            throw new IllegalArgumentException("Quality threshold must be between 0 and 100");
        }

        // Set default output file if not provided
        if (outputFile == null) {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            String fileName = "analysis-report-" + timestamp + "." + format.toString().toLowerCase();
            outputFile = Paths.get(fileName);
        }
    }

    private ProjectType detectProjectType() {
        if (Files.exists(projectPath.resolve("pom.xml"))) {
            return ProjectType.MAVEN_JAVA;
        }
        if (Files.exists(projectPath.resolve("build.gradle")) || Files.exists(projectPath.resolve("build.gradle.kts"))) {
            return ProjectType.GRADLE_JAVA;
        }
        if (Files.exists(projectPath.resolve("package.json"))) {
            return ProjectType.NODE_JS;
        }
        if (Files.exists(projectPath.resolve("requirements.txt")) ||
                Files.exists(projectPath.resolve("pyproject.toml")) ||
                Files.exists(projectPath.resolve("setup.py"))) {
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
        if (Files.exists(projectPath.resolve("Gemfile"))) {
            return ProjectType.RUBY;
        }

        return ProjectType.GENERIC;
    }

    // === ANALYSIS ORCHESTRATION ===

    private AnalysisContext createAnalysisContext() {
        AnalysisContext context = new AnalysisContext();
        context.setProjectPath(projectPath);
        context.setProjectType(projectType);
        context.setAnalysisDepth(analysisDepth);
        context.setMetrics(metrics);
        context.setExcludePatterns(excludePatterns);
        context.setIncludeTests(includeTests);
        context.setIncludeDependencies(includeDependencies);
        context.setIncludeSecurity(includeSecurity);
        context.setIncludePerformance(includePerformance);
        context.setIncludeDocumentation(includeDocumentation);
        context.setQualityThreshold(qualityThreshold);
        context.setUseCache(useCache);
        context.setParallel(parallel);
        context.setVerbose(verbose);

        return context;
    }

    private AnalysisResult performAnalysis(AnalysisContext context) throws Exception {
        if (verbose) {
            System.out.println("🔍 Starting comprehensive project analysis...");
            System.out.println("📁 Project: " + context.getProjectPath());
            System.out.println("🏗️ Type: " + context.getProjectType());
            System.out.println("📊 Depth: " + context.getAnalysisDepth());
        }

        AnalysisResult result = new AnalysisResult();
        result.setAnalysisDate(LocalDateTime.now());
        result.setProjectPath(context.getProjectPath().toString());
        result.setProjectType(context.getProjectType());

        // Core structural analysis
        if (verbose) System.out.println("🏗️ Analyzing project structure...");
        ProjectStructureAnalysis structureAnalysis = analyzeProjectStructure(context);
        result.setStructureAnalysis(structureAnalysis);

        // Code quality analysis
        if (metrics.contains(AnalysisMetric.CODE_QUALITY)) {
            if (verbose) System.out.println("✨ Analyzing code quality...");
            CodeQualityAnalysis qualityAnalysis = analyzeCodeQuality(context);
            result.setCodeQualityAnalysis(qualityAnalysis);
        }

        // API analysis
        if (metrics.contains(AnalysisMetric.API_ANALYSIS) && structureAnalysis.hasApiEndpoints()) {
            if (verbose) System.out.println("🚀 Analyzing API endpoints...");
            ApiAnalysisResult apiAnalysis = analyzeApiEndpoints(context, structureAnalysis);
            result.setApiAnalysis(apiAnalysis);
        }

        // Dependency analysis
        if (context.isIncludeDependencies() && metrics.contains(AnalysisMetric.DEPENDENCIES)) {
            if (verbose) System.out.println("📦 Analyzing dependencies...");
            DependencyAnalysis dependencyAnalysis = analyzeDependencies(context);
            result.setDependencyAnalysis(dependencyAnalysis);
        }

        // Security analysis
        if (context.isIncludeSecurity() && metrics.contains(AnalysisMetric.SECURITY)) {
            if (verbose) System.out.println("🔒 Analyzing security...");
            SecurityAnalysis securityAnalysis = analyzeSecurityIssues(context);
            result.setSecurityAnalysis(securityAnalysis);
        }

        // Performance analysis
        if (context.isIncludePerformance() && metrics.contains(AnalysisMetric.PERFORMANCE)) {
            if (verbose) System.out.println("⚡ Analyzing performance patterns...");
            PerformanceAnalysis performanceAnalysis = analyzePerformancePatterns(context);
            result.setPerformanceAnalysis(performanceAnalysis);
        }

        // Documentation analysis
        if (context.isIncludeDocumentation() && metrics.contains(AnalysisMetric.DOCUMENTATION)) {
            if (verbose) System.out.println("📚 Analyzing documentation coverage...");
            DocumentationAnalysis docAnalysis = analyzeDocumentationCoverage(context, structureAnalysis);
            result.setDocumentationAnalysis(docAnalysis);
        }

        // Architecture analysis
        if (metrics.contains(AnalysisMetric.ARCHITECTURE)) {
            if (verbose) System.out.println("🏛️ Analyzing architecture patterns...");
            ArchitectureAnalysis archAnalysis = analyzeArchitecturePatterns(context, structureAnalysis);
            result.setArchitectureAnalysis(archAnalysis);
        }

        // Calculate overall scores
        calculateOverallScores(result, context);

        // Generate recommendations
        generateRecommendations(result, context);

        if (verbose) {
            System.out.println("✅ Analysis completed successfully");
        }

        return result;
    }

    // === SPECIFIC ANALYSIS METHODS ===

    private ProjectStructureAnalysis analyzeProjectStructure(AnalysisContext context) throws IOException {
        ProjectStructureAnalysis analysis = new ProjectStructureAnalysis();

        // File and directory statistics
        FileStructureStats stats = analyzeFileStructure(context);
        analysis.setFileStats(stats);

        // Language breakdown
        Map<String, LanguageStats> languageStats = analyzeLanguageDistribution(context);
        analysis.setLanguageStats(languageStats);

        // Project layout compliance
        LayoutComplianceResult layoutCompliance = analyzeProjectLayout(context);
        analysis.setLayoutCompliance(layoutCompliance);

        // Module/package structure
        ModuleStructure moduleStructure = analyzeModuleStructure(context);
        analysis.setModuleStructure(moduleStructure);

        return analysis;
    }

    private CodeQualityAnalysis analyzeCodeQuality(AnalysisContext context) throws IOException {
        CodeQualityAnalysis analysis = new CodeQualityAnalysis();

        // Complexity metrics
        ComplexityMetrics complexity = calculateComplexityMetrics(context);
        analysis.setComplexityMetrics(complexity);

        // Code duplication
        DuplicationAnalysis duplication = analyzeDuplication(context);
        analysis.setDuplicationAnalysis(duplication);

        // Code smells
        List<CodeSmell> codeSmells = detectCodeSmells(context);
        analysis.setCodeSmells(codeSmells);

        // Maintainability index
        MaintainabilityIndex maintainability = calculateMaintainabilityIndex(context);
        analysis.setMaintainabilityIndex(maintainability);

        // Technical debt
        TechnicalDebt technicalDebt = calculateTechnicalDebt(context);
        analysis.setTechnicalDebt(technicalDebt);

        return analysis;
    }

    private ApiAnalysisResult analyzeApiEndpoints(AnalysisContext context, ProjectStructureAnalysis structure) throws IOException {
        ApiAnalysisResult analysis = new ApiAnalysisResult();

        // Endpoint discovery
        List<ApiEndpoint> endpoints = discoverApiEndpoints(context);
        analysis.setEndpoints(endpoints);

        // RESTful compliance
        RestfulComplianceResult restCompliance = analyzeRestfulCompliance(endpoints);
        analysis.setRestfulCompliance(restCompliance);

        // API documentation coverage
        ApiDocumentationCoverage docCoverage = analyzeApiDocumentation(endpoints, context);
        analysis.setDocumentationCoverage(docCoverage);

        // OpenAPI spec generation/validation
        if (!endpoints.isEmpty()) {
            OpenAPISpecAnalysis specAnalysis = analyzeOpenAPISpec(endpoints, context);
            analysis.setOpenApiAnalysis(specAnalysis);
        }

        // Security analysis
        ApiSecurityAnalysis securityAnalysis = analyzeApiSecurity(endpoints);
        analysis.setSecurityAnalysis(securityAnalysis);

        return analysis;
    }

    private DependencyAnalysis analyzeDependencies(AnalysisContext context) throws IOException {
        DependencyAnalysis analysis = new DependencyAnalysis();

        // Dependency tree
        DependencyTree dependencyTree = buildDependencyTree(context);
        analysis.setDependencyTree(dependencyTree);

        // Outdated dependencies
        List<OutdatedDependency> outdated = findOutdatedDependencies(context);
        analysis.setOutdatedDependencies(outdated);

        // Unused dependencies
        List<UnusedDependency> unused = findUnusedDependencies(context);
        analysis.setUnusedDependencies(unused);

        // Dependency conflicts
        List<DependencyConflict> conflicts = findDependencyConflicts(dependencyTree);
        analysis.setConflicts(conflicts);

        // License analysis
        LicenseAnalysis licenseAnalysis = analyzeLicenses(dependencyTree);
        analysis.setLicenseAnalysis(licenseAnalysis);

        return analysis;
    }

    private SecurityAnalysis analyzeSecurityIssues(AnalysisContext context) throws IOException {
        SecurityAnalysis analysis = new SecurityAnalysis();

        // Vulnerability scanning
        List<SecurityVulnerability> vulnerabilities = scanForVulnerabilities(context);
        analysis.setVulnerabilities(vulnerabilities);

        // Code security patterns
        List<SecurityPattern> securityPatterns = analyzeSecurityPatterns(context);
        analysis.setSecurityPatterns(securityPatterns);

        // Authentication/authorization analysis
        AuthenticationAnalysis authAnalysis = analyzeAuthentication(context);
        analysis.setAuthenticationAnalysis(authAnalysis);

        // Input validation analysis
        InputValidationAnalysis validationAnalysis = analyzeInputValidation(context);
        analysis.setInputValidationAnalysis(validationAnalysis);

        // Cryptography usage
        CryptographyAnalysis cryptoAnalysis = analyzeCryptographyUsage(context);
        analysis.setCryptographyAnalysis(cryptoAnalysis);

        return analysis;
    }

    private PerformanceAnalysis analyzePerformancePatterns(AnalysisContext context) throws IOException {
        PerformanceAnalysis analysis = new PerformanceAnalysis();

        // Database query analysis
        DatabaseQueryAnalysis dbAnalysis = analyzeDatabaseQueries(context);
        analysis.setDatabaseAnalysis(dbAnalysis);

        // Memory usage patterns
        MemoryUsageAnalysis memoryAnalysis = analyzeMemoryUsage(context);
        analysis.setMemoryAnalysis(memoryAnalysis);

        // Concurrency analysis
        ConcurrencyAnalysis concurrencyAnalysis = analyzeConcurrency(context);
        analysis.setConcurrencyAnalysis(concurrencyAnalysis);

        // Caching patterns
        CachingAnalysis cachingAnalysis = analyzeCachingPatterns(context);
        analysis.setCachingAnalysis(cachingAnalysis);

        // Performance hotspots
        List<PerformanceHotspot> hotspots = identifyPerformanceHotspots(context);
        analysis.setPerformanceHotspots(hotspots);

        return analysis;
    }

    private DocumentationAnalysis analyzeDocumentationCoverage(AnalysisContext context, ProjectStructureAnalysis structure) throws IOException {
        DocumentationAnalysis analysis = new DocumentationAnalysis();

        // Overall coverage
        DocumentationCoverage coverage = calculateDocumentationCoverage(context);
        analysis.setCoverage(coverage);

        // README analysis
        ReadmeAnalysis readmeAnalysis = analyzeReadmeFile(context);
        analysis.setReadmeAnalysis(readmeAnalysis);

        // Javadoc/comment coverage
        CommentCoverage commentCoverage = analyzeCommentCoverage(context);
        analysis.setCommentCoverage(commentCoverage);

        // API documentation
        if (structure.hasApiEndpoints()) {
            ApiDocumentationAnalysis apiDocs = analyzeApiDocumentation(context);
            analysis.setApiDocumentationAnalysis(apiDocs);
        }

        // Documentation quality
        DocumentationQuality docQuality = assessDocumentationQuality(context);
        analysis.setDocumentationQuality(docQuality);

        return analysis;
    }

    private ArchitectureAnalysis analyzeArchitecturePatterns(AnalysisContext context, ProjectStructureAnalysis structure) throws IOException {
        ArchitectureAnalysis analysis = new ArchitectureAnalysis();

        // Design patterns
        List<DesignPattern> patterns = detectDesignPatterns(context);
        analysis.setDesignPatterns(patterns);

        // Architecture style
        ArchitectureStyle style = detectArchitectureStyle(context, structure);
        analysis.setArchitectureStyle(style);

        // Layer analysis
        LayerAnalysis layerAnalysis = analyzeArchitectureLayers(context);
        analysis.setLayerAnalysis(layerAnalysis);

        // Coupling and cohesion
        CouplingCohesionAnalysis couplingAnalysis = analyzeCouplingCohesion(context);
        analysis.setCouplingCohesionAnalysis(couplingAnalysis);

        // SOLID principles compliance
        SolidPrinciplesAnalysis solidAnalysis = analyzeSolidPrinciples(context);
        analysis.setSolidAnalysis(solidAnalysis);

        return analysis;
    }

    // === REPORT GENERATION ===

    private void generateReport(AnalysisResult result, AnalysisContext context) throws IOException {
        if (verbose) {
            System.out.println("📝 Generating analysis report...");
        }

        switch (format) {
            case HTML:
                generateHtmlReport(result, context);
                break;
            case MARKDOWN:
                generateMarkdownReport(result, context);
                break;
            case JSON:
                generateJsonReport(result, context);
                break;
            case PDF:
                generatePdfReport(result, context);
                break;
            default:
                throw new IllegalArgumentException("Unsupported format: " + format);
        }

        System.out.println("📄 Analysis report generated: " + outputFile.toAbsolutePath());
    }

    private void generateHtmlReport(AnalysisResult result, AnalysisContext context) throws IOException {
        Map<String, Object> templateContext = new HashMap<>();
        templateContext.put("result", result);
        templateContext.put("context", context);
        templateContext.put("generatedAt", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        templateContext.put("generatedBy", "DocGenCLI v3.0.0");

        // Load HTML report template
        String template = loadReportTemplate("analysis-report.html");
        String htmlReport =  HTMLTemplate.renderTemplate("analysis-report.html", templateContext);

        Files.writeString(outputFile, htmlReport);

        // Copy static assets
        Path assetsDir = outputFile.getParent().resolve("assets");
        copyReportAssets(assetsDir);
    }

    private void generateMarkdownReport(AnalysisResult result, AnalysisContext context) throws IOException {
        StringBuilder report = new StringBuilder();

        // Title and overview
        report.append("# Project Analysis Report\n\n");
        report.append("**Generated:** ").append(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)).append("\n");
        report.append("**Project:** ").append(result.getProjectPath()).append("\n");
        report.append("**Type:** ").append(result.getProjectType()).append("\n\n");

        // Executive Summary
        report.append("## Executive Summary\n\n");
        report.append("Overall Quality Score: **").append(result.getOverallScore()).append("/100**\n\n");

        // Structure Analysis
        if (result.getStructureAnalysis() != null) {
            report.append("## Project Structure\n\n");
            appendStructureAnalysis(report, result.getStructureAnalysis());
        }

        // Code Quality
        if (result.getCodeQualityAnalysis() != null) {
            report.append("## Code Quality\n\n");
            appendCodeQualityAnalysis(report, result.getCodeQualityAnalysis());
        }

        // API Analysis
        if (result.getApiAnalysis() != null) {
            report.append("## API Analysis\n\n");
            appendApiAnalysis(report, result.getApiAnalysis());
        }

        // Security
        if (result.getSecurityAnalysis() != null) {
            report.append("## Security Analysis\n\n");
            appendSecurityAnalysis(report, result.getSecurityAnalysis());
        }

        // Recommendations
        if (result.getRecommendations() != null && !result.getRecommendations().isEmpty()) {
            report.append("## Recommendations\n\n");
            appendRecommendations(report, result.getRecommendations());
        }

        Files.writeString(outputFile, report.toString());
    }

    private void generateJsonReport(AnalysisResult result, AnalysisContext context) throws IOException {
        String jsonReport = JsonUtils.toJson(result);
        Files.writeString(outputFile, jsonReport);
    }

    private void generatePdfReport(AnalysisResult result, AnalysisContext context) throws IOException {
        // First generate markdown
        Path tempMd = Files.createTempFile("analysis-report", ".md");
        Path originalOutput = outputFile;
        outputFile = tempMd;
        generateMarkdownReport(result, context);
        outputFile = originalOutput;

        // Convert to PDF
        String markdownContent = Files.readString(tempMd);
        PdfGenerator.generateFromMarkdown(markdownContent, outputFile);

        // Clean up
        Files.deleteIfExists(tempMd);
    }

    // === INTERACTIVE ANALYSIS ===

    private void runInteractiveAnalysis(AnalysisResult result) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("\n🎯 Interactive Analysis");
        System.out.println("=======================");

        while (true) {
            System.out.println("\nWhat would you like to explore?");
            System.out.println("1. Code Quality Issues");
            System.out.println("2. Security Vulnerabilities");
            System.out.println("3. Performance Hotspots");
            System.out.println("4. Architecture Recommendations");
            System.out.println("5. Dependency Issues");
            System.out.println("6. Documentation Gaps");
            System.out.println("0. Exit");

            System.out.print("Enter your choice (0-6): ");
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    exploreCodeQuality(result, scanner);
                    break;
                case "2":
                    exploreSecurity(result, scanner);
                    break;
                case "3":
                    explorePerformance(result, scanner);
                    break;
                case "4":
                    exploreArchitecture(result, scanner);
                    break;
                case "5":
                    exploreDependencies(result, scanner);
                    break;
                case "6":
                    exploreDocumentation(result, scanner);
                    break;
                case "0":
                    return;
                default:
                    System.out.println("Invalid choice. Please try again.");
            }
        }
    }

    // === HELPER METHODS ===

    private FileStructureStats analyzeFileStructure(AnalysisContext context) throws IOException {
        FileStructureStats stats = new FileStructureStats();

        try (Stream<Path> paths = Files.walk(context.getProjectPath())) {
            Map<String, Integer> fileCounts = new HashMap<>();
            int totalFiles = 0;
            int totalDirectories = 0;
            long totalSize = 0;

            for (Path path : paths.collect(Collectors.toList())) {
                if (shouldSkipPath(path, context)) continue;

                if (Files.isDirectory(path)) {
                    totalDirectories++;
                } else {
                    totalFiles++;
                    totalSize += Files.size(path);

                    String extension = getFileExtension(path);
                    fileCounts.merge(extension, 1, Integer::sum);
                }
            }

            stats.setTotalFiles(totalFiles);
            stats.setTotalDirectories(totalDirectories);
            stats.setTotalSize(totalSize);
            stats.setFileTypeDistribution(fileCounts);
        }

        return stats;
    }

    private Map<String, LanguageStats> analyzeLanguageDistribution(AnalysisContext context) throws IOException {
        Map<String, LanguageStats> languageStats = new HashMap<>();

        try (Stream<Path> paths = Files.walk(context.getProjectPath())) {
            for (Path path : paths.collect(Collectors.toList())) {
                if (shouldSkipPath(path, context) || Files.isDirectory(path)) continue;

                String language = detectLanguage(path);
                if (language != null) {
                    LanguageStats stats = languageStats.computeIfAbsent(language, k -> new LanguageStats());
                    stats.incrementFileCount();
                    stats.addSize(Files.size(path));
                    stats.addLines(countLines(path));
                }
            }
        }

        return languageStats;
    }

    private boolean shouldSkipPath(Path path, AnalysisContext context) {
        String pathStr = path.toString();

        // Skip common build/cache directories
        if (pathStr.contains("/.git/") || pathStr.contains("\\node_modules\\") ||
                pathStr.contains("/target/") || pathStr.contains("/build/") ||
                pathStr.contains("/.gradle/") || pathStr.contains("/__pycache__/")) {
            return true;
        }

        // Apply exclude patterns
        for (String pattern : context.getExcludePatterns()) {
            PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + pattern);
            if (matcher.matches(path.getFileName())) {
                return true;
            }
        }

        return false;
    }

    private void calculateOverallScores(AnalysisResult result, AnalysisContext context) {
        int totalScore = 0;
        int components = 0;

        if (result.getCodeQualityAnalysis() != null) {
            totalScore += result.getCodeQualityAnalysis().getOverallScore();
            components++;
        }

        if (result.getSecurityAnalysis() != null) {
            totalScore += result.getSecurityAnalysis().getSecurityScore();
            components++;
        }

        if (result.getDocumentationAnalysis() != null) {
            totalScore += result.getDocumentationAnalysis().getCoverage().getOverallPercentage();
            components++;
        }

        if (result.getArchitectureAnalysis() != null) {
            totalScore += result.getArchitectureAnalysis().getArchitectureScore();
            components++;
        }

        result.setOverallScore(components > 0 ? totalScore / components : 0);
    }

    private void generateRecommendations(AnalysisResult result, AnalysisContext context) {
        List<Recommendation> recommendations = new ArrayList<>();

        // Code quality recommendations
        if (result.getCodeQualityAnalysis() != null) {
            recommendations.addAll(generateCodeQualityRecommendations(result.getCodeQualityAnalysis()));
        }

        // Security recommendations
        if (result.getSecurityAnalysis() != null) {
            recommendations.addAll(generateSecurityRecommendations(result.getSecurityAnalysis()));
        }

        // Performance recommendations
        if (result.getPerformanceAnalysis() != null) {
            recommendations.addAll(generatePerformanceRecommendations(result.getPerformanceAnalysis()));
        }

        // Architecture recommendations
        if (result.getArchitectureAnalysis() != null) {
            recommendations.addAll(generateArchitectureRecommendations(result.getArchitectureAnalysis()));
        }

        // Sort by priority
        recommendations.sort(Comparator.comparing(Recommendation::getPriority).reversed());

        result.setRecommendations(recommendations);
    }

    private void displayAnalysisSummary(AnalysisResult result) {
        System.out.println("\n📊 Analysis Summary");
        System.out.println("===================");
        System.out.println("Overall Score: " + getScoreWithEmoji(result.getOverallScore()) + " " + result.getOverallScore() + "/100");

        if (result.getStructureAnalysis() != null) {
            FileStructureStats stats = result.getStructureAnalysis().getFileStats();
            System.out.println("📁 Files: " + stats.getTotalFiles() + " (" + formatBytes(stats.getTotalSize()) + ")");
        }

        if (result.getCodeQualityAnalysis() != null) {
            int qualityScore = result.getCodeQualityAnalysis().getOverallScore();
            System.out.println("✨ Code Quality: " + getScoreWithEmoji(qualityScore) + " " + qualityScore + "/100");
        }

        if (result.getSecurityAnalysis() != null) {
            List<SecurityVulnerability> vulns = result.getSecurityAnalysis().getVulnerabilities();
            if (vulns != null) {
                long highSeverity = vulns.stream().filter(v -> v.getSeverity() == SecuritySeverity.HIGH || v.getSeverity() == SecuritySeverity.CRITICAL).count();
                System.out.println("🔒 Security: " + (highSeverity == 0 ? "✅" : "⚠️") + " " + vulns.size() + " issues (" + highSeverity + " high/critical)");
            }
        }

        if (result.getRecommendations() != null) {
            long highPriority = result.getRecommendations().stream().filter(r -> r.getPriority() == RecommendationPriority.HIGH).count();
            System.out.println("💡 Recommendations: " + result.getRecommendations().size() + " (" + highPriority + " high priority)");
        }

        System.out.println("📄 Report: " + outputFile.toAbsolutePath());
    }

    private int determineExitCode(AnalysisResult result) {
        if (result.getOverallScore() < qualityThreshold) {
            System.out.println("⚠️ Quality threshold not met (" + result.getOverallScore() + " < " + qualityThreshold + ")");
            return 1;
        }

        // Check for critical security issues
        if (result.getSecurityAnalysis() != null && result.getSecurityAnalysis().getVulnerabilities() != null) {
            boolean hasCritical = result.getSecurityAnalysis().getVulnerabilities().stream()
                    .anyMatch(v -> v.getSeverity() == SecuritySeverity.CRITICAL);
            if (hasCritical) {
                System.out.println("🚨 Critical security vulnerabilities found");
                return 1;
            }
        }

        return 0;
    }

    private String getScoreWithEmoji(int score) {
        if (score >= 90) return "🟢";
        if (score >= 75) return "🟡";
        if (score >= 60) return "🟠";
        return "🔴";
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return (bytes / 1024) + " KB";
        if (bytes < 1024 * 1024 * 1024) return (bytes / (1024 * 1024)) + " MB";
        return (bytes / (1024 * 1024 * 1024)) + " GB";
    }

    // === SUBCOMMANDS ===

    @Command(name = "code-quality", description = "Analyze code quality metrics")
    static class CodeQualityCommand implements Callable<Integer> {
        @Parameters(index = "0", description = "Project path")
        private Path projectPath;

        @Option(names = {"-o", "--output"}, defaultValue = "code-quality-report.html")
        private Path outputFile;

        @Override
        public Integer call() throws Exception {
            AnalyzeCommand parent = new AnalyzeCommand();
            parent.projectPath = projectPath;
            parent.outputFile = outputFile;
            parent.metrics = EnumSet.of(AnalysisMetric.CODE_QUALITY);
            return parent.call();
        }
    }

    @Command(name = "api", description = "Analyze API endpoints and design")
    static class ApiAnalysisCommand implements Callable<Integer> {
        @Parameters(index = "0", description = "Project path")
        private Path projectPath;

        @Option(names = {"-o", "--output"}, defaultValue = "api-analysis-report.html")
        private Path outputFile;

        @Override
        public Integer call() throws Exception {
            AnalyzeCommand parent = new AnalyzeCommand();
            parent.projectPath = projectPath;
            parent.outputFile = outputFile;
            parent.metrics = EnumSet.of(AnalysisMetric.API_ANALYSIS);
            return parent.call();
        }
    }

    @Command(name = "dependencies", description = "Analyze project dependencies")
    static class DependencyCommand implements Callable<Integer> {
        @Parameters(index = "0", description = "Project path")
        private Path projectPath;

        @Option(names = {"-o", "--output"}, defaultValue = "dependency-report.html")
        private Path outputFile;

        @Override
        public Integer call() throws Exception {
            AnalyzeCommand parent = new AnalyzeCommand();
            parent.projectPath = projectPath;
            parent.outputFile = outputFile;
            parent.metrics = EnumSet.of(AnalysisMetric.DEPENDENCIES);
            return parent.call();
        }
    }

    @Command(name = "documentation", description = "Analyze documentation coverage")
    static class DocumentationCommand implements Callable<Integer> {
        @Parameters(index = "0", description = "Project path")
        private Path projectPath;

        @Option(names = {"-o", "--output"}, defaultValue = "docs-analysis-report.html")
        private Path outputFile;

        @Override
        public Integer call() throws Exception {
            AnalyzeCommand parent = new AnalyzeCommand();
            parent.projectPath = projectPath;
            parent.outputFile = outputFile;
            parent.metrics = EnumSet.of(AnalysisMetric.DOCUMENTATION);
            return parent.call();
        }
    }

    @Command(name = "architecture", description = "Analyze architecture patterns and design")
    static class ArchitectureCommand implements Callable<Integer> {
        @Parameters(index = "0", description = "Project path")
        private Path projectPath;

        @Option(names = {"-o", "--output"}, defaultValue = "architecture-report.html")
        private Path outputFile;

        @Override
        public Integer call() throws Exception {
            AnalyzeCommand parent = new AnalyzeCommand();
            parent.projectPath = projectPath;
            parent.outputFile = outputFile;
            parent.metrics = EnumSet.of(AnalysisMetric.ARCHITECTURE);
            return parent.call();
        }
    }

    // === ENUMS ===

    public enum OutputFormat {
        HTML, MARKDOWN, JSON, PDF
    }

    public enum ProjectType {
        MAVEN_JAVA, GRADLE_JAVA, NODE_JS, PYTHON, RUST, GO, PHP, RUBY, GENERIC
    }

    public enum AnalysisMetric {
        CODE_QUALITY, API_ANALYSIS, DEPENDENCIES, SECURITY, PERFORMANCE, DOCUMENTATION, ARCHITECTURE
    }

    public enum SecuritySeverity {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    public enum RecommendationPriority {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    // === DATA CLASSES ===

    // [Additional data classes would be defined here for all the analysis results]
    // For brevity, showing just a few key classes:

    public static class AnalysisContext {
        private Path projectPath;
        private ProjectType projectType;
        private int analysisDepth;
        private Set<AnalysisMetric> metrics;
        private List<String> excludePatterns;
        private boolean includeTests;
        private boolean includeDependencies;
        private boolean includeSecurity;
        private boolean includePerformance;
        private boolean includeDocumentation;
        private int qualityThreshold;
        private boolean useCache;
        private boolean parallel;
        private boolean verbose;

        // Getters and setters
        public Path getProjectPath() { return projectPath; }
        public void setProjectPath(Path projectPath) { this.projectPath = projectPath; }

        public ProjectType getProjectType() { return projectType; }
        public void setProjectType(ProjectType projectType) { this.projectType = projectType; }

        public int getAnalysisDepth() { return analysisDepth; }
        public void setAnalysisDepth(int analysisDepth) { this.analysisDepth = analysisDepth; }

        public Set<AnalysisMetric> getMetrics() { return metrics; }
        public void setMetrics(Set<AnalysisMetric> metrics) { this.metrics = metrics; }

        public List<String> getExcludePatterns() { return excludePatterns; }
        public void setExcludePatterns(List<String> excludePatterns) { this.excludePatterns = excludePatterns; }

        public boolean isIncludeTests() { return includeTests; }
        public void setIncludeTests(boolean includeTests) { this.includeTests = includeTests; }

        public boolean isIncludeDependencies() { return includeDependencies; }
        public void setIncludeDependencies(boolean includeDependencies) { this.includeDependencies = includeDependencies; }

        public boolean isIncludeSecurity() { return includeSecurity; }
        public void setIncludeSecurity(boolean includeSecurity) { this.includeSecurity = includeSecurity; }

        public boolean isIncludePerformance() { return includePerformance; }
        public void setIncludePerformance(boolean includePerformance) { this.includePerformance = includePerformance; }

        public boolean isIncludeDocumentation() { return includeDocumentation; }
        public void setIncludeDocumentation(boolean includeDocumentation) { this.includeDocumentation = includeDocumentation; }

        public int getQualityThreshold() { return qualityThreshold; }
        public void setQualityThreshold(int qualityThreshold) { this.qualityThreshold = qualityThreshold; }

        public boolean isUseCache() { return useCache; }
        public void setUseCache(boolean useCache) { this.useCache = useCache; }

        public boolean isParallel() { return parallel; }
        public void setParallel(boolean parallel) { this.parallel = parallel; }

        public boolean isVerbose() { return verbose; }
        public void setVerbose(boolean verbose) { this.verbose = verbose; }
    }

    public static class AnalysisResult {
        private LocalDateTime analysisDate;
        private String projectPath;
        private ProjectType projectType;
        private int overallScore;

        private ProjectStructureAnalysis structureAnalysis;
        private CodeQualityAnalysis codeQualityAnalysis;
        private ApiAnalysisResult apiAnalysis;
        private DependencyAnalysis dependencyAnalysis;
        private SecurityAnalysis securityAnalysis;
        private PerformanceAnalysis performanceAnalysis;
        private DocumentationAnalysis documentationAnalysis;
        private ArchitectureAnalysis architectureAnalysis;

        private List<Recommendation> recommendations;

        // Getters and setters
        public LocalDateTime getAnalysisDate() { return analysisDate; }
        public void setAnalysisDate(LocalDateTime analysisDate) { this.analysisDate = analysisDate; }

        public String getProjectPath() { return projectPath; }
        public void setProjectPath(String projectPath) { this.projectPath = projectPath; }

        public ProjectType getProjectType() { return projectType; }
        public void setProjectType(ProjectType projectType) { this.projectType = projectType; }

        public int getOverallScore() { return overallScore; }
        public void setOverallScore(int overallScore) { this.overallScore = overallScore; }

        // Analysis getters/setters
        public ProjectStructureAnalysis getStructureAnalysis() { return structureAnalysis; }
        public void setStructureAnalysis(ProjectStructureAnalysis structureAnalysis) { this.structureAnalysis = structureAnalysis; }

        public CodeQualityAnalysis getCodeQualityAnalysis() { return codeQualityAnalysis; }
        public void setCodeQualityAnalysis(CodeQualityAnalysis codeQualityAnalysis) { this.codeQualityAnalysis = codeQualityAnalysis; }

        public ApiAnalysisResult getApiAnalysis() { return apiAnalysis; }
        public void setApiAnalysis(ApiAnalysisResult apiAnalysis) { this.apiAnalysis = apiAnalysis; }

        public DependencyAnalysis getDependencyAnalysis() { return dependencyAnalysis; }
        public void setDependencyAnalysis(DependencyAnalysis dependencyAnalysis) { this.dependencyAnalysis = dependencyAnalysis; }

        public SecurityAnalysis getSecurityAnalysis() { return securityAnalysis; }
        public void setSecurityAnalysis(SecurityAnalysis securityAnalysis) { this.securityAnalysis = securityAnalysis; }

        public PerformanceAnalysis getPerformanceAnalysis() { return performanceAnalysis; }
        public void setPerformanceAnalysis(PerformanceAnalysis performanceAnalysis) { this.performanceAnalysis = performanceAnalysis; }

        public DocumentationAnalysis getDocumentationAnalysis() { return documentationAnalysis; }
        public void setDocumentationAnalysis(DocumentationAnalysis documentationAnalysis) { this.documentationAnalysis = documentationAnalysis; }

        public ArchitectureAnalysis getArchitectureAnalysis() { return architectureAnalysis; }
        public void setArchitectureAnalysis(ArchitectureAnalysis architectureAnalysis) { this.architectureAnalysis = architectureAnalysis; }

        public List<Recommendation> getRecommendations() { return recommendations; }
        public void setRecommendations(List<Recommendation> recommendations) { this.recommendations = recommendations; }
    }

    // === PLACEHOLDER IMPLEMENTATIONS ===
    // (These would be fully implemented in separate classes)

    private AnalysisResult loadBaseline() { return null; }
    private AnalysisResult compareWithBaseline(AnalysisResult current, AnalysisResult baseline) { return current; }
    private void startWatchMode(AnalysisContext context) {}
    private void exportAnalysisData(AnalysisResult result) {}
    private String loadReportTemplate(String templateName) { return ""; }
    private void copyReportAssets(Path assetsDir) {}
    private void appendStructureAnalysis(StringBuilder report, ProjectStructureAnalysis analysis) {}
    private void appendCodeQualityAnalysis(StringBuilder report, CodeQualityAnalysis analysis) {}
    private void appendApiAnalysis(StringBuilder report, ApiAnalysisResult analysis) {}
    private void appendSecurityAnalysis(StringBuilder report, SecurityAnalysis analysis) {}
    private void appendRecommendations(StringBuilder report, List<Recommendation> recommendations) {}
    private void exploreCodeQuality(AnalysisResult result, Scanner scanner) {}
    private void exploreSecurity(AnalysisResult result, Scanner scanner) {}
    private void explorePerformance(AnalysisResult result, Scanner scanner) {}
    private void exploreArchitecture(AnalysisResult result, Scanner scanner) {}
    private void exploreDependencies(AnalysisResult result, Scanner scanner) {}
    private void exploreDocumentation(AnalysisResult result, Scanner scanner) {}
    private String getFileExtension(Path path) { return ""; }
    private String detectLanguage(Path path) { return null; }
    private int countLines(Path path) { return 0; }

    // All the analysis method implementations would go here...
    // (Showing placeholder implementations for brevity)
    private LayoutComplianceResult analyzeProjectLayout(AnalysisContext context) { return new LayoutComplianceResult(); }
    private ModuleStructure analyzeModuleStructure(AnalysisContext context) { return new ModuleStructure(); }
    private ComplexityMetrics calculateComplexityMetrics(AnalysisContext context) { return new ComplexityMetrics(); }
    private DuplicationAnalysis analyzeDuplication(AnalysisContext context) { return new DuplicationAnalysis(); }
    private List<CodeSmell> detectCodeSmells(AnalysisContext context) { return new ArrayList<>(); }
    private MaintainabilityIndex calculateMaintainabilityIndex(AnalysisContext context) { return new MaintainabilityIndex(); }
    private TechnicalDebt calculateTechnicalDebt(AnalysisContext context) { return new TechnicalDebt(); }
    private List<ApiEndpoint> discoverApiEndpoints(AnalysisContext context) { return new ArrayList<>(); }
    private RestfulComplianceResult analyzeRestfulCompliance(List<ApiEndpoint> endpoints) { return new RestfulComplianceResult(); }
    private ApiDocumentationCoverage analyzeApiDocumentation(List<ApiEndpoint> endpoints, AnalysisContext context) { return new ApiDocumentationCoverage(); }
    private OpenAPISpecAnalysis analyzeOpenAPISpec(List<ApiEndpoint> endpoints, AnalysisContext context) { return new OpenAPISpecAnalysis(); }
    private ApiSecurityAnalysis analyzeApiSecurity(List<ApiEndpoint> endpoints) { return new ApiSecurityAnalysis(); }
    private DependencyTree buildDependencyTree(AnalysisContext context) { return new DependencyTree(); }
    private List<OutdatedDependency> findOutdatedDependencies(AnalysisContext context) { return new ArrayList<>(); }
    private List<UnusedDependency> findUnusedDependencies(AnalysisContext context) { return new ArrayList<>(); }
    private List<DependencyConflict> findDependencyConflicts(DependencyTree tree) { return new ArrayList<>(); }
    private LicenseAnalysis analyzeLicenses(DependencyTree tree) { return new LicenseAnalysis(); }
    private List<SecurityVulnerability> scanForVulnerabilities(AnalysisContext context) { return new ArrayList<>(); }
    private List<SecurityPattern> analyzeSecurityPatterns(AnalysisContext context) { return new ArrayList<>(); }
    private AuthenticationAnalysis analyzeAuthentication(AnalysisContext context) { return new AuthenticationAnalysis(); }
    private InputValidationAnalysis analyzeInputValidation(AnalysisContext context) { return new InputValidationAnalysis(); }
    private CryptographyAnalysis analyzeCryptographyUsage(AnalysisContext context) { return new CryptographyAnalysis(); }
    private DatabaseQueryAnalysis analyzeDatabaseQueries(AnalysisContext context) { return new DatabaseQueryAnalysis(); }
    private MemoryUsageAnalysis analyzeMemoryUsage(AnalysisContext context) { return new MemoryUsageAnalysis(); }
    private ConcurrencyAnalysis analyzeConcurrency(AnalysisContext context) { return new ConcurrencyAnalysis(); }
    private CachingAnalysis analyzeCachingPatterns(AnalysisContext context) { return new CachingAnalysis(); }
    private List<PerformanceHotspot> identifyPerformanceHotspots(AnalysisContext context) { return new ArrayList<>(); }
    private DocumentationCoverage calculateDocumentationCoverage(AnalysisContext context) { return new DocumentationCoverage(); }
    private ReadmeAnalysis analyzeReadmeFile(AnalysisContext context) { return new ReadmeAnalysis(); }
    private CommentCoverage analyzeCommentCoverage(AnalysisContext context) { return new CommentCoverage(); }
    private ApiDocumentationAnalysis analyzeApiDocumentation(AnalysisContext context) { return new ApiDocumentationAnalysis(); }
    private DocumentationQuality assessDocumentationQuality(AnalysisContext context) { return new DocumentationQuality(); }
    private List<DesignPattern> detectDesignPatterns(AnalysisContext context) { return new ArrayList<>(); }
    private ArchitectureStyle detectArchitectureStyle(AnalysisContext context, ProjectStructureAnalysis structure) { return new ArchitectureStyle(); }
    private LayerAnalysis analyzeArchitectureLayers(AnalysisContext context) { return new LayerAnalysis(); }
    private CouplingCohesionAnalysis analyzeCouplingCohesion(AnalysisContext context) { return new CouplingCohesionAnalysis(); }
    private SolidPrinciplesAnalysis analyzeSolidPrinciples(AnalysisContext context) { return new SolidPrinciplesAnalysis(); }

    private List<Recommendation> generateCodeQualityRecommendations(CodeQualityAnalysis analysis) { return new ArrayList<>(); }
    private List<Recommendation> generateSecurityRecommendations(SecurityAnalysis analysis) { return new ArrayList<>(); }
    private List<Recommendation> generatePerformanceRecommendations(PerformanceAnalysis analysis) { return new ArrayList<>(); }
    private List<Recommendation> generateArchitectureRecommendations(ArchitectureAnalysis analysis) { return new ArrayList<>(); }

    // === PLACEHOLDER DATA CLASSES ===
    // (These would be fully implemented)

    public static class ProjectStructureAnalysis {
        private FileStructureStats fileStats;
        private Map<String, LanguageStats> languageStats;
        private LayoutComplianceResult layoutCompliance;
        private ModuleStructure moduleStructure;

        public boolean hasApiEndpoints() { return false; }

        public FileStructureStats getFileStats() { return fileStats; }
        public void setFileStats(FileStructureStats fileStats) { this.fileStats = fileStats; }

        public Map<String, LanguageStats> getLanguageStats() { return languageStats; }
        public void setLanguageStats(Map<String, LanguageStats> languageStats) { this.languageStats = languageStats; }

        public LayoutComplianceResult getLayoutCompliance() { return layoutCompliance; }
        public void setLayoutCompliance(LayoutComplianceResult layoutCompliance) { this.layoutCompliance = layoutCompliance; }

        public ModuleStructure getModuleStructure() { return moduleStructure; }
        public void setModuleStructure(ModuleStructure moduleStructure) { this.moduleStructure = moduleStructure; }
    }

    public static class CodeQualityAnalysis {
        private ComplexityMetrics complexityMetrics;
        private DuplicationAnalysis duplicationAnalysis;
        private List<CodeSmell> codeSmells;
        private MaintainabilityIndex maintainabilityIndex;
        private TechnicalDebt technicalDebt;
        private int overallScore;

        public ComplexityMetrics getComplexityMetrics() { return complexityMetrics; }
        public void setComplexityMetrics(ComplexityMetrics complexityMetrics) { this.complexityMetrics = complexityMetrics; }

        public DuplicationAnalysis getDuplicationAnalysis() { return duplicationAnalysis; }
        public void setDuplicationAnalysis(DuplicationAnalysis duplicationAnalysis) { this.duplicationAnalysis = duplicationAnalysis; }

        public List<CodeSmell> getCodeSmells() { return codeSmells; }
        public void setCodeSmells(List<CodeSmell> codeSmells) { this.codeSmells = codeSmells; }

        public MaintainabilityIndex getMaintainabilityIndex() { return maintainabilityIndex; }
        public void setMaintainabilityIndex(MaintainabilityIndex maintainabilityIndex) { this.maintainabilityIndex = maintainabilityIndex; }

        public TechnicalDebt getTechnicalDebt() { return technicalDebt; }
        public void setTechnicalDebt(TechnicalDebt technicalDebt) { this.technicalDebt = technicalDebt; }

        public int getOverallScore() { return overallScore; }
        public void setOverallScore(int overallScore) { this.overallScore = overallScore; }
    }

    public static class SecurityAnalysis {
        private List<SecurityVulnerability> vulnerabilities;
        private List<SecurityPattern> securityPatterns;
        private AuthenticationAnalysis authenticationAnalysis;
        private InputValidationAnalysis inputValidationAnalysis;
        private CryptographyAnalysis cryptographyAnalysis;
        private int securityScore;

        public List<SecurityVulnerability> getVulnerabilities() { return vulnerabilities; }
        public void setVulnerabilities(List<SecurityVulnerability> vulnerabilities) { this.vulnerabilities = vulnerabilities; }

        public List<SecurityPattern> getSecurityPatterns() { return securityPatterns; }
        public void setSecurityPatterns(List<SecurityPattern> securityPatterns) { this.securityPatterns = securityPatterns; }

        public AuthenticationAnalysis getAuthenticationAnalysis() { return authenticationAnalysis; }
        public void setAuthenticationAnalysis(AuthenticationAnalysis authenticationAnalysis) { this.authenticationAnalysis = authenticationAnalysis; }

        public InputValidationAnalysis getInputValidationAnalysis() { return inputValidationAnalysis; }
        public void setInputValidationAnalysis(InputValidationAnalysis inputValidationAnalysis) { this.inputValidationAnalysis = inputValidationAnalysis; }

        public CryptographyAnalysis getCryptographyAnalysis() { return cryptographyAnalysis; }
        public void setCryptographyAnalysis(CryptographyAnalysis cryptographyAnalysis) { this.cryptographyAnalysis = cryptographyAnalysis; }

        public int getSecurityScore() { return securityScore; }
        public void setSecurityScore(int securityScore) { this.securityScore = securityScore; }
    }

    public static class DocumentationAnalysis {
        private DocumentationCoverage coverage;
        private ReadmeAnalysis readmeAnalysis;
        private CommentCoverage commentCoverage;
        private ApiDocumentationAnalysis apiDocumentationAnalysis;
        private DocumentationQuality documentationQuality;

        public DocumentationCoverage getCoverage() { return coverage; }
        public void setCoverage(DocumentationCoverage coverage) { this.coverage = coverage; }

        public ReadmeAnalysis getReadmeAnalysis() { return readmeAnalysis; }
        public void setReadmeAnalysis(ReadmeAnalysis readmeAnalysis) { this.readmeAnalysis = readmeAnalysis; }

        public CommentCoverage getCommentCoverage() { return commentCoverage; }
        public void setCommentCoverage(CommentCoverage commentCoverage) { this.commentCoverage = commentCoverage; }

        public ApiDocumentationAnalysis getApiDocumentationAnalysis() { return apiDocumentationAnalysis; }
        public void setApiDocumentationAnalysis(ApiDocumentationAnalysis apiDocumentationAnalysis) { this.apiDocumentationAnalysis = apiDocumentationAnalysis; }

        public DocumentationQuality getDocumentationQuality() { return documentationQuality; }
        public void setDocumentationQuality(DocumentationQuality documentationQuality) { this.documentationQuality = documentationQuality; }
    }

    public static class ArchitectureAnalysis {
        private List<DesignPattern> designPatterns;
        private ArchitectureStyle architectureStyle;
        private LayerAnalysis layerAnalysis;
        private CouplingCohesionAnalysis couplingCohesionAnalysis;
        private SolidPrinciplesAnalysis solidAnalysis;
        private int architectureScore;

        public List<DesignPattern> getDesignPatterns() { return designPatterns; }
        public void setDesignPatterns(List<DesignPattern> designPatterns) { this.designPatterns = designPatterns; }

        public ArchitectureStyle getArchitectureStyle() { return architectureStyle; }
        public void setArchitectureStyle(ArchitectureStyle architectureStyle) { this.architectureStyle = architectureStyle; }

        public LayerAnalysis getLayerAnalysis() { return layerAnalysis; }
        public void setLayerAnalysis(LayerAnalysis layerAnalysis) { this.layerAnalysis = layerAnalysis; }

        public CouplingCohesionAnalysis getCouplingCohesionAnalysis() { return couplingCohesionAnalysis; }
        public void setCouplingCohesionAnalysis(CouplingCohesionAnalysis couplingCohesionAnalysis) { this.couplingCohesionAnalysis = couplingCohesionAnalysis; }

        public SolidPrinciplesAnalysis getSolidAnalysis() { return solidAnalysis; }
        public void setSolidAnalysis(SolidPrinciplesAnalysis solidAnalysis) { this.solidAnalysis = solidAnalysis; }

        public int getArchitectureScore() { return architectureScore; }
        public void setArchitectureScore(int architectureScore) { this.architectureScore = architectureScore; }
    }

    // Simple placeholder classes
    public static class FileStructureStats {
        private int totalFiles;
        private int totalDirectories;
        private long totalSize;
        private Map<String, Integer> fileTypeDistribution;

        public int getTotalFiles() { return totalFiles; }
        public void setTotalFiles(int totalFiles) { this.totalFiles = totalFiles; }

        public int getTotalDirectories() { return totalDirectories; }
        public void setTotalDirectories(int totalDirectories) { this.totalDirectories = totalDirectories; }

        public long getTotalSize() { return totalSize; }
        public void setTotalSize(long totalSize) { this.totalSize = totalSize; }

        public Map<String, Integer> getFileTypeDistribution() { return fileTypeDistribution; }
        public void setFileTypeDistribution(Map<String, Integer> fileTypeDistribution) { this.fileTypeDistribution = fileTypeDistribution; }
    }

    public static class LanguageStats {
        private int fileCount;
        private long totalSize;
        private int totalLines;

        public void incrementFileCount() { fileCount++; }
        public void addSize(long size) { totalSize += size; }
        public void addLines(int lines) { totalLines += lines; }

        public int getFileCount() { return fileCount; }
        public long getTotalSize() { return totalSize; }
        public int getTotalLines() { return totalLines; }
    }

    public static class SecurityVulnerability {
        private String id;
        private String description;
        private SecuritySeverity severity;
        private String location;

        public String getId() { return id; }
        public String getDescription() { return description; }
        public SecuritySeverity getSeverity() { return severity; }
        public String getLocation() { return location; }
    }

    public static class Recommendation {
        private String title;
        private String description;
        private RecommendationPriority priority;
        private String category;

        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public RecommendationPriority getPriority() { return priority; }
        public String getCategory() { return category; }
    }

    public static class DocumentationCoverage {
        private int overallPercentage;

        public int getOverallPercentage() { return overallPercentage; }
        public void setOverallPercentage(int overallPercentage) { this.overallPercentage = overallPercentage; }
    }

    // Placeholder classes for all other analysis components
    public static class LayoutComplianceResult {}
    public static class ModuleStructure {}
    public static class ComplexityMetrics {}
    public static class DuplicationAnalysis {}
    public static class CodeSmell {}
    public static class MaintainabilityIndex {}
    public static class TechnicalDebt {}
    public static class ApiAnalysisResult {}
    public static class DependencyAnalysis {}
    public static class PerformanceAnalysis {}
    public static class ApiEndpoint {}
    public static class RestfulComplianceResult {}
    public static class ApiDocumentationCoverage {}
    public static class OpenAPISpecAnalysis {}
    public static class ApiSecurityAnalysis {}
    public static class DependencyTree {}
    public static class OutdatedDependency {}
    public static class UnusedDependency {}
    public static class DependencyConflict {}
    public static class LicenseAnalysis {}
    public static class SecurityPattern {}
    public static class AuthenticationAnalysis {}
    public static class InputValidationAnalysis {}
    public static class CryptographyAnalysis {}
    public static class DatabaseQueryAnalysis {}
    public static class MemoryUsageAnalysis {}
    public static class ConcurrencyAnalysis {}
    public static class CachingAnalysis {}
    public static class PerformanceHotspot {}
    public static class ReadmeAnalysis {}
    public static class CommentCoverage {}
    public static class ApiDocumentationAnalysis {}
    public static class DocumentationQuality {}
    public static class DesignPattern {}
    public static class ArchitectureStyle {}
    public static class LayerAnalysis {}
    public static class CouplingCohesionAnalysis {}
    public static class SolidPrinciplesAnalysis {}

    // Utility classes
    private static class JsonUtils {
        public static String toJson(Object obj) { return "{}"; }
    }

    private static class PdfGenerator {
        public static void generateFromMarkdown(String markdown, Path outputPath) {}
    }
}
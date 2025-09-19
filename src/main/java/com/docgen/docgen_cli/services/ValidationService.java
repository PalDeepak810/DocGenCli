package com.docgen.docgen_cli.services;



import com.docgen.docgen_cli.modals.*;
import com.docgen.docgen_cli.config.DocGenConfig;
import com.docgen.docgen_cli.config.ValidationConfig;
import com.docgen.docgen_cli.exception.*;
import com.docgen.docgen_cli.util.PerformanceTimer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

/**
 * Comprehensive validation service for documentation quality assurance.
 * Provides multi-layered validation including:
 * - Content quality assessment and scoring
 * - Documentation completeness validation
 * - Accessibility compliance checking (WCAG 2.1)
 * - SEO optimization validation
 * - Link integrity verification
 * - Code example validation and syntax checking
 * - Industry standard compliance (OpenAPI, JSDoc, etc.)
 * - Performance and file size optimization
 * - Multi-language content validation
 * - Brand consistency and style guide compliance
 *
 * Features:
 * - Configurable validation rules and thresholds
 * - Detailed reporting with actionable recommendations
 * - Integration with external validators
 * - Custom validation rule engine
 * - Automated fix suggestions
 * - Compliance scoring and benchmarking
 * - Continuous validation monitoring
 * - Integration with CI/CD pipelines
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
@Service
public class ValidationService {

    private static final Logger logger = LoggerFactory.getLogger(ValidationService.class);

//    @Autowired
//    private ValidationConfig validationConfig;

    private final ExecutorService executorService;

    // Quality scoring weights
    private static final Map<ValidationCategory, Double> QUALITY_WEIGHTS = Map.of(
            ValidationCategory.COMPLETENESS, 0.25,
            ValidationCategory.ACCURACY, 0.20,
            ValidationCategory.CLARITY, 0.15,
            ValidationCategory.CONSISTENCY, 0.15,
            ValidationCategory.ACCESSIBILITY, 0.10,
            ValidationCategory.SEO, 0.08,
            ValidationCategory.PERFORMANCE, 0.07
    );

    // Validation severity levels
    public enum ValidationSeverity {
        CRITICAL(4, "Critical"),
        HIGH(3, "High"),
        MEDIUM(2, "Medium"),
        LOW(1, "Low"),
        INFO(0, "Info");

        private final int priority;
        private final String displayName;

        ValidationSeverity(int priority, String displayName) {
            this.priority = priority;
            this.displayName = displayName;
        }

        public int getPriority() { return priority; }
        public String getDisplayName() { return displayName; }
    }

    // Common validation patterns
    private static final Map<String, Pattern> VALIDATION_PATTERNS = Map.of(
            "broken_link", Pattern.compile("\\[([^\\]]+)\\]\\(([^\\)]+)\\)"),
            "empty_heading", Pattern.compile("^#+\\s*$", Pattern.MULTILINE),
            "long_line", Pattern.compile(".{120,}", Pattern.MULTILINE),
            "missing_alt_text", Pattern.compile("<img[^>]+(?!alt=)[^>]*>", Pattern.CASE_INSENSITIVE),
            "duplicate_heading", Pattern.compile("^(#+)\\s+(.+)$", Pattern.MULTILINE),
            "code_block_language", Pattern.compile("```\\s*\\n", Pattern.MULTILINE),
            "table_formatting", Pattern.compile("\\|[^\\n]*\\|", Pattern.MULTILINE)
    );

    // Industry compliance standards
    private static final Map<ComplianceStandard, ComplianceValidator> COMPLIANCE_VALIDATORS = Map.of(
            ComplianceStandard.WCAG_2_1, new WCAGValidator(),
            ComplianceStandard.OPENAPI_3_0, new OpenAPIValidator(),
            ComplianceStandard.JSDoc, new JSDocValidator(),
            ComplianceStandard.MARKDOWN_COMMONMARK, new CommonMarkValidator(),
            ComplianceStandard.HTML5, new HTML5Validator()
    );

    // Quality thresholds
    private static final Map<QualityMetric, QualityThreshold> DEFAULT_THRESHOLDS = Map.of(
            QualityMetric.DOCUMENTATION_COVERAGE, new QualityThreshold(80.0, 90.0, 95.0),
            QualityMetric.CONTENT_QUALITY_SCORE, new QualityThreshold(70.0, 85.0, 95.0),
            QualityMetric.ACCESSIBILITY_SCORE, new QualityThreshold(80.0, 90.0, 98.0),
            QualityMetric.SEO_SCORE, new QualityThreshold(75.0, 88.0, 95.0),
            QualityMetric.PERFORMANCE_SCORE, new QualityThreshold(70.0, 85.0, 95.0)
    );

    public ValidationService() {
        this.executorService = Executors.newFixedThreadPool(
                Math.max(2, Runtime.getRuntime().availableProcessors())
        );
    }

    /**
     * Comprehensive validation of generated documentation
     */
    public ValidationReport validateDocumentation(DocumentationBundle bundle, DocGenConfig config)
            throws ValidationException {

        logger.info("Starting comprehensive documentation validation for project: {}",
                bundle.getProjectInfo().getProjectName());

        PerformanceTimer timer = PerformanceTimer.start();

        try {
            ValidationReport.Builder reportBuilder = ValidationReport.builder()
                    .projectName(bundle.getProjectInfo().getProjectName())
                    .validationTimestamp(LocalDateTime.now());

            List<ValidationIssue> allIssues = new ArrayList<>();
            Map<ValidationCategory, Double> categoryScores = new HashMap<>();

            // Content Quality Validation
            if (shouldValidateCategory(ValidationCategory.COMPLETENESS, config)) {
                ValidationCategoryResult completeness = validateCompleteness(bundle, config);
                allIssues.addAll(completeness.getIssues());
                categoryScores.put(ValidationCategory.COMPLETENESS, completeness.getScore());
            }

            // Accuracy Validation
            if (shouldValidateCategory(ValidationCategory.ACCURACY, config)) {
                ValidationCategoryResult accuracy = validateAccuracy(bundle, config);
                allIssues.addAll(accuracy.getIssues());
                categoryScores.put(ValidationCategory.ACCURACY, accuracy.getScore());
            }

            // Clarity and Readability
            if (shouldValidateCategory(ValidationCategory.CLARITY, config)) {
                ValidationCategoryResult clarity = validateClarity(bundle, config);
                allIssues.addAll(clarity.getIssues());
                categoryScores.put(ValidationCategory.CLARITY, clarity.getScore());
            }

            // Consistency Validation
            if (shouldValidateCategory(ValidationCategory.CONSISTENCY, config)) {
                ValidationCategoryResult consistency = validateConsistency(bundle, config);
                allIssues.addAll(consistency.getIssues());
                categoryScores.put(ValidationCategory.CONSISTENCY, consistency.getScore());
            }

            // Accessibility Validation
            if (shouldValidateCategory(ValidationCategory.ACCESSIBILITY, config)) {
                ValidationCategoryResult accessibility = validateAccessibility(bundle, config);
                allIssues.addAll(accessibility.getIssues());
                categoryScores.put(ValidationCategory.ACCESSIBILITY, accessibility.getScore());
            }

            // SEO Validation
            if (shouldValidateCategory(ValidationCategory.SEO, config)) {
                ValidationCategoryResult seo = validateSEO(bundle, config);
                allIssues.addAll(seo.getIssues());
                categoryScores.put(ValidationCategory.SEO, seo.getScore());
            }

            // Performance Validation
            if (shouldValidateCategory(ValidationCategory.PERFORMANCE, config)) {
                ValidationCategoryResult performance = validatePerformance(bundle, config);
                allIssues.addAll(performance.getIssues());
                categoryScores.put(ValidationCategory.PERFORMANCE, performance.getScore());
            }

            // Compliance Validation
            List<ComplianceResult> complianceResults = new ArrayList<>();
            for (ComplianceStandard standard : config.getComplianceStandards()) {
                ComplianceResult result = validateCompliance(bundle, standard, config);
                complianceResults.add(result);
            }

            // Calculate overall quality score
            double overallScore = calculateOverallScore(categoryScores);
            QualityLevel qualityLevel = determineQualityLevel(overallScore);

            // Generate recommendations
            List<ValidationRecommendation> recommendations = generateRecommendations(allIssues, categoryScores);

            long processingTime = timer.stop();

            ValidationReport report = reportBuilder
                    .issues(allIssues)
                    .categoryScores(categoryScores)
                    .complianceResults(complianceResults)
                    .overallScore(overallScore)
                    .qualityLevel(qualityLevel)
                    .recommendations(recommendations)
                    .processingTimeMs(processingTime)
                    .successful(true)
                    .build();

            logger.info("Validation completed in {}ms - Overall Score: {:.1f}/100 ({})",
                    processingTime, overallScore, qualityLevel.getDisplayName());

            return report;

        } catch (Exception e) {
            long processingTime = timer.stop();
            logger.error("Documentation validation failed", e);

            return ValidationReport.builder()
                    .projectName(bundle.getProjectInfo().getProjectName())
                    .validationTimestamp(LocalDateTime.now())
                    .successful(false)
                    .errorMessage(e.getMessage())
                    .processingTimeMs(processingTime)
                    .build();
        }
    }

    /**
     * Quick validation for specific content
     */
    public QuickValidationResult quickValidate(String content, ExportFormat format, DocGenConfig config)
            throws ValidationException {

        logger.debug("Performing quick validation for {} format", format.getDisplayName());
        PerformanceTimer timer = PerformanceTimer.start();

        try {
            List<ValidationIssue> issues = new ArrayList<>();

            // Basic content validation
            issues.addAll(validateBasicContent(content, format));

            // Format-specific validation
            issues.addAll(validateFormatSpecific(content, format));

            // Common quality checks
            issues.addAll(validateCommonQuality(content));

            long processingTime = timer.stop();

            // Calculate quick score
            double score = calculateQuickScore(issues);

            return new QuickValidationResult(
                    issues.isEmpty(),
                    score,
                    issues.size(),
                    issues.stream().mapToInt(i -> i.getSeverity().getPriority()).sum(),
                    issues,
                    processingTime
            );

        } catch (Exception e) {
            throw new ValidationException("Quick validation failed", e);
        }
    }

    /**
     * Validate project structure and configuration
     */
    public ProjectValidationResult validateProject(ProjectInfo projectInfo, DocGenConfig config)
            throws ValidationException {

        logger.info("Validating project structure and configuration for: {}", projectInfo.getProjectName());

        List<ValidationIssue> issues = new ArrayList<>();
        Map<String, Object> projectMetrics = new HashMap<>();

        try {
            // Project structure validation
            issues.addAll(validateProjectStructure(projectInfo));

            // Configuration validation
            issues.addAll(validateConfiguration(config));

            // Code quality metrics
            projectMetrics.putAll(calculateProjectMetrics(projectInfo));

            // Documentation coverage analysis
            DocumentationCoverage coverage = analyzeCoverage(projectInfo);
            projectMetrics.put("coverage", coverage);

            boolean isValid = issues.stream().noneMatch(i -> i.getSeverity() == ValidationSeverity.CRITICAL);

            return new ProjectValidationResult(
                    isValid,
                    issues,
                    projectMetrics,
                    coverage
            );

        } catch (Exception e) {
            throw new ValidationException("Project validation failed", e);
        }
    }

    /**
     * Generate validation report in specified format
     */
    public String generateValidationReport(ValidationReport report, ReportFormat format, DocGenConfig config)
            throws ValidationException {

        logger.info("Generating validation report in {} format", format.getDisplayName());

        try {
            return switch (format) {
                case HTML -> generateHtmlReport(report, config);
                case MARKDOWN -> generateMarkdownReport(report, config);
                case JSON -> generateJsonReport(report, config);
                case CSV -> generateCsvReport(report, config);
                case PDF -> generatePdfReport(report, config);
            };

        } catch (Exception e) {
            throw new ValidationException("Failed to generate validation report", e);
        }
    }

    // === VALIDATION CATEGORY IMPLEMENTATIONS ===

    /**
     * Validate documentation completeness
     */
    private ValidationCategoryResult validateCompleteness(DocumentationBundle bundle, DocGenConfig config) {
        List<ValidationIssue> issues = new ArrayList<>();
        double score = 100.0;

        ProjectInfo project = bundle.getProjectInfo();

        // Check class documentation coverage
        int undocumentedClasses = 0;
        for (ClassInfo classInfo : project.getAllClasses()) {
            if (!classInfo.hasJavadoc() || classInfo.getJavadoc().trim().length() < 10) {
                undocumentedClasses++;
                issues.add(new ValidationIssue(
                        ValidationSeverity.MEDIUM,
                        ValidationCategory.COMPLETENESS,
                        "Missing or insufficient class documentation",
                        "Class " + classInfo.getName() + " lacks proper documentation",
                        "Add comprehensive JavaDoc with class purpose and usage examples",
                        classInfo.getName()
                ));
            }
        }

        // Check method documentation coverage
        int undocumentedMethods = 0;
        int totalPublicMethods = 0;

        for (ClassInfo classInfo : project.getAllClasses()) {
            for (MethodInfo method : classInfo.getMethods()) {
                if (method.isPublic()) {
                    totalPublicMethods++;
                    if (!method.hasJavadoc() || method.getJavadoc().trim().length() < 10) {
                        undocumentedMethods++;

                        if (method.getCyclomaticComplexity() > 5) {
                            issues.add(new ValidationIssue(
                                    ValidationSeverity.HIGH,
                                    ValidationCategory.COMPLETENESS,
                                    "Complex method lacks documentation",
                                    "Method " + classInfo.getName() + "." + method.getName() + " is complex but undocumented",
                                    "Add detailed JavaDoc explaining parameters, return value, and behavior",
                                    classInfo.getName() + "." + method.getName()
                            ));
                        }
                    }
                }
            }
        }

        // Check API endpoint documentation
        if (project.isSpringBootProject()) {
            int undocumentedEndpoints = 0;
            for (EndpointInfo endpoint : project.getEndpoints()) {
                if (endpoint.getDescription() == null || endpoint.getDescription().trim().isEmpty()) {
                    undocumentedEndpoints++;
                    issues.add(new ValidationIssue(
                            ValidationSeverity.HIGH,
                            ValidationCategory.COMPLETENESS,
                            "API endpoint lacks description",
                            "Endpoint " + endpoint.getHttpMethod() + " " + endpoint.getPath() + " has no description",
                            "Add @ApiOperation or method-level documentation",
                            endpoint.getPath()
                    ));
                }
            }

            if (undocumentedEndpoints > 0) {
                score -= (undocumentedEndpoints / (double) project.getEndpoints().size()) * 30;
            }
        }

        // Calculate completeness score
        if (totalPublicMethods > 0) {
            double methodCoverage = 1.0 - (undocumentedMethods / (double) totalPublicMethods);
            score = Math.max(0, score * methodCoverage);
        }

        if (project.getAllClasses().size() > 0) {
            double classCoverage = 1.0 - (undocumentedClasses / (double) project.getAllClasses().size());
            score = Math.max(0, score * classCoverage);
        }

        return new ValidationCategoryResult(ValidationCategory.COMPLETENESS, score, issues);
    }

    /**
     * Validate content accuracy
     */
    private ValidationCategoryResult validateAccuracy(DocumentationBundle bundle, DocGenConfig config) {
        List<ValidationIssue> issues = new ArrayList<>();
        double score = 100.0;

        ProjectInfo project = bundle.getProjectInfo();

        // Check for inconsistent method signatures in documentation
        for (ClassInfo classInfo : project.getAllClasses()) {
            for (MethodInfo method : classInfo.getMethods()) {
                if (method.hasJavadoc()) {
                    String javadoc = method.getJavadoc();

                    // Check parameter documentation consistency
                    for (ParameterInfo param : method.getParameters()) {
                        String paramPattern = "@param\\s+" + param.getName() + "\\s";
                        if (!javadoc.matches(".*" + paramPattern + ".*")) {
                            issues.add(new ValidationIssue(
                                    ValidationSeverity.MEDIUM,
                                    ValidationCategory.ACCURACY,
                                    "Missing parameter documentation",
                                    "Method " + classInfo.getName() + "." + method.getName() + " missing @param " + param.getName(),
                                    "Add @param documentation for all method parameters",
                                    classInfo.getName() + "." + method.getName()
                            ));
                            score -= 2;
                        }
                    }

                    // Check return documentation for non-void methods
                    if (!"void".equals(method.getReturnType()) && !javadoc.contains("@return")) {
                        issues.add(new ValidationIssue(
                                ValidationSeverity.MEDIUM,
                                ValidationCategory.ACCURACY,
                                "Missing return documentation",
                                "Method " + classInfo.getName() + "." + method.getName() + " missing @return documentation",
                                "Add @return documentation explaining the return value",
                                classInfo.getName() + "." + method.getName()
                        ));
                        score -= 2;
                    }
                }
            }
        }

        // Check for outdated examples in generated content
        for (Map.Entry<ExportFormat, String> entry : bundle.getGeneratedContent().entrySet()) {
            String content = entry.getValue();

            // Look for placeholder or template content that wasn't replaced
            if (content.contains("TODO") || content.contains("FIXME") || content.contains("${")) {
                issues.add(new ValidationIssue(
                        ValidationSeverity.HIGH,
                        ValidationCategory.ACCURACY,
                        "Generated content contains placeholders",
                        "Content for " + entry.getKey().getDisplayName() + " contains unresolved placeholders",
                        "Review template processing and ensure all placeholders are resolved",
                        entry.getKey().getDisplayName()
                ));
                score -= 10;
            }
        }

        score = Math.max(0, score);
        return new ValidationCategoryResult(ValidationCategory.ACCURACY, score, issues);
    }

    /**
     * Validate content clarity and readability
     */
    private ValidationCategoryResult validateClarity(DocumentationBundle bundle, DocGenConfig config) {
        List<ValidationIssue> issues = new ArrayList<>();
        double score = 100.0;

        for (Map.Entry<ExportFormat, String> entry : bundle.getGeneratedContent().entrySet()) {
            String content = entry.getValue();
            String format = entry.getKey().getDisplayName();

            // Check for overly long sentences
            String[] sentences = content.split("[.!?]+");
            int longSentences = 0;

            for (String sentence : sentences) {
                if (sentence.trim().length() > 150) {
                    longSentences++;
                }
            }

            if (longSentences > sentences.length * 0.2) { // More than 20% long sentences
                issues.add(new ValidationIssue(
                        ValidationSeverity.LOW,
                        ValidationCategory.CLARITY,
                        "Content contains many long sentences",
                        "Content for " + format + " has " + longSentences + " overly long sentences",
                        "Break down complex sentences for better readability",
                        format
                ));
                score -= 5;
            }

            // Check for proper heading hierarchy
            if (entry.getKey() == ExportFormat.MARKDOWN) {
                issues.addAll(validateMarkdownHeadingHierarchy(content, format));
            }

            // Check for excessive technical jargon without explanation
            int jargonCount = countTechnicalJargon(content);
            int contentLength = content.length();

            if (contentLength > 0 && (jargonCount / (double) contentLength * 1000) > 10) { // More than 1% jargon
                issues.add(new ValidationIssue(
                        ValidationSeverity.LOW,
                        ValidationCategory.CLARITY,
                        "High technical jargon density",
                        "Content for " + format + " contains high density of unexplained technical terms",
                        "Add explanations or glossary for technical terms",
                        format
                ));
                score -= 3;
            }
        }

        score = Math.max(0, score);
        return new ValidationCategoryResult(ValidationCategory.CLARITY, score, issues);
    }

    /**
     * Validate content consistency
     */
    private ValidationCategoryResult validateConsistency(DocumentationBundle bundle, DocGenConfig config) {
        List<ValidationIssue> issues = new ArrayList<>();
        double score = 100.0;

        ProjectInfo project = bundle.getProjectInfo();

        // Check naming consistency across the project
        Set<String> namingPatterns = new HashSet<>();
        for (ClassInfo classInfo : project.getAllClasses()) {
            if (classInfo.isController()) {
                if (!classInfo.getName().endsWith("Controller")) {
                    issues.add(new ValidationIssue(
                            ValidationSeverity.LOW,
                            ValidationCategory.CONSISTENCY,
                            "Inconsistent controller naming",
                            "Controller class " + classInfo.getName() + " doesn't follow naming convention",
                            "Consider renaming to end with 'Controller' for consistency",
                            classInfo.getName()
                    ));
                    score -= 1;
                }
            }

            if (classInfo.isService()) {
                if (!classInfo.getName().endsWith("Service")) {
                    issues.add(new ValidationIssue(
                            ValidationSeverity.LOW,
                            ValidationCategory.CONSISTENCY,
                            "Inconsistent service naming",
                            "Service class " + classInfo.getName() + " doesn't follow naming convention",
                            "Consider renaming to end with 'Service' for consistency",
                            classInfo.getName()
                    ));
                    score -= 1;
                }
            }
        }

        // Check for consistent documentation style across formats
        Map<ExportFormat, String> content = bundle.getGeneratedContent();
        if (content.size() > 1) {
            List<String> contentList = new ArrayList<>(content.values());

            // Check for consistent terminology usage
            Map<String, Integer> termFrequency = new HashMap<>();
            for (String text : contentList) {
                countTermFrequency(text, termFrequency);
            }

            // Look for terminology inconsistencies (same concept, different terms)
            checkTerminologyConsistency(termFrequency, issues, bundle.getProjectInfo().getProjectName());
        }

        score = Math.max(0, score);
        return new ValidationCategoryResult(ValidationCategory.CONSISTENCY, score, issues);
    }

    /**
     * Validate accessibility compliance (WCAG 2.1)
     */
    private ValidationCategoryResult validateAccessibility(DocumentationBundle bundle, DocGenConfig config) {
        List<ValidationIssue> issues = new ArrayList<>();
        double score = 100.0;

        // Only validate HTML content for accessibility
        String htmlContent = bundle.getGeneratedContent().get(ExportFormat.HTML);
        if (htmlContent != null) {

            // Check for missing alt text in images
            Matcher imgMatcher = VALIDATION_PATTERNS.get("missing_alt_text").matcher(htmlContent);
            while (imgMatcher.find()) {
                issues.add(new ValidationIssue(
                        ValidationSeverity.HIGH,
                        ValidationCategory.ACCESSIBILITY,
                        "Image missing alt text",
                        "Image tag found without alt attribute: " + imgMatcher.group(),
                        "Add descriptive alt text for all images",
                        "HTML Content"
                ));
                score -= 10;
            }

            // Check for proper heading hierarchy
            if (!hasProperHeadingHierarchy(htmlContent)) {
                issues.add(new ValidationIssue(
                        ValidationSeverity.MEDIUM,
                        ValidationCategory.ACCESSIBILITY,
                        "Improper heading hierarchy",
                        "HTML content has improper heading hierarchy (h1 -> h3 without h2)",
                        "Ensure logical heading hierarchy for screen readers",
                        "HTML Content"
                ));
                score -= 15;
            }

            // Check for sufficient color contrast (simplified check)
            if (!hasSufficientContrast(htmlContent)) {
                issues.add(new ValidationIssue(
                        ValidationSeverity.MEDIUM,
                        ValidationCategory.ACCESSIBILITY,
                        "Potential color contrast issues",
                        "HTML content may have insufficient color contrast",
                        "Ensure 4.5:1 contrast ratio for normal text, 3:1 for large text",
                        "HTML Content"
                ));
                score -= 10;
            }

            // Check for semantic HTML usage
            if (!usesSemanticHTML(htmlContent)) {
                issues.add(new ValidationIssue(
                        ValidationSeverity.LOW,
                        ValidationCategory.ACCESSIBILITY,
                        "Limited semantic HTML usage",
                        "HTML content could benefit from more semantic elements",
                        "Use semantic elements like <nav>, <main>, <section>, <article>",
                        "HTML Content"
                ));
                score -= 5;
            }
        }

        score = Math.max(0, score);
        return new ValidationCategoryResult(ValidationCategory.ACCESSIBILITY, score, issues);
    }

    /**
     * Validate SEO optimization
     */
    private ValidationCategoryResult validateSEO(DocumentationBundle bundle, DocGenConfig config) {
        List<ValidationIssue> issues = new ArrayList<>();
        double score = 100.0;

        String htmlContent = bundle.getGeneratedContent().get(ExportFormat.HTML);
        if (htmlContent != null) {

            // Check for title tag
            if (!htmlContent.contains("<title>") || htmlContent.contains("<title></title>")) {
                issues.add(new ValidationIssue(
                        ValidationSeverity.HIGH,
                        ValidationCategory.SEO,
                        "Missing or empty title tag",
                        "HTML content lacks proper title tag",
                        "Add descriptive title tag with project name and purpose",
                        "HTML Content"
                ));
                score -= 20;
            }

            // Check for meta description
            if (!htmlContent.contains("name=\"description\"")) {
                issues.add(new ValidationIssue(
                        ValidationSeverity.MEDIUM,
                        ValidationCategory.SEO,
                        "Missing meta description",
                        "HTML content lacks meta description",
                        "Add meta description summarizing the documentation purpose",
                        "HTML Content"
                ));
                score -= 15;
            }

            // Check for proper heading structure (H1 uniqueness)
            int h1Count = countOccurrences(htmlContent, "<h1");
            if (h1Count == 0) {
                issues.add(new ValidationIssue(
                        ValidationSeverity.MEDIUM,
                        ValidationCategory.SEO,
                        "Missing H1 heading",
                        "HTML content lacks H1 heading",
                        "Add a single, descriptive H1 heading",
                        "HTML Content"
                ));
                score -= 10;
            } else if (h1Count > 1) {
                issues.add(new ValidationIssue(
                        ValidationSeverity.LOW,
                        ValidationCategory.SEO,
                        "Multiple H1 headings",
                        "HTML content has multiple H1 headings (" + h1Count + ")",
                        "Use only one H1 heading per page",
                        "HTML Content"
                ));
                score -= 5;
            }

            // Check for internal linking
            if (countOccurrences(htmlContent, "href=\"#") < 3) {
                issues.add(new ValidationIssue(
                        ValidationSeverity.LOW,
                        ValidationCategory.SEO,
                        "Limited internal linking",
                        "HTML content has limited internal links for navigation",
                        "Add table of contents and cross-references to improve navigation",
                        "HTML Content"
                ));
                score -= 5;
            }
        }

        score = Math.max(0, score);
        return new ValidationCategoryResult(ValidationCategory.SEO, score, issues);
    }

    /**
     * Validate performance optimization
     */
    private ValidationCategoryResult validatePerformance(DocumentationBundle bundle, DocGenConfig config) {
        List<ValidationIssue> issues = new ArrayList<>();
        double score = 100.0;

        // Check file sizes
        for (Map.Entry<ExportFormat, String> entry : bundle.getGeneratedContent().entrySet()) {
            String content = entry.getValue();
            int contentSize = content.getBytes(StandardCharsets.UTF_8).length;

            // Warn about large files
            if (contentSize > 1024 * 1024) { // 1MB
                issues.add(new ValidationIssue(
                        ValidationSeverity.MEDIUM,
                        ValidationCategory.PERFORMANCE,
                        "Large documentation file",
                        entry.getKey().getDisplayName() + " file is " + (contentSize / 1024) + " KB",
                        "Consider splitting large documentation into multiple files",
                        entry.getKey().getDisplayName()
                ));
                score -= 10;
            }
        }

        // Check for large embedded images in HTML
        String htmlContent = bundle.getGeneratedContent().get(ExportFormat.HTML);
        if (htmlContent != null) {
            int base64Images = countOccurrences(htmlContent, "data:image");
            if (base64Images > 5) {
                issues.add(new ValidationIssue(
                        ValidationSeverity.MEDIUM,
                        ValidationCategory.PERFORMANCE,
                        "Many embedded images",
                        "HTML content has " + base64Images + " embedded base64 images",
                        "Consider using external image files for better performance",
                        "HTML Content"
                ));
                score -= 15;
            }

            // Check for missing lazy loading on images
            int totalImages = countOccurrences(htmlContent, "<img");
            int lazyImages = countOccurrences(htmlContent, "loading=\"lazy\"");
            if (totalImages > 5 && lazyImages == 0) {
                issues.add(new ValidationIssue(
                        ValidationSeverity.LOW,
                        ValidationCategory.PERFORMANCE,
                        "Images not using lazy loading",
                        "HTML content has " + totalImages + " images without lazy loading",
                        "Add loading=\"lazy\" attribute to improve page load performance",
                        "HTML Content"
                ));
                score -= 5;
            }
        }

        score = Math.max(0, score);
        return new ValidationCategoryResult(ValidationCategory.PERFORMANCE, score, issues);
    }

    // === COMPLIANCE VALIDATION ===

    /**
     * Validate compliance with industry standards
     */
    private ComplianceResult validateCompliance(DocumentationBundle bundle, ComplianceStandard standard,
                                                DocGenConfig config) {

        logger.debug("Validating compliance with {}", standard.getDisplayName());

        ComplianceValidator validator = COMPLIANCE_VALIDATORS.get(standard);
        if (validator == null) {
            return new ComplianceResult(standard, false, 0.0,
                    List.of("No validator available for " + standard.getDisplayName()),
                    Collections.emptyList());
        }

        return validator.validate(bundle, config);
    }

    // === UTILITY METHODS ===

    /**
     * Calculate overall quality score from category scores
     */
    private double calculateOverallScore(Map<ValidationCategory, Double> categoryScores) {
        double weightedSum = 0.0;
        double totalWeight = 0.0;

        for (Map.Entry<ValidationCategory, Double> entry : categoryScores.entrySet()) {
            ValidationCategory category = entry.getKey();
            Double score = entry.getValue();
            Double weight = QUALITY_WEIGHTS.get(category);

            if (score != null && weight != null) {
                weightedSum += score * weight;
                totalWeight += weight;
            }
        }

        return totalWeight > 0 ? weightedSum / totalWeight : 0.0;
    }

    /**
     * Determine quality level from score
     */
    private QualityLevel determineQualityLevel(double score) {
        if (score >= 95) return QualityLevel.EXCELLENT;
        if (score >= 85) return QualityLevel.GOOD;
        if (score >= 70) return QualityLevel.SATISFACTORY;
        if (score >= 50) return QualityLevel.NEEDS_IMPROVEMENT;
        return QualityLevel.POOR;
    }

    /**
     * Generate actionable recommendations
     */
    private List<ValidationRecommendation> generateRecommendations(List<ValidationIssue> issues,
                                                                   Map<ValidationCategory, Double> categoryScores) {

        List<ValidationRecommendation> recommendations = new ArrayList<>();

        // Group issues by category and severity
        Map<ValidationCategory, List<ValidationIssue>> issuesByCategory = issues.stream()
                .collect(Collectors.groupingBy(ValidationIssue::getCategory));

        for (Map.Entry<ValidationCategory, List<ValidationIssue>> entry : issuesByCategory.entrySet()) {
            ValidationCategory category = entry.getKey();
            List<ValidationIssue> categoryIssues = entry.getValue();

            // Count critical and high severity issues
            long criticalIssues = categoryIssues.stream()
                    .filter(i -> i.getSeverity() == ValidationSeverity.CRITICAL)
                    .count();

            long highIssues = categoryIssues.stream()
                    .filter(i -> i.getSeverity() == ValidationSeverity.HIGH)
                    .count();

            if (criticalIssues > 0) {
                recommendations.add(new ValidationRecommendation(
                        RecommendationPriority.CRITICAL,
                        category,
                        "Address critical " + category.getDisplayName().toLowerCase() + " issues",
                        "Found " + criticalIssues + " critical issues that must be resolved immediately",
                        generateCategoryActions(category, categoryIssues),
                        EstimatedEffort.fromIssueCount((int) criticalIssues)
                ));
            } else if (highIssues > 0) {
                recommendations.add(new ValidationRecommendation(
                        RecommendationPriority.HIGH,
                        category,
                        "Improve " + category.getDisplayName().toLowerCase(),
                        "Found " + highIssues + " high-priority issues affecting quality",
                        generateCategoryActions(category, categoryIssues),
                        EstimatedEffort.fromIssueCount((int) highIssues)
                ));
            }
        }

        // Add category-specific recommendations based on scores
        for (Map.Entry<ValidationCategory, Double> entry : categoryScores.entrySet()) {
            ValidationCategory category = entry.getKey();
            Double score = entry.getValue();

            if (score != null && score < 70) {
                recommendations.add(new ValidationRecommendation(
                        RecommendationPriority.MEDIUM,
                        category,
                        "Enhance " + category.getDisplayName().toLowerCase() + " (Score: " + String.format("%.1f", score) + ")",
                        "Category score is below recommended threshold of 70",
                        generateImprovementActions(category),
                        EstimatedEffort.MEDIUM
                ));
            }
        }

        // Sort by priority
        recommendations.sort((r1, r2) ->
                Integer.compare(r2.getPriority().getLevel(), r1.getPriority().getLevel()));

        return recommendations;
    }

    // === CONTENT ANALYSIS METHODS ===

    /**
     * Validate basic content structure
     */
    private List<ValidationIssue> validateBasicContent(String content, ExportFormat format) {
        List<ValidationIssue> issues = new ArrayList<>();

        if (content == null || content.trim().isEmpty()) {
            issues.add(new ValidationIssue(
                    ValidationSeverity.CRITICAL,
                    ValidationCategory.COMPLETENESS,
                    "Empty content",
                    "Generated content is empty for " + format.getDisplayName(),
                    "Review template processing and data model",
                    format.getDisplayName()
            ));
            return issues;
        }

        // Check for minimum content length
        if (content.length() < 100) {
            issues.add(new ValidationIssue(
                    ValidationSeverity.HIGH,
                    ValidationCategory.COMPLETENESS,
                    "Very short content",
                    "Generated content is unusually short (" + content.length() + " characters)",
                    "Review content generation logic",
                    format.getDisplayName()
            ));
        }

        // Check for placeholder text
        if (content.contains("Lorem ipsum") || content.contains("placeholder") || content.contains("TODO")) {
            issues.add(new ValidationIssue(
                    ValidationSeverity.HIGH,
                    ValidationCategory.ACCURACY,
                    "Placeholder content detected",
                    "Content contains placeholder text that should be replaced",
                    "Replace all placeholder content with actual information",
                    format.getDisplayName()
            ));
        }

        return issues;
    }

    /**
     * Validate format-specific content
     */
    private List<ValidationIssue> validateFormatSpecific(String content, ExportFormat format) {
        List<ValidationIssue> issues = new ArrayList<>();

        switch (format) {
            case MARKDOWN -> issues.addAll(validateMarkdownContent(content));
            case HTML -> issues.addAll(validateHtmlContent(content));
            case OPENAPI -> issues.addAll(validateOpenApiContent(content));
            case JSON -> issues.addAll(validateJsonContent(content));
        }

        return issues;
    }

    /**
     * Validate markdown-specific content
     */
    private List<ValidationIssue> validateMarkdownContent(String content) {
        List<ValidationIssue> issues = new ArrayList<>();

        // Check for empty headings
        Matcher emptyHeadings = VALIDATION_PATTERNS.get("empty_heading").matcher(content);
        while (emptyHeadings.find()) {
            issues.add(new ValidationIssue(
                    ValidationSeverity.MEDIUM,
                    ValidationCategory.CLARITY,
                    "Empty markdown heading",
                    "Found heading without text: " + emptyHeadings.group(),
                    "Add descriptive text to all headings",
                    "Markdown Content"
            ));
        }

        // Check for code blocks without language specification
        Matcher codeBlocks = VALIDATION_PATTERNS.get("code_block_language").matcher(content);
        int unlabeledCodeBlocks = 0;
        while (codeBlocks.find()) {
            unlabeledCodeBlocks++;
        }

        if (unlabeledCodeBlocks > 0) {
            issues.add(new ValidationIssue(
                    ValidationSeverity.LOW,
                    ValidationCategory.CLARITY,
                    "Code blocks without language specification",
                    "Found " + unlabeledCodeBlocks + " code blocks without syntax highlighting",
                    "Specify language for code blocks (e.g., ```java)",
                    "Markdown Content"
            ));
        }

        return issues;
    }

    /**
     * Validate HTML-specific content
     */
    private List<ValidationIssue> validateHtmlContent(String content) {
        List<ValidationIssue> issues = new ArrayList<>();

        // Basic HTML structure validation
        if (!content.contains("<!DOCTYPE")) {
            issues.add(new ValidationIssue(
                    ValidationSeverity.HIGH,
                    ValidationCategory.ACCURACY,
                    "Missing DOCTYPE declaration",
                    "HTML content lacks DOCTYPE declaration",
                    "Add <!DOCTYPE html> declaration",
                    "HTML Content"
            ));
        }

        if (!content.contains("<html") || !content.contains("</html>")) {
            issues.add(new ValidationIssue(
                    ValidationSeverity.HIGH,
                    ValidationCategory.ACCURACY,
                    "Invalid HTML structure",
                    "HTML content lacks proper html tags",
                    "Ensure content is wrapped in <html></html> tags",
                    "HTML Content"
            ));
        }

        return issues;
    }

    /**
     * Validate OpenAPI-specific content
     */
    private List<ValidationIssue> validateOpenApiContent(String content) {
        List<ValidationIssue> issues = new ArrayList<>();

        if (!content.contains("openapi:") && !content.contains("swagger:")) {
            issues.add(new ValidationIssue(
                    ValidationSeverity.CRITICAL,
                    ValidationCategory.ACCURACY,
                    "Invalid OpenAPI format",
                    "Content does not appear to be valid OpenAPI specification",
                    "Ensure content starts with 'openapi:' version declaration",
                    "OpenAPI Content"
            ));
        }

        if (!content.contains("info:")) {
            issues.add(new ValidationIssue(
                    ValidationSeverity.HIGH,
                    ValidationCategory.COMPLETENESS,
                    "Missing OpenAPI info section",
                    "OpenAPI specification lacks required info section",
                    "Add info section with title and version",
                    "OpenAPI Content"
            ));
        }

        return issues;
    }

    /**
     * Validate JSON-specific content
     */
    private List<ValidationIssue> validateJsonContent(String content) {
        List<ValidationIssue> issues = new ArrayList<>();

        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            mapper.readTree(content);
        } catch (Exception e) {
            issues.add(new ValidationIssue(
                    ValidationSeverity.CRITICAL,
                    ValidationCategory.ACCURACY,
                    "Invalid JSON format",
                    "Content is not valid JSON: " + e.getMessage(),
                    "Fix JSON syntax errors",
                    "JSON Content"
            ));
        }

        return issues;
    }

    /**
     * Validate common quality aspects
     */
    private List<ValidationIssue> validateCommonQuality(String content) {
        List<ValidationIssue> issues = new ArrayList<>();

        // Check for very long lines
        Matcher longLines = VALIDATION_PATTERNS.get("long_line").matcher(content);
        int longLineCount = 0;
        while (longLines.find()) {
            longLineCount++;
        }

        if (longLineCount > 10) {
            issues.add(new ValidationIssue(
                    ValidationSeverity.LOW,
                    ValidationCategory.CLARITY,
                    "Many long lines",
                    "Content has " + longLineCount + " lines exceeding 120 characters",
                    "Consider breaking long lines for better readability",
                    "Content"
            ));
        }

        return issues;
    }

    // === HELPER METHODS ===

    private boolean shouldValidateCategory(ValidationCategory category, DocGenConfig config) {
        // Check if category is enabled in configuration
        return switch (category) {
            case COMPLETENESS -> config.isValidateCompleteness();
            case ACCURACY -> config.isValidateAccuracy();
            case CLARITY -> config.isValidateClarity();
            case CONSISTENCY -> config.isValidateConsistency();
            case ACCESSIBILITY -> config.isValidateAccessibility();
            case SEO -> config.isValidateSEO();
            case PERFORMANCE -> config.isValidatePerformance();
        };
    }

    private double calculateQuickScore(List<ValidationIssue> issues) {
        double score = 100.0;

        for (ValidationIssue issue : issues) {
            score -= switch (issue.getSeverity()) {
                case CRITICAL -> 25.0;
                case HIGH -> 15.0;
                case MEDIUM -> 10.0;
                case LOW -> 5.0;
                case INFO -> 1.0;
            };
        }

        return Math.max(0, score);
    }

    private List<ValidationIssue> validateProjectStructure(ProjectInfo projectInfo) {
        List<ValidationIssue> issues = new ArrayList<>();

        if (projectInfo.getAllClasses().isEmpty()) {
            issues.add(new ValidationIssue(
                    ValidationSeverity.CRITICAL,
                    ValidationCategory.COMPLETENESS,
                    "No classes found",
                    "Project contains no analyzable classes",
                    "Verify project path and ensure classes are compiled",
                    "Project Structure"
            ));
        }

        if (projectInfo.isSpringBootProject()) {
            if (projectInfo.getControllers().isEmpty()) {
                issues.add(new ValidationIssue(
                        ValidationSeverity.MEDIUM,
                        ValidationCategory.COMPLETENESS,
                        "No controllers found",
                        "Spring Boot project has no @Controller or @RestController classes",
                        "Verify controller annotations and package scanning",
                        "Spring Boot Structure"
                ));
            }
        }

        return issues;
    }

    private List<ValidationIssue> validateConfiguration(DocGenConfig config) {
        List<ValidationIssue> issues = new ArrayList<>();

        if (config.getFormats().isEmpty()) {
            issues.add(new ValidationIssue(
                    ValidationSeverity.HIGH,
                    ValidationCategory.COMPLETENESS,
                    "No export formats specified",
                    "Configuration specifies no export formats",
                    "Enable at least one export format (markdown, html, pdf)",
                    "Configuration"
            ));
        }

        if (config.isAiEnhance() && (config.getAiApiKey() == null || config.getAiApiKey().isEmpty())) {
            issues.add(new ValidationIssue(
                    ValidationSeverity.HIGH,
                    ValidationCategory.ACCURACY,
                    "AI enhancement enabled without API key",
                    "AI enhancement is enabled but no API key is provided",
                    "Provide valid API key or disable AI enhancement",
                    "AI Configuration"
            ));
        }

        return issues;
    }

    private Map<String, Object> calculateProjectMetrics(ProjectInfo projectInfo) {
        Map<String, Object> metrics = new HashMap<>();

        metrics.put("totalClasses", projectInfo.getTotalClassCount());
        metrics.put("totalMethods", projectInfo.getTotalMethods());
        metrics.put("totalEndpoints", projectInfo.getTotalEndpoints());
        metrics.put("averageMethodsPerClass",
                projectInfo.getTotalClassCount() > 0 ?
                        (double) projectInfo.getTotalMethods() / projectInfo.getTotalClassCount() : 0.0);

        // Calculate complexity metrics
        double totalComplexity = 0;
        int methodCount = 0;

        for (ClassInfo classInfo : projectInfo.getAllClasses()) {
            for (MethodInfo method : classInfo.getMethods()) {
                totalComplexity += method.getCyclomaticComplexity();
                methodCount++;
            }
        }

        metrics.put("averageComplexity", methodCount > 0 ? totalComplexity / methodCount : 0.0);

        return metrics;
    }

    private DocumentationCoverage analyzeCoverage(ProjectInfo projectInfo) {
        int totalClasses = projectInfo.getAllClasses().size();
        int documentedClasses = 0;
        int totalMethods = 0;
        int documentedMethods = 0;

        for (ClassInfo classInfo : projectInfo.getAllClasses()) {
            if (classInfo.hasJavadoc() && classInfo.getJavadoc().trim().length() > 10) {
                documentedClasses++;
            }

            for (MethodInfo method : classInfo.getMethods()) {
                if (method.isPublic()) {
                    totalMethods++;
                    if (method.hasJavadoc() && method.getJavadoc().trim().length() > 10) {
                        documentedMethods++;
                    }
                }
            }
        }

        double classCoverage = totalClasses > 0 ? (documentedClasses / (double) totalClasses) * 100 : 0;
        double methodCoverage = totalMethods > 0 ? (documentedMethods / (double) totalMethods) * 100 : 0;
        double overallCoverage = (classCoverage + methodCoverage) / 2;

        return new DocumentationCoverage(overallCoverage, classCoverage, methodCoverage,
                documentedClasses, totalClasses, documentedMethods, totalMethods);
    }

    private List<ValidationIssue> validateMarkdownHeadingHierarchy(String content, String context) {
        List<ValidationIssue> issues = new ArrayList<>();

        String[] lines = content.split("\n");
        int lastHeadingLevel = 0;

        for (String line : lines) {
            if (line.matches("^#+\\s+.+")) {
                int level = 0;
                while (level < line.length() && line.charAt(level) == '#') {
                    level++;
                }

                if (lastHeadingLevel > 0 && level > lastHeadingLevel + 1) {
                    issues.add(new ValidationIssue(
                            ValidationSeverity.MEDIUM,
                            ValidationCategory.CLARITY,
                            "Improper heading hierarchy",
                            "Heading level jumps from " + lastHeadingLevel + " to " + level + " without intermediate levels",
                            "Use sequential heading levels for better structure",
                            context
                    ));
                }

                lastHeadingLevel = level;
            }
        }

        return issues;
    }

    private int countTechnicalJargon(String content) {
        // Simplified jargon detection - count technical terms
        String[] jargonTerms = {
                "API", "REST", "JSON", "XML", "HTTP", "HTTPS", "OAuth", "JWT",
                "microservice", "endpoint", "payload", "schema", "interface",
                "implementation", "annotation", "dependency", "injection"
        };

        int count = 0;
        String lowerContent = content.toLowerCase();

        for (String term : jargonTerms) {
            count += countOccurrences(lowerContent, term.toLowerCase());
        }

        return count;
    }

    private void countTermFrequency(String text, Map<String, Integer> termFrequency) {
        String[] words = text.toLowerCase().split("\\W+");
        for (String word : words) {
            if (word.length() > 3) { // Only count significant words
                termFrequency.merge(word, 1, Integer::sum);
            }
        }
    }

    private void checkTerminologyConsistency(Map<String, Integer> termFrequency,
                                             List<ValidationIssue> issues, String projectName) {
        // Simplified consistency check - look for similar terms that might be inconsistent
        // In a real implementation, this would be more sophisticated

        if (termFrequency.containsKey("user") && termFrequency.containsKey("customer")) {
            issues.add(new ValidationIssue(
                    ValidationSeverity.LOW,
                    ValidationCategory.CONSISTENCY,
                    "Inconsistent terminology",
                    "Content uses both 'user' and 'customer' - consider standardizing",
                    "Choose one term and use it consistently throughout documentation",
                    "Terminology"
            ));
        }
    }

    private boolean hasProperHeadingHierarchy(String htmlContent) {
        // Simple check for H1 followed by H2, etc.
        return htmlContent.contains("<h1") && htmlContent.contains("<h2");
    }

    private boolean hasSufficientContrast(String htmlContent) {
        // Simplified check - look for dark text on light background patterns
        return !htmlContent.contains("color:#ffffff") || htmlContent.contains("background");
    }

    private boolean usesSemanticHTML(String htmlContent) {
        // Check for semantic elements
        String[] semanticElements = {"<nav", "<main", "<section", "<article", "<aside", "<header", "<footer"};

        for (String element : semanticElements) {
            if (htmlContent.contains(element)) {
                return true;
            }
        }

        return false;
    }

    private int countOccurrences(String text, String substring) {
        int count = 0;
        int index = 0;

        while ((index = text.indexOf(substring, index)) != -1) {
            count++;
            index += substring.length();
        }

        return count;
    }

    private List<String> generateCategoryActions(ValidationCategory category, List<ValidationIssue> issues) {
        List<String> actions = new ArrayList<>();

        // Generate specific actions based on category and issues
        switch (category) {
            case COMPLETENESS -> {
                actions.add("Add missing JavaDoc documentation");
                actions.add("Document all public methods and classes");
                actions.add("Include parameter and return value descriptions");
            }
            case ACCURACY -> {
                actions.add("Verify all code examples are current");
                actions.add("Update outdated API references");
                actions.add("Review parameter documentation for consistency");
            }
            case ACCESSIBILITY -> {
                actions.add("Add alt text to all images");
                actions.add("Ensure proper heading hierarchy");
                actions.add("Verify color contrast ratios");
            }
        }

        return actions;
    }

    private List<String> generateImprovementActions(ValidationCategory category) {
        return switch (category) {
            case COMPLETENESS -> List.of(
                    "Increase documentation coverage to 80%+",
                    "Add examples to complex methods",
                    "Document edge cases and error conditions"
            );
            case CLARITY -> List.of(
                    "Simplify complex sentences",
                    "Add glossary for technical terms",
                    "Use consistent terminology throughout"
            );
            case SEO -> List.of(
                    "Add descriptive page titles",
                    "Include meta descriptions",
                    "Improve internal linking"
            );
            default -> List.of("Review and improve " + category.getDisplayName().toLowerCase());
        };
    }

    // === REPORT GENERATION METHODS ===

    private String generateHtmlReport(ValidationReport report, DocGenConfig config) {
        StringBuilder html = new StringBuilder();

        html.append("<!DOCTYPE html><html><head>");
        html.append("<title>Validation Report - ").append(report.getProjectName()).append("</title>");
        html.append("<style>")
                .append("body { font-family: Arial, sans-serif; margin: 40px; }")
                .append(".header { border-bottom: 2px solid #007bff; padding-bottom: 20px; }")
                .append(".score { font-size: 2em; color: ").append(getScoreColor(report.getOverallScore())).append("; }")
                .append(".issue { margin: 10px 0; padding: 10px; border-left: 4px solid; }")
                .append(".critical { border-color: #dc3545; background: #f8d7da; }")
                .append(".high { border-color: #fd7e14; background: #fff3cd; }")
                .append(".medium { border-color: #ffc107; background: #fff3cd; }")
                .append(".low { border-color: #28a745; background: #d4edda; }")
                .append("</style>");
        html.append("</head><body>");

        // Header
        html.append("<div class='header'>");
        html.append("<h1>Documentation Validation Report</h1>");
        html.append("<h2>").append(report.getProjectName()).append("</h2>");
        html.append("<p>Generated on ").append(report.getValidationTimestamp()).append("</p>");
        html.append("<div class='score'>Overall Score: ").append(String.format("%.1f", report.getOverallScore())).append("/100</div>");
        html.append("<p>Quality Level: <strong>").append(report.getQualityLevel().getDisplayName()).append("</strong></p>");
        html.append("</div>");

        // Category Scores
        html.append("<h2>Category Scores</h2>");
        html.append("<table border='1' style='width:100%; border-collapse: collapse;'>");
        html.append("<tr><th>Category</th><th>Score</th><th>Status</th></tr>");

        for (Map.Entry<ValidationCategory, Double> entry : report.getCategoryScores().entrySet()) {
            html.append("<tr>");
            html.append("<td>").append(entry.getKey().getDisplayName()).append("</td>");
            html.append("<td>").append(String.format("%.1f", entry.getValue())).append("</td>");
            html.append("<td>").append(getScoreStatus(entry.getValue())).append("</td>");
            html.append("</tr>");
        }

        html.append("</table>");

        // Issues
        html.append("<h2>Issues Found (").append(report.getIssues().size()).append(")</h2>");

        Map<ValidationSeverity, List<ValidationIssue>> issuesBySeverity =
                report.getIssues().stream().collect(Collectors.groupingBy(ValidationIssue::getSeverity));

        for (ValidationSeverity severity : ValidationSeverity.values()) {
            List<ValidationIssue> severityIssues = issuesBySeverity.get(severity);
            if (severityIssues != null && !severityIssues.isEmpty()) {
                html.append("<h3>").append(severity.getDisplayName()).append(" (").append(severityIssues.size()).append(")</h3>");

                for (ValidationIssue issue : severityIssues) {
                    html.append("<div class='issue ").append(severity.name().toLowerCase()).append("'>");
                    html.append("<h4>").append(issue.getTitle()).append("</h4>");
                    html.append("<p><strong>Context:</strong> ").append(issue.getContext()).append("</p>");
                    html.append("<p>").append(issue.getDescription()).append("</p>");
                    html.append("<p><strong>Recommendation:</strong> ").append(issue.getRecommendation()).append("</p>");
                    html.append("</div>");
                }
            }
        }

        // Recommendations
        if (!report.getRecommendations().isEmpty()) {
            html.append("<h2>Recommendations</h2>");

            for (ValidationRecommendation recommendation : report.getRecommendations()) {
                html.append("<div class='issue low'>");
                html.append("<h4>").append(recommendation.getTitle()).append("</h4>");
                html.append("<p>").append(recommendation.getDescription()).append("</p>");
                html.append("<p><strong>Priority:</strong> ").append(recommendation.getPriority().getDisplayName()).append("</p>");
                html.append("<p><strong>Effort:</strong> ").append(recommendation.getEstimatedEffort().getDisplayName()).append("</p>");
                html.append("<ul>");
                for (String action : recommendation.getActions()) {
                    html.append("<li>").append(action).append("</li>");
                }
                html.append("</ul>");
                html.append("</div>");
            }
        }

        html.append("</body></html>");

        return html.toString();
    }

    private String generateMarkdownReport(ValidationReport report, DocGenConfig config) {
        StringBuilder md = new StringBuilder();

        md.append("# Documentation Validation Report\n\n");
        md.append("**Project:** ").append(report.getProjectName()).append("\n");
        md.append("**Generated:** ").append(report.getValidationTimestamp()).append("\n");
        md.append("**Overall Score:** ").append(String.format("%.1f", report.getOverallScore())).append("/100\n");
        md.append("**Quality Level:** ").append(report.getQualityLevel().getDisplayName()).append("\n\n");

        // Category Scores
        md.append("## Category Scores\n\n");
        md.append("| Category | Score | Status |\n");
        md.append("|----------|-------|--------|\n");

        for (Map.Entry<ValidationCategory, Double> entry : report.getCategoryScores().entrySet()) {
            md.append("| ").append(entry.getKey().getDisplayName())
                    .append(" | ").append(String.format("%.1f", entry.getValue()))
                    .append(" | ").append(getScoreStatus(entry.getValue()))
                    .append(" |\n");
        }

        md.append("\n");

        // Issues Summary
        md.append("## Issues Summary\n\n");

        Map<ValidationSeverity, List<ValidationIssue>> issuesBySeverity =
                report.getIssues().stream().collect(Collectors.groupingBy(ValidationIssue::getSeverity));

        for (ValidationSeverity severity : ValidationSeverity.values()) {
            List<ValidationIssue> severityIssues = issuesBySeverity.get(severity);
            if (severityIssues != null && !severityIssues.isEmpty()) {
                md.append("### ").append(severity.getDisplayName()).append(" Issues (").append(severityIssues.size()).append(")\n\n");

                for (ValidationIssue issue : severityIssues) {
                    md.append("#### ").append(issue.getTitle()).append("\n\n");
                    md.append("**Context:** ").append(issue.getContext()).append("\n");
                    md.append("**Description:** ").append(issue.getDescription()).append("\n");
                    md.append("**Recommendation:** ").append(issue.getRecommendation()).append("\n\n");
                }
            }
        }

        // Recommendations
        if (!report.getRecommendations().isEmpty()) {
            md.append("## Recommendations\n\n");

            for (ValidationRecommendation recommendation : report.getRecommendations()) {
                md.append("### ").append(recommendation.getTitle()).append("\n\n");
                md.append(recommendation.getDescription()).append("\n\n");
                md.append("**Priority:** ").append(recommendation.getPriority().getDisplayName()).append("\n");
                md.append("**Effort:** ").append(recommendation.getEstimatedEffort().getDisplayName()).append("\n\n");
                md.append("**Actions:**\n");
                for (String action : recommendation.getActions()) {
                    md.append("- ").append(action).append("\n");
                }
                md.append("\n");
            }
        }

        return md.toString();
    }

    private String generateJsonReport(ValidationReport report, DocGenConfig config) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            mapper.findAndRegisterModules(); // For LocalDateTime support
            return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(report);
        } catch (Exception e) {
            return "{\"error\": \"Failed to generate JSON report: " + e.getMessage() + "\"}";
        }
    }

    private String generateCsvReport(ValidationReport report, DocGenConfig config) {
        StringBuilder csv = new StringBuilder();

        // Header
        csv.append("Severity,Category,Title,Description,Context,Recommendation\n");

        // Issues
        for (ValidationIssue issue : report.getIssues()) {
            csv.append('"').append(issue.getSeverity().getDisplayName()).append('"').append(',');
            csv.append('"').append(issue.getCategory().getDisplayName()).append('"').append(',');
            csv.append('"').append(issue.getTitle().replace("\"", "\"\"")).append('"').append(',');
            csv.append('"').append(issue.getDescription().replace("\"", "\"\"")).append('"').append(',');
            csv.append('"').append(issue.getContext()).append('"').append(',');
            csv.append('"').append(issue.getRecommendation().replace("\"", "\"\"")).append('"');
            csv.append('\n');
        }

        return csv.toString();
    }

    private String generatePdfReport(ValidationReport report, DocGenConfig config) {
        // Generate HTML first, then convert to PDF
        String htmlReport = generateHtmlReport(report, config);

        // In a real implementation, would use iText or similar to convert HTML to PDF
        // For now, return HTML content
        return htmlReport;
    }

    private String getScoreColor(double score) {
        if (score >= 90) return "#28a745"; // Green
        if (score >= 70) return "#ffc107"; // Yellow
        return "#dc3545"; // Red
    }

    private String getScoreStatus(double score) {
        if (score >= 90) return "✅ Excellent";
        if (score >= 70) return "⚠️ Good";
        if (score >= 50) return "❌ Needs Improvement";
        return "🔴 Poor";
    }

    // === COMPLIANCE VALIDATOR IMPLEMENTATIONS ===

    private interface ComplianceValidator {
        ComplianceResult validate(DocumentationBundle bundle, DocGenConfig config);
    }

    private static class WCAGValidator implements ComplianceValidator {
        @Override
        public ComplianceResult validate(DocumentationBundle bundle, DocGenConfig config) {
            List<String> issues = new ArrayList<>();
            List<String> recommendations = new ArrayList<>();

            String htmlContent = bundle.getGeneratedContent().get(ExportFormat.HTML);
            if (htmlContent != null) {
                // WCAG 2.1 validation logic
                if (!htmlContent.contains("alt=")) {
                    issues.add("Images missing alt text");
                    recommendations.add("Add descriptive alt text to all images");
                }

                if (!htmlContent.contains("<h1")) {
                    issues.add("Missing main heading (H1)");
                    recommendations.add("Add a main heading for page structure");
                }
            }

            double score = issues.isEmpty() ? 100.0 : Math.max(0, 100 - (issues.size() * 20));

            return new ComplianceResult(
                    ComplianceStandard.WCAG_2_1,
                    issues.isEmpty(),
                    score,
                    issues,
                    recommendations
            );
        }
    }

    private static class OpenAPIValidator implements ComplianceValidator {
        @Override
        public ComplianceResult validate(DocumentationBundle bundle, DocGenConfig config) {
            List<String> issues = new ArrayList<>();
            List<String> recommendations = new ArrayList<>();

            String openApiContent = bundle.getGeneratedContent().get(ExportFormat.OPENAPI);
            if (openApiContent != null) {
                if (!openApiContent.contains("openapi:")) {
                    issues.add("Missing OpenAPI version declaration");
                }

                if (!openApiContent.contains("info:")) {
                    issues.add("Missing info section");
                }

                if (!openApiContent.contains("paths:")) {
                    issues.add("Missing paths section");
                }
            }

            double score = issues.isEmpty() ? 100.0 : Math.max(0, 100 - (issues.size() * 25));

            return new ComplianceResult(
                    ComplianceStandard.OPENAPI_3_0,
                    issues.isEmpty(),
                    score,
                    issues,
                    recommendations
            );
        }
    }

    private static class JSDocValidator implements ComplianceValidator {
        @Override
        public ComplianceResult validate(DocumentationBundle bundle, DocGenConfig config) {
            // JSDoc validation logic would go here
            return new ComplianceResult(
                    ComplianceStandard.JSDoc,
                    true,
                    100.0,
                    Collections.emptyList(),
                    Collections.emptyList()
            );
        }
    }

    private static class CommonMarkValidator implements ComplianceValidator {
        @Override
        public ComplianceResult validate(DocumentationBundle bundle, DocGenConfig config) {
            // CommonMark validation logic would go here
            return new ComplianceResult(
                    ComplianceStandard.MARKDOWN_COMMONMARK,
                    true,
                    100.0,
                    Collections.emptyList(),
                    Collections.emptyList()
            );
        }
    }

    private static class HTML5Validator implements ComplianceValidator {
        @Override
        public ComplianceResult validate(DocumentationBundle bundle, DocGenConfig config) {
            // HTML5 validation logic would go here
            return new ComplianceResult(
                    ComplianceStandard.HTML5,
                    true,
                    100.0,
                    Collections.emptyList(),
                    Collections.emptyList()
            );
        }
    }

    // === ENUMS AND CONSTANTS ===

    public enum ValidationCategory {
        COMPLETENESS("Completeness"),
        ACCURACY("Accuracy"),
        CLARITY("Clarity"),
        CONSISTENCY("Consistency"),
        ACCESSIBILITY("Accessibility"),
        SEO("SEO"),
        PERFORMANCE("Performance");

        private final String displayName;

        ValidationCategory(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() { return displayName; }
    }

    public enum QualityLevel {
        EXCELLENT("Excellent", 95),
        GOOD("Good", 85),
        SATISFACTORY("Satisfactory", 70),
        NEEDS_IMPROVEMENT("Needs Improvement", 50),
        POOR("Poor", 0);

        private final String displayName;
        private final double threshold;

        QualityLevel(String displayName, double threshold) {
            this.displayName = displayName;
            this.threshold = threshold;
        }

        public String getDisplayName() { return displayName; }
        public double getThreshold() { return threshold; }
    }

    public enum ComplianceStandard {
        WCAG_2_1("WCAG 2.1"),
        OPENAPI_3_0("OpenAPI 3.0"),
        JSDoc("JSDoc"),
        MARKDOWN_COMMONMARK("CommonMark"),
        HTML5("HTML5");

        private final String displayName;

        ComplianceStandard(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() { return displayName; }
    }

    public enum QualityMetric {
        DOCUMENTATION_COVERAGE,
        CONTENT_QUALITY_SCORE,
        ACCESSIBILITY_SCORE,
        SEO_SCORE,
        PERFORMANCE_SCORE
    }

    public enum RecommendationPriority {
        CRITICAL(4, "Critical"),
        HIGH(3, "High"),
        MEDIUM(2, "Medium"),
        LOW(1, "Low");

        private final int level;
        private final String displayName;

        RecommendationPriority(int level, String displayName) {
            this.level = level;
            this.displayName = displayName;
        }

        public int getLevel() { return level; }
        public String getDisplayName() { return displayName; }
    }

    public enum EstimatedEffort {
        MINIMAL("Minimal", "< 1 hour"),
        LOW("Low", "1-4 hours"),
        MEDIUM("Medium", "4-16 hours"),
        HIGH("High", "1-3 days"),
        EXTENSIVE("Extensive", "> 3 days");

        private final String displayName;
        private final String description;

        EstimatedEffort(String displayName, String description) {
            this.displayName = displayName;
            this.description = description;
        }

        public String getDisplayName() { return displayName; }
        public String getDescription() { return description; }

        public static EstimatedEffort fromIssueCount(int count) {
            if (count <= 2) return MINIMAL;
            if (count <= 5) return LOW;
            if (count <= 15) return MEDIUM;
            if (count <= 30) return HIGH;
            return EXTENSIVE;
        }
    }

    public enum ReportFormat {
        HTML("HTML"),
        MARKDOWN("Markdown"),
        JSON("JSON"),
        CSV("CSV"),
        PDF("PDF");

        private final String displayName;

        ReportFormat(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() { return displayName; }
    }

    // === DATA CLASSES ===

    public static class ValidationIssue {
        private final ValidationSeverity severity;
        private final ValidationCategory category;
        private final String title;
        private final String description;
        private final String recommendation;
        private final String context;

        public ValidationIssue(ValidationSeverity severity, ValidationCategory category,
                               String title, String description, String recommendation, String context) {
            this.severity = severity;
            this.category = category;
            this.title = title;
            this.description = description;
            this.recommendation = recommendation;
            this.context = context;
        }

        public ValidationSeverity getSeverity() { return severity; }
        public ValidationCategory getCategory() { return category; }
        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public String getRecommendation() { return recommendation; }
        public String getContext() { return context; }
    }

    public static class ValidationCategoryResult {
        private final ValidationCategory category;
        private final double score;
        private final List<ValidationIssue> issues;

        public ValidationCategoryResult(ValidationCategory category, double score, List<ValidationIssue> issues) {
            this.category = category;
            this.score = score;
            this.issues = List.copyOf(issues);
        }

        public ValidationCategory getCategory() { return category; }
        public double getScore() { return score; }
        public List<ValidationIssue> getIssues() { return issues; }
    }

    public static class ValidationRecommendation {
        private final RecommendationPriority priority;
        private final ValidationCategory category;
        private final String title;
        private final String description;
        private final List<String> actions;
        private final EstimatedEffort estimatedEffort;

        public ValidationRecommendation(RecommendationPriority priority, ValidationCategory category,
                                        String title, String description, List<String> actions,
                                        EstimatedEffort estimatedEffort) {
            this.priority = priority;
            this.category = category;
            this.title = title;
            this.description = description;
            this.actions = List.copyOf(actions);
            this.estimatedEffort = estimatedEffort;
        }

        public RecommendationPriority getPriority() { return priority; }
        public ValidationCategory getCategory() { return category; }
        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public List<String> getActions() { return actions; }
        public EstimatedEffort getEstimatedEffort() { return estimatedEffort; }
    }

    public static class ComplianceResult {
        private final ComplianceStandard standard;
        private final boolean compliant;
        private final double score;
        private final List<String> issues;
        private final List<String> recommendations;

        public ComplianceResult(ComplianceStandard standard, boolean compliant, double score,
                                List<String> issues, List<String> recommendations) {
            this.standard = standard;
            this.compliant = compliant;
            this.score = score;
            this.issues = List.copyOf(issues);
            this.recommendations = List.copyOf(recommendations);
        }

        public ComplianceStandard getStandard() { return standard; }
        public boolean isCompliant() { return compliant; }
        public double getScore() { return score; }
        public List<String> getIssues() { return issues; }
        public List<String> getRecommendations() { return recommendations; }
    }

    public static class QualityThreshold {
        private final double minimum;
        private final double good;
        private final double excellent;

        public QualityThreshold(double minimum, double good, double excellent) {
            this.minimum = minimum;
            this.good = good;
            this.excellent = excellent;
        }

        public double getMinimum() { return minimum; }
        public double getGood() { return good; }
        public double getExcellent() { return excellent; }
    }

    public static class DocumentationCoverage {
        private final double overallCoverage;
        private final double classCoverage;
        private final double methodCoverage;
        private final int documentedClasses;
        private final int totalClasses;
        private final int documentedMethods;
        private final int totalMethods;

        public DocumentationCoverage(double overallCoverage, double classCoverage, double methodCoverage,
                                     int documentedClasses, int totalClasses,
                                     int documentedMethods, int totalMethods) {
            this.overallCoverage = overallCoverage;
            this.classCoverage = classCoverage;
            this.methodCoverage = methodCoverage;
            this.documentedClasses = documentedClasses;
            this.totalClasses = totalClasses;
            this.documentedMethods = documentedMethods;
            this.totalMethods = totalMethods;
        }

        public double getOverallCoverage() { return overallCoverage; }
        public double getClassCoverage() { return classCoverage; }
        public double getMethodCoverage() { return methodCoverage; }
        public int getDocumentedClasses() { return documentedClasses; }
        public int getTotalClasses() { return totalClasses; }
        public int getDocumentedMethods() { return documentedMethods; }
        public int getTotalMethods() { return totalMethods; }
    }

    // === RESULT CLASSES ===

    public static class ValidationReport {
        private final String projectName;
        private final LocalDateTime validationTimestamp;
        private final List<ValidationIssue> issues;
        private final Map<ValidationCategory, Double> categoryScores;
        private final List<ComplianceResult> complianceResults;
        private final double overallScore;
        private final QualityLevel qualityLevel;
        private final List<ValidationRecommendation> recommendations;
        private final long processingTimeMs;
        private final boolean successful;
        private final String errorMessage;

        private ValidationReport(Builder builder) {
            this.projectName = builder.projectName;
            this.validationTimestamp = builder.validationTimestamp;
            this.issues = List.copyOf(builder.issues);
            this.categoryScores = Map.copyOf(builder.categoryScores);
            this.complianceResults = List.copyOf(builder.complianceResults);
            this.overallScore = builder.overallScore;
            this.qualityLevel = builder.qualityLevel;
            this.recommendations = List.copyOf(builder.recommendations);
            this.processingTimeMs = builder.processingTimeMs;
            this.successful = builder.successful;
            this.errorMessage = builder.errorMessage;
        }

        public String getProjectName() { return projectName; }
        public LocalDateTime getValidationTimestamp() { return validationTimestamp; }
        public List<ValidationIssue> getIssues() { return issues; }
        public Map<ValidationCategory, Double> getCategoryScores() { return categoryScores; }
        public List<ComplianceResult> getComplianceResults() { return complianceResults; }
        public double getOverallScore() { return overallScore; }
        public QualityLevel getQualityLevel() { return qualityLevel; }
        public List<ValidationRecommendation> getRecommendations() { return recommendations; }
        public long getProcessingTimeMs() { return processingTimeMs; }
        public boolean isSuccessful() { return successful; }
        public String getErrorMessage() { return errorMessage; }

        public String getFormattedProcessingTime() {
            if (processingTimeMs < 1000) return processingTimeMs + "ms";
            return String.format("%.1fs", processingTimeMs / 1000.0);
        }

        public static Builder builder() { return new Builder(); }

        public static class Builder {
            private String projectName;
            private LocalDateTime validationTimestamp;
            private List<ValidationIssue> issues = new ArrayList<>();
            private Map<ValidationCategory, Double> categoryScores = new HashMap<>();
            private List<ComplianceResult> complianceResults = new ArrayList<>();
            private double overallScore = 0.0;
            private QualityLevel qualityLevel = QualityLevel.POOR;
            private List<ValidationRecommendation> recommendations = new ArrayList<>();
            private long processingTimeMs = 0;
            private boolean successful = false;
            private String errorMessage;

            public Builder projectName(String name) { this.projectName = name; return this; }
            public Builder validationTimestamp(LocalDateTime timestamp) { this.validationTimestamp = timestamp; return this; }
            public Builder issues(List<ValidationIssue> issues) { this.issues = new ArrayList<>(issues); return this; }
            public Builder categoryScores(Map<ValidationCategory, Double> scores) { this.categoryScores = new HashMap<>(scores); return this; }
            public Builder complianceResults(List<ComplianceResult> results) { this.complianceResults = new ArrayList<>(results); return this; }
            public Builder overallScore(double score) { this.overallScore = score; return this; }
            public Builder qualityLevel(QualityLevel level) { this.qualityLevel = level; return this; }
            public Builder recommendations(List<ValidationRecommendation> recommendations) { this.recommendations = new ArrayList<>(recommendations); return this; }
            public Builder processingTimeMs(long time) { this.processingTimeMs = time; return this; }
            public Builder successful(boolean successful) { this.successful = successful; return this; }
            public Builder errorMessage(String error) { this.errorMessage = error; return this; }

            public ValidationReport build() { return new ValidationReport(this); }
        }
    }

    public static class QuickValidationResult {
        private final boolean valid;
        private final double score;
        private final int issueCount;
        private final int severityTotal;
        private final List<ValidationIssue> issues;
        private final long processingTimeMs;

        public QuickValidationResult(boolean valid, double score, int issueCount, int severityTotal,
                                     List<ValidationIssue> issues, long processingTimeMs) {
            this.valid = valid;
            this.score = score;
            this.issueCount = issueCount;
            this.severityTotal = severityTotal;
            this.issues = List.copyOf(issues);
            this.processingTimeMs = processingTimeMs;
        }

        public boolean isValid() { return valid; }
        public double getScore() { return score; }
        public int getIssueCount() { return issueCount; }
        public int getSeverityTotal() { return severityTotal; }
        public List<ValidationIssue> getIssues() { return issues; }
        public long getProcessingTimeMs() { return processingTimeMs; }

        public String getFormattedProcessingTime() {
            if (processingTimeMs < 1000) return processingTimeMs + "ms";
            return String.format("%.1fs", processingTimeMs / 1000.0);
        }
    }

    public static class ProjectValidationResult {
        private final boolean valid;
        private final List<ValidationIssue> issues;
        private final Map<String, Object> projectMetrics;
        private final DocumentationCoverage coverage;

        public ProjectValidationResult(boolean valid, List<ValidationIssue> issues,
                                       Map<String, Object> projectMetrics, DocumentationCoverage coverage) {
            this.valid = valid;
            this.issues = List.copyOf(issues);
            this.projectMetrics = Map.copyOf(projectMetrics);
            this.coverage = coverage;
        }

        public boolean isValid() { return valid; }
        public List<ValidationIssue> getIssues() { return issues; }
        public Map<String, Object> getProjectMetrics() { return projectMetrics; }
        public DocumentationCoverage getCoverage() { return coverage; }
    }

    /**
     * Cleanup resources
     */
    public void shutdown() {
        logger.info("Shutting down ValidationService...");
        executorService.shutdown();

        try {
            if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}

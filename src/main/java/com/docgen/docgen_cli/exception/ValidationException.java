package com.docgen.docgen_cli.exception;



import com.docgen.docgen_cli.modals.ErrorCode;
import com.docgen.docgen_cli.modals.ErrorSeverity;
import com.docgen.docgen_cli.modals.ValidationRule;
import com.docgen.docgen_cli.modals.ValidationResult;
import com.docgen.docgen_cli.modals.ValidationContext;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Specialized exception for validation-related errors in DocGenCLI.
 * This exception provides detailed context about content quality issues,
 * validation rule failures, accessibility violations, security concerns,
 * and comprehensive quality control analysis.
 *
 * Features:
 * - Rule-specific validation error context and metadata
 * - Quality score calculation and analysis
 * - Accessibility compliance checking and reporting
 * - Security validation and vulnerability detection
 * - Content quality metrics and improvement suggestions
 * - Multi-format validation coordination
 * - Performance impact analysis of validation processes
 * - Customizable validation rule management
 * - Detailed violation categorization and prioritization
 * - Automated improvement recommendation generation
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public class ValidationException extends DocGenException {

    private static final long serialVersionUID = 1L;

    // === VALIDATION-SPECIFIC PROPERTIES ===

    private final ValidationContext validationContext;
    private final List<ValidationResult> validationResults;
    private final Map<ValidationRule, List<String>> ruleViolations;
    private final Map<String, Object> qualityMetrics;
    private final List<Path> validatedFiles;
    private final List<Path> failedFiles;
    private final Duration validationDuration;
    private final Double overallQualityScore;
    private final Map<String, Double> categoryScores;
    private final List<String> securityIssues;
    private final List<String> accessibilityIssues;
    private final Map<String, Integer> violationCounts;
    private final String validationProfile;
    private final Map<String, Object> customRuleData;

    // === CONSTRUCTORS ===

    /**
     * Basic constructor with validation context and message
     */
    public ValidationException(String message) {
        super(ErrorCode.VALIDATION_ERROR, message);
        this.validationContext = null;
        this.validationResults = new ArrayList<>();
        this.ruleViolations = new HashMap<>();
        this.qualityMetrics = new HashMap<>();
        this.validatedFiles = new ArrayList<>();
        this.failedFiles = new ArrayList<>();
        this.validationDuration = null;
        this.overallQualityScore = null;
        this.categoryScores = new HashMap<>();
        this.securityIssues = new ArrayList<>();
        this.accessibilityIssues = new ArrayList<>();
        this.violationCounts = new HashMap<>();
        this.validationProfile = "default";
        this.customRuleData = new HashMap<>();
        initializeValidationContext();
    }

    /**
     * Constructor with message and cause
     */
    public ValidationException(String message, Throwable cause) {
        super(ErrorCode.VALIDATION_ERROR, message, cause);
        this.validationContext = null;
        this.validationResults = new ArrayList<>();
        this.ruleViolations = new HashMap<>();
        this.qualityMetrics = new HashMap<>();
        this.validatedFiles = new ArrayList<>();
        this.failedFiles = new ArrayList<>();
        this.validationDuration = null;
        this.overallQualityScore = null;
        this.categoryScores = new HashMap<>();
        this.securityIssues = new ArrayList<>();
        this.accessibilityIssues = new ArrayList<>();
        this.violationCounts = new HashMap<>();
        this.validationProfile = "default";
        this.customRuleData = new HashMap<>();
        initializeValidationContext();
    }

    /**
     * Comprehensive constructor with all validation details
     */
    public ValidationException(ErrorCode errorCode, ErrorSeverity severity,
                               String message, Throwable cause,
                               ValidationContext validationContext,
                               List<ValidationResult> validationResults,
                               Map<ValidationRule, List<String>> ruleViolations,
                               Map<String, Object> qualityMetrics,
                               Duration validationDuration, Double overallQualityScore,
                               String validationProfile) {
        super(errorCode, severity, "ValidationService", message, cause,
                createValidationContext(validationContext, validationResults, qualityMetrics),
                createValidationSuggestions(errorCode, ruleViolations, overallQualityScore));

        this.validationContext = validationContext;
        this.validationResults = validationResults != null ? new ArrayList<>(validationResults) : new ArrayList<>();
        this.ruleViolations = ruleViolations != null ? new HashMap<>(ruleViolations) : new HashMap<>();
        this.qualityMetrics = qualityMetrics != null ? new HashMap<>(qualityMetrics) : new HashMap<>();
        this.validatedFiles = new ArrayList<>();
        this.failedFiles = new ArrayList<>();
        this.validationDuration = validationDuration;
        this.overallQualityScore = overallQualityScore;
        this.categoryScores = new HashMap<>();
        this.securityIssues = new ArrayList<>();
        this.accessibilityIssues = new ArrayList<>();
        this.violationCounts = new HashMap<>();
        this.validationProfile = validationProfile != null ? validationProfile : "default";
        this.customRuleData = new HashMap<>();

        initializeValidationContext();
        calculateCategoryScores();
        categorizeIssues();
        calculateViolationCounts();
    }

    // === BUILDER PATTERN ===

    public static class Builder {
        private ErrorCode errorCode = ErrorCode.VALIDATION_ERROR;
        private ErrorSeverity severity;
        private String message;
        private Throwable cause;
        private ValidationContext validationContext;
        private List<ValidationResult> validationResults = new ArrayList<>();
        private Map<ValidationRule, List<String>> ruleViolations = new HashMap<>();
        private Map<String, Object> qualityMetrics = new HashMap<>();
        private List<Path> validatedFiles = new ArrayList<>();
        private List<Path> failedFiles = new ArrayList<>();
        private Duration validationDuration;
        private Double overallQualityScore;
        private Map<String, Double> categoryScores = new HashMap<>();
        private List<String> securityIssues = new ArrayList<>();
        private List<String> accessibilityIssues = new ArrayList<>();
        private String validationProfile;
        private Map<String, Object> customRuleData = new HashMap<>();

        public Builder() {}

        public Builder errorCode(ErrorCode errorCode) {
            this.errorCode = errorCode;
            return this;
        }

        public Builder severity(ErrorSeverity severity) {
            this.severity = severity;
            return this;
        }

        public Builder message(String message) {
            this.message = message;
            return this;
        }

        public Builder cause(Throwable cause) {
            this.cause = cause;
            return this;
        }

        public Builder validationContext(ValidationContext validationContext) {
            this.validationContext = validationContext;
            return this;
        }

        public Builder validationResult(ValidationResult result) {
            this.validationResults.add(result);
            return this;
        }

        public Builder validationResults(List<ValidationResult> results) {
            if (results != null) {
                this.validationResults.addAll(results);
            }
            return this;
        }

        public Builder ruleViolation(ValidationRule rule, String violation) {
            this.ruleViolations.computeIfAbsent(rule, k -> new ArrayList<>()).add(violation);
            return this;
        }

        public Builder ruleViolations(ValidationRule rule, List<String> violations) {
            if (violations != null) {
                this.ruleViolations.computeIfAbsent(rule, k -> new ArrayList<>()).addAll(violations);
            }
            return this;
        }

        public Builder qualityMetric(String key, Object value) {
            this.qualityMetrics.put(key, value);
            return this;
        }

        public Builder qualityMetrics(Map<String, Object> metrics) {
            if (metrics != null) {
                this.qualityMetrics.putAll(metrics);
            }
            return this;
        }

        public Builder validatedFile(Path filePath) {
            this.validatedFiles.add(filePath);
            return this;
        }

        public Builder validatedFiles(List<Path> files) {
            if (files != null) {
                this.validatedFiles.addAll(files);
            }
            return this;
        }

        public Builder failedFile(Path filePath) {
            this.failedFiles.add(filePath);
            return this;
        }

        public Builder failedFiles(List<Path> files) {
            if (files != null) {
                this.failedFiles.addAll(files);
            }
            return this;
        }

        public Builder validationDuration(Duration duration) {
            this.validationDuration = duration;
            return this;
        }

        public Builder overallQualityScore(Double score) {
            this.overallQualityScore = score;
            return this;
        }

        public Builder categoryScore(String category, Double score) {
            this.categoryScores.put(category, score);
            return this;
        }

        public Builder categoryScores(Map<String, Double> scores) {
            if (scores != null) {
                this.categoryScores.putAll(scores);
            }
            return this;
        }

        public Builder securityIssue(String issue) {
            this.securityIssues.add(issue);
            return this;
        }

        public Builder securityIssues(List<String> issues) {
            if (issues != null) {
                this.securityIssues.addAll(issues);
            }
            return this;
        }

        public Builder accessibilityIssue(String issue) {
            this.accessibilityIssues.add(issue);
            return this;
        }

        public Builder accessibilityIssues(List<String> issues) {
            if (issues != null) {
                this.accessibilityIssues.addAll(issues);
            }
            return this;
        }

        public Builder validationProfile(String profile) {
            this.validationProfile = profile;
            return this;
        }

        public Builder customRuleData(String key, Object value) {
            this.customRuleData.put(key, value);
            return this;
        }

        public Builder customRuleData(Map<String, Object> data) {
            if (data != null) {
                this.customRuleData.putAll(data);
            }
            return this;
        }

        public ValidationException build() {
            ValidationException exception = new ValidationException(errorCode, severity, message, cause,
                    validationContext, validationResults, ruleViolations,
                    qualityMetrics, validationDuration, overallQualityScore,
                    validationProfile);

            exception.validatedFiles.addAll(this.validatedFiles);
            exception.failedFiles.addAll(this.failedFiles);
            exception.categoryScores.putAll(this.categoryScores);
            exception.securityIssues.addAll(this.securityIssues);
            exception.accessibilityIssues.addAll(this.accessibilityIssues);
            exception.customRuleData.putAll(this.customRuleData);

            return exception;
        }
    }

    // === FACTORY METHODS ===

    /**
     * Create exception for quality threshold not met
     */
    public static ValidationException qualityThresholdNotMet(double actualScore, double requiredScore,
                                                             String validationProfile) {
        return new Builder()
                .errorCode(ErrorCode.QUALITY_THRESHOLD_NOT_MET)
                .severity(actualScore < 0.5 ? ErrorSeverity.HIGH : ErrorSeverity.MEDIUM)
                .message(String.format("Quality score %.2f falls below required threshold %.2f",
                        actualScore, requiredScore))
                .overallQualityScore(actualScore)
                .validationProfile(validationProfile)
                .qualityMetric("requiredScore", requiredScore)
                .qualityMetric("actualScore", actualScore)
                .qualityMetric("scoreDifference", requiredScore - actualScore)
                .build()
                .withValidationSuggestions(Arrays.asList(
                        "Review and improve content quality issues",
                        "Address high-priority validation violations",
                        "Consider adjusting quality threshold if too strict",
                        "Focus on critical quality categories first",
                        "Run validation with detailed reporting to identify specific issues"
                ));
    }

    /**
     * Create exception for accessibility violations
     */
    public static ValidationException accessibilityViolations(List<String> violations,
                                                              String accessibilityStandard) {
        int violationCount = violations.size();
        String message = String.format("%d accessibility violation%s found (%s compliance)",
                violationCount, violationCount == 1 ? "" : "s", accessibilityStandard);

        return new Builder()
                .errorCode(ErrorCode.ACCESSIBILITY_VIOLATION)
                .severity(violationCount > 10 ? ErrorSeverity.HIGH : ErrorSeverity.MEDIUM)
                .message(message)
                .accessibilityIssues(violations)
                .qualityMetric("accessibilityStandard", accessibilityStandard)
                .qualityMetric("violationCount", violationCount)
                .customRuleData("standard", accessibilityStandard)
                .build()
                .withValidationSuggestions(Arrays.asList(
                        "Add missing alt text for images",
                        "Improve color contrast ratios to meet " + accessibilityStandard + " standards",
                        "Ensure proper heading hierarchy (h1, h2, h3, etc.)",
                        "Add ARIA labels for complex UI elements",
                        "Test with screen reader software",
                        "Review keyboard navigation accessibility"
                ));
    }

    /**
     * Create exception for security validation failures
     */
    public static ValidationException securityValidationFailure(List<String> securityIssues,
                                                                String securityProfile) {
        int issueCount = securityIssues.size();
        String message = String.format("%d security issue%s detected with %s profile",
                issueCount, issueCount == 1 ? "" : "s", securityProfile);

        return new Builder()
                .errorCode(ErrorCode.SECURITY_VALIDATION_FAILED)
                .severity(ErrorSeverity.HIGH)
                .message(message)
                .securityIssues(securityIssues)
                .validationProfile(securityProfile)
                .qualityMetric("securityIssueCount", issueCount)
                .customRuleData("securityProfile", securityProfile)
                .build()
                .withValidationSuggestions(Arrays.asList(
                        "Remove or sanitize potential XSS vulnerabilities",
                        "Eliminate hardcoded sensitive information",
                        "Review and secure external link protocols",
                        "Validate input sanitization and encoding",
                        "Check for information disclosure risks",
                        "Ensure proper authentication and authorization patterns"
                ));
    }

    /**
     * Create exception for content validation failures
     */
    public static ValidationException contentValidationFailure(Map<ValidationRule, List<String>> ruleViolations,
                                                               Duration validationDuration) {
        int totalViolations = ruleViolations.values().stream()
                .mapToInt(List::size)
                .sum();

        String message = String.format("Content validation failed with %d violation%s across %d rule%s",
                totalViolations, totalViolations == 1 ? "" : "s",
                ruleViolations.size(), ruleViolations.size() == 1 ? "" : "s");

        Builder builder = new Builder()
                .errorCode(ErrorCode.CONTENT_VALIDATION_FAILED)
                .severity(totalViolations > 50 ? ErrorSeverity.HIGH : ErrorSeverity.MEDIUM)
                .message(message)
                .validationDuration(validationDuration)
                .qualityMetric("totalViolations", totalViolations)
                .qualityMetric("failedRuleCount", ruleViolations.size());

        // Add rule violations
        ruleViolations.forEach(builder::ruleViolations);

        return builder.build()
                .withValidationSuggestions(Arrays.asList(
                        "Review content for grammar and spelling errors",
                        "Ensure proper formatting and structure",
                        "Verify completeness of required sections",
                        "Check for consistent terminology and style",
                        "Validate technical accuracy of content",
                        "Review and update outdated information"
                ));
    }

    /**
     * Create exception for validation performance issues
     */
    public static ValidationException validationPerformanceIssue(Duration actualDuration,
                                                                 Duration expectedDuration,
                                                                 int processedFiles) {
        return new Builder()
                .errorCode(ErrorCode.VALIDATION_ERROR)
                .severity(ErrorSeverity.LOW)
                .message(String.format("Validation took %d seconds, expected %d seconds for %d files",
                        actualDuration.toSeconds(), expectedDuration.toSeconds(), processedFiles))
                .validationDuration(actualDuration)
                .qualityMetric("expectedDurationSeconds", expectedDuration.toSeconds())
                .qualityMetric("actualDurationSeconds", actualDuration.toSeconds())
                .qualityMetric("processedFiles", processedFiles)
                .qualityMetric("performanceRatio", (double) actualDuration.toMillis() / expectedDuration.toMillis())
                .build()
                .withValidationSuggestions(Arrays.asList(
                        "Enable parallel validation processing",
                        "Optimize validation rules for better performance",
                        "Consider increasing validation timeout limits",
                        "Review system resources during validation",
                        "Cache validation results for repeated content",
                        "Split large validation tasks into smaller chunks"
                ));
    }

    // === GETTERS ===

    public ValidationContext getValidationContext() { return validationContext; }

    public List<ValidationResult> getValidationResults() { return Collections.unmodifiableList(validationResults); }

    public Map<ValidationRule, List<String>> getRuleViolations() { return Collections.unmodifiableMap(ruleViolations); }

    public Map<String, Object> getQualityMetrics() { return Collections.unmodifiableMap(qualityMetrics); }

    public List<Path> getValidatedFiles() { return Collections.unmodifiableList(validatedFiles); }

    public List<Path> getFailedFiles() { return Collections.unmodifiableList(failedFiles); }

    public Duration getValidationDuration() { return validationDuration; }

    public Double getOverallQualityScore() { return overallQualityScore; }

    public Map<String, Double> getCategoryScores() { return Collections.unmodifiableMap(categoryScores); }

    public List<String> getSecurityIssues() { return Collections.unmodifiableList(securityIssues); }

    public List<String> getAccessibilityIssues() { return Collections.unmodifiableList(accessibilityIssues); }

    public Map<String, Integer> getViolationCounts() { return Collections.unmodifiableMap(violationCounts); }

    public String getValidationProfile() { return validationProfile; }

    public Map<String, Object> getCustomRuleData() { return Collections.unmodifiableMap(customRuleData); }

    // === UTILITY METHODS ===

    /**
     * Add validation-specific recovery suggestions
     */
    public ValidationException withValidationSuggestions(List<String> suggestions) {
        suggestions.forEach(this::withSuggestion);
        return this;
    }

    /**
     * Add quality metric
     */
    public ValidationException withQualityMetric(String key, Object value) {
        this.qualityMetrics.put(key, value);
        this.withContext(key, value);
        return this;
    }

    /**
     * Add validation result
     */
    public ValidationException withValidationResult(ValidationResult result) {
        this.validationResults.add(result);
        return this;
    }

    /**
     * Add rule violation
     */
    public ValidationException withRuleViolation(ValidationRule rule, String violation) {
        this.ruleViolations.computeIfAbsent(rule, k -> new ArrayList<>()).add(violation);
        return this;
    }

    /**
     * Add security issue
     */
    public ValidationException withSecurityIssue(String issue) {
        this.securityIssues.add(issue);
        return this;
    }

    /**
     * Add accessibility issue
     */
    public ValidationException withAccessibilityIssue(String issue) {
        this.accessibilityIssues.add(issue);
        return this;
    }

    /**
     * Check if exception is related to quality thresholds
     */
    public boolean isQualityThresholdError() {
        return getErrorCode() == ErrorCode.QUALITY_THRESHOLD_NOT_MET ||
                (overallQualityScore != null && overallQualityScore < 0.7);
    }

    /**
     * Check if exception is related to accessibility
     */
    public boolean isAccessibilityError() {
        return getErrorCode() == ErrorCode.ACCESSIBILITY_VIOLATION ||
                !accessibilityIssues.isEmpty();
    }

    /**
     * Check if exception is related to security
     */
    public boolean isSecurityError() {
        return getErrorCode() == ErrorCode.SECURITY_VALIDATION_FAILED ||
                !securityIssues.isEmpty();
    }

    /**
     * Check if exception is related to content validation
     */
    public boolean isContentError() {
        return getErrorCode() == ErrorCode.CONTENT_VALIDATION_FAILED ||
                !ruleViolations.isEmpty();
    }

    /**
     * Check if validation is recoverable
     */
    public boolean isValidationRecoverable() {
        return getSeverity() != ErrorSeverity.CRITICAL &&
                (overallQualityScore == null || overallQualityScore > 0.3);
    }

    /**
     * Get total violation count across all rules
     */
    public int getTotalViolationCount() {
        return ruleViolations.values().stream()
                .mapToInt(List::size)
                .sum();
    }

    /**
     * Get validation success rate (percentage)
     */
    public double getValidationSuccessRate() {
        int total = validatedFiles.size() + failedFiles.size();
        if (total == 0) return 100.0;
        return (double) validatedFiles.size() / total * 100.0;
    }

    /**
     * Get most violated rules
     */
    public List<ValidationRule> getMostViolatedRules(int limit) {
        return ruleViolations.entrySet().stream()
                .sorted((e1, e2) -> Integer.compare(e2.getValue().size(), e1.getValue().size()))
                .limit(limit)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    /**
     * Get validation performance summary
     */
    public String getValidationPerformanceSummary() {
        StringBuilder summary = new StringBuilder();

        summary.append("Validation Performance Summary:\n");
        summary.append("==============================\n");
        summary.append("Profile: ").append(validationProfile).append("\n");
        summary.append("Overall Quality Score: ");
        if (overallQualityScore != null) {
            summary.append(String.format("%.2f", overallQualityScore));
        } else {
            summary.append("N/A");
        }
        summary.append("\n");

        if (validationDuration != null) {
            summary.append("Validation Duration: ").append(validationDuration.toMillis()).append("ms\n");
        }

        summary.append("Success Rate: ").append(String.format("%.1f%%", getValidationSuccessRate())).append("\n");
        summary.append("Total Violations: ").append(getTotalViolationCount()).append("\n");
        summary.append("Failed Rules: ").append(ruleViolations.size()).append("\n");
        summary.append("Security Issues: ").append(securityIssues.size()).append("\n");
        summary.append("Accessibility Issues: ").append(accessibilityIssues.size()).append("\n");

        return summary.toString();
    }

    /**
     * Get detailed validation analysis
     */
    public String getValidationAnalysis() {
        StringBuilder analysis = new StringBuilder();

        analysis.append("Validation Analysis Report:\n");
        analysis.append("==========================\n");
        analysis.append("Validation Profile: ").append(validationProfile).append("\n");
        analysis.append("Error Type: ").append(getErrorCode().getDisplayName()).append("\n");
        analysis.append("Severity: ").append(getSeverity().getFormattedDisplay()).append("\n");

        // Quality scores breakdown
        if (overallQualityScore != null) {
            analysis.append("\nQuality Assessment:\n");
            analysis.append("  Overall Score: ").append(String.format("%.2f", overallQualityScore)).append("\n");

            if (!categoryScores.isEmpty()) {
                analysis.append("  Category Scores:\n");
                categoryScores.forEach((category, score) ->
                        analysis.append("    ").append(category).append(": ").append(String.format("%.2f", score)).append("\n"));
            }
        }

        // Rule violation details
        if (!ruleViolations.isEmpty()) {
            analysis.append("\nRule Violations:\n");
            ruleViolations.forEach((rule, violations) -> {
                analysis.append("  ").append(rule.getName()).append(" (").append(violations.size()).append(" violations):\n");
                violations.stream().limit(3).forEach(violation ->
                        analysis.append("    • ").append(violation).append("\n"));
                if (violations.size() > 3) {
                    analysis.append("    ... and ").append(violations.size() - 3).append(" more\n");
                }
            });
        }

        // Security issues
        if (!securityIssues.isEmpty()) {
            analysis.append("\nSecurity Issues:\n");
            securityIssues.forEach(issue ->
                    analysis.append("  • ").append(issue).append("\n"));
        }

        // Accessibility issues
        if (!accessibilityIssues.isEmpty()) {
            analysis.append("\nAccessibility Issues:\n");
            accessibilityIssues.forEach(issue ->
                    analysis.append("  • ").append(issue).append("\n"));
        }

        return analysis.toString();
    }

    /**
     * Get validation diagnostics for monitoring and debugging
     */
    public Map<String, Object> getValidationDiagnostics() {
        Map<String, Object> diagnostics = new HashMap<>(toJson());

        diagnostics.put("validationProfile", validationProfile);
        diagnostics.put("validationDurationMs", validationDuration != null ? validationDuration.toMillis() : null);
        diagnostics.put("overallQualityScore", overallQualityScore);
        diagnostics.put("categoryScores", categoryScores);
        diagnostics.put("totalViolationCount", getTotalViolationCount());
        diagnostics.put("failedRuleCount", ruleViolations.size());
        diagnostics.put("validatedFileCount", validatedFiles.size());
        diagnostics.put("failedFileCount", failedFiles.size());
        diagnostics.put("validationSuccessRate", getValidationSuccessRate());
        diagnostics.put("securityIssueCount", securityIssues.size());
        diagnostics.put("accessibilityIssueCount", accessibilityIssues.size());
        diagnostics.put("qualityMetrics", qualityMetrics);
        diagnostics.put("violationCounts", violationCounts);
        diagnostics.put("customRuleData", customRuleData);

        // Add error classification
        diagnostics.put("isQualityThresholdError", isQualityThresholdError());
        diagnostics.put("isAccessibilityError", isAccessibilityError());
        diagnostics.put("isSecurityError", isSecurityError());
        diagnostics.put("isContentError", isContentError());
        diagnostics.put("isValidationRecoverable", isValidationRecoverable());

        // Add file lists (as strings for JSON serialization)
        diagnostics.put("validatedFiles", validatedFiles.stream()
                .map(Path::toString)
                .collect(Collectors.toList()));
        diagnostics.put("failedFiles", failedFiles.stream()
                .map(Path::toString)
                .collect(Collectors.toList()));

        // Add rule violation summary
        Map<String, Integer> ruleViolationSummary = new HashMap<>();
        ruleViolations.forEach((rule, violations) ->
                ruleViolationSummary.put(rule.getName(), violations.size()));
        diagnostics.put("ruleViolationSummary", ruleViolationSummary);

        return diagnostics;
    }

    // === PRIVATE HELPER METHODS ===

    private void initializeValidationContext() {
        withContext("validationProfile", validationProfile);
        withContext("totalViolationCount", getTotalViolationCount());
        withContext("validatedFileCount", validatedFiles.size());
        withContext("failedFileCount", failedFiles.size());
        withContext("securityIssueCount", securityIssues.size());
        withContext("accessibilityIssueCount", accessibilityIssues.size());
        if (overallQualityScore != null) {
            withContext("overallQualityScore", overallQualityScore);
        }
    }

    private void calculateCategoryScores() {
        if (!validationResults.isEmpty()) {
            Map<String, List<Double>> categoryScoreGroups = new HashMap<>();

            validationResults.forEach(result -> {
                String category = result.getCategory();
                double score = result.getScore();
                categoryScoreGroups.computeIfAbsent(category, k -> new ArrayList<>()).add(score);
            });

            categoryScoreGroups.forEach((category, scores) -> {
                double averageScore = scores.stream()
                        .mapToDouble(Double::doubleValue)
                        .average()
                        .orElse(0.0);
                categoryScores.put(category, averageScore);
            });
        }
    }

    private void categorizeIssues() {
        // Categorize rule violations into security and accessibility issues
        ruleViolations.forEach((rule, violations) -> {
            String ruleName = rule.getName().toLowerCase();

            if (ruleName.contains("security") || ruleName.contains("xss") ||
                    ruleName.contains("injection") || ruleName.contains("sensitive")) {
                violations.forEach(violation -> {
                    if (!securityIssues.contains(violation)) {
                        securityIssues.add(violation);
                    }
                });
            }

            if (ruleName.contains("accessibility") || ruleName.contains("wcag") ||
                    ruleName.contains("alt") || ruleName.contains("contrast") ||
                    ruleName.contains("aria")) {
                violations.forEach(violation -> {
                    if (!accessibilityIssues.contains(violation)) {
                        accessibilityIssues.add(violation);
                    }
                });
            }
        });
    }

    private void calculateViolationCounts() {
        ruleViolations.forEach((rule, violations) ->
                violationCounts.put(rule.getName(), violations.size()));
    }

    private static Map<String, Object> createValidationContext(ValidationContext validationContext,
                                                               List<ValidationResult> validationResults,
                                                               Map<String, Object> qualityMetrics) {
        Map<String, Object> context = new HashMap<>();

        if (validationContext != null) {
            context.put("validationType", validationContext.getValidationType());
            context.put("targetFormat", validationContext.getTargetFormat());
        }
        if (validationResults != null) {
            context.put("validationResultCount", validationResults.size());
        }
        if (qualityMetrics != null) {
            context.putAll(qualityMetrics);
        }

        return context;
    }

    private static List<String> createValidationSuggestions(ErrorCode errorCode,
                                                            Map<ValidationRule, List<String>> ruleViolations,
                                                            Double overallQualityScore) {
        List<String> suggestions = new ArrayList<>();

        switch (errorCode) {
            case QUALITY_THRESHOLD_NOT_MET -> {
                suggestions.add("Review and improve content quality issues");
                suggestions.add("Address high-priority validation violations");
                suggestions.add("Focus on critical quality categories first");
            }
            case ACCESSIBILITY_VIOLATION -> {
                suggestions.add("Add missing alt text for images");
                suggestions.add("Improve color contrast ratios");
                suggestions.add("Ensure proper heading hierarchy");
            }
            case SECURITY_VALIDATION_FAILED -> {
                suggestions.add("Remove or sanitize potential security vulnerabilities");
                suggestions.add("Eliminate hardcoded sensitive information");
                suggestions.add("Review external link protocols");
            }
            case CONTENT_VALIDATION_FAILED -> {
                suggestions.add("Review content for grammar and spelling errors");
                suggestions.add("Ensure proper formatting and structure");
                suggestions.add("Verify completeness of required sections");
            }
            default -> {
                suggestions.add("Review validation configuration and rules");
                suggestions.add("Check content quality and completeness");
                suggestions.add("Consider adjusting validation thresholds");
            }
        }

        // Add score-specific suggestions
        if (overallQualityScore != null) {
            if (overallQualityScore < 0.3) {
                suggestions.add("Content requires major improvements before publication");
            } else if (overallQualityScore < 0.7) {
                suggestions.add("Content needs moderate improvements to meet standards");
            }
        }

        // Add rule-specific suggestions
        if (ruleViolations != null && !ruleViolations.isEmpty()) {
            suggestions.add("Focus on the most violated rules first for maximum impact");
        }

        return suggestions;
    }

    // === ENHANCED STRING REPRESENTATION ===

    @Override
    public String toString() {
        return String.format("ValidationException[%s:%s] %s (Profile: %s, Score: %.2f, Violations: %d)",
                getErrorCode().getCode(),
                getSeverity().name(),
                getMessage(),
                validationProfile,
                overallQualityScore != null ? overallQualityScore : 0.0,
                getTotalViolationCount());
    }
}

// === SUPPORTING CLASSES ===

/**
 * Context information for validation operations
 */
class ValidationContext {
    private final String validationType;
    private final String targetFormat;
    private final Map<String, Object> parameters;
    private final LocalDateTime validationStartTime;
    private final List<ValidationRule> enabledRules;
    private final Map<String, Object> thresholds;

    public ValidationContext(String validationType, String targetFormat,
                             Map<String, Object> parameters, List<ValidationRule> enabledRules,
                             Map<String, Object> thresholds) {
        this.validationType = validationType;
        this.targetFormat = targetFormat;
        this.parameters = parameters != null ? new HashMap<>(parameters) : new HashMap<>();
        this.validationStartTime = LocalDateTime.now();
        this.enabledRules = enabledRules != null ? new ArrayList<>(enabledRules) : new ArrayList<>();
        this.thresholds = thresholds != null ? new HashMap<>(thresholds) : new HashMap<>();
    }

    // Getters
    public String getValidationType() { return validationType; }
    public String getTargetFormat() { return targetFormat; }
    public Map<String, Object> getParameters() { return Collections.unmodifiableMap(parameters); }
    public LocalDateTime getValidationStartTime() { return validationStartTime; }
    public List<ValidationRule> getEnabledRules() { return Collections.unmodifiableList(enabledRules); }
    public Map<String, Object> getThresholds() { return Collections.unmodifiableMap(thresholds); }

    @Override
    public String toString() {
        return String.format("ValidationContext[type=%s, format=%s, rules=%d]",
                validationType, targetFormat, enabledRules.size());
    }
}

/**
 * Individual validation result
 */
class ValidationResult {
    private final ValidationRule rule;
    private final String category;
    private final double score;
    private final boolean passed;
    private final String message;
    private final Path filePath;
    private final Map<String, Object> details;

    public ValidationResult(ValidationRule rule, String category, double score,
                            boolean passed, String message, Path filePath,
                            Map<String, Object> details) {
        this.rule = rule;
        this.category = category;
        this.score = score;
        this.passed = passed;
        this.message = message;
        this.filePath = filePath;
        this.details = details != null ? new HashMap<>(details) : new HashMap<>();
    }

    // Getters
    public ValidationRule getRule() { return rule; }
    public String getCategory() { return category; }
    public double getScore() { return score; }
    public boolean isPassed() { return passed; }
    public String getMessage() { return message; }
    public Path getFilePath() { return filePath; }
    public Map<String, Object> getDetails() { return Collections.unmodifiableMap(details); }

    @Override
    public String toString() {
        return String.format("ValidationResult[rule=%s, score=%.2f, passed=%s]",
                rule.getName(), score, passed);
    }
}

/**
 * Validation rule definition
 */
class ValidationRule {
    private final String name;
    private final String description;
    private final String category;
    private final ErrorSeverity severity;
    private final boolean enabled;
    private final Map<String, Object> parameters;

    public ValidationRule(String name, String description, String category,
                          ErrorSeverity severity, boolean enabled,
                          Map<String, Object> parameters) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.severity = severity;
        this.enabled = enabled;
        this.parameters = parameters != null ? new HashMap<>(parameters) : new HashMap<>();
    }

    // Getters
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public ErrorSeverity getSeverity() { return severity; }
    public boolean isEnabled() { return enabled; }
    public Map<String, Object> getParameters() { return Collections.unmodifiableMap(parameters); }

    @Override
    public String toString() {
        return String.format("ValidationRule[name=%s, category=%s, severity=%s]",
                name, category, severity);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        ValidationRule that = (ValidationRule) obj;
        return Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name);
    }
}
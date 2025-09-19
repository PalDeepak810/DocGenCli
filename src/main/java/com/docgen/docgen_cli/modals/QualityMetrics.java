package com.docgen.docgen_cli.modals;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Comprehensive quality metrics model for code quality assessment.
 * Provides detailed analysis of documentation coverage, complexity, maintainability, and technical debt.
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public class QualityMetrics {

    // Overall quality scores (0-10 scale)
    private final double overallScore;
    private final double documentationCoverage;
    private final double testCoverage;
    private final double codeQuality;
    private final double maintainabilityScore;
    private final double reliabilityScore;
    private final double securityScore;

    // Complexity metrics
    private final double averageComplexity;
    private final int maxComplexity;
    private final double duplicationPercentage;
    private final int totalLinesOfCode;
    private final int duplicatedLines;
    private final int cognitiveComplexity;

    // Documentation metrics
    private final int documentedClasses;
    private final int totalClasses;
    private final int documentedMethods;
    private final int totalMethods;
    private final int documentedFields;
    private final int totalFields;
    private final double javadocCoverage;

    // Code issue metrics
    private final int criticalIssues;
    private final int majorIssues;
    private final int minorIssues;
    private final int infoIssues;
    private final int totalIssues;
    private final int blockerIssues;

    // Technical debt
    private final String technicalDebtRating; // A-E rating
    private final long technicalDebtMinutes;
    private final String maintainabilityRating; // A-E rating
    private final String reliabilityRating; // A-E rating
    private final String securityRating; // A-E rating
    private final double debtRatio; // Technical debt ratio

    // Architecture and design metrics
    private final double cohesionScore;
    private final double couplingScore;
    private final int packageTangles;
    private final int circularDependencies;
    private final double abstractionLevel;
    private final double instabilityIndex;

    // Testing metrics
    private final int unitTestCount;
    private final int integrationTestCount;
    private final double branchCoverage;
    private final double lineCoverage;
    private final int testAssertions;

    // Performance indicators
    private final int performanceHotspots;
    private final int memoryLeakIndicators;
    private final int concurrencyIssues;

    // Detailed metrics by category
    private final Map<String, Double> categoryScores;
    private final Map<String, Integer> categoryIssues;
    private final List<QualityIssue> issues;
    private final List<String> recommendations;

    // Analysis metadata
    private final LocalDateTime analyzedAt;
    private final String analysisVersion;
    private final Map<String, Object> rawMetrics;
    private final AnalysisContext context;

    // Private constructor - use Builder
    private QualityMetrics(Builder builder) {
        this.overallScore = builder.overallScore;
        this.documentationCoverage = builder.documentationCoverage;
        this.testCoverage = builder.testCoverage;
        this.codeQuality = builder.codeQuality;
        this.maintainabilityScore = builder.maintainabilityScore;
        this.reliabilityScore = builder.reliabilityScore;
        this.securityScore = builder.securityScore;

        this.averageComplexity = builder.averageComplexity;
        this.maxComplexity = builder.maxComplexity;
        this.duplicationPercentage = builder.duplicationPercentage;
        this.totalLinesOfCode = builder.totalLinesOfCode;
        this.duplicatedLines = builder.duplicatedLines;
        this.cognitiveComplexity = builder.cognitiveComplexity;

        this.documentedClasses = builder.documentedClasses;
        this.totalClasses = builder.totalClasses;
        this.documentedMethods = builder.documentedMethods;
        this.totalMethods = builder.totalMethods;
        this.documentedFields = builder.documentedFields;
        this.totalFields = builder.totalFields;
        this.javadocCoverage = calculateJavadocCoverage();

        this.criticalIssues = builder.criticalIssues;
        this.majorIssues = builder.majorIssues;
        this.minorIssues = builder.minorIssues;
        this.infoIssues = builder.infoIssues;
        this.blockerIssues = builder.blockerIssues;
        this.totalIssues = criticalIssues + majorIssues + minorIssues + infoIssues + blockerIssues;

        this.technicalDebtRating = builder.technicalDebtRating;
        this.technicalDebtMinutes = builder.technicalDebtMinutes;
        this.maintainabilityRating = builder.maintainabilityRating;
        this.reliabilityRating = builder.reliabilityRating;
        this.securityRating = builder.securityRating;
        this.debtRatio = calculateDebtRatio();

        this.cohesionScore = builder.cohesionScore;
        this.couplingScore = builder.couplingScore;
        this.packageTangles = builder.packageTangles;
        this.circularDependencies = builder.circularDependencies;
        this.abstractionLevel = builder.abstractionLevel;
        this.instabilityIndex = builder.instabilityIndex;

        this.unitTestCount = builder.unitTestCount;
        this.integrationTestCount = builder.integrationTestCount;
        this.branchCoverage = builder.branchCoverage;
        this.lineCoverage = builder.lineCoverage;
        this.testAssertions = builder.testAssertions;

        this.performanceHotspots = builder.performanceHotspots;
        this.memoryLeakIndicators = builder.memoryLeakIndicators;
        this.concurrencyIssues = builder.concurrencyIssues;

        this.categoryScores = Map.copyOf(builder.categoryScores);
        this.categoryIssues = Map.copyOf(builder.categoryIssues);
        this.issues = List.copyOf(builder.issues);
        this.recommendations = List.copyOf(builder.recommendations);

        this.analyzedAt = builder.analyzedAt != null ? builder.analyzedAt : LocalDateTime.now();
        this.analysisVersion = builder.analysisVersion;
        this.rawMetrics = Map.copyOf(builder.rawMetrics);
        this.context = builder.context;
    }

    // === GETTERS ===

    // Overall scores
    public double getOverallScore() { return overallScore; }
    public double getDocumentationCoverage() { return documentationCoverage; }
    public double getTestCoverage() { return testCoverage; }
    public double getCodeQuality() { return codeQuality; }
    public double getMaintainabilityScore() { return maintainabilityScore; }
    public double getReliabilityScore() { return reliabilityScore; }
    public double getSecurityScore() { return securityScore; }

    // Complexity metrics
    public double getAverageComplexity() { return averageComplexity; }
    public int getMaxComplexity() { return maxComplexity; }
    public double getDuplicationPercentage() { return duplicationPercentage; }
    public int getTotalLinesOfCode() { return totalLinesOfCode; }
    public int getDuplicatedLines() { return duplicatedLines; }
    public int getCognitiveComplexity() { return cognitiveComplexity; }

    // Documentation metrics
    public int getDocumentedClasses() { return documentedClasses; }
    public int getTotalClasses() { return totalClasses; }
    public int getDocumentedMethods() { return documentedMethods; }
    public int getTotalMethods() { return totalMethods; }
    public int getDocumentedFields() { return documentedFields; }
    public int getTotalFields() { return totalFields; }
    public double getJavadocCoverage() { return javadocCoverage; }

    // Issue metrics
    public int getCriticalIssues() { return criticalIssues; }
    public int getMajorIssues() { return majorIssues; }
    public int getMinorIssues() { return minorIssues; }
    public int getInfoIssues() { return infoIssues; }
    public int getBlockerIssues() { return blockerIssues; }
    public int getTotalIssues() { return totalIssues; }
    public int getIssueCount() { return totalIssues; }

    // Technical debt
    public String getTechnicalDebtRating() { return technicalDebtRating; }
    public long getTechnicalDebtMinutes() { return technicalDebtMinutes; }
    public String getMaintainabilityRating() { return maintainabilityRating; }
    public String getReliabilityRating() { return reliabilityRating; }
    public String getSecurityRating() { return securityRating; }
    public double getDebtRatio() { return debtRatio; }

    // Architecture metrics
    public double getCohesionScore() { return cohesionScore; }
    public double getCouplingScore() { return couplingScore; }
    public int getPackageTangles() { return packageTangles; }
    public int getCircularDependencies() { return circularDependencies; }
    public double getAbstractionLevel() { return abstractionLevel; }
    public double getInstabilityIndex() { return instabilityIndex; }

    // Testing metrics
    public int getUnitTestCount() { return unitTestCount; }
    public int getIntegrationTestCount() { return integrationTestCount; }
    public double getBranchCoverage() { return branchCoverage; }
    public double getLineCoverage() { return lineCoverage; }
    public int getTestAssertions() { return testAssertions; }

    // Performance metrics
    public int getPerformanceHotspots() { return performanceHotspots; }
    public int getMemoryLeakIndicators() { return memoryLeakIndicators; }
    public int getConcurrencyIssues() { return concurrencyIssues; }

    // Detailed metrics
    public Map<String, Double> getCategoryScores() { return categoryScores; }
    public Map<String, Integer> getCategoryIssues() { return categoryIssues; }
    public List<QualityIssue> getIssues() { return issues; }
    public List<String> getRecommendations() { return recommendations; }

    // Metadata
    public LocalDateTime getAnalyzedAt() { return analyzedAt; }
    public String getAnalysisVersion() { return analysisVersion; }
    public Map<String, Object> getRawMetrics() { return rawMetrics; }
    public AnalysisContext getContext() { return context; }

    // === CONVENIENCE METHODS ===

    /**
     * Get overall quality grade (A-F)
     */
    public String getOverallGrade() {
        return scoreToGrade(overallScore);
    }

    /**
     * Get documentation coverage grade
     */
    public String getDocumentationGrade() {
        return scoreToGrade(documentationCoverage / 10.0); // Convert percentage to 0-10 scale
    }

    /**
     * Get test coverage grade
     */
    public String getTestCoverageGrade() {
        return scoreToGrade(testCoverage / 10.0); // Convert percentage to 0-10 scale
    }

    /**
     * Get complexity rating
     */
    public String getComplexityRating() {
        if (averageComplexity <= 2.0) return "Excellent";
        if (averageComplexity <= 4.0) return "Good";
        if (averageComplexity <= 6.0) return "Moderate";
        if (averageComplexity <= 8.0) return "High";
        return "Very High";
    }

    /**
     * Get duplication rating
     */
    public String getDuplicationRating() {
        if (duplicationPercentage <= 3.0) return "Excellent";
        if (duplicationPercentage <= 5.0) return "Good";
        if (duplicationPercentage <= 10.0) return "Moderate";
        if (duplicationPercentage <= 20.0) return "High";
        return "Very High";
    }

    /**
     * Get maintainability assessment
     */
    public MaintenanceAssessment getMaintainabilityAssessment() {
        return new MaintenanceAssessment(
                maintainabilityScore,
                maintainabilityRating,
                technicalDebtMinutes,
                debtRatio,
                averageComplexity,
                duplicationPercentage
        );
    }

    /**
     * Get issues by severity
     */
    public List<QualityIssue> getIssuesBySeverity(IssueSeverity severity) {
        return issues.stream()
                .filter(issue -> issue.getSeverity() == severity)
                .toList();
    }

    /**
     * Get issues by category
     */
    public List<QualityIssue> getIssuesByCategory(String category) {
        return issues.stream()
                .filter(issue -> category.equals(issue.getCategory()))
                .toList();
    }

    /**
     * Get critical quality indicators
     */
    public Map<String, QualityIndicator> getCriticalIndicators() {
        Map<String, QualityIndicator> indicators = new LinkedHashMap<>();

        indicators.put("Documentation", new QualityIndicator(
                documentationCoverage, getDocumentationGrade(),
                documentationCoverage >= 70.0, "Documentation coverage"));

        indicators.put("Test Coverage", new QualityIndicator(
                testCoverage, getTestCoverageGrade(),
                testCoverage >= 80.0, "Unit test coverage"));

        indicators.put("Complexity", new QualityIndicator(
                10.0 - Math.min(averageComplexity, 10.0), getComplexityRating(),
                averageComplexity <= 5.0, "Code complexity"));

        indicators.put("Duplication", new QualityIndicator(
                10.0 - Math.min(duplicationPercentage, 10.0), getDuplicationRating(),
                duplicationPercentage <= 5.0, "Code duplication"));

        indicators.put("Issues", new QualityIndicator(
                Math.max(0, 10.0 - (criticalIssues * 2 + majorIssues)),
                getIssueRating(),
                criticalIssues == 0 && majorIssues <= 5, "Code issues"));

        return indicators;
    }

    /**
     * Get architectural quality assessment
     */
    public ArchitecturalQuality getArchitecturalQuality() {
        return new ArchitecturalQuality(
                cohesionScore,
                couplingScore,
                abstractionLevel,
                instabilityIndex,
                packageTangles,
                circularDependencies
        );
    }

    /**
     * Check if quality meets minimum threshold
     */
    public boolean meetsQualityThreshold(double threshold) {
        return overallScore >= threshold;
    }

    /**
     * Check if project is production ready
     */
    public boolean isProductionReady() {
        return overallScore >= 7.0 &&
                criticalIssues == 0 &&
                blockerIssues == 0 &&
                testCoverage >= 70.0 &&
                documentationCoverage >= 60.0;
    }

    /**
     * Get technical debt in hours
     */
    public double getTechnicalDebtHours() {
        return technicalDebtMinutes / 60.0;
    }

    /**
     * Get technical debt in days
     */
    public double getTechnicalDebtDays() {
        return technicalDebtMinutes / (60.0 * 8.0); // 8-hour work day
    }

    /**
     * Generate comprehensive quality summary
     */
    public QualitySummary getQualitySummary() {
        return new QualitySummary(
                overallScore,
                getOverallGrade(),
                documentationCoverage,
                testCoverage,
                averageComplexity,
                duplicationPercentage,
                totalIssues,
                getTechnicalDebtHours(),
                maintainabilityRating,
                isProductionReady(),
                getTopRecommendations(5)
        );
    }

    /**
     * Get quality recommendations
     */
    public List<String> getTopRecommendations(int count) {
        List<String> topRecommendations = new ArrayList<>();

        if (documentationCoverage < 60.0) {
            topRecommendations.add("🔸 Improve documentation coverage (currently " +
                    String.format("%.1f", documentationCoverage) + "%)");
        }

        if (testCoverage < 70.0) {
            topRecommendations.add("🔸 Increase test coverage (currently " +
                    String.format("%.1f", testCoverage) + "%)");
        }

        if (blockerIssues > 0) {
            topRecommendations.add("🔸 Fix " + blockerIssues + " blocker issue" +
                    (blockerIssues == 1 ? "" : "s"));
        }

        if (criticalIssues > 0) {
            topRecommendations.add("🔸 Fix " + criticalIssues + " critical issue" +
                    (criticalIssues == 1 ? "" : "s"));
        }

        if (averageComplexity > 6.0) {
            topRecommendations.add("🔸 Reduce code complexity (currently " +
                    String.format("%.1f", averageComplexity) + ")");
        }

        if (duplicationPercentage > 10.0) {
            topRecommendations.add("🔸 Reduce code duplication (currently " +
                    String.format("%.1f", duplicationPercentage) + "%)");
        }

        if (majorIssues > 10) {
            topRecommendations.add("🔸 Address " + majorIssues + " major issues");
        }

        if (technicalDebtMinutes > 480) { // More than 8 hours
            topRecommendations.add("🔸 Reduce technical debt (" +
                    String.format("%.1f", getTechnicalDebtHours()) + " hours)");
        }

        // Add from stored recommendations
        topRecommendations.addAll(recommendations);

        return topRecommendations.stream()
                .distinct()
                .limit(count)
                .toList();
    }

    /**
     * Generate detailed quality report
     */
    public Map<String, Object> toDetailedReport() {
        Map<String, Object> report = new LinkedHashMap<>();

        // Overall metrics
        report.put("overallScore", overallScore);
        report.put("overallGrade", getOverallGrade());
        report.put("isProductionReady", isProductionReady());

        // Core metrics
        Map<String, Object> coreMetrics = new LinkedHashMap<>();
        coreMetrics.put("documentation", Map.of(
                "coverage", documentationCoverage,
                "grade", getDocumentationGrade(),
                "documented", documentedClasses + documentedMethods + documentedFields,
                "total", totalClasses + totalMethods + totalFields
        ));

        coreMetrics.put("testing", Map.of(
                "coverage", testCoverage,
                "grade", getTestCoverageGrade(),
                "unitTests", unitTestCount,
                "integrationTests", integrationTestCount,
                "branchCoverage", branchCoverage,
                "lineCoverage", lineCoverage
        ));

        coreMetrics.put("complexity", Map.of(
                "average", averageComplexity,
                "maximum", maxComplexity,
                "cognitive", cognitiveComplexity,
                "rating", getComplexityRating()
        ));

        coreMetrics.put("duplication", Map.of(
                "percentage", duplicationPercentage,
                "duplicatedLines", duplicatedLines,
                "totalLines", totalLinesOfCode,
                "rating", getDuplicationRating()
        ));

        report.put("coreMetrics", coreMetrics);

        // Issues breakdown
        Map<String, Object> issuesMap = new LinkedHashMap<>();
        issuesMap.put("total", totalIssues);
        issuesMap.put("blocker", blockerIssues);
        issuesMap.put("critical", criticalIssues);
        issuesMap.put("major", majorIssues);
        issuesMap.put("minor", minorIssues);
        issuesMap.put("info", infoIssues);
        issuesMap.put("rating", getIssueRating());
        report.put("issues", issuesMap);

        // Technical debt
        Map<String, Object> debtMap = new LinkedHashMap<>();
        debtMap.put("rating", technicalDebtRating);
        debtMap.put("minutes", technicalDebtMinutes);
        debtMap.put("hours", getTechnicalDebtHours());
        debtMap.put("days", getTechnicalDebtDays());
        debtMap.put("ratio", debtRatio);
        report.put("technicalDebt", debtMap);

        // Architecture quality
        Map<String, Object> archMap = new LinkedHashMap<>();
        archMap.put("cohesion", cohesionScore);
        archMap.put("coupling", couplingScore);
        archMap.put("abstraction", abstractionLevel);
        archMap.put("instability", instabilityIndex);
        archMap.put("packageTangles", packageTangles);
        archMap.put("circularDependencies", circularDependencies);
        report.put("architecture", archMap);

        // Performance indicators
        Map<String, Object> perfMap = new LinkedHashMap<>();
        perfMap.put("hotspots", performanceHotspots);
        perfMap.put("memoryLeaks", memoryLeakIndicators);
        perfMap.put("concurrencyIssues", concurrencyIssues);
        report.put("performance", perfMap);

        // Recommendations
        report.put("topRecommendations", getTopRecommendations(10));

        // Analysis metadata
        report.put("analyzedAt", analyzedAt);
        report.put("analysisVersion", analysisVersion);
        if (context != null) {
            report.put("context", context.toMap());
        }

        return report;
    }

    // === PRIVATE HELPER METHODS ===

    private double calculateJavadocCoverage() {
        int totalElements = totalClasses + totalMethods + totalFields;
        int documentedElements = documentedClasses + documentedMethods + documentedFields;

        if (totalElements == 0) return 0.0;
        return (double) documentedElements / totalElements * 100.0;
    }

    private double calculateDebtRatio() {
        if (technicalDebtMinutes == 0 || totalLinesOfCode == 0) return 0.0;

        // Debt ratio = technical debt minutes / (lines of code * average minutes per line)
        double avgMinutesPerLine = 0.1; // Assume 0.1 minutes per line to write
        double developmentTime = totalLinesOfCode * avgMinutesPerLine;

        return technicalDebtMinutes / developmentTime * 100.0;
    }

    private String scoreToGrade(double score) {
        if (score >= 9.0) return "A+";
        if (score >= 8.5) return "A";
        if (score >= 8.0) return "A-";
        if (score >= 7.5) return "B+";
        if (score >= 7.0) return "B";
        if (score >= 6.5) return "B-";
        if (score >= 6.0) return "C+";
        if (score >= 5.5) return "C";
        if (score >= 5.0) return "C-";
        if (score >= 4.0) return "D";
        return "F";
    }

    private String getIssueRating() {
        if (blockerIssues > 0) return "Blocker";
        if (criticalIssues > 5) return "Critical";
        if (criticalIssues > 0) return "High";
        if (majorIssues > 10) return "Moderate";
        if (majorIssues > 0) return "Low";
        return "Clean";
    }

    // === NESTED CLASSES ===

    /**
     * Individual quality issue
     */
    public static class QualityIssue {
        private final IssueSeverity severity;
        private final String category;
        private final String rule;
        private final String message;
        private final String file;
        private final int line;
        private final int column;
        private final String suggestion;
        private final double effort; // Minutes to fix

        public QualityIssue(IssueSeverity severity, String category, String rule,
                            String message, String file, int line, int column,
                            String suggestion, double effort) {
            this.severity = severity;
            this.category = category;
            this.rule = rule;
            this.message = message;
            this.file = file;
            this.line = line;
            this.column = column;
            this.suggestion = suggestion;
            this.effort = effort;
        }

        public IssueSeverity getSeverity() { return severity; }
        public String getCategory() { return category; }
        public String getRule() { return rule; }
        public String getMessage() { return message; }
        public String getFile() { return file; }
        public int getLine() { return line; }
        public int getColumn() { return column; }
        public String getSuggestion() { return suggestion; }
        public double getEffort() { return effort; }

        public String getLocation() {
            return file + ":" + line + (column > 0 ? ":" + column : "");
        }

        @Override
        public String toString() {
            return String.format("[%s] %s: %s (%s)",
                    severity, category, message, getLocation());
        }
    }

    /**
     * Issue severity enumeration
     */
    public enum IssueSeverity {
        BLOCKER("Blocker", 5),
        CRITICAL("Critical", 4),
        MAJOR("Major", 3),
        MINOR("Minor", 2),
        INFO("Info", 1);

        private final String displayName;
        private final int weight;

        IssueSeverity(String displayName, int weight) {
            this.displayName = displayName;
            this.weight = weight;
        }

        public String getDisplayName() { return displayName; }
        public int getWeight() { return weight; }
    }

    /**
     * Quality indicator for specific aspect
     */
    public static class QualityIndicator {
        private final double score;
        private final String grade;
        private final boolean acceptable;
        private final String description;

        public QualityIndicator(double score, String grade, boolean acceptable, String description) {
            this.score = score;
            this.grade = grade;
            this.acceptable = acceptable;
            this.description = description;
        }

        public double getScore() { return score; }
        public String getGrade() { return grade; }
        public boolean isAcceptable() { return acceptable; }
        public String getDescription() { return description; }
    }

    /**
     * Maintenance assessment
     */
    public static class MaintenanceAssessment {
        private final double score;
        private final String rating;
        private final long debtMinutes;
        private final double debtRatio;
        private final double complexity;
        private final double duplication;

        public MaintenanceAssessment(double score, String rating, long debtMinutes,
                                     double debtRatio, double complexity, double duplication) {
            this.score = score;
            this.rating = rating;
            this.debtMinutes = debtMinutes;
            this.debtRatio = debtRatio;
            this.complexity = complexity;
            this.duplication = duplication;
        }

        public double getScore() { return score; }
        public String getRating() { return rating; }
        public long getDebtMinutes() { return debtMinutes; }
        public double getDebtRatio() { return debtRatio; }
        public double getComplexity() { return complexity; }
        public double getDuplication() { return duplication; }

        public boolean isEasyToMaintain() {
            return score >= 7.0 && complexity <= 5.0 && duplication <= 10.0;
        }
    }

    /**
     * Architectural quality assessment
     */
    public static class ArchitecturalQuality {
        private final double cohesion;
        private final double coupling;
        private final double abstraction;
        private final double instability;
        private final int tangles;
        private final int cycles;

        public ArchitecturalQuality(double cohesion, double coupling, double abstraction,
                                    double instability, int tangles, int cycles) {
            this.cohesion = cohesion;
            this.coupling = coupling;
            this.abstraction = abstraction;
            this.instability = instability;
            this.tangles = tangles;
            this.cycles = cycles;
        }

        public double getCohesion() { return cohesion; }
        public double getCoupling() { return coupling; }
        public double getAbstraction() { return abstraction; }
        public double getInstability() { return instability; }
        public int getTangles() { return tangles; }
        public int getCycles() { return cycles; }

        public boolean isWellDesigned() {
            return cohesion >= 7.0 && coupling <= 3.0 && tangles == 0 && cycles == 0;
        }
    }

    /**
     * Quality summary for reporting
     */
    public static class QualitySummary {
        private final double overallScore;
        private final String overallGrade;
        private final double documentation;
        private final double testCoverage;
        private final double complexity;
        private final double duplication;
        private final int totalIssues;
        private final double technicalDebtHours;
        private final String maintainabilityRating;
        private final boolean productionReady;
        private final List<String> topRecommendations;

        public QualitySummary(double overallScore, String overallGrade, double documentation,
                              double testCoverage, double complexity, double duplication,
                              int totalIssues, double technicalDebtHours, String maintainabilityRating,
                              boolean productionReady, List<String> topRecommendations) {
            this.overallScore = overallScore;
            this.overallGrade = overallGrade;
            this.documentation = documentation;
            this.testCoverage = testCoverage;
            this.complexity = complexity;
            this.duplication = duplication;
            this.totalIssues = totalIssues;
            this.technicalDebtHours = technicalDebtHours;
            this.maintainabilityRating = maintainabilityRating;
            this.productionReady = productionReady;
            this.topRecommendations = List.copyOf(topRecommendations);
        }

        // Getters
        public double getOverallScore() { return overallScore; }
        public String getOverallGrade() { return overallGrade; }
        public double getDocumentation() { return documentation; }
        public double getTestCoverage() { return testCoverage; }
        public double getComplexity() { return complexity; }
        public double getDuplication() { return duplication; }
        public int getTotalIssues() { return totalIssues; }
        public double getTechnicalDebtHours() { return technicalDebtHours; }
        public String getMaintainabilityRating() { return maintainabilityRating; }
        public boolean isProductionReady() { return productionReady; }
        public List<String> getTopRecommendations() { return topRecommendations; }
    }

    /**
     * Analysis context information
     */
    public static class AnalysisContext {
        private final String projectType;
        private final String analysisScope;
        private final Set<String> enabledRules;
        private final Map<String, String> toolVersions;
        private final long analysisTimeMs;

        public AnalysisContext(String projectType, String analysisScope,
                               Set<String> enabledRules, Map<String, String> toolVersions,
                               long analysisTimeMs) {
            this.projectType = projectType;
            this.analysisScope = analysisScope;
            this.enabledRules = Set.copyOf(enabledRules);
            this.toolVersions = Map.copyOf(toolVersions);
            this.analysisTimeMs = analysisTimeMs;
        }

        public String getProjectType() { return projectType; }
        public String getAnalysisScope() { return analysisScope; }
        public Set<String> getEnabledRules() { return enabledRules; }
        public Map<String, String> getToolVersions() { return toolVersions; }
        public long getAnalysisTimeMs() { return analysisTimeMs; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("projectType", projectType);
            map.put("analysisScope", analysisScope);
            map.put("enabledRules", enabledRules);
            map.put("toolVersions", toolVersions);
            map.put("analysisTimeMs", analysisTimeMs);
            return map;
        }
    }

    // === BUILDER PATTERN ===

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        // Scores
        private double overallScore = 0.0;
        private double documentationCoverage = 0.0;
        private double testCoverage = 0.0;
        private double codeQuality = 0.0;
        private double maintainabilityScore = 0.0;
        private double reliabilityScore = 0.0;
        private double securityScore = 0.0;

        // Complexity
        private double averageComplexity = 0.0;
        private int maxComplexity = 0;
        private double duplicationPercentage = 0.0;
        private int totalLinesOfCode = 0;
        private int duplicatedLines = 0;
        private int cognitiveComplexity = 0;

        // Documentation
        private int documentedClasses = 0;
        private int totalClasses = 0;
        private int documentedMethods = 0;
        private int totalMethods = 0;
        private int documentedFields = 0;
        private int totalFields = 0;

        // Issues
        private int criticalIssues = 0;
        private int majorIssues = 0;
        private int minorIssues = 0;
        private int infoIssues = 0;
        private int blockerIssues = 0;

        // Technical debt
        private String technicalDebtRating = "A";
        private long technicalDebtMinutes = 0;
        private String maintainabilityRating = "A";
        private String reliabilityRating = "A";
        private String securityRating = "A";

        // Architecture
        private double cohesionScore = 10.0;
        private double couplingScore = 0.0;
        private int packageTangles = 0;
        private int circularDependencies = 0;
        private double abstractionLevel = 0.0;
        private double instabilityIndex = 0.0;

        // Testing
        private int unitTestCount = 0;
        private int integrationTestCount = 0;
        private double branchCoverage = 0.0;
        private double lineCoverage = 0.0;
        private int testAssertions = 0;

        // Performance
        private int performanceHotspots = 0;
        private int memoryLeakIndicators = 0;
        private int concurrencyIssues = 0;

        // Collections
        private Map<String, Double> categoryScores = new HashMap<>();
        private Map<String, Integer> categoryIssues = new HashMap<>();
        private List<QualityIssue> issues = new ArrayList<>();
        private List<String> recommendations = new ArrayList<>();

        // Metadata
        private LocalDateTime analyzedAt;
        private String analysisVersion = "3.0.0";
        private Map<String, Object> rawMetrics = new HashMap<>();
        private AnalysisContext context;

        // Setter methods for all properties...
        public Builder overallScore(double score) { this.overallScore = score; return this; }
        public Builder documentationCoverage(double coverage) { this.documentationCoverage = coverage; return this; }
        public Builder testCoverage(double coverage) { this.testCoverage = coverage; return this; }
        public Builder codeQuality(double quality) { this.codeQuality = quality; return this; }
        public Builder maintainabilityScore(double score) { this.maintainabilityScore = score; return this; }
        public Builder reliabilityScore(double score) { this.reliabilityScore = score; return this; }
        public Builder securityScore(double score) { this.securityScore = score; return this; }

        public Builder averageComplexity(double complexity) { this.averageComplexity = complexity; return this; }
        public Builder maxComplexity(int complexity) { this.maxComplexity = complexity; return this; }
        public Builder duplicationPercentage(double percentage) { this.duplicationPercentage = percentage; return this; }
        public Builder totalLinesOfCode(int lines) { this.totalLinesOfCode = lines; return this; }
        public Builder duplicatedLines(int lines) { this.duplicatedLines = lines; return this; }
        public Builder cognitiveComplexity(int complexity) { this.cognitiveComplexity = complexity; return this; }

        public Builder documentedClasses(int count) { this.documentedClasses = count; return this; }
        public Builder totalClasses(int count) { this.totalClasses = count; return this; }
        public Builder documentedMethods(int count) { this.documentedMethods = count; return this; }
        public Builder totalMethods(int count) { this.totalMethods = count; return this; }
        public Builder documentedFields(int count) { this.documentedFields = count; return this; }
        public Builder totalFields(int count) { this.totalFields = count; return this; }

        public Builder blockerIssues(int count) { this.blockerIssues = count; return this; }
        public Builder criticalIssues(int count) { this.criticalIssues = count; return this; }
        public Builder majorIssues(int count) { this.majorIssues = count; return this; }
        public Builder minorIssues(int count) { this.minorIssues = count; return this; }
        public Builder infoIssues(int count) { this.infoIssues = count; return this; }

        public Builder technicalDebtRating(String rating) { this.technicalDebtRating = rating; return this; }
        public Builder technicalDebtMinutes(long minutes) { this.technicalDebtMinutes = minutes; return this; }
        public Builder maintainabilityRating(String rating) { this.maintainabilityRating = rating; return this; }
        public Builder reliabilityRating(String rating) { this.reliabilityRating = rating; return this; }
        public Builder securityRating(String rating) { this.securityRating = rating; return this; }

        public Builder cohesionScore(double score) { this.cohesionScore = score; return this; }
        public Builder couplingScore(double score) { this.couplingScore = score; return this; }
        public Builder packageTangles(int count) { this.packageTangles = count; return this; }
        public Builder circularDependencies(int count) { this.circularDependencies = count; return this; }
        public Builder abstractionLevel(double level) { this.abstractionLevel = level; return this; }
        public Builder instabilityIndex(double index) { this.instabilityIndex = index; return this; }

        public Builder unitTestCount(int count) { this.unitTestCount = count; return this; }
        public Builder integrationTestCount(int count) { this.integrationTestCount = count; return this; }
        public Builder branchCoverage(double coverage) { this.branchCoverage = coverage; return this; }
        public Builder lineCoverage(double coverage) { this.lineCoverage = coverage; return this; }
        public Builder testAssertions(int count) { this.testAssertions = count; return this; }

        public Builder performanceHotspots(int count) { this.performanceHotspots = count; return this; }
        public Builder memoryLeakIndicators(int count) { this.memoryLeakIndicators = count; return this; }
        public Builder concurrencyIssues(int count) { this.concurrencyIssues = count; return this; }

        public Builder categoryScores(Map<String, Double> scores) { this.categoryScores = new HashMap<>(scores); return this; }
        public Builder categoryIssues(Map<String, Integer> issues) { this.categoryIssues = new HashMap<>(issues); return this; }
        public Builder issues(List<QualityIssue> issues) { this.issues = new ArrayList<>(issues); return this; }
        public Builder addIssue(QualityIssue issue) { this.issues.add(issue); return this; }
        public Builder recommendations(List<String> recommendations) { this.recommendations = new ArrayList<>(recommendations); return this; }
        public Builder addRecommendation(String recommendation) { this.recommendations.add(recommendation); return this; }

        public Builder analyzedAt(LocalDateTime analyzedAt) { this.analyzedAt = analyzedAt; return this; }
        public Builder analysisVersion(String version) { this.analysisVersion = version; return this; }
        public Builder rawMetrics(Map<String, Object> metrics) { this.rawMetrics = new HashMap<>(metrics); return this; }
        public Builder context(AnalysisContext context) { this.context = context; return this; }

        public QualityMetrics build() {
            return new QualityMetrics(this);
        }
    }

    @Override
    public String toString() {
        return String.format("QualityMetrics{overall=%.1f (%s), documentation=%.1f%%, test=%.1f%%, complexity=%.1f, issues=%d, debt=%.1fh}",
                overallScore, getOverallGrade(), documentationCoverage, testCoverage,
                averageComplexity, totalIssues, getTechnicalDebtHours());
    }
}
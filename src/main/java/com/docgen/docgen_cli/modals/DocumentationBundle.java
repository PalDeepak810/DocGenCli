package com.docgen.docgen_cli.modals;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Documentation bundle model containing all generated documentation content.
 * Acts as the central container for documentation generation results.
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public class DocumentationBundle {

    // Core project information
    private final ProjectInfo projectInfo;

    // Generated content by format
    private final Map<ExportFormat, String> generatedContent;
    private final Map<ExportFormat, String> generatedFilePaths;

    // Generation metadata
    private final LocalDateTime generatedAt;
    private final GenerationStatistics statistics;
    private final GenerationConfig config;

    // Validation results
    private final ValidationResult validationResult;

    // Diagrams
    private final Map<DiagramType, List<String>> diagramPaths;
    private final Map<DiagramType, String> diagramContent;

    // Quality metrics
    private final QualityReport qualityReport;

    // AI enhancement results
    private final AIEnhancementResult aiResult;

    // Generation status
    private final boolean successful;
    private final List<String> errors;
    private final List<String> warnings;


    // Private constructor - use Builder
    private DocumentationBundle(Builder builder) {
        this.projectInfo = builder.projectInfo;
        this.generatedContent = Map.copyOf(builder.generatedContent);
        this.generatedFilePaths = Map.copyOf(builder.generatedFilePaths);
        this.generatedAt = builder.generatedAt != null ? builder.generatedAt : LocalDateTime.now();
        this.statistics = builder.statistics;
        this.config = builder.config;
        this.validationResult = builder.validationResult;
        this.diagramPaths = Map.copyOf(builder.diagramPaths);
        this.diagramContent = Map.copyOf(builder.diagramContent);
        this.qualityReport = builder.qualityReport;
        this.aiResult = builder.aiResult;
        this.successful = builder.successful;
        this.errors = List.copyOf(builder.errors);
        this.warnings = List.copyOf(builder.warnings);
    }

    // === GETTERS ===

    public ProjectInfo getProjectInfo() { return projectInfo; }
    public Map<ExportFormat, String> getGeneratedContent() { return generatedContent; }
    public Map<ExportFormat, String> getGeneratedFilePaths() { return generatedFilePaths; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public GenerationStatistics getStatistics() { return statistics; }
    public GenerationConfig getConfig() { return config; }
    public ValidationResult getValidationResult() { return validationResult; }
    public Map<DiagramType, List<String>> getDiagramPaths() { return diagramPaths; }
    public Map<DiagramType, String> getDiagramContent() { return diagramContent; }
    public QualityReport getQualityReport() { return qualityReport; }
    public AIEnhancementResult getAiResult() { return aiResult; }
    public boolean isSuccessful() { return successful; }
    public List<String> getErrors() { return errors; }
    public List<String> getWarnings() { return warnings; }

    // === CONVENIENCE METHODS ===

    /**
     * Get content for specific format
     */
    public Optional<String> getContent(ExportFormat format) {
        return Optional.ofNullable(generatedContent.get(format));
    }

    /**
     * Get file path for specific format
     */
    public Optional<String> getFilePath(ExportFormat format) {
        return Optional.ofNullable(generatedFilePaths.get(format));
    }

    /**
     * Get all generated files
     */
    public List<String> getGeneratedFiles() {
        List<String> files = new ArrayList<>(generatedFilePaths.values());

        // Add diagram files
        diagramPaths.values().forEach(files::addAll);

        return files;
    }

    /**
     * Check if format was generated
     */
    public boolean hasFormat(ExportFormat format) {
        return generatedContent.containsKey(format);
    }

    /**
     * Get generated formats
     */
    public Set<ExportFormat> getGeneratedFormats() {
        return generatedContent.keySet();
    }

    /**
     * Check if diagrams were generated
     */
    public boolean hasDiagrams() {
        return !diagramPaths.isEmpty();
    }

    /**
     * Get diagram files for specific type
     */
    public List<String> getDiagramFiles(DiagramType type) {
        return diagramPaths.getOrDefault(type, List.of());
    }

    /**
     * Get all diagram files
     */
    public List<String> getAllDiagramFiles() {
        return diagramPaths.values().stream()
                .flatMap(List::stream)
                .toList();
    }

    /**
     * Get diagram content for specific type
     */
    public Optional<String> getDiagramContent(DiagramType type) {
        return Optional.ofNullable(diagramContent.get(type));
    }

    /**
     * Check if validation was performed
     */
    public boolean hasValidationResult() {
        return validationResult != null;
    }

    /**
     * Check if AI enhancement was used
     */
    public boolean hasAIEnhancement() {
        return aiResult != null;
    }

    /**
     * Get success status (considering validation if performed)
     */
    public boolean isFullySuccessful() {
        return successful &&
                !generatedContent.isEmpty() &&
                (validationResult == null || validationResult.isValid()) &&
                errors.isEmpty();
    }

    /**
     * Check if there are any issues
     */
    public boolean hasIssues() {
        return !errors.isEmpty() || !warnings.isEmpty() ||
                (validationResult != null && validationResult.hasErrors());
    }

    /**
     * Get total file count
     */
    public int getTotalFileCount() {
        return generatedFilePaths.size() + getAllDiagramFiles().size();
    }

    /**
     * Get formatted generation time
     */
    public String getFormattedGeneratedAt() {
        return generatedAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * Get generation summary
     */
    public GenerationSummary getSummary() {
        return new GenerationSummary(
                projectInfo.getProjectName(),
                getGeneratedFormats().size(),
                getTotalFileCount(),
                getAllDiagramFiles().size(),
                successful,
                errors.size(),
                warnings.size(),
                statistics != null ? statistics.getFormattedTotalTime() : "Unknown",
                hasAIEnhancement(),
                hasValidationResult()
        );
    }

    /**
     * Get detailed report
     */
    public Map<String, Object> getDetailedReport() {
        Map<String, Object> report = new LinkedHashMap<>();

        // Basic information
        report.put("projectName", projectInfo.getProjectName());
        report.put("generatedAt", getFormattedGeneratedAt());
        report.put("successful", successful);

        // Generation details
        report.put("formats", getGeneratedFormats().stream()
                .map(ExportFormat::getDisplayName)
                .toList());

        report.put("totalFiles", getTotalFileCount());
        report.put("diagramTypes", diagramPaths.keySet().stream()
                .map(DiagramType::getDisplayName)
                .toList());

        // Statistics
        if (statistics != null) {
            report.put("totalTime", statistics.getFormattedTotalTime());
            report.put("analysisTime", statistics.getAnalysisTimeMs() + "ms");
            report.put("exportTime", statistics.getExportTimeMs() + "ms");
            if (statistics.getAiEnhancementTimeMs() > 0) {
                report.put("aiTime", statistics.getAiEnhancementTimeMs() + "ms");
            }
        }

        // Quality and validation
        if (qualityReport != null) {
            report.put("overallQuality", qualityReport.getOverallScore());
            report.put("qualityIssues", qualityReport.getIssues().size());
        }

        if (validationResult != null) {
            report.put("validationPassed", validationResult.isValid());
            report.put("validationErrors", validationResult.getErrorCount());
            report.put("validationWarnings", validationResult.getWarningCount());
        }

        // AI enhancement
        if (aiResult != null) {
            report.put("aiProvider", aiResult.getProvider());
            report.put("aiEnhancedMethods", aiResult.getEnhancedMethods());
            report.put("aiEnhancedClasses", aiResult.getEnhancedClasses());
        }

        // Issues
        if (!errors.isEmpty()) {
            report.put("errors", errors);
        }
        if (!warnings.isEmpty()) {
            report.put("warnings", warnings);
        }

        return report;
    }

    // === NESTED CLASSES ===

    /**
     * Generation statistics
     */
    public static class GenerationStatistics {
        private final long totalTimeMs;
        private final long analysisTimeMs;
        private final long aiEnhancementTimeMs;
        private final long templateProcessingTimeMs;
        private final long exportTimeMs;
        private final long diagramGenerationTimeMs;
        private final long validationTimeMs;
        private final int generatedFiles;
        private final int totalLines;
        private final double performanceScore;

        public GenerationStatistics(long totalTimeMs, long analysisTimeMs,
                                    long aiEnhancementTimeMs, long templateProcessingTimeMs,
                                    long exportTimeMs, long diagramGenerationTimeMs,
                                    long validationTimeMs, int generatedFiles,
                                    int totalLines, double performanceScore) {
            this.totalTimeMs = totalTimeMs;
            this.analysisTimeMs = analysisTimeMs;
            this.aiEnhancementTimeMs = aiEnhancementTimeMs;
            this.templateProcessingTimeMs = templateProcessingTimeMs;
            this.exportTimeMs = exportTimeMs;
            this.diagramGenerationTimeMs = diagramGenerationTimeMs;
            this.validationTimeMs = validationTimeMs;
            this.generatedFiles = generatedFiles;
            this.totalLines = totalLines;
            this.performanceScore = performanceScore;
        }

        public long getTotalTimeMs() { return totalTimeMs; }
        public long getAnalysisTimeMs() { return analysisTimeMs; }
        public long getAiEnhancementTimeMs() { return aiEnhancementTimeMs; }
        public long getTemplateProcessingTimeMs() { return templateProcessingTimeMs; }
        public long getExportTimeMs() { return exportTimeMs; }
        public long getDiagramGenerationTimeMs() { return diagramGenerationTimeMs; }
        public long getValidationTimeMs() { return validationTimeMs; }
        public int getGeneratedFiles() { return generatedFiles; }
        public int getTotalLines() { return totalLines; }
        public double getPerformanceScore() { return performanceScore; }

        public String getFormattedTotalTime() {
            if (totalTimeMs < 1000) return totalTimeMs + "ms";
            if (totalTimeMs < 60000) return String.format("%.1fs", totalTimeMs / 1000.0);
            return String.format("%.1fm", totalTimeMs / 60000.0);
        }

        public Map<String, String> getBreakdown() {
            Map<String, String> breakdown = new LinkedHashMap<>();
            breakdown.put("Analysis", analysisTimeMs + "ms");
            if (aiEnhancementTimeMs > 0) {
                breakdown.put("AI Enhancement", aiEnhancementTimeMs + "ms");
            }
            breakdown.put("Template Processing", templateProcessingTimeMs + "ms");
            breakdown.put("Export", exportTimeMs + "ms");
            if (diagramGenerationTimeMs > 0) {
                breakdown.put("Diagram Generation", diagramGenerationTimeMs + "ms");
            }
            if (validationTimeMs > 0) {
                breakdown.put("Validation", validationTimeMs + "ms");
            }
            return breakdown;
        }
    }

    /**
     * Generation configuration snapshot
     */
    public static class GenerationConfig {
        private final Set<ExportFormat> formats;
        private final boolean aiEnabled;
        private final boolean diagramsEnabled;
        private final boolean validationEnabled;
        private final String theme;
        private final String aiProvider;
        private final String aiModel;
        private final boolean parallelProcessing;
        private final Map<String, Object> additionalConfig;

        public GenerationConfig(Set<ExportFormat> formats, boolean aiEnabled,
                                boolean diagramsEnabled, boolean validationEnabled,
                                String theme, String aiProvider, String aiModel,
                                boolean parallelProcessing, Map<String, Object> additionalConfig) {
            this.formats = Set.copyOf(formats);
            this.aiEnabled = aiEnabled;
            this.diagramsEnabled = diagramsEnabled;
            this.validationEnabled = validationEnabled;
            this.theme = theme;
            this.aiProvider = aiProvider;
            this.aiModel = aiModel;
            this.parallelProcessing = parallelProcessing;
            this.additionalConfig = Map.copyOf(additionalConfig);
        }

        public Set<ExportFormat> getFormats() { return formats; }
        public boolean isAiEnabled() { return aiEnabled; }
        public boolean isDiagramsEnabled() { return diagramsEnabled; }
        public boolean isValidationEnabled() { return validationEnabled; }
        public String getTheme() { return theme; }
        public String getAiProvider() { return aiProvider; }
        public String getAiModel() { return aiModel; }
        public boolean isParallelProcessing() { return parallelProcessing; }
        public Map<String, Object> getAdditionalConfig() { return additionalConfig; }
    }

    /**
     * Validation results
     */
    public static class ValidationResult {
        private final boolean valid;
        private final double qualityScore;
        private final int errorCount;
        private final int warningCount;
        private final int filesChecked;
        private final int linksChecked;
        private final int brokenLinksCount;
        private final int imagesChecked;
        private final int missingImagesCount;
        private final int accessibilityIssues;
        private final List<String> errors;
        private final List<String> warnings;
        private final Map<String, Object> metrics;

        public ValidationResult(boolean valid, double qualityScore, int errorCount,
                                int warningCount, int filesChecked, int linksChecked,
                                int brokenLinksCount, int imagesChecked, int missingImagesCount,
                                int accessibilityIssues, List<String> errors, List<String> warnings,
                                Map<String, Object> metrics) {
            this.valid = valid;
            this.qualityScore = qualityScore;
            this.errorCount = errorCount;
            this.warningCount = warningCount;
            this.filesChecked = filesChecked;
            this.linksChecked = linksChecked;
            this.brokenLinksCount = brokenLinksCount;
            this.imagesChecked = imagesChecked;
            this.missingImagesCount = missingImagesCount;
            this.accessibilityIssues = accessibilityIssues;
            this.errors = List.copyOf(errors);
            this.warnings = List.copyOf(warnings);
            this.metrics = Map.copyOf(metrics);
        }

        // Getters
        public boolean isValid() { return valid; }
        public double getQualityScore() { return qualityScore; }
        public int getErrorCount() { return errorCount; }
        public int getWarningCount() { return warningCount; }
        public int getFilesChecked() { return filesChecked; }
        public int getLinksChecked() { return linksChecked; }
        public int getBrokenLinksCount() { return brokenLinksCount; }
        public int getImagesChecked() { return imagesChecked; }
        public int getMissingImagesCount() { return missingImagesCount; }
        public int getAccessibilityIssues() { return accessibilityIssues; }
        public List<String> getErrors() { return errors; }
        public List<String> getWarnings() { return warnings; }
        public Map<String, Object> getMetrics() { return metrics; }

        public boolean hasErrors() { return !errors.isEmpty(); }
        public boolean hasWarnings() { return !warnings.isEmpty(); }

        public String getValidationSummary() {
            if (valid && errorCount == 0 && warningCount == 0) {
                return "✅ All validations passed";
            } else if (valid && warningCount > 0) {
                return String.format("⚠️  Passed with %d warning%s",
                        warningCount, warningCount == 1 ? "" : "s");
            } else {
                return String.format("❌ Failed with %d error%s",
                        errorCount, errorCount == 1 ? "" : "s");
            }
        }
    }

    /**
     * Quality report
     */
    public static class QualityReport {
        private final double overallScore;
        private final Map<String, Double> categoryScores;
        private final List<QualityIssue> issues;
        private final List<String> recommendations;
        private final String grade;

        public QualityReport(double overallScore, Map<String, Double> categoryScores,
                             List<QualityIssue> issues, List<String> recommendations) {
            this.overallScore = overallScore;
            this.categoryScores = Map.copyOf(categoryScores);
            this.issues = List.copyOf(issues);
            this.recommendations = List.copyOf(recommendations);
            this.grade = calculateGrade(overallScore);
        }

        public double getOverallScore() { return overallScore; }
        public Map<String, Double> getCategoryScores() { return categoryScores; }
        public List<QualityIssue> getIssues() { return issues; }
        public List<String> getRecommendations() { return recommendations; }
        public String getGrade() { return grade; }

        private String calculateGrade(double score) {
            if (score >= 9.0) return "A+";
            if (score >= 8.0) return "A";
            if (score >= 7.0) return "B";
            if (score >= 6.0) return "C";
            if (score >= 5.0) return "D";
            return "F";
        }

        public static class QualityIssue {
            private final String severity;
            private final String category;
            private final String message;
            private final String location;

            public QualityIssue(String severity, String category, String message, String location) {
                this.severity = severity;
                this.category = category;
                this.message = message;
                this.location = location;
            }

            public String getSeverity() { return severity; }
            public String getCategory() { return category; }
            public String getMessage() { return message; }
            public String getLocation() { return location; }
        }
    }

    /**
     * AI enhancement results
     */
    public static class AIEnhancementResult {
        private final String provider;
        private final String model;
        private final int enhancedMethods;
        private final int enhancedClasses;
        private final long processingTimeMs;
        private final double confidence;
        private final List<String> enhancements;
        private final int totalTokensUsed;
        private final double costEstimate;

        public AIEnhancementResult(String provider, String model, int enhancedMethods,
                                   int enhancedClasses, long processingTimeMs, double confidence,
                                   List<String> enhancements, int totalTokensUsed, double costEstimate) {
            this.provider = provider;
            this.model = model;
            this.enhancedMethods = enhancedMethods;
            this.enhancedClasses = enhancedClasses;
            this.processingTimeMs = processingTimeMs;
            this.confidence = confidence;
            this.enhancements = List.copyOf(enhancements);
            this.totalTokensUsed = totalTokensUsed;
            this.costEstimate = costEstimate;
        }

        public String getProvider() { return provider; }
        public String getModel() { return model; }
        public int getEnhancedMethods() { return enhancedMethods; }
        public int getEnhancedClasses() { return enhancedClasses; }
        public long getProcessingTimeMs() { return processingTimeMs; }
        public double getConfidence() { return confidence; }
        public List<String> getEnhancements() { return enhancements; }
        public int getTotalTokensUsed() { return totalTokensUsed; }
        public double getCostEstimate() { return costEstimate; }

        public String getFormattedProcessingTime() {
            if (processingTimeMs < 1000) return processingTimeMs + "ms";
            return String.format("%.1fs", processingTimeMs / 1000.0);
        }
    }

    /**
     * Generation summary for quick overview
     */
    public static class GenerationSummary {
        private final String projectName;
        private final int formatCount;
        private final int fileCount;
        private final int diagramCount;
        private final boolean successful;
        private final int errorCount;
        private final int warningCount;
        private final String totalTime;
        private final boolean hasAI;
        private final boolean hasValidation;

        public GenerationSummary(String projectName, int formatCount, int fileCount,
                                 int diagramCount, boolean successful, int errorCount,
                                 int warningCount, String totalTime, boolean hasAI,
                                 boolean hasValidation) {
            this.projectName = projectName;
            this.formatCount = formatCount;
            this.fileCount = fileCount;
            this.diagramCount = diagramCount;
            this.successful = successful;
            this.errorCount = errorCount;
            this.warningCount = warningCount;
            this.totalTime = totalTime;
            this.hasAI = hasAI;
            this.hasValidation = hasValidation;
        }

        public String getProjectName() { return projectName; }
        public int getFormatCount() { return formatCount; }
        public int getFileCount() { return fileCount; }
        public int getDiagramCount() { return diagramCount; }
        public boolean isSuccessful() { return successful; }
        public int getErrorCount() { return errorCount; }
        public int getWarningCount() { return warningCount; }
        public String getTotalTime() { return totalTime; }
        public boolean hasAI() { return hasAI; }
        public boolean hasValidation() { return hasValidation; }

        public String getStatusEmoji() {
            if (successful && errorCount == 0) return "✅";
            if (successful && errorCount == 0 && warningCount > 0) return "⚠️";
            return "❌";
        }
    }

    // === BUILDER PATTERN ===

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private ProjectInfo projectInfo;
        private Map<ExportFormat, String> generatedContent = new HashMap<>();
        private Map<ExportFormat, String> generatedFilePaths = new HashMap<>();
        private LocalDateTime generatedAt;
        private GenerationStatistics statistics;
        private GenerationConfig config;
        private ValidationResult validationResult;
        private Map<DiagramType, List<String>> diagramPaths = new HashMap<>();
        private Map<DiagramType, String> diagramContent = new HashMap<>();
        private QualityReport qualityReport;
        private AIEnhancementResult aiResult;
        private boolean successful = true;
        private List<String> errors = new ArrayList<>();
        private List<String> warnings = new ArrayList<>();

        public Builder projectInfo(ProjectInfo projectInfo) {
            this.projectInfo = projectInfo;
            return this;
        }

        public Builder generatedContent(Map<ExportFormat, String> content) {
            this.generatedContent = new HashMap<>(content);
            return this;
        }

        public Builder addContent(ExportFormat format, String content) {
            this.generatedContent.put(format, content);
            return this;
        }

        public Builder generatedFilePaths(Map<ExportFormat, String> filePaths) {
            this.generatedFilePaths = new HashMap<>(filePaths);
            return this;
        }

        public Builder addFilePath(ExportFormat format, String filePath) {
            this.generatedFilePaths.put(format, filePath);
            return this;
        }

        public Builder generatedAt(LocalDateTime generatedAt) {
            this.generatedAt = generatedAt;
            return this;
        }

        public Builder statistics(GenerationStatistics statistics) {
            this.statistics = statistics;
            return this;
        }

        public Builder config(GenerationConfig config) {
            this.config = config;
            return this;
        }

        public Builder validationResult(ValidationResult validationResult) {
            this.validationResult = validationResult;
            return this;
        }

        public Builder diagramPaths(Map<DiagramType, List<String>> diagramPaths) {
            this.diagramPaths = new HashMap<>(diagramPaths);
            return this;
        }

        public Builder addDiagramPaths(DiagramType type, List<String> paths) {
            this.diagramPaths.put(type, new ArrayList<>(paths));
            return this;
        }

        public Builder diagramContent(Map<DiagramType, String> diagramContent) {
            this.diagramContent = new HashMap<>(diagramContent);
            return this;
        }

        public Builder addDiagramContent(DiagramType type, String content) {
            this.diagramContent.put(type, content);
            return this;
        }

        public Builder qualityReport(QualityReport qualityReport) {
            this.qualityReport = qualityReport;
            return this;
        }

        public Builder aiResult(AIEnhancementResult aiResult) {
            this.aiResult = aiResult;
            return this;
        }

        public Builder successful(boolean successful) {
            this.successful = successful;
            return this;
        }

        public Builder errors(List<String> errors) {
            this.errors = new ArrayList<>(errors);
            return this;
        }

        public Builder addError(String error) {
            this.errors.add(error);
            return this;
        }

        public Builder warnings(List<String> warnings) {
            this.warnings = new ArrayList<>(warnings);
            return this;
        }

        public Builder addWarning(String warning) {
            this.warnings.add(warning);
            return this;
        }

        public DocumentationBundle build() {
            if (projectInfo == null) {
                throw new IllegalArgumentException("ProjectInfo cannot be null");
            }

            return new DocumentationBundle(this);
        }
    }

    @Override
    public String toString() {
        return String.format("DocumentationBundle{project='%s', formats=%d, files=%d, successful=%s, generatedAt=%s}",
                projectInfo.getProjectName(), generatedContent.size(), getTotalFileCount(),
                successful, getFormattedGeneratedAt());
    }
}
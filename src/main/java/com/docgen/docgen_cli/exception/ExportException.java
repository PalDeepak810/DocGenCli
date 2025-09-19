package com.docgen.docgen_cli.exception;


import com.docgen.docgen_cli.modals.ErrorCode;
import com.docgen.docgen_cli.modals.ErrorSeverity;
import com.docgen.docgen_cli.modals.ExportFormat;
import com.docgen.docgen_cli.modals.ExportContext;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.*;

/**
 * Specialized exception for export-related errors in DocGenCLI.
 * This exception provides detailed context about export format issues,
 * file system problems, template processing failures, asset optimization errors,
 * and multi-format export orchestration problems.
 *
 * Features:
 * - Export format-specific error context and metadata
 * - File system operation tracking and diagnostics
 * - Template processing error analysis
 * - Asset optimization and bundling issue handling
 * - Output validation and quality control errors
 * - Multi-format export coordination problems
 * - Performance monitoring and optimization hints
 * - Storage and compression error management
 * - Theme and styling issue detection
 * - Recovery strategies for export failures
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public class ExportException extends DocGenException {

    private static final long serialVersionUID = 1L;

    // === EXPORT-SPECIFIC PROPERTIES ===

    private final ExportFormat exportFormat;
    private final Path outputPath;
    private final ExportContext exportContext;
    private final Map<String, Object> exportMetrics;
    private final List<Path> generatedFiles;
    private final List<Path> failedFiles;
    private final Map<String, String> formatSpecificData;
    private final List<String> validationErrors;
    private final Duration exportDuration;
    private final Long outputSizeBytes;
    private final String templateName;
    private final String themeName;
    private final Map<String, Object> assetInfo;

    // === CONSTRUCTORS ===

    /**
     * Basic constructor with export format and message
     */
    public ExportException(ExportFormat exportFormat, String message) {
        super(ErrorCode.EXPORT_ERROR, message);
        this.exportFormat = exportFormat;
        this.outputPath = null;
        this.exportContext = null;
        this.exportMetrics = new HashMap<>();
        this.generatedFiles = new ArrayList<>();
        this.failedFiles = new ArrayList<>();
        this.formatSpecificData = new HashMap<>();
        this.validationErrors = new ArrayList<>();
        this.exportDuration = null;
        this.outputSizeBytes = null;
        this.templateName = "unknown";
        this.themeName = "default";
        this.assetInfo = new HashMap<>();
        initializeExportContext();
    }

    /**
     * Constructor with export format, message, and cause
     */
    public ExportException(ExportFormat exportFormat, String message, Throwable cause) {
        super(ErrorCode.EXPORT_ERROR, message, cause);
        this.exportFormat = exportFormat;
        this.outputPath = null;
        this.exportContext = null;
        this.exportMetrics = new HashMap<>();
        this.generatedFiles = new ArrayList<>();
        this.failedFiles = new ArrayList<>();
        this.formatSpecificData = new HashMap<>();
        this.validationErrors = new ArrayList<>();
        this.exportDuration = null;
        this.outputSizeBytes = null;
        this.templateName = "unknown";
        this.themeName = "default";
        this.assetInfo = new HashMap<>();
        initializeExportContext();
    }

    /**
     * Comprehensive constructor with all export details
     */
    public ExportException(ErrorCode errorCode, ErrorSeverity severity,
                           ExportFormat exportFormat, Path outputPath, String message,
                           Throwable cause, ExportContext exportContext,
                           Map<String, Object> exportMetrics,
                           List<Path> generatedFiles, List<Path> failedFiles,
                           Duration exportDuration, Long outputSizeBytes,
                           String templateName, String themeName) {
        super(errorCode, severity, "ExportService", message, cause,
                createExportContext(exportFormat, outputPath, exportContext, exportMetrics),
                createExportSuggestions(errorCode, exportFormat, outputPath));

        this.exportFormat = exportFormat;
        this.outputPath = outputPath;
        this.exportContext = exportContext;
        this.exportMetrics = exportMetrics != null ? new HashMap<>(exportMetrics) : new HashMap<>();
        this.generatedFiles = generatedFiles != null ? new ArrayList<>(generatedFiles) : new ArrayList<>();
        this.failedFiles = failedFiles != null ? new ArrayList<>(failedFiles) : new ArrayList<>();
        this.formatSpecificData = new HashMap<>();
        this.validationErrors = new ArrayList<>();
        this.exportDuration = exportDuration;
        this.outputSizeBytes = outputSizeBytes;
        this.templateName = templateName != null ? templateName : "unknown";
        this.themeName = themeName != null ? themeName : "default";
        this.assetInfo = new HashMap<>();

        initializeExportContext();
    }

    // === BUILDER PATTERN ===

    public static class Builder {
        private ErrorCode errorCode = ErrorCode.EXPORT_ERROR;
        private ErrorSeverity severity;
        private ExportFormat exportFormat;
        private Path outputPath;
        private String message;
        private Throwable cause;
        private ExportContext exportContext;
        private Map<String, Object> exportMetrics = new HashMap<>();
        private List<Path> generatedFiles = new ArrayList<>();
        private List<Path> failedFiles = new ArrayList<>();
        private Map<String, String> formatSpecificData = new HashMap<>();
        private List<String> validationErrors = new ArrayList<>();
        private Duration exportDuration;
        private Long outputSizeBytes;
        private String templateName;
        private String themeName;
        private Map<String, Object> assetInfo = new HashMap<>();

        public Builder(ExportFormat exportFormat) {
            this.exportFormat = exportFormat;
        }

        public Builder errorCode(ErrorCode errorCode) {
            this.errorCode = errorCode;
            return this;
        }

        public Builder severity(ErrorSeverity severity) {
            this.severity = severity;
            return this;
        }

        public Builder outputPath(Path outputPath) {
            this.outputPath = outputPath;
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

        public Builder exportContext(ExportContext exportContext) {
            this.exportContext = exportContext;
            return this;
        }

        public Builder metric(String key, Object value) {
            this.exportMetrics.put(key, value);
            return this;
        }

        public Builder metrics(Map<String, Object> metrics) {
            if (metrics != null) {
                this.exportMetrics.putAll(metrics);
            }
            return this;
        }

        public Builder generatedFile(Path filePath) {
            this.generatedFiles.add(filePath);
            return this;
        }

        public Builder generatedFiles(List<Path> files) {
            if (files != null) {
                this.generatedFiles.addAll(files);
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

        public Builder formatData(String key, String value) {
            this.formatSpecificData.put(key, value);
            return this;
        }

        public Builder formatData(Map<String, String> data) {
            if (data != null) {
                this.formatSpecificData.putAll(data);
            }
            return this;
        }

        public Builder validationError(String error) {
            this.validationErrors.add(error);
            return this;
        }

        public Builder validationErrors(List<String> errors) {
            if (errors != null) {
                this.validationErrors.addAll(errors);
            }
            return this;
        }

        public Builder exportDuration(Duration duration) {
            this.exportDuration = duration;
            return this;
        }

        public Builder outputSize(Long sizeBytes) {
            this.outputSizeBytes = sizeBytes;
            return this;
        }

        public Builder templateName(String templateName) {
            this.templateName = templateName;
            return this;
        }

        public Builder themeName(String themeName) {
            this.themeName = themeName;
            return this;
        }

        public Builder assetInfo(String key, Object value) {
            this.assetInfo.put(key, value);
            return this;
        }

        public Builder assetInfo(Map<String, Object> info) {
            if (info != null) {
                this.assetInfo.putAll(info);
            }
            return this;
        }

        public ExportException build() {
            ExportException exception = new ExportException(errorCode, severity, exportFormat, outputPath,
                    message, cause, exportContext, exportMetrics,
                    generatedFiles, failedFiles, exportDuration,
                    outputSizeBytes, templateName, themeName);

            exception.formatSpecificData.putAll(this.formatSpecificData);
            exception.validationErrors.addAll(this.validationErrors);
            exception.assetInfo.putAll(this.assetInfo);

            return exception;
        }
    }

    // === FACTORY METHODS ===

    /**
     * Create exception for output directory not writable
     */
    public static ExportException outputDirectoryNotWritable(Path outputPath, ExportFormat format) {
        return new Builder(format)
                .errorCode(ErrorCode.OUTPUT_DIRECTORY_NOT_WRITABLE)
                .severity(ErrorSeverity.CRITICAL)
                .outputPath(outputPath)
                .message(String.format("Cannot write to output directory: %s", outputPath))
                .build()
                .withExportSuggestions(Arrays.asList(
                        "Verify output directory exists and is writable",
                        "Check file permissions for the output directory",
                        "Ensure sufficient disk space is available",
                        "Try creating directory with proper permissions",
                        "Run with elevated privileges if necessary"
                ));
    }

    /**
     * Create exception for unsupported export format
     */
    public static ExportException unsupportedExportFormat(ExportFormat format, String reason) {
        return new Builder(format)
                .errorCode(ErrorCode.EXPORT_FORMAT_UNSUPPORTED)
                .severity(ErrorSeverity.HIGH)
                .message(String.format("Export format %s is not supported: %s", format.getDisplayName(), reason))
                .formatData("unsupportedReason", reason)
                .build()
                .withExportSuggestions(Arrays.asList(
                        "Check if format is enabled in configuration",
                        "Verify format-specific dependencies are installed",
                        "Review supported export formats in documentation",
                        "Consider using alternative export format",
                        "Update to newer version that supports this format"
                ));
    }

    /**
     * Create exception for export size exceeded
     */
    public static ExportException exportSizeExceeded(ExportFormat format, long actualSize,
                                                     long maxSize, Path outputPath) {
        return new Builder(format)
                .errorCode(ErrorCode.EXPORT_SIZE_EXCEEDED)
                .severity(ErrorSeverity.HIGH)
                .outputPath(outputPath)
                .message(String.format("Export size %s exceeds maximum allowed %s",
                        formatBytes(actualSize), formatBytes(maxSize)))
                .outputSize(actualSize)
                .metric("maxSizeBytes", maxSize)
                .metric("sizeExceededBy", actualSize - maxSize)
                .metric("sizeExceededPercentage", (double) actualSize / maxSize * 100)
                .build()
                .withExportSuggestions(Arrays.asList(
                        "Reduce content scope or complexity",
                        "Optimize images and assets to reduce size",
                        "Enable compression for export format",
                        "Split export into multiple smaller files",
                        "Increase size limits in configuration",
                        "Remove unnecessary sections or details"
                ));
    }

    /**
     * Create exception for template processing error during export
     */
    public static ExportException templateProcessingError(ExportFormat format, String templateName,
                                                          String templateError, Throwable cause) {
        return new Builder(format)
                .errorCode(ErrorCode.TEMPLATE_PROCESSING_ERROR)
                .severity(ErrorSeverity.MEDIUM)
                .templateName(templateName)
                .message(String.format("Template processing failed for %s export: %s",
                        format.getDisplayName(), templateError))
                .cause(cause)
                .formatData("templateError", templateError)
                .build()
                .withExportSuggestions(Arrays.asList(
                        "Check template syntax and structure",
                        "Verify template variables and data model",
                        "Review template compatibility with format",
                        "Try using default template for this format",
                        "Check template file permissions and accessibility",
                        "Validate template against format requirements"
                ));
    }

    /**
     * Create exception for asset processing error
     */
    public static ExportException assetProcessingError(ExportFormat format, List<Path> failedAssets,
                                                       String assetError, Throwable cause) {
        return new Builder(format)
                .errorCode(ErrorCode.ASSET_PROCESSING_ERROR)
                .severity(ErrorSeverity.MEDIUM)
                .message(String.format("Asset processing failed during %s export: %s",
                        format.getDisplayName(), assetError))
                .cause(cause)
                .failedFiles(failedAssets)
                .metric("failedAssetCount", failedAssets.size())
                .assetInfo("processingError", assetError)
                .build()
                .withExportSuggestions(Arrays.asList(
                        "Check asset file formats and compatibility",
                        "Verify asset optimization tools are available",
                        "Review asset file permissions and accessibility",
                        "Try disabling asset optimization temporarily",
                        "Check for corrupted or invalid asset files",
                        "Ensure sufficient memory for asset processing"
                ));
    }

    /**
     * Create exception for validation errors during export
     */
    public static ExportException validationError(ExportFormat format, List<String> validationErrors,
                                                  Path outputPath) {
        return new Builder(format)
                .errorCode(ErrorCode.VALIDATION_ERROR)
                .severity(ErrorSeverity.LOW)
                .outputPath(outputPath)
                .message(String.format("%d validation error%s found in %s export",
                        validationErrors.size(),
                        validationErrors.size() == 1 ? "" : "s",
                        format.getDisplayName()))
                .validationErrors(validationErrors)
                .metric("validationErrorCount", validationErrors.size())
                .build()
                .withExportSuggestions(Arrays.asList(
                        "Review and fix validation issues in output",
                        "Adjust validation rules if too strict",
                        "Check content quality and completeness",
                        "Verify format-specific requirements",
                        "Consider disabling strict validation mode",
                        "Review generated content for issues"
                ));
    }

    /**
     * Create exception for multi-format export coordination error
     */
    public static ExportException multiFormatExportError(List<ExportFormat> failedFormats,
                                                         Map<ExportFormat, Exception> formatErrors,
                                                         Path outputPath) {
        String message = String.format("Multi-format export failed for %d format%s",
                failedFormats.size(),
                failedFormats.size() == 1 ? "" : "s");

        ExportException exception = new Builder(failedFormats.get(0))
                .errorCode(ErrorCode.EXPORT_ERROR)
                .severity(ErrorSeverity.HIGH)
                .outputPath(outputPath)
                .message(message)
                .metric("failedFormatCount", failedFormats.size())
                .metric("totalFormatCount", formatErrors.size())
                .build();

        // Add format-specific error details
        for (ExportFormat format : failedFormats) {
            Exception formatError = formatErrors.get(format);
            if (formatError != null) {
                exception.withFormatData(format.name() + "_error", formatError.getMessage());
            }
        }

        return exception.withExportSuggestions(Arrays.asList(
                "Check individual format configurations",
                "Verify format-specific templates and themes",
                "Review format compatibility and dependencies",
                "Try exporting formats individually to isolate issues",
                "Check system resources during multi-format export",
                "Consider reducing concurrent format processing"
        ));
    }

    /**
     * Create exception for disk space insufficient error
     */
    public static ExportException diskSpaceInsufficient(ExportFormat format, Path outputPath,
                                                        long requiredBytes, long availableBytes) {
        return new Builder(format)
                .errorCode(ErrorCode.DISK_SPACE_INSUFFICIENT)
                .severity(ErrorSeverity.CRITICAL)
                .outputPath(outputPath)
                .message(String.format("Insufficient disk space: need %s, have %s",
                        formatBytes(requiredBytes), formatBytes(availableBytes)))
                .metric("requiredBytes", requiredBytes)
                .metric("availableBytes", availableBytes)
                .metric("shortfallBytes", requiredBytes - availableBytes)
                .build()
                .withExportSuggestions(Arrays.asList(
                        "Free up disk space on the target drive",
                        "Choose different output location with more space",
                        "Enable compression to reduce output size",
                        "Clean up temporary files and caches",
                        "Remove unnecessary files from output directory",
                        "Split export into multiple smaller parts"
                ));
    }

    // === GETTERS ===

    public ExportFormat getExportFormat() { return exportFormat; }

    public Path getOutputPath() { return outputPath; }

    public ExportContext getExportContext() { return exportContext; }

    public Map<String, Object> getExportMetrics() { return Collections.unmodifiableMap(exportMetrics); }

    public List<Path> getGeneratedFiles() { return Collections.unmodifiableList(generatedFiles); }

    public List<Path> getFailedFiles() { return Collections.unmodifiableList(failedFiles); }

    public Map<String, String> getFormatSpecificData() { return Collections.unmodifiableMap(formatSpecificData); }

    public List<String> getValidationErrors() { return Collections.unmodifiableList(validationErrors); }

    public Duration getExportDuration() { return exportDuration; }

    public Long getOutputSizeBytes() { return outputSizeBytes; }

    public String getTemplateName() { return templateName; }

    public String getThemeName() { return themeName; }

    public Map<String, Object> getAssetInfo() { return Collections.unmodifiableMap(assetInfo); }

    // === UTILITY METHODS ===

    /**
     * Add export-specific recovery suggestions
     */
    public ExportException withExportSuggestions(List<String> suggestions) {
        suggestions.forEach(this::withSuggestion);
        return this;
    }

    /**
     * Add export metric
     */
    public ExportException withExportMetric(String key, Object value) {
        this.exportMetrics.put(key, value);
        this.withContext(key, value);
        return this;
    }

    /**
     * Add format-specific data
     */
    public ExportException withFormatData(String key, String value) {
        this.formatSpecificData.put(key, value);
        return this;
    }

    /**
     * Add validation error
     */
    public ExportException withValidationError(String error) {
        this.validationErrors.add(error);
        return this;
    }

    /**
     * Add asset information
     */
    public ExportException withAssetInfo(String key, Object value) {
        this.assetInfo.put(key, value);
        return this;
    }

    /**
     * Check if exception is related to file system issues
     */
    public boolean isFileSystemError() {
        return getErrorCode() == ErrorCode.OUTPUT_DIRECTORY_NOT_WRITABLE ||
                getErrorCode() == ErrorCode.FILE_IO_ERROR ||
                getErrorCode() == ErrorCode.DISK_SPACE_INSUFFICIENT;
    }

    /**
     * Check if exception is related to template processing
     */
    public boolean isTemplateError() {
        return getErrorCode() == ErrorCode.TEMPLATE_PROCESSING_ERROR ||
                getMessage().toLowerCase().contains("template");
    }

    /**
     * Check if exception is related to asset processing
     */
    public boolean isAssetError() {
        return getErrorCode() == ErrorCode.ASSET_PROCESSING_ERROR ||
                !failedFiles.isEmpty() ||
                assetInfo.containsKey("processingError");
    }

    /**
     * Check if exception is related to validation
     */
    public boolean isValidationError() {
        return getErrorCode() == ErrorCode.VALIDATION_ERROR ||
                !validationErrors.isEmpty();
    }

    /**
     * Check if exception is related to size limits
     */
    public boolean isSizeError() {
        return getErrorCode() == ErrorCode.EXPORT_SIZE_EXCEEDED ||
                getMessage().toLowerCase().contains("size exceeded");
    }

    /**
     * Get count of generated files
     */
    public int getGeneratedFileCount() {
        return generatedFiles.size();
    }

    /**
     * Get count of failed files
     */
    public int getFailedFileCount() {
        return failedFiles.size();
    }

    /**
     * Get count of validation errors
     */
    public int getValidationErrorCount() {
        return validationErrors.size();
    }

    /**
     * Get export success rate (percentage)
     */
    public double getExportSuccessRate() {
        int total = generatedFiles.size() + failedFiles.size();
        if (total == 0) return 0.0;
        return (double) generatedFiles.size() / total * 100.0;
    }

    /**
     * Get export performance summary
     */
    public String getExportPerformanceSummary() {
        StringBuilder summary = new StringBuilder();

        summary.append("Export Performance Summary:\n");
        summary.append("==========================\n");
        summary.append("Format: ").append(exportFormat.getDisplayName()).append("\n");
        summary.append("Template: ").append(templateName).append("\n");
        summary.append("Theme: ").append(themeName).append("\n");

        if (exportDuration != null) {
            summary.append("Duration: ").append(exportDuration.toMillis()).append("ms\n");
        }

        if (outputSizeBytes != null) {
            summary.append("Output Size: ").append(formatBytes(outputSizeBytes)).append("\n");
        }

        summary.append("Success Rate: ").append(String.format("%.1f%%", getExportSuccessRate())).append("\n");
        summary.append("Generated Files: ").append(generatedFiles.size()).append("\n");
        summary.append("Failed Files: ").append(failedFiles.size()).append("\n");
        summary.append("Validation Errors: ").append(validationErrors.size()).append("\n");

        return summary.toString();
    }

    /**
     * Get detailed export analysis
     */
    public String getExportAnalysis() {
        StringBuilder analysis = new StringBuilder();

        analysis.append("Export Analysis Report:\n");
        analysis.append("======================\n");
        analysis.append("Format: ").append(exportFormat.getDisplayName()).append("\n");
        analysis.append("Error Type: ").append(getErrorCode().getDisplayName()).append("\n");
        analysis.append("Severity: ").append(getSeverity().getFormattedDisplay()).append("\n");

        if (outputPath != null) {
            analysis.append("Output Path: ").append(outputPath).append("\n");
        }

        // Error classification
        analysis.append("\nError Classification:\n");
        analysis.append("  File System Error: ").append(isFileSystemError() ? "Yes" : "No").append("\n");
        analysis.append("  Template Error: ").append(isTemplateError() ? "Yes" : "No").append("\n");
        analysis.append("  Asset Error: ").append(isAssetError() ? "Yes" : "No").append("\n");
        analysis.append("  Validation Error: ").append(isValidationError() ? "Yes" : "No").append("\n");
        analysis.append("  Size Error: ").append(isSizeError() ? "Yes" : "No").append("\n");

        // Detailed metrics
        if (!exportMetrics.isEmpty()) {
            analysis.append("\nExport Metrics:\n");
            exportMetrics.forEach((key, value) ->
                    analysis.append("  ").append(key).append(": ").append(value).append("\n"));
        }

        // Failed files details
        if (!failedFiles.isEmpty()) {
            analysis.append("\nFailed Files:\n");
            failedFiles.forEach(file ->
                    analysis.append("  • ").append(file.toString()).append("\n"));
        }

        // Validation errors details
        if (!validationErrors.isEmpty()) {
            analysis.append("\nValidation Errors:\n");
            validationErrors.forEach(error ->
                    analysis.append("  • ").append(error).append("\n"));
        }

        return analysis.toString();
    }

    /**
     * Get export diagnostics for monitoring and debugging
     */
    public Map<String, Object> getExportDiagnostics() {
        Map<String, Object> diagnostics = new HashMap<>(toJson());

        diagnostics.put("exportFormat", exportFormat.name());
        diagnostics.put("formatDisplayName", exportFormat.getDisplayName());
        diagnostics.put("outputPath", outputPath != null ? outputPath.toString() : null);
        diagnostics.put("templateName", templateName);
        diagnostics.put("themeName", themeName);
        diagnostics.put("exportDurationMs", exportDuration != null ? exportDuration.toMillis() : null);
        diagnostics.put("outputSizeBytes", outputSizeBytes);
        diagnostics.put("generatedFileCount", generatedFiles.size());
        diagnostics.put("failedFileCount", failedFiles.size());
        diagnostics.put("validationErrorCount", validationErrors.size());
        diagnostics.put("exportSuccessRate", getExportSuccessRate());
        diagnostics.put("exportMetrics", exportMetrics);
        diagnostics.put("formatSpecificData", formatSpecificData);
        diagnostics.put("assetInfo", assetInfo);

        // Add error classification
        diagnostics.put("isFileSystemError", isFileSystemError());
        diagnostics.put("isTemplateError", isTemplateError());
        diagnostics.put("isAssetError", isAssetError());
        diagnostics.put("isValidationError", isValidationError());
        diagnostics.put("isSizeError", isSizeError());

        // Add file lists (as strings for JSON serialization)
        diagnostics.put("generatedFiles", generatedFiles.stream()
                .map(Path::toString)
                .toList());
        diagnostics.put("failedFiles", failedFiles.stream()
                .map(Path::toString)
                .toList());
        diagnostics.put("validationErrors", new ArrayList<>(validationErrors));

        return diagnostics;
    }

    // === PRIVATE HELPER METHODS ===

    private void initializeExportContext() {
        withContext("exportFormat", exportFormat.name());
        withContext("formatDisplayName", exportFormat.getDisplayName());
        if (outputPath != null) {
            withContext("outputPath", outputPath.toString());
        }
        withContext("templateName", templateName);
        withContext("themeName", themeName);
        withContext("generatedFileCount", generatedFiles.size());
        withContext("failedFileCount", failedFiles.size());
        withContext("validationErrorCount", validationErrors.size());
    }

    private static Map<String, Object> createExportContext(ExportFormat exportFormat, Path outputPath,
                                                           ExportContext exportContext,
                                                           Map<String, Object> exportMetrics) {
        Map<String, Object> context = new HashMap<>();

        if (exportFormat != null) {
            context.put("exportFormat", exportFormat.name());
            context.put("formatDisplayName", exportFormat.getDisplayName());
        }
        if (outputPath != null) {
            context.put("outputPath", outputPath.toString());
        }
        if (exportContext != null) {
            context.put("exportType", exportContext.getExportType());
            context.put("contentType", exportContext.getContentType());
        }
        if (exportMetrics != null) {
            context.putAll(exportMetrics);
        }

        return context;
    }

    private static List<String> createExportSuggestions(ErrorCode errorCode, ExportFormat exportFormat,
                                                        Path outputPath) {
        List<String> suggestions = new ArrayList<>();

        switch (errorCode) {
            case OUTPUT_DIRECTORY_NOT_WRITABLE -> {
                suggestions.add("Verify output directory exists and is writable");
                suggestions.add("Check file permissions for the output directory");
                suggestions.add("Ensure sufficient disk space is available");
            }
            case EXPORT_FORMAT_UNSUPPORTED -> {
                suggestions.add("Check if format is enabled in configuration");
                suggestions.add("Verify format-specific dependencies are installed");
                suggestions.add("Consider using alternative export format");
            }
            case EXPORT_SIZE_EXCEEDED -> {
                suggestions.add("Reduce content scope or complexity");
                suggestions.add("Enable compression for export format");
                suggestions.add("Split export into multiple smaller files");
            }
            case TEMPLATE_PROCESSING_ERROR -> {
                suggestions.add("Check template syntax and structure");
                suggestions.add("Verify template variables and data model");
                suggestions.add("Try using default template for this format");
            }
            case ASSET_PROCESSING_ERROR -> {
                suggestions.add("Check asset file formats and compatibility");
                suggestions.add("Try disabling asset optimization temporarily");
                suggestions.add("Ensure sufficient memory for asset processing");
            }
            default -> {
                suggestions.add("Review export configuration and settings");
                suggestions.add("Check format-specific requirements and dependencies");
                suggestions.add("Try exporting to different format to isolate issue");
            }
        }

        return suggestions;
    }

    /**
     * Format bytes to human-readable string
     */
    private static String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
        return String.format("%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0));
    }

    // === ENHANCED STRING REPRESENTATION ===

    @Override
    public String toString() {
        return String.format("ExportException[%s:%s] %s (Format: %s, Output: %s, Files: %d/%d)",
                getErrorCode().getCode(),
                getSeverity().name(),
                getMessage(),
                exportFormat.getDisplayName(),
                outputPath != null ? outputPath.getFileName() : "unknown",
                generatedFiles.size(),
                generatedFiles.size() + failedFiles.size());
    }
}

// === SUPPORTING CLASSES ===

/**
 * Context information for export operations
 */
class ExportContext {
    private final String exportType;
    private final String contentType;
    private final Map<String, Object> parameters;
    private final LocalDateTime exportStartTime;
    private final boolean enableValidation;
    private final boolean enableOptimization;

    public ExportContext(String exportType, String contentType, Map<String, Object> parameters,
                         boolean enableValidation, boolean enableOptimization) {
        this.exportType = exportType;
        this.contentType = contentType;
        this.parameters = parameters != null ? new HashMap<>(parameters) : new HashMap<>();
        this.exportStartTime = LocalDateTime.now();
        this.enableValidation = enableValidation;
        this.enableOptimization = enableOptimization;
    }

    // Getters
    public String getExportType() { return exportType; }
    public String getContentType() { return contentType; }
    public Map<String, Object> getParameters() { return Collections.unmodifiableMap(parameters); }
    public LocalDateTime getExportStartTime() { return exportStartTime; }
    public boolean isEnableValidation() { return enableValidation; }
    public boolean isEnableOptimization() { return enableOptimization; }

    @Override
    public String toString() {
        return String.format("ExportContext[type=%s, contentType=%s, validation=%s, optimization=%s]",
                exportType, contentType, enableValidation, enableOptimization);
    }
}
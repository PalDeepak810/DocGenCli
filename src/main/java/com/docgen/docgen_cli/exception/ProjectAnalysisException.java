package com.docgen.docgen_cli.exception;


import com.docgen.docgen_cli.modals.ErrorCode;
import com.docgen.docgen_cli.modals.ErrorSeverity;
import com.docgen.docgen_cli.modals.ProjectAnalysisContext;

import java.nio.file.Path;
import java.util.*;

/**
 * Specialized exception for project analysis-related errors in DocGenCLI.
 * This exception provides detailed context about project structure, source code issues,
 * compilation problems, dependency resolution failures, and other analysis-specific errors.
 *
 * Features:
 * - Project-specific error context and metadata
 * - Source file and line number tracking
 * - Compilation error details and suggestions
 * - Dependency resolution problem analysis
 * - Package and class structure validation
 * - Build tool integration error handling
 * - Performance analysis and optimization hints
 * - Recovery strategies for common project issues
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public class ProjectAnalysisException extends DocGenException {

    private static final long serialVersionUID = 1L;

    // === PROJECT-SPECIFIC PROPERTIES ===

    private final Path projectPath;
    private final String projectType;
    private final List<Path> affectedFiles;
    private final Map<String, Object> analysisMetrics;
    private final Set<String> missingDependencies;
    private final List<CompilationError> compilationErrors;
    private final Map<String, String> buildToolInfo;

    // === CONSTRUCTORS ===

    /**
     * Basic constructor with project path and message
     */
    public ProjectAnalysisException(Path projectPath, String message) {
        super(ErrorCode.PROJECT_ANALYSIS_ERROR, message);
        this.projectPath = projectPath;
        this.projectType = "unknown";
        this.affectedFiles = new ArrayList<>();
        this.analysisMetrics = new HashMap<>();
        this.missingDependencies = new HashSet<>();
        this.compilationErrors = new ArrayList<>();
        this.buildToolInfo = new HashMap<>();
        initializeProjectContext();
    }

    /**
     * Constructor with project path, message, and cause
     */
    public ProjectAnalysisException(Path projectPath, String message, Throwable cause) {
        super(ErrorCode.PROJECT_ANALYSIS_ERROR, message, cause);
        this.projectPath = projectPath;
        this.projectType = "unknown";
        this.affectedFiles = new ArrayList<>();
        this.analysisMetrics = new HashMap<>();
        this.missingDependencies = new HashSet<>();
        this.compilationErrors = new ArrayList<>();
        this.buildToolInfo = new HashMap<>();
        initializeProjectContext();
    }

    /**
     * Comprehensive constructor with all project analysis details
     */
    public ProjectAnalysisException(ErrorCode errorCode, ErrorSeverity severity,
                                    Path projectPath, String projectType, String message,
                                    Throwable cause, List<Path> affectedFiles,
                                    Map<String, Object> analysisMetrics,
                                    Set<String> missingDependencies,
                                    List<CompilationError> compilationErrors) {
        super(errorCode, severity, "ProjectAnalysisService", message, cause,
                createProjectContext(projectPath, projectType, affectedFiles, analysisMetrics),
                createProjectSuggestions(errorCode, projectPath, affectedFiles));

        this.projectPath = projectPath;
        this.projectType = projectType != null ? projectType : "unknown";
        this.affectedFiles = affectedFiles != null ? new ArrayList<>(affectedFiles) : new ArrayList<>();
        this.analysisMetrics = analysisMetrics != null ? new HashMap<>(analysisMetrics) : new HashMap<>();
        this.missingDependencies = missingDependencies != null ? new HashSet<>(missingDependencies) : new HashSet<>();
        this.compilationErrors = compilationErrors != null ? new ArrayList<>(compilationErrors) : new ArrayList<>();
        this.buildToolInfo = new HashMap<>();

        initializeProjectContext();
    }

    // === BUILDER PATTERN ===

    public static class Builder {
        private ErrorCode errorCode = ErrorCode.PROJECT_ANALYSIS_ERROR;
        private ErrorSeverity severity;
        private Path projectPath;
        private String projectType;
        private String message;
        private Throwable cause;
        private List<Path> affectedFiles = new ArrayList<>();
        private Map<String, Object> analysisMetrics = new HashMap<>();
        private Set<String> missingDependencies = new HashSet<>();
        private List<CompilationError> compilationErrors = new ArrayList<>();

        public Builder(Path projectPath) {
            this.projectPath = projectPath;
        }

        public Builder errorCode(ErrorCode errorCode) {
            this.errorCode = errorCode;
            return this;
        }

        public Builder severity(ErrorSeverity severity) {
            this.severity = severity;
            return this;
        }

        public Builder projectType(String projectType) {
            this.projectType = projectType;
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

        public Builder affectedFile(Path filePath) {
            this.affectedFiles.add(filePath);
            return this;
        }

        public Builder affectedFiles(List<Path> files) {
            if (files != null) {
                this.affectedFiles.addAll(files);
            }
            return this;
        }

        public Builder metric(String key, Object value) {
            this.analysisMetrics.put(key, value);
            return this;
        }

        public Builder metrics(Map<String, Object> metrics) {
            if (metrics != null) {
                this.analysisMetrics.putAll(metrics);
            }
            return this;
        }

        public Builder missingDependency(String dependency) {
            this.missingDependencies.add(dependency);
            return this;
        }

        public Builder missingDependencies(Set<String> dependencies) {
            if (dependencies != null) {
                this.missingDependencies.addAll(dependencies);
            }
            return this;
        }

        public Builder compilationError(CompilationError error) {
            this.compilationErrors.add(error);
            return this;
        }

        public Builder compilationErrors(List<CompilationError> errors) {
            if (errors != null) {
                this.compilationErrors.addAll(errors);
            }
            return this;
        }

        public ProjectAnalysisException build() {
            return new ProjectAnalysisException(errorCode, severity, projectPath, projectType,
                    message, cause, affectedFiles, analysisMetrics,
                    missingDependencies, compilationErrors);
        }
    }

    // === FACTORY METHODS ===

    /**
     * Create exception for project path not found
     */
    public static ProjectAnalysisException projectNotFound(Path projectPath) {
        return new Builder(projectPath)
                .errorCode(ErrorCode.PROJECT_PATH_NOT_FOUND)
                .severity(ErrorSeverity.CRITICAL)
                .message(String.format("Project directory not found: %s", projectPath))
                .build()
                .withProjectSuggestions(Arrays.asList(
                        "Verify the project path exists and is accessible",
                        "Check file permissions for the project directory",
                        "Ensure the path is correct and not a symbolic link",
                        "Try using an absolute path instead of relative path"
                ));
    }

    /**
     * Create exception for no Java files found
     */
    public static ProjectAnalysisException noJavaFilesFound(Path projectPath, String projectType) {
        return new Builder(projectPath)
                .errorCode(ErrorCode.NO_JAVA_FILES_FOUND)
                .severity(ErrorSeverity.HIGH)
                .projectType(projectType)
                .message("No compilable Java source files found in project")
                .metric("totalFilesScanned", 0)
                .metric("javaFilesFound", 0)
                .build()
                .withProjectSuggestions(Arrays.asList(
                        "Ensure the project contains Java source files (.java)",
                        "Check if source files are in the correct directory structure",
                        "Verify source directories are not excluded from analysis",
                        "For Maven projects, check src/main/java directory",
                        "For Gradle projects, check src/main/java directory",
                        "Review project configuration and source paths"
                ));
    }

    /**
     * Create exception for compilation errors
     */
    public static ProjectAnalysisException compilationErrors(Path projectPath,
                                                             List<CompilationError> errors) {
        int errorCount = errors.size();
        String message = String.format("Project contains %d compilation error%s",
                errorCount, errorCount == 1 ? "" : "s");

        Builder builder = new Builder(projectPath)
                .errorCode(ErrorCode.COMPILATION_ERROR)
                .severity(errorCount > 10 ? ErrorSeverity.CRITICAL : ErrorSeverity.HIGH)
                .message(message)
                .compilationErrors(errors)
                .metric("compilationErrorCount", errorCount);

        // Add affected files
        errors.forEach(error -> {
            if (error.getFilePath() != null) {
                builder.affectedFile(error.getFilePath());
            }
        });

        return builder.build()
                .withProjectSuggestions(Arrays.asList(
                        "Fix compilation errors in the identified source files",
                        "Ensure all required dependencies are available on classpath",
                        "Check for missing imports and package declarations",
                        "Verify Java version compatibility",
                        "Review syntax errors and type mismatches",
                        "Consider running 'mvn compile' or 'gradle build' first"
                ));
    }

    /**
     * Create exception for dependency resolution errors
     */
    public static ProjectAnalysisException dependencyResolutionError(Path projectPath,
                                                                     Set<String> missingDependencies,
                                                                     Throwable cause) {
        String message = String.format("Failed to resolve %d project dependenc%s",
                missingDependencies.size(),
                missingDependencies.size() == 1 ? "y" : "ies");

        return new Builder(projectPath)
                .errorCode(ErrorCode.DEPENDENCY_RESOLUTION_ERROR)
                .severity(ErrorSeverity.MEDIUM)
                .message(message)
                .cause(cause)
                .missingDependencies(missingDependencies)
                .metric("missingDependencyCount", missingDependencies.size())
                .build()
                .withProjectSuggestions(Arrays.asList(
                        "Check internet connection for downloading dependencies",
                        "Verify repository URLs in build configuration",
                        "Update build tool (Maven/Gradle) to latest version",
                        "Clear local repository cache and retry",
                        "Check for typos in dependency coordinates",
                        "Consider adding missing repositories to build file"
                ));
    }

    /**
     * Create exception for project structure validation errors
     */
    public static ProjectAnalysisException projectStructureError(Path projectPath,
                                                                 String projectType,
                                                                 String issue) {
        return new Builder(projectPath)
                .errorCode(ErrorCode.PROJECT_ANALYSIS_ERROR)
                .severity(ErrorSeverity.MEDIUM)
                .projectType(projectType)
                .message(String.format("Project structure validation failed: %s", issue))
                .build()
                .withProjectSuggestions(Arrays.asList(
                        "Follow standard " + projectType + " project structure conventions",
                        "Ensure build configuration files are present and valid",
                        "Check source and resource directory organization",
                        "Verify package naming conventions are followed",
                        "Review project documentation for structure requirements"
                ));
    }

    /**
     * Create exception for build tool integration errors
     */
    public static ProjectAnalysisException buildToolError(Path projectPath, String buildTool,
                                                          String operation, Throwable cause) {
        return new Builder(projectPath)
                .errorCode(ErrorCode.PROJECT_ANALYSIS_ERROR)
                .severity(ErrorSeverity.HIGH)
                .message(String.format("%s %s operation failed", buildTool, operation))
                .cause(cause)
                .metric("buildTool", buildTool)
                .metric("operation", operation)
                .build()
                .withProjectSuggestions(Arrays.asList(
                        "Ensure " + buildTool + " is properly installed and accessible",
                        "Check " + buildTool + " configuration file syntax",
                        "Verify " + buildTool + " version compatibility",
                        "Review " + buildTool + " build logs for specific errors",
                        "Try cleaning and rebuilding the project",
                        "Check environment variables and PATH settings"
                ));
    }

    // === GETTERS ===

    public Path getProjectPath() { return projectPath; }

    public String getProjectType() { return projectType; }

    public List<Path> getAffectedFiles() { return Collections.unmodifiableList(affectedFiles); }

    public Map<String, Object> getAnalysisMetrics() { return Collections.unmodifiableMap(analysisMetrics); }

    public Set<String> getMissingDependencies() { return Collections.unmodifiableSet(missingDependencies); }

    public List<CompilationError> getCompilationErrors() { return Collections.unmodifiableList(compilationErrors); }

    public Map<String, String> getBuildToolInfo() { return Collections.unmodifiableMap(buildToolInfo); }

    // === UTILITY METHODS ===

    /**
     * Add project-specific recovery suggestions
     */
    public ProjectAnalysisException withProjectSuggestions(List<String> suggestions) {
        suggestions.forEach(this::withSuggestion);
        return this;
    }

    /**
     * Add analysis metric
     */
    public ProjectAnalysisException withMetric(String key, Object value) {
        this.analysisMetrics.put(key, value);
        this.withContext(key, value);
        return this;
    }

    /**
     * Add affected file
     */
    public ProjectAnalysisException withAffectedFile(Path filePath) {
        this.affectedFiles.add(filePath);
        return this;
    }

    /**
     * Add missing dependency
     */
    public ProjectAnalysisException withMissingDependency(String dependency) {
        this.missingDependencies.add(dependency);
        return this;
    }

    /**
     * Add compilation error
     */
    public ProjectAnalysisException withCompilationError(CompilationError error) {
        this.compilationErrors.add(error);
        return this;
    }

    /**
     * Add build tool information
     */
    public ProjectAnalysisException withBuildToolInfo(String key, String value) {
        this.buildToolInfo.put(key, value);
        this.withMetadata("buildTool_" + key, value);
        return this;
    }

    /**
     * Check if exception is related to missing files
     */
    public boolean isMissingFileError() {
        return getErrorCode() == ErrorCode.PROJECT_PATH_NOT_FOUND ||
                getErrorCode() == ErrorCode.NO_JAVA_FILES_FOUND;
    }

    /**
     * Check if exception is related to compilation issues
     */
    public boolean isCompilationError() {
        return getErrorCode() == ErrorCode.COMPILATION_ERROR ||
                !compilationErrors.isEmpty();
    }

    /**
     * Check if exception is related to dependency resolution
     */
    public boolean isDependencyError() {
        return getErrorCode() == ErrorCode.DEPENDENCY_RESOLUTION_ERROR ||
                !missingDependencies.isEmpty();
    }

    /**
     * Get count of affected files
     */
    public int getAffectedFileCount() {
        return affectedFiles.size();
    }

    /**
     * Get count of compilation errors
     */
    public int getCompilationErrorCount() {
        return compilationErrors.size();
    }

    /**
     * Get count of missing dependencies
     */
    public int getMissingDependencyCount() {
        return missingDependencies.size();
    }

    /**
     * Get project analysis summary
     */
    public String getProjectAnalysisSummary() {
        StringBuilder summary = new StringBuilder();

        summary.append("Project Analysis Summary:\n");
        summary.append("========================\n");
        summary.append("Project Path: ").append(projectPath).append("\n");
        summary.append("Project Type: ").append(projectType).append("\n");
        summary.append("Error Code: ").append(getErrorCode().getCode()).append("\n");
        summary.append("Severity: ").append(getSeverity().getFormattedDisplay()).append("\n");

        if (!affectedFiles.isEmpty()) {
            summary.append("Affected Files: ").append(affectedFiles.size()).append("\n");
        }

        if (!compilationErrors.isEmpty()) {
            summary.append("Compilation Errors: ").append(compilationErrors.size()).append("\n");
        }

        if (!missingDependencies.isEmpty()) {
            summary.append("Missing Dependencies: ").append(missingDependencies.size()).append("\n");
        }

        if (!analysisMetrics.isEmpty()) {
            summary.append("\nAnalysis Metrics:\n");
            analysisMetrics.forEach((key, value) ->
                    summary.append("  ").append(key).append(": ").append(value).append("\n"));
        }

        return summary.toString();
    }

    /**
     * Get detailed compilation error report
     */
    public String getCompilationErrorReport() {
        if (compilationErrors.isEmpty()) {
            return "No compilation errors to report.";
        }

        StringBuilder report = new StringBuilder();
        report.append("Compilation Error Report:\n");
        report.append("========================\n");

        for (int i = 0; i < compilationErrors.size(); i++) {
            CompilationError error = compilationErrors.get(i);
            report.append(String.format("%d. %s\n", i + 1, error.toString()));
        }

        return report.toString();
    }

    /**
     * Get dependency resolution report
     */
    public String getDependencyReport() {
        if (missingDependencies.isEmpty()) {
            return "No missing dependencies to report.";
        }

        StringBuilder report = new StringBuilder();
        report.append("Missing Dependencies Report:\n");
        report.append("===========================\n");

        int i = 1;
        for (String dependency : missingDependencies) {
            report.append(String.format("%d. %s\n", i++, dependency));
        }

        return report.toString();
    }

    /**
     * Get project diagnostic information
     */
    public Map<String, Object> getProjectDiagnostics() {
        Map<String, Object> diagnostics = new HashMap<>(toJson());

        diagnostics.put("projectPath", projectPath.toString());
        diagnostics.put("projectType", projectType);
        diagnostics.put("affectedFileCount", affectedFiles.size());
        diagnostics.put("compilationErrorCount", compilationErrors.size());
        diagnostics.put("missingDependencyCount", missingDependencies.size());
        diagnostics.put("analysisMetrics", analysisMetrics);
        diagnostics.put("buildToolInfo", buildToolInfo);

        if (!affectedFiles.isEmpty()) {
            diagnostics.put("affectedFiles", affectedFiles.stream()
                    .map(Path::toString)
                    .toList());
        }

        if (!compilationErrors.isEmpty()) {
            diagnostics.put("compilationErrors", compilationErrors.stream()
                    .map(CompilationError::toMap)
                    .toList());
        }

        if (!missingDependencies.isEmpty()) {
            diagnostics.put("missingDependencies", new ArrayList<>(missingDependencies));
        }

        return diagnostics;
    }

    // === PRIVATE HELPER METHODS ===

    private void initializeProjectContext() {
        if (projectPath != null) {
            withContext("projectPath", projectPath.toString());
        }
        withContext("projectType", projectType);
        withContext("affectedFileCount", affectedFiles.size());
        withContext("compilationErrorCount", compilationErrors.size());
        withContext("missingDependencyCount", missingDependencies.size());
    }

    private static Map<String, Object> createProjectContext(Path projectPath, String projectType,
                                                            List<Path> affectedFiles,
                                                            Map<String, Object> analysisMetrics) {
        Map<String, Object> context = new HashMap<>();

        if (projectPath != null) {
            context.put("projectPath", projectPath.toString());
        }
        if (projectType != null) {
            context.put("projectType", projectType);
        }
        if (affectedFiles != null) {
            context.put("affectedFileCount", affectedFiles.size());
        }
        if (analysisMetrics != null) {
            context.putAll(analysisMetrics);
        }

        return context;
    }

    private static List<String> createProjectSuggestions(ErrorCode errorCode, Path projectPath,
                                                         List<Path> affectedFiles) {
        List<String> suggestions = new ArrayList<>();

        switch (errorCode) {
            case PROJECT_PATH_NOT_FOUND -> {
                suggestions.add("Verify the project path exists and is accessible");
                suggestions.add("Check file permissions for the project directory");
                suggestions.add("Ensure the path is not a broken symbolic link");
            }
            case NO_JAVA_FILES_FOUND -> {
                suggestions.add("Ensure the project contains Java source files (.java)");
                suggestions.add("Check if source files are in standard directory structure");
                suggestions.add("Verify source directories are included in analysis scope");
            }
            case COMPILATION_ERROR -> {
                suggestions.add("Fix compilation errors in affected source files");
                suggestions.add("Ensure all dependencies are available on classpath");
                suggestions.add("Check for missing imports and package declarations");
            }
            case DEPENDENCY_RESOLUTION_ERROR -> {
                suggestions.add("Check internet connection for dependency downloads");
                suggestions.add("Verify repository URLs in build configuration");
                suggestions.add("Clear local repository cache and retry");
            }
            default -> {
                suggestions.add("Review project structure and configuration");
                suggestions.add("Check build tool setup and configuration");
                suggestions.add("Consult project documentation for requirements");
            }
        }

        return suggestions;
    }

    // === ENHANCED STRING REPRESENTATION ===

    @Override
    public String toString() {
        return String.format("ProjectAnalysisException[%s] %s (Project: %s, Type: %s, Files: %d)",
                getErrorCode().getCode(),
                getMessage(),
                projectPath != null ? projectPath.getFileName() : "unknown",
                projectType,
                affectedFiles.size());
    }
}

// === SUPPORTING CLASSES ===

/**
 * Represents a compilation error with detailed location and context information
 */
class CompilationError {
    private final Path filePath;
    private final int lineNumber;
    private final int columnNumber;
    private final String message;
    private final String errorType;
    private final String sourceCode;

    public CompilationError(Path filePath, int lineNumber, int columnNumber,
                            String message, String errorType, String sourceCode) {
        this.filePath = filePath;
        this.lineNumber = lineNumber;
        this.columnNumber = columnNumber;
        this.message = message;
        this.errorType = errorType != null ? errorType : "COMPILATION_ERROR";
        this.sourceCode = sourceCode;
    }

    // Getters
    public Path getFilePath() { return filePath; }
    public int getLineNumber() { return lineNumber; }
    public int getColumnNumber() { return columnNumber; }
    public String getMessage() { return message; }
    public String getErrorType() { return errorType; }
    public String getSourceCode() { return sourceCode; }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("filePath", filePath != null ? filePath.toString() : null);
        map.put("lineNumber", lineNumber);
        map.put("columnNumber", columnNumber);
        map.put("message", message);
        map.put("errorType", errorType);
        map.put("sourceCode", sourceCode);
        return map;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();

        if (filePath != null) {
            sb.append(filePath.getFileName()).append(":");
        }

        if (lineNumber > 0) {
            sb.append(lineNumber).append(":");
        }

        if (columnNumber > 0) {
            sb.append(columnNumber).append(":");
        }

        sb.append(" ").append(errorType).append(": ").append(message);

        if (sourceCode != null && !sourceCode.trim().isEmpty()) {
            sb.append(" (").append(sourceCode.trim()).append(")");
        }

        return sb.toString();
    }
}
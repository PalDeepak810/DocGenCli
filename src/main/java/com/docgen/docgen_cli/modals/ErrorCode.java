package com.docgen.docgen_cli.modals;



/**
 * Enumeration of all error codes used throughout the DocGenCLI system.
 * Each error code includes a unique identifier, description, default severity,
 * and retry policy to provide comprehensive error categorization.
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public enum ErrorCode {

    // === CONFIGURATION ERRORS (1000-1099) ===
    CONFIGURATION_ERROR("DG-1001", "Configuration Error", ErrorSeverity.HIGH, false,
            "Invalid or missing configuration settings"),
    INVALID_CONFIG_FORMAT("DG-1002", "Invalid Configuration Format", ErrorSeverity.HIGH, false,
            "Configuration file format is invalid or corrupted"),
    MISSING_REQUIRED_CONFIG("DG-1003", "Missing Required Configuration", ErrorSeverity.CRITICAL, false,
            "Required configuration properties are missing"),
    CONFIG_VALIDATION_FAILED("DG-1004", "Configuration Validation Failed", ErrorSeverity.HIGH, false,
            "Configuration validation rules failed"),

    // === PROJECT ANALYSIS ERRORS (1100-1199) ===
    PROJECT_ANALYSIS_ERROR("DG-1101", "Project Analysis Error", ErrorSeverity.HIGH, false,
            "Failed to analyze project structure or source code"),
    PROJECT_PATH_NOT_FOUND("DG-1102", "Project Path Not Found", ErrorSeverity.CRITICAL, false,
            "Specified project path does not exist"),
    NO_JAVA_FILES_FOUND("DG-1103", "No Java Files Found", ErrorSeverity.HIGH, false,
            "No compilable Java source files found in project"),
    COMPILATION_ERROR("DG-1104", "Compilation Error", ErrorSeverity.HIGH, false,
            "Java source files contain compilation errors"),
    DEPENDENCY_RESOLUTION_ERROR("DG-1105", "Dependency Resolution Error", ErrorSeverity.MEDIUM, true,
            "Failed to resolve project dependencies"),

    // === TEMPLATE PROCESSING ERRORS (1200-1299) ===
    TEMPLATE_PROCESSING_ERROR("DG-1201", "Template Processing Error", ErrorSeverity.MEDIUM, false,
            "Failed to process FreeMarker template"),
    TEMPLATE_NOT_FOUND("DG-1202", "Template Not Found", ErrorSeverity.HIGH, false,
            "Specified template file could not be found"),
    TEMPLATE_SYNTAX_ERROR("DG-1203", "Template Syntax Error", ErrorSeverity.HIGH, false,
            "Template contains invalid FreeMarker syntax"),
    TEMPLATE_VARIABLE_ERROR("DG-1204", "Template Variable Error", ErrorSeverity.MEDIUM, false,
            "Template references undefined or invalid variables"),
    TEMPLATE_TIMEOUT("DG-1205", "Template Processing Timeout", ErrorSeverity.MEDIUM, true,
            "Template processing exceeded maximum allowed time"),

    // === AI ENHANCEMENT ERRORS (1300-1399) ===
    AI_ENHANCEMENT_ERROR("DG-1301", "AI Enhancement Error", ErrorSeverity.MEDIUM, true,
            "AI service enhancement failed"),
    AI_API_KEY_INVALID("DG-1302", "AI API Key Invalid", ErrorSeverity.HIGH, false,
            "AI provider API key is invalid or expired"),
    AI_RATE_LIMIT_EXCEEDED("DG-1303", "AI Rate Limit Exceeded", ErrorSeverity.MEDIUM, true,
            "AI provider rate limit exceeded"),
    AI_SERVICE_UNAVAILABLE("DG-1304", "AI Service Unavailable", ErrorSeverity.MEDIUM, true,
            "AI provider service is temporarily unavailable"),
    AI_COST_LIMIT_EXCEEDED("DG-1305", "AI Cost Limit Exceeded", ErrorSeverity.HIGH, false,
            "AI usage has exceeded configured cost limits"),
    AI_RESPONSE_INVALID("DG-1306", "AI Response Invalid", ErrorSeverity.MEDIUM, true,
            "AI provider returned invalid or malformed response"),

    // === EXPORT ERRORS (1400-1499) ===
    EXPORT_ERROR("DG-1401", "Export Error", ErrorSeverity.HIGH, false,
            "Failed to export documentation to specified format"),
    OUTPUT_DIRECTORY_NOT_WRITABLE("DG-1402", "Output Directory Not Writable", ErrorSeverity.CRITICAL, false,
            "Cannot write to specified output directory"),
    EXPORT_FORMAT_UNSUPPORTED("DG-1403", "Export Format Unsupported", ErrorSeverity.HIGH, false,
            "Requested export format is not supported"),
    EXPORT_SIZE_EXCEEDED("DG-1404", "Export Size Exceeded", ErrorSeverity.HIGH, false,
            "Generated documentation exceeds maximum allowed size"),
    ASSET_PROCESSING_ERROR("DG-1405", "Asset Processing Error", ErrorSeverity.MEDIUM, false,
            "Failed to process or optimize assets"),

    // === VALIDATION ERRORS (1500-1599) ===
    VALIDATION_ERROR("DG-1501", "Validation Error", ErrorSeverity.LOW, false,
            "Documentation validation failed"),
    QUALITY_THRESHOLD_NOT_MET("DG-1502", "Quality Threshold Not Met", ErrorSeverity.MEDIUM, false,
            "Generated documentation does not meet quality standards"),
    ACCESSIBILITY_VIOLATION("DG-1503", "Accessibility Violation", ErrorSeverity.MEDIUM, false,
            "Documentation violates accessibility guidelines"),
    SECURITY_VALIDATION_FAILED("DG-1504", "Security Validation Failed", ErrorSeverity.HIGH, false,
            "Documentation contains potential security issues"),
    CONTENT_VALIDATION_FAILED("DG-1505", "Content Validation Failed", ErrorSeverity.LOW, false,
            "Documentation content validation failed"),

    // === DIAGRAM GENERATION ERRORS (1600-1699) ===
    DIAGRAM_GENERATION_ERROR("DG-1601", "Diagram Generation Error", ErrorSeverity.MEDIUM, false,
            "Failed to generate diagrams"),
    PLANTUML_NOT_AVAILABLE("DG-1602", "PlantUML Not Available", ErrorSeverity.HIGH, false,
            "PlantUML engine is not available or accessible"),
    DIAGRAM_SYNTAX_ERROR("DG-1603", "Diagram Syntax Error", ErrorSeverity.MEDIUM, false,
            "Diagram source contains invalid PlantUML syntax"),
    DIAGRAM_COMPLEXITY_EXCEEDED("DG-1604", "Diagram Complexity Exceeded", ErrorSeverity.MEDIUM, false,
            "Diagram complexity exceeds maximum allowed limits"),

    // === FILE I/O ERRORS (1700-1799) ===
    FILE_IO_ERROR("DG-1701", "File I/O Error", ErrorSeverity.HIGH, false,
            "File system operation failed"),
    FILE_NOT_FOUND("DG-1702", "File Not Found", ErrorSeverity.HIGH, false,
            "Required file could not be found"),
    FILE_PERMISSION_DENIED("DG-1703", "File Permission Denied", ErrorSeverity.CRITICAL, false,
            "Insufficient permissions to access file"),
    DISK_SPACE_INSUFFICIENT("DG-1704", "Insufficient Disk Space", ErrorSeverity.CRITICAL, false,
            "Insufficient disk space to complete operation"),
    FILE_CORRUPTION_DETECTED("DG-1705", "File Corruption Detected", ErrorSeverity.HIGH, false,
            "File appears to be corrupted or invalid"),

    // === NETWORK ERRORS (1800-1899) ===
    NETWORK_ERROR("DG-1801", "Network Error", ErrorSeverity.MEDIUM, true,
            "Network operation failed"),
    CONNECTION_TIMEOUT("DG-1802", "Connection Timeout", ErrorSeverity.MEDIUM, true,
            "Network connection timed out"),
    CONNECTION_REFUSED("DG-1803", "Connection Refused", ErrorSeverity.MEDIUM, true,
            "Network connection was refused by remote server"),
    NETWORK_UNREACHABLE("DG-1804", "Network Unreachable", ErrorSeverity.MEDIUM, true,
            "Network destination is unreachable"),
    SSL_HANDSHAKE_FAILED("DG-1805", "SSL Handshake Failed", ErrorSeverity.MEDIUM, false,
            "SSL/TLS handshake failed"),

    // === RESOURCE ERRORS (1900-1999) ===
    RESOURCE_ERROR("DG-1901", "Resource Error", ErrorSeverity.MEDIUM, false,
            "System resource operation failed"),
    MEMORY_LIMIT_EXCEEDED("DG-1902", "Memory Limit Exceeded", ErrorSeverity.HIGH, false,
            "Operation exceeded available memory limits"),
    TIMEOUT_ERROR("DG-1903", "Operation Timeout", ErrorSeverity.MEDIUM, true,
            "Operation exceeded maximum allowed execution time"),
    THREAD_POOL_EXHAUSTED("DG-1904", "Thread Pool Exhausted", ErrorSeverity.HIGH, true,
            "Thread pool has no available threads"),
    RESOURCE_LEAK_DETECTED("DG-1905", "Resource Leak Detected", ErrorSeverity.MEDIUM, false,
            "Potential resource leak detected"),

    // === INTEGRATION ERRORS (2000-2099) ===
    INTEGRATION_ERROR("DG-2001", "Integration Error", ErrorSeverity.MEDIUM, true,
            "External system integration failed"),
    GIT_INTEGRATION_ERROR("DG-2002", "Git Integration Error", ErrorSeverity.MEDIUM, true,
            "Git repository integration failed"),
    JIRA_INTEGRATION_ERROR("DG-2003", "Jira Integration Error", ErrorSeverity.MEDIUM, true,
            "Jira integration failed"),
    CONFLUENCE_INTEGRATION_ERROR("DG-2004", "Confluence Integration Error", ErrorSeverity.MEDIUM, true,
            "Confluence integration failed"),
    SLACK_INTEGRATION_ERROR("DG-2005", "Slack Integration Error", ErrorSeverity.LOW, true,
            "Slack notification failed"),

    // === SECURITY ERRORS (2100-2199) ===
    SECURITY_ERROR("DG-2101", "Security Error", ErrorSeverity.CRITICAL, false,
            "Security violation detected"),
    AUTHENTICATION_FAILED("DG-2102", "Authentication Failed", ErrorSeverity.HIGH, false,
            "Authentication credentials are invalid"),
    AUTHORIZATION_DENIED("DG-2103", "Authorization Denied", ErrorSeverity.HIGH, false,
            "Insufficient privileges for requested operation"),
    SENSITIVE_DATA_EXPOSURE("DG-2104", "Sensitive Data Exposure", ErrorSeverity.CRITICAL, false,
            "Potential exposure of sensitive data detected"),

    // === GENERAL ERRORS (9000-9999) ===
    UNKNOWN_ERROR("DG-9001", "Unknown Error", ErrorSeverity.MEDIUM, false,
            "An unexpected error occurred"),
    MULTIPLE_ERRORS("DG-9002", "Multiple Errors", ErrorSeverity.HIGH, false,
            "Multiple errors occurred during operation"),
    OPERATION_CANCELLED("DG-9003", "Operation Cancelled", ErrorSeverity.LOW, false,
            "Operation was cancelled by user or system"),
    FEATURE_NOT_IMPLEMENTED("DG-9004", "Feature Not Implemented", ErrorSeverity.LOW, false,
            "Requested feature is not yet implemented"),
    DEPRECATED_FEATURE_USED("DG-9005", "Deprecated Feature Used", ErrorSeverity.LOW, false,
            "Used feature is deprecated and may be removed in future versions");

    // === PROPERTIES ===

    private final String code;
    private final String displayName;
    private final ErrorSeverity defaultSeverity;
    private final boolean retryable;
    private final String description;

    /**
     * Constructor for ErrorCode enum values
     */
    ErrorCode(String code, String displayName, ErrorSeverity defaultSeverity,
              boolean retryable, String description) {
        this.code = code;
        this.displayName = displayName;
        this.defaultSeverity = defaultSeverity;
        this.retryable = retryable;
        this.description = description;
    }

    // === GETTERS ===

    public String getCode() { return code; }

    public String getDisplayName() { return displayName; }

    public ErrorSeverity getDefaultSeverity() { return defaultSeverity; }

    public boolean isRetryable() { return retryable; }

    public String getDescription() { return description; }

    // === UTILITY METHODS ===

    /**
     * Get error code by code string
     */
    public static ErrorCode fromCode(String code) {
        for (ErrorCode errorCode : values()) {
            if (errorCode.getCode().equals(code)) {
                return errorCode;
            }
        }
        return UNKNOWN_ERROR;
    }

    /**
     * Get all error codes for a specific category
     */
    public static java.util.List<ErrorCode> getByCategory(ErrorCategory category) {
        java.util.List<ErrorCode> codes = new java.util.ArrayList<>();

        for (ErrorCode errorCode : values()) {
            if (errorCode.getCategory() == category) {
                codes.add(errorCode);
            }
        }

        return codes;
    }

    /**
     * Get error category based on error code
     */
    public ErrorCategory getCategory() {
        String codeNum = code.substring(3, 7); // Extract number part (e.g., "1001" from "DG-1001")
        int num = Integer.parseInt(codeNum);

        if (num >= 1000 && num <= 1099) return ErrorCategory.CONFIGURATION;
        if (num >= 1100 && num <= 1199) return ErrorCategory.PROJECT_ANALYSIS;
        if (num >= 1200 && num <= 1299) return ErrorCategory.TEMPLATE_PROCESSING;
        if (num >= 1300 && num <= 1399) return ErrorCategory.AI_ENHANCEMENT;
        if (num >= 1400 && num <= 1499) return ErrorCategory.EXPORT;
        if (num >= 1500 && num <= 1599) return ErrorCategory.VALIDATION;
        if (num >= 1600 && num <= 1699) return ErrorCategory.DIAGRAM_GENERATION;
        if (num >= 1700 && num <= 1799) return ErrorCategory.FILE_IO;
        if (num >= 1800 && num <= 1899) return ErrorCategory.NETWORK;
        if (num >= 1900 && num <= 1999) return ErrorCategory.RESOURCE;
        if (num >= 2000 && num <= 2099) return ErrorCategory.INTEGRATION;
        if (num >= 2100 && num <= 2199) return ErrorCategory.SECURITY;

        return ErrorCategory.GENERAL;
    }

    /**
     * Check if error is in critical category
     */
    public boolean isCritical() {
        return defaultSeverity == ErrorSeverity.CRITICAL;
    }

    /**
     * Check if error is user-fixable
     */
    public boolean isUserFixable() {
        return getCategory() == ErrorCategory.CONFIGURATION ||
                getCategory() == ErrorCategory.VALIDATION ||
                getCategory() == ErrorCategory.PROJECT_ANALYSIS;
    }

    /**
     * Get HTTP status code equivalent
     */
    public int getHttpStatusCode() {
        return switch (getCategory()) {
            case CONFIGURATION, VALIDATION -> 400; // Bad Request
            case PROJECT_ANALYSIS -> 422; // Unprocessable Entity
            case FILE_IO -> 404; // Not Found
            case SECURITY -> 403; // Forbidden
            case NETWORK -> 503; // Service Unavailable
            case RESOURCE -> 429; // Too Many Requests
            default -> 500; // Internal Server Error
        };
    }

    @Override
    public String toString() {
        return code + ": " + displayName;
    }
}

/**
 * Error categories for grouping related error codes
 */
enum ErrorCategory {
    CONFIGURATION("Configuration"),
    PROJECT_ANALYSIS("Project Analysis"),
    TEMPLATE_PROCESSING("Template Processing"),
    AI_ENHANCEMENT("AI Enhancement"),
    EXPORT("Export"),
    VALIDATION("Validation"),
    DIAGRAM_GENERATION("Diagram Generation"),
    FILE_IO("File I/O"),
    NETWORK("Network"),
    RESOURCE("Resource"),
    INTEGRATION("Integration"),
    SECURITY("Security"),
    GENERAL("General");

    private final String displayName;

    ErrorCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() { return displayName; }
}

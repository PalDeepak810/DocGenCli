package com.docgen.docgen_cli.modals;



/**
 * Enumeration of error severity levels for DocGenCLI error handling system.
 * Each severity level includes display information, numeric level for comparison,
 * and associated response strategies.
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public enum ErrorSeverity {

    /**
     * Critical errors that prevent the application from functioning
     * Requires immediate attention and typically causes process termination
     */
    CRITICAL("Critical", 4, "🔴", "#dc3545", "Application cannot continue execution"),

    /**
     * High severity errors that significantly impact functionality
     * Major features may be unavailable but application can continue
     */
    HIGH("High", 3, "🟠", "#fd7e14", "Major functionality affected"),

    /**
     * Medium severity errors that cause partial functionality issues
     * Some features may not work correctly but core functionality remains
     */
    MEDIUM("Medium", 2, "🟡", "#ffc107", "Partial functionality affected"),

    /**
     * Low severity errors that have minimal impact on functionality
     * Typically validation warnings or cosmetic issues
     */
    LOW("Low", 1, "🟢", "#28a745", "Minimal impact on functionality"),

    /**
     * Informational messages that don't indicate errors
     * Used for notifications and status updates
     */
    INFO("Info", 0, "🔵", "#007bff", "Informational message");

    // === PROPERTIES ===

    private final String displayName;
    private final int level;
    private final String emoji;
    private final String color;
    private final String description;

    /**
     * Constructor for ErrorSeverity enum values
     */
    ErrorSeverity(String displayName, int level, String emoji, String color, String description) {
        this.displayName = displayName;
        this.level = level;
        this.emoji = emoji;
        this.color = color;
        this.description = description;
    }

    // === GETTERS ===

    public String getDisplayName() { return displayName; }

    public int getLevel() { return level; }

    public String getEmoji() { return emoji; }

    public String getColor() { return color; }

    public String getDescription() { return description; }

    // === UTILITY METHODS ===

    /**
     * Get severity by level number
     */
    public static ErrorSeverity fromLevel(int level) {
        for (ErrorSeverity severity : values()) {
            if (severity.getLevel() == level) {
                return severity;
            }
        }
        return INFO; // Default to lowest severity
    }

    /**
     * Get severity by display name (case-insensitive)
     */
    public static ErrorSeverity fromDisplayName(String displayName) {
        for (ErrorSeverity severity : values()) {
            if (severity.getDisplayName().equalsIgnoreCase(displayName)) {
                return severity;
            }
        }
        return INFO; // Default to lowest severity
    }

    /**
     * Check if this severity is higher than another severity
     */
    public boolean isHigherThan(ErrorSeverity other) {
        return this.level > other.level;
    }

    /**
     * Check if this severity is lower than another severity
     */
    public boolean isLowerThan(ErrorSeverity other) {
        return this.level < other.level;
    }

    /**
     * Check if this severity requires immediate attention
     */
    public boolean requiresImmediateAttention() {
        return this == CRITICAL || this == HIGH;
    }

    /**
     * Check if this severity should cause process termination
     */
    public boolean shouldTerminateProcess() {
        return this == CRITICAL;
    }

    /**
     * Check if this severity should trigger alerts
     */
    public boolean shouldTriggerAlert() {
        return this.level >= MEDIUM.level;
    }

    /**
     * Get formatted display string with emoji
     */
    public String getFormattedDisplay() {
        return emoji + " " + displayName;
    }

    /**
     * Get console color code for terminal output
     */
    public String getConsoleColorCode() {
        return switch (this) {
            case CRITICAL -> "\u001B[91m"; // Bright Red
            case HIGH -> "\u001B[93m";     // Bright Yellow
            case MEDIUM -> "\u001B[33m";   // Yellow
            case LOW -> "\u001B[92m";      // Bright Green
            case INFO -> "\u001B[94m";     // Bright Blue
        };
    }

    /**
     * Get console reset code
     */
    public static String getConsoleResetCode() {
        return "\u001B[0m";
    }

    /**
     * Get formatted console output with color
     */
    public String getColoredDisplay() {
        return getConsoleColorCode() + getFormattedDisplay() + getConsoleResetCode();
    }

    /**
     * Get priority score for sorting (higher number = higher priority)
     */
    public int getPriorityScore() {
        return level * 10;
    }

    /**
     * Get recommended action based on severity
     */
    public String getRecommendedAction() {
        return switch (this) {
            case CRITICAL -> "Stop execution immediately and investigate";
            case HIGH -> "Address error before continuing operation";
            case MEDIUM -> "Review and fix when convenient";
            case LOW -> "Monitor and address during maintenance";
            case INFO -> "Acknowledge and log for reference";
        };
    }

    /**
     * Get escalation threshold (how many occurrences before escalating)
     */
    public int getEscalationThreshold() {
        return switch (this) {
            case CRITICAL -> 1;  // Escalate immediately
            case HIGH -> 3;      // Escalate after 3 occurrences
            case MEDIUM -> 10;   // Escalate after 10 occurrences
            case LOW -> 50;      // Escalate after 50 occurrences
            case INFO -> 0;      // Never escalate
        };
    }

    /**
     * Get maximum severity from a collection
     */
    public static ErrorSeverity getMaxSeverity(java.util.Collection<ErrorSeverity> severities) {
        return severities.stream()
                .max(java.util.Comparator.comparing(ErrorSeverity::getLevel))
                .orElse(INFO);
    }

    /**
     * Get minimum severity from a collection
     */
    public static ErrorSeverity getMinSeverity(java.util.Collection<ErrorSeverity> severities) {
        return severities.stream()
                .min(java.util.Comparator.comparing(ErrorSeverity::getLevel))
                .orElse(INFO);
    }

    @Override
    public String toString() {
        return displayName + " (" + level + ")";
    }
}

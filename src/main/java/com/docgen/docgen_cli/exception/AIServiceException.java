package com.docgen.docgen_cli.exception;



import com.docgen.docgen_cli.modals.ErrorCode;
import com.docgen.docgen_cli.modals.ErrorSeverity;
import com.docgen.docgen_cli.modals.AIProvider;
import com.docgen.docgen_cli.modals.AIRequestContext;

import java.time.LocalDateTime;
import java.time.Duration;
import java.util.*;

/**
 * Specialized exception for AI service-related errors in DocGenCLI.
 * This exception provides detailed context about AI provider interactions,
 * API failures, rate limiting, cost management, and model-specific issues.
 *
 * Features:
 * - AI provider-specific error context and metadata
 * - Request/response tracking and analysis
 * - Rate limiting and quota management
 * - Cost tracking and budget violations
 * - Model performance and quality metrics
 * - Intelligent fallback and retry strategies
 * - Provider health monitoring and diagnostics
 * - Security and compliance error handling
 * - Token usage optimization suggestions
 * - Multi-provider orchestration support
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public class AIServiceException extends DocGenException {

    private static final long serialVersionUID = 1L;

    // === AI-SPECIFIC PROPERTIES ===

    private final String aiProvider;
    private final String modelName;
    private final AIRequestContext requestContext;
    private final Map<String, Object> providerMetrics;
    private final Map<String, String> apiHeaders;
    private final List<String> fallbackProviders;
    private final Duration responseTime;
    private final Double costUsd;
    private final Integer tokenCount;
    private final String requestId;
    private final Map<String, Object> modelParameters;

    // === CONSTRUCTORS ===

    /**
     * Basic constructor with provider and message
     */
    public AIServiceException(String aiProvider, String message) {
        super(ErrorCode.AI_ENHANCEMENT_ERROR, message);
        this.aiProvider = aiProvider;
        this.modelName = "unknown";
        this.requestContext = null;
        this.providerMetrics = new HashMap<>();
        this.apiHeaders = new HashMap<>();
        this.fallbackProviders = new ArrayList<>();
        this.responseTime = null;
        this.costUsd = null;
        this.tokenCount = null;
        this.requestId = generateRequestId();
        this.modelParameters = new HashMap<>();
        initializeAIContext();
    }

    /**
     * Constructor with provider, message, and cause
     */
    public AIServiceException(String aiProvider, String message, Throwable cause) {
        super(ErrorCode.AI_ENHANCEMENT_ERROR, message, cause);
        this.aiProvider = aiProvider;
        this.modelName = "unknown";
        this.requestContext = null;
        this.providerMetrics = new HashMap<>();
        this.apiHeaders = new HashMap<>();
        this.fallbackProviders = new ArrayList<>();
        this.responseTime = null;
        this.costUsd = null;
        this.tokenCount = null;
        this.requestId = generateRequestId();
        this.modelParameters = new HashMap<>();
        initializeAIContext();
    }

    /**
     * Comprehensive constructor with all AI service details
     */
    public AIServiceException(ErrorCode errorCode, ErrorSeverity severity,
                              String aiProvider, String modelName, String message,
                              Throwable cause, AIRequestContext requestContext,
                              Map<String, Object> providerMetrics,
                              List<String> fallbackProviders,
                              Duration responseTime, Double costUsd, Integer tokenCount) {
        super(errorCode, severity, "AIEnhancementService", message, cause,
                createAIContext(aiProvider, modelName, requestContext, providerMetrics),
                createAISuggestions(errorCode, aiProvider, fallbackProviders));

        this.aiProvider = aiProvider != null ? aiProvider : "unknown";
        this.modelName = modelName != null ? modelName : "unknown";
        this.requestContext = requestContext;
        this.providerMetrics = providerMetrics != null ? new HashMap<>(providerMetrics) : new HashMap<>();
        this.apiHeaders = new HashMap<>();
        this.fallbackProviders = fallbackProviders != null ? new ArrayList<>(fallbackProviders) : new ArrayList<>();
        this.responseTime = responseTime;
        this.costUsd = costUsd;
        this.tokenCount = tokenCount;
        this.requestId = generateRequestId();
        this.modelParameters = new HashMap<>();

        initializeAIContext();
    }

    // === BUILDER PATTERN ===

    public static class Builder {
        private ErrorCode errorCode = ErrorCode.AI_ENHANCEMENT_ERROR;
        private ErrorSeverity severity;
        private String aiProvider;
        private String modelName;
        private String message;
        private Throwable cause;
        private AIRequestContext requestContext;
        private Map<String, Object> providerMetrics = new HashMap<>();
        private Map<String, String> apiHeaders = new HashMap<>();
        private List<String> fallbackProviders = new ArrayList<>();
        private Duration responseTime;
        private Double costUsd;
        private Integer tokenCount;
        private Map<String, Object> modelParameters = new HashMap<>();

        public Builder(String aiProvider) {
            this.aiProvider = aiProvider;
        }

        public Builder errorCode(ErrorCode errorCode) {
            this.errorCode = errorCode;
            return this;
        }

        public Builder severity(ErrorSeverity severity) {
            this.severity = severity;
            return this;
        }

        public Builder modelName(String modelName) {
            this.modelName = modelName;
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

        public Builder requestContext(AIRequestContext requestContext) {
            this.requestContext = requestContext;
            return this;
        }

        public Builder metric(String key, Object value) {
            this.providerMetrics.put(key, value);
            return this;
        }

        public Builder metrics(Map<String, Object> metrics) {
            if (metrics != null) {
                this.providerMetrics.putAll(metrics);
            }
            return this;
        }

        public Builder header(String key, String value) {
            this.apiHeaders.put(key, value);
            return this;
        }

        public Builder headers(Map<String, String> headers) {
            if (headers != null) {
                this.apiHeaders.putAll(headers);
            }
            return this;
        }

        public Builder fallbackProvider(String provider) {
            this.fallbackProviders.add(provider);
            return this;
        }

        public Builder fallbackProviders(List<String> providers) {
            if (providers != null) {
                this.fallbackProviders.addAll(providers);
            }
            return this;
        }

        public Builder responseTime(Duration responseTime) {
            this.responseTime = responseTime;
            return this;
        }

        public Builder cost(Double costUsd) {
            this.costUsd = costUsd;
            return this;
        }

        public Builder tokenCount(Integer tokenCount) {
            this.tokenCount = tokenCount;
            return this;
        }

        public Builder modelParameter(String key, Object value) {
            this.modelParameters.put(key, value);
            return this;
        }

        public Builder modelParameters(Map<String, Object> parameters) {
            if (parameters != null) {
                this.modelParameters.putAll(parameters);
            }
            return this;
        }

        public AIServiceException build() {
            AIServiceException exception = new AIServiceException(errorCode, severity, aiProvider, modelName,
                    message, cause, requestContext, providerMetrics,
                    fallbackProviders, responseTime, costUsd, tokenCount);

            exception.apiHeaders.putAll(this.apiHeaders);
            exception.modelParameters.putAll(this.modelParameters);

            return exception;
        }
    }

    // === FACTORY METHODS ===

    /**
     * Create exception for invalid API key
     */
    public static AIServiceException invalidApiKey(String provider) {
        return new Builder(provider)
                .errorCode(ErrorCode.AI_API_KEY_INVALID)
                .severity(ErrorSeverity.HIGH)
                .message(String.format("Invalid or expired API key for %s", provider))
                .build()
                .withAISuggestions(Arrays.asList(
                        "Verify API key is correct and not expired",
                        "Check API key permissions and scope",
                        "Regenerate API key from provider dashboard",
                        "Ensure API key is properly configured in settings"
                ));
    }

    /**
     * Create exception for rate limit exceeded
     */
    public static AIServiceException rateLimitExceeded(String provider, String modelName,
                                                       int requestsPerMinute, int tokensPerMinute) {
        return new Builder(provider)
                .errorCode(ErrorCode.AI_RATE_LIMIT_EXCEEDED)
                .severity(ErrorSeverity.MEDIUM)
                .modelName(modelName)
                .message(String.format("Rate limit exceeded for %s model %s", provider, modelName))
                .metric("requestsPerMinute", requestsPerMinute)
                .metric("tokensPerMinute", tokensPerMinute)
                .metric("rateLimitType", "PROVIDER_ENFORCED")
                .build()
                .withAISuggestions(Arrays.asList(
                        "Wait for rate limit window to reset",
                        "Consider upgrading to higher rate limit tier",
                        "Implement request batching to optimize usage",
                        "Switch to fallback provider temporarily",
                        "Reduce concurrent request count"
                ));
    }

    /**
     * Create exception for service unavailable
     */
    public static AIServiceException serviceUnavailable(String provider, String modelName, Throwable cause) {
        return new Builder(provider)
                .errorCode(ErrorCode.AI_SERVICE_UNAVAILABLE)
                .severity(ErrorSeverity.MEDIUM)
                .modelName(modelName)
                .message(String.format("%s service is temporarily unavailable", provider))
                .cause(cause)
                .metric("serviceStatus", "UNAVAILABLE")
                .build()
                .withAISuggestions(Arrays.asList(
                        "Check provider status page for known issues",
                        "Retry request after short delay with exponential backoff",
                        "Switch to configured fallback provider",
                        "Monitor provider health dashboard",
                        "Consider implementing circuit breaker pattern"
                ));
    }

    /**
     * Create exception for cost limit exceeded
     */
    public static AIServiceException costLimitExceeded(String provider, double costUsd,
                                                       double dailyLimitUsd, double monthlyLimitUsd) {
        return new Builder(provider)
                .errorCode(ErrorCode.AI_COST_LIMIT_EXCEEDED)
                .severity(ErrorSeverity.HIGH)
                .message(String.format("AI usage cost $%.4f exceeds configured limits", costUsd))
                .cost(costUsd)
                .metric("dailyLimitUsd", dailyLimitUsd)
                .metric("monthlyLimitUsd", monthlyLimitUsd)
                .metric("costExceededBy", costUsd - Math.min(dailyLimitUsd, monthlyLimitUsd))
                .build()
                .withAISuggestions(Arrays.asList(
                        "Review and adjust cost limits in configuration",
                        "Optimize prompts to reduce token usage",
                        "Consider using less expensive models for non-critical tasks",
                        "Implement more aggressive caching of AI responses",
                        "Review usage patterns and optimize request frequency"
                ));
    }

    /**
     * Create exception for invalid AI response
     */
    public static AIServiceException invalidResponse(String provider, String modelName,
                                                     String responseIssue, String responseContent) {
        return new Builder(provider)
                .errorCode(ErrorCode.AI_RESPONSE_INVALID)
                .severity(ErrorSeverity.MEDIUM)
                .modelName(modelName)
                .message(String.format("Invalid AI response: %s", responseIssue))
                .metric("responseIssue", responseIssue)
                .metric("responseLength", responseContent != null ? responseContent.length() : 0)
                .metric("responseEmpty", responseContent == null || responseContent.trim().isEmpty())
                .build()
                .withAISuggestions(Arrays.asList(
                        "Retry request with modified prompt",
                        "Check prompt engineering best practices",
                        "Verify model parameters are appropriate",
                        "Consider switching to different model variant",
                        "Implement response validation and sanitization"
                ));
    }

    /**
     * Create exception for model performance issues
     */
    public static AIServiceException performanceIssue(String provider, String modelName,
                                                      Duration responseTime, Duration expectedTime) {
        return new Builder(provider)
                .errorCode(ErrorCode.AI_ENHANCEMENT_ERROR)
                .severity(ErrorSeverity.LOW)
                .modelName(modelName)
                .message(String.format("AI response time %dms exceeds expected %dms",
                        responseTime.toMillis(), expectedTime.toMillis()))
                .responseTime(responseTime)
                .metric("expectedResponseTimeMs", expectedTime.toMillis())
                .metric("actualResponseTimeMs", responseTime.toMillis())
                .metric("performanceDegradation",
                        (double) responseTime.toMillis() / expectedTime.toMillis())
                .build()
                .withAISuggestions(Arrays.asList(
                        "Monitor provider performance metrics",
                        "Consider switching to faster model variant",
                        "Implement timeout handling for slow responses",
                        "Cache frequently requested enhancements",
                        "Review prompt complexity and optimize"
                ));
    }

    /**
     * Create exception for token limit exceeded
     */
    public static AIServiceException tokenLimitExceeded(String provider, String modelName,
                                                        int tokenCount, int maxTokens) {
        return new Builder(provider)
                .errorCode(ErrorCode.AI_ENHANCEMENT_ERROR)
                .severity(ErrorSeverity.MEDIUM)
                .modelName(modelName)
                .message(String.format("Token count %d exceeds model limit %d", tokenCount, maxTokens))
                .tokenCount(tokenCount)
                .metric("maxTokens", maxTokens)
                .metric("tokenOverage", tokenCount - maxTokens)
                .metric("utilizationPercentage", (double) tokenCount / maxTokens * 100)
                .build()
                .withAISuggestions(Arrays.asList(
                        "Reduce prompt size or complexity",
                        "Split large requests into smaller chunks",
                        "Use summarization before sending to AI",
                        "Switch to model with higher token limit",
                        "Implement intelligent text truncation"
                ));
    }

    // === GETTERS ===

    public String getAiProvider() { return aiProvider; }

    public String getModelName() { return modelName; }

    public AIRequestContext getRequestContext() { return requestContext; }

    public Map<String, Object> getProviderMetrics() { return Collections.unmodifiableMap(providerMetrics); }

    public Map<String, String> getApiHeaders() { return Collections.unmodifiableMap(apiHeaders); }

    public List<String> getFallbackProviders() { return Collections.unmodifiableList(fallbackProviders); }

    public Duration getResponseTime() { return responseTime; }

    public Double getCostUsd() { return costUsd; }

    public Integer getTokenCount() { return tokenCount; }

    public String getRequestId() { return requestId; }

    public Map<String, Object> getModelParameters() { return Collections.unmodifiableMap(modelParameters); }

    // === UTILITY METHODS ===

    /**
     * Add AI-specific recovery suggestions
     */
    public AIServiceException withAISuggestions(List<String> suggestions) {
        suggestions.forEach(this::withSuggestion);
        return this;
    }

    /**
     * Add provider metric
     */
    public AIServiceException withProviderMetric(String key, Object value) {
        this.providerMetrics.put(key, value);
        this.withContext(key, value);
        return this;
    }

    /**
     * Add API header information
     */
    public AIServiceException withApiHeader(String key, String value) {
        this.apiHeaders.put(key, value);
        return this;
    }

    /**
     * Add model parameter
     */
    public AIServiceException withModelParameter(String key, Object value) {
        this.modelParameters.put(key, value);
        return this;
    }

    /**
     * Check if exception is related to authentication
     */
    public boolean isAuthenticationError() {
        return getErrorCode() == ErrorCode.AI_API_KEY_INVALID ||
                getMessage().toLowerCase().contains("unauthorized") ||
                getMessage().toLowerCase().contains("authentication");
    }

    /**
     * Check if exception is related to rate limiting
     */
    public boolean isRateLimitError() {
        return getErrorCode() == ErrorCode.AI_RATE_LIMIT_EXCEEDED ||
                getMessage().toLowerCase().contains("rate limit") ||
                getMessage().toLowerCase().contains("quota exceeded");
    }

    /**
     * Check if exception is related to cost limits
     */
    public boolean isCostLimitError() {
        return getErrorCode() == ErrorCode.AI_COST_LIMIT_EXCEEDED ||
                getMessage().toLowerCase().contains("cost limit") ||
                getMessage().toLowerCase().contains("budget exceeded");
    }

    /**
     * Check if exception indicates service unavailability
     */
    public boolean isServiceUnavailableError() {
        return getErrorCode() == ErrorCode.AI_SERVICE_UNAVAILABLE ||
                getMessage().toLowerCase().contains("service unavailable") ||
                getMessage().toLowerCase().contains("temporarily unavailable");
    }

    /**
     * Check if fallback providers are available
     */
    public boolean hasFallbackProviders() {
        return !fallbackProviders.isEmpty();
    }

    /**
     * Get next fallback provider
     */
    public String getNextFallbackProvider() {
        return fallbackProviders.isEmpty() ? null : fallbackProviders.get(0);
    }

    /**
     * Check if request should be retried
     */
    public boolean shouldRetry() {
        return isRetryable() &&
                (isRateLimitError() || isServiceUnavailableError()) &&
                !isCostLimitError();
    }

    /**
     * Get suggested retry delay
     */
    public Duration getSuggestedRetryDelay() {
        if (isRateLimitError()) {
            return Duration.ofMinutes(1); // Standard rate limit retry
        } else if (isServiceUnavailableError()) {
            return Duration.ofSeconds(30); // Service outage retry
        } else {
            return Duration.ofSeconds(5); // Default retry delay
        }
    }

    /**
     * Get AI service diagnostic information
     */
    public Map<String, Object> getAIDiagnostics() {
        Map<String, Object> diagnostics = new HashMap<>(toJson());

        diagnostics.put("aiProvider", aiProvider);
        diagnostics.put("modelName", modelName);
        diagnostics.put("requestId", requestId);
        diagnostics.put("responseTimeMs", responseTime != null ? responseTime.toMillis() : null);
        diagnostics.put("costUsd", costUsd);
        diagnostics.put("tokenCount", tokenCount);
        diagnostics.put("providerMetrics", providerMetrics);
        diagnostics.put("modelParameters", modelParameters);
        diagnostics.put("fallbackProviders", fallbackProviders);

        // Add API headers (sanitized)
        Map<String, String> sanitizedHeaders = new HashMap<>();
        apiHeaders.forEach((key, value) -> {
            if (key.toLowerCase().contains("authorization") ||
                    key.toLowerCase().contains("api-key")) {
                sanitizedHeaders.put(key, "***REDACTED***");
            } else {
                sanitizedHeaders.put(key, value);
            }
        });
        diagnostics.put("apiHeaders", sanitizedHeaders);

        // Add error classification
        diagnostics.put("isAuthenticationError", isAuthenticationError());
        diagnostics.put("isRateLimitError", isRateLimitError());
        diagnostics.put("isCostLimitError", isCostLimitError());
        diagnostics.put("isServiceUnavailableError", isServiceUnavailableError());
        diagnostics.put("shouldRetry", shouldRetry());
        diagnostics.put("suggestedRetryDelayMs", getSuggestedRetryDelay().toMillis());

        return diagnostics;
    }

    /**
     * Get AI service summary report
     */
    public String getAIServiceSummary() {
        StringBuilder summary = new StringBuilder();

        summary.append("AI Service Error Summary:\n");
        summary.append("========================\n");
        summary.append("Provider: ").append(aiProvider).append("\n");
        summary.append("Model: ").append(modelName).append("\n");
        summary.append("Error Code: ").append(getErrorCode().getCode()).append("\n");
        summary.append("Severity: ").append(getSeverity().getFormattedDisplay()).append("\n");
        summary.append("Request ID: ").append(requestId).append("\n");

        if (responseTime != null) {
            summary.append("Response Time: ").append(responseTime.toMillis()).append("ms\n");
        }

        if (costUsd != null) {
            summary.append("Cost: $").append(String.format("%.4f", costUsd)).append("\n");
        }

        if (tokenCount != null) {
            summary.append("Tokens: ").append(tokenCount).append("\n");
        }

        if (!fallbackProviders.isEmpty()) {
            summary.append("Fallback Providers: ").append(String.join(", ", fallbackProviders)).append("\n");
        }

        if (!providerMetrics.isEmpty()) {
            summary.append("\nProvider Metrics:\n");
            providerMetrics.forEach((key, value) ->
                    summary.append("  ").append(key).append(": ").append(value).append("\n"));
        }

        // Add retry information
        if (shouldRetry()) {
            summary.append("\nRetry Information:\n");
            summary.append("  Retryable: Yes\n");
            summary.append("  Suggested Delay: ").append(getSuggestedRetryDelay().toSeconds()).append(" seconds\n");
            if (hasFallbackProviders()) {
                summary.append("  Next Fallback: ").append(getNextFallbackProvider()).append("\n");
            }
        }

        return summary.toString();
    }

    /**
     * Get provider performance analysis
     */
    public String getPerformanceAnalysis() {
        if (responseTime == null && costUsd == null && tokenCount == null) {
            return "No performance data available.";
        }

        StringBuilder analysis = new StringBuilder();
        analysis.append("AI Provider Performance Analysis:\n");
        analysis.append("=================================\n");

        if (responseTime != null) {
            analysis.append("Response Time: ").append(responseTime.toMillis()).append("ms");
            if (responseTime.toMillis() > 5000) {
                analysis.append(" (SLOW)");
            } else if (responseTime.toMillis() > 2000) {
                analysis.append(" (MODERATE)");
            } else {
                analysis.append(" (FAST)");
            }
            analysis.append("\n");
        }

        if (costUsd != null) {
            analysis.append("Request Cost: $").append(String.format("%.6f", costUsd)).append("\n");

            if (tokenCount != null && costUsd > 0) {
                double costPerToken = costUsd / tokenCount;
                analysis.append("Cost per Token: $").append(String.format("%.8f", costPerToken)).append("\n");
            }
        }

        if (tokenCount != null) {
            analysis.append("Token Usage: ").append(tokenCount).append(" tokens\n");

            // Token efficiency analysis
            Object maxTokens = providerMetrics.get("maxTokens");
            if (maxTokens instanceof Number) {
                double utilization = (double) tokenCount / ((Number) maxTokens).doubleValue() * 100;
                analysis.append("Token Utilization: ").append(String.format("%.1f%%", utilization)).append("\n");
            }
        }

        return analysis.toString();
    }

    // === PRIVATE HELPER METHODS ===

    private void initializeAIContext() {
        withContext("aiProvider", aiProvider);
        withContext("modelName", modelName);
        withContext("requestId", requestId);
        if (responseTime != null) {
            withContext("responseTimeMs", responseTime.toMillis());
        }
        if (costUsd != null) {
            withContext("costUsd", costUsd);
        }
        if (tokenCount != null) {
            withContext("tokenCount", tokenCount);
        }
    }

    private static Map<String, Object> createAIContext(String aiProvider, String modelName,
                                                       AIRequestContext requestContext,
                                                       Map<String, Object> providerMetrics) {
        Map<String, Object> context = new HashMap<>();

        if (aiProvider != null) {
            context.put("aiProvider", aiProvider);
        }
        if (modelName != null) {
            context.put("modelName", modelName);
        }
        if (requestContext != null) {
            context.put("requestType", requestContext.getRequestType());
            context.put("promptLength", requestContext.getPromptLength());
        }
        if (providerMetrics != null) {
            context.putAll(providerMetrics);
        }

        return context;
    }

    private static List<String> createAISuggestions(ErrorCode errorCode, String aiProvider,
                                                    List<String> fallbackProviders) {
        List<String> suggestions = new ArrayList<>();

        switch (errorCode) {
            case AI_API_KEY_INVALID -> {
                suggestions.add("Verify API key is correct and not expired");
                suggestions.add("Check API key permissions and scope");
                suggestions.add("Regenerate API key from provider dashboard");
            }
            case AI_RATE_LIMIT_EXCEEDED -> {
                suggestions.add("Wait for rate limit window to reset");
                suggestions.add("Consider upgrading to higher rate limit tier");
                suggestions.add("Implement request batching to optimize usage");
            }
            case AI_SERVICE_UNAVAILABLE -> {
                suggestions.add("Check provider status page for known issues");
                suggestions.add("Retry request after short delay");
                suggestions.add("Switch to configured fallback provider");
            }
            case AI_COST_LIMIT_EXCEEDED -> {
                suggestions.add("Review and adjust cost limits in configuration");
                suggestions.add("Optimize prompts to reduce token usage");
                suggestions.add("Consider using less expensive models");
            }
            default -> {
                suggestions.add("Check AI provider configuration and credentials");
                suggestions.add("Review request parameters and prompt format");
                suggestions.add("Monitor provider health and status");
            }
        }

        // Add fallback suggestions
        if (fallbackProviders != null && !fallbackProviders.isEmpty()) {
            suggestions.add("Consider using fallback provider: " + fallbackProviders.get(0));
        }

        return suggestions;
    }

    private String generateRequestId() {
        return "AI-REQ-" + System.currentTimeMillis() + "-" +
                Integer.toHexString(hashCode()).toUpperCase();
    }

    // === ENHANCED STRING REPRESENTATION ===

    @Override
    public String toString() {
        return String.format("AIServiceException[%s:%s] %s (Provider: %s, Model: %s, Request: %s)",
                getErrorCode().getCode(),
                getSeverity().name(),
                getMessage(),
                aiProvider,
                modelName,
                requestId);
    }
}

// === SUPPORTING CLASSES ===

/**
 * Context information for AI requests
 */
class AIRequestContext {
    private final String requestType;
    private final int promptLength;
    private final String contentType;
    private final Map<String, Object> parameters;
    private final LocalDateTime requestTime;

    public AIRequestContext(String requestType, int promptLength, String contentType,
                            Map<String, Object> parameters) {
        this.requestType = requestType;
        this.promptLength = promptLength;
        this.contentType = contentType;
        this.parameters = parameters != null ? new HashMap<>(parameters) : new HashMap<>();
        this.requestTime = LocalDateTime.now();
    }

    // Getters
    public String getRequestType() { return requestType; }
    public int getPromptLength() { return promptLength; }
    public String getContentType() { return contentType; }
    public Map<String, Object> getParameters() { return Collections.unmodifiableMap(parameters); }
    public LocalDateTime getRequestTime() { return requestTime; }

    @Override
    public String toString() {
        return String.format("AIRequestContext[type=%s, promptLength=%d, contentType=%s]",
                requestType, promptLength, contentType);
    }
}
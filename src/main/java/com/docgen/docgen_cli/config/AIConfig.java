package com.docgen.docgen_cli.config;



import jakarta.validation.Valid;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Comprehensive AI configuration for DocGenCLI AI enhancement services.
 * This specialized configuration class manages all aspects of AI integration including:
 * - Multi-provider AI service configuration (OpenAI, Anthropic, Azure, Local)
 * - Advanced prompt engineering and template management
 * - Cost tracking and budget management
 * - Rate limiting and retry policies
 * - Context management and memory optimization
 * - Model-specific parameter tuning
 * - Security and privacy controls
 * - Performance monitoring and analytics
 * - Failover and load balancing strategies
 * - Custom model fine-tuning parameters
 *
 * Features:
 * - Support for multiple AI providers simultaneously
 * - Dynamic model selection based on task complexity
 * - Intelligent cost optimization and usage tracking
 * - Advanced retry strategies with exponential backoff
 * - Context-aware prompt engineering
 * - Security controls for sensitive data
 * - Performance monitoring and optimization
 * - Extensible architecture for custom providers
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
@Configuration
@ConfigurationProperties(prefix = "docgen.ai")
@Validated
public class AIConfig {

    // === CORE AI SETTINGS ===

    private boolean enabled = false;
    private boolean enhanceMethods = true;
    private boolean enhanceClasses = true;
    private boolean enhanceEndpoints = true;
    private boolean enhanceAccessors = false;
    private boolean includeArchitectureAnalysis = true;
    private boolean includePerformanceRecommendations = false;
    private boolean includeSecurityAnalysis = false;
    private boolean includeBestPractices = true;
    private boolean includeCodeExamples = true;
    private boolean includeUsagePatterns = true;

    // === PROVIDER CONFIGURATION ===

    @NotNull(message = "Primary AI provider cannot be null")
    private String primaryProvider = "openai-gpt4";

    private List<String> fallbackProviders = Arrays.asList("anthropic-claude", "azure-openai");
    private boolean enableFallbackProviders = true;
    private boolean enableLoadBalancing = false;

    @Valid
    private Map<String, ProviderConfig> providers = new ConcurrentHashMap<>();

    // === MODEL CONFIGURATION ===

    @Valid
    private ModelConfig model = new ModelConfig();

    public static class ModelConfig {
        @NotBlank(message = "Model name cannot be blank")
        private String name = "gpt-4";

        @DecimalMin(value = "0.0", message = "Temperature must be between 0.0 and 2.0")
        @DecimalMax(value = "2.0", message = "Temperature must be between 0.0 and 2.0")
        private double temperature = 0.3;

        @DecimalMin(value = "0.0", message = "Top-p must be between 0.0 and 1.0")
        @DecimalMax(value = "1.0", message = "Top-p must be between 0.0 and 1.0")
        private double topP = 0.9;

        @DecimalMin(value = "-2.0", message = "Frequency penalty must be between -2.0 and 2.0")
        @DecimalMax(value = "2.0", message = "Frequency penalty must be between -2.0 and 2.0")
        private double frequencyPenalty = 0.0;

        @DecimalMin(value = "-2.0", message = "Presence penalty must be between -2.0 and 2.0")
        @DecimalMax(value = "2.0", message = "Presence penalty must be between -2.0 and 2.0")
        private double presencePenalty = 0.0;

        @Min(value = 50, message = "Maximum tokens must be at least 50")
        @Max(value = 32000, message = "Maximum tokens cannot exceed 32000")
        private int maxTokens = 2000;

        @Min(value = 100, message = "Context window must be at least 100")
        @Max(value = 128000, message = "Context window cannot exceed 128000")
        private int contextWindow = 8192;

        private List<String> stopSequences = new ArrayList<>();

        // Model-specific settings for different providers
        private Map<String, Object> providerSpecificSettings = new HashMap<>();

        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public double getTemperature() { return temperature; }
        public void setTemperature(double temperature) { this.temperature = temperature; }

        public double getTopP() { return topP; }
        public void setTopP(double topP) { this.topP = topP; }

        public double getFrequencyPenalty() { return frequencyPenalty; }
        public void setFrequencyPenalty(double frequencyPenalty) { this.frequencyPenalty = frequencyPenalty; }

        public double getPresencePenalty() { return presencePenalty; }
        public void setPresencePenalty(double presencePenalty) { this.presencePenalty = presencePenalty; }

        public int getMaxTokens() { return maxTokens; }
        public void setMaxTokens(int maxTokens) { this.maxTokens = maxTokens; }

        public int getContextWindow() { return contextWindow; }
        public void setContextWindow(int contextWindow) { this.contextWindow = contextWindow; }

        public List<String> getStopSequences() { return stopSequences; }
        public void setStopSequences(List<String> stopSequences) { this.stopSequences = stopSequences; }

        public Map<String, Object> getProviderSpecificSettings() { return providerSpecificSettings; }
        public void setProviderSpecificSettings(Map<String, Object> providerSpecificSettings) { this.providerSpecificSettings = providerSpecificSettings; }
    }

    // === PROVIDER-SPECIFIC CONFIGURATION ===

    public static class ProviderConfig {
        @NotBlank(message = "Provider name cannot be blank")
        private String name;

        @NotBlank(message = "Provider type cannot be blank")
        private String type; // openai, anthropic, azure, local, custom

        private String apiKey;
        private String apiUrl;
        private String organization;
        private String region;

        @Min(value = 1000, message = "Timeout must be at least 1 second")
        @Max(value = 300000, message = "Timeout cannot exceed 5 minutes")
        private long timeoutMs = 30000;

        @Min(value = 1, message = "Max retries must be at least 1")
        @Max(value = 10, message = "Max retries cannot exceed 10")
        private int maxRetries = 3;

        @Min(value = 100, message = "Retry delay must be at least 100ms")
        @Max(value = 60000, message = "Retry delay cannot exceed 60 seconds")
        private long retryDelayMs = 1000;

        private boolean enableExponentialBackoff = true;

        @DecimalMin(value = "1.0", message = "Backoff multiplier must be at least 1.0")
        @DecimalMax(value = "10.0", message = "Backoff multiplier cannot exceed 10.0")
        private double backoffMultiplier = 2.0;

        // Rate limiting
        @Min(value = 1, message = "Requests per minute must be at least 1")
        @Max(value = 10000, message = "Requests per minute cannot exceed 10000")
        private int requestsPerMinute = 60;

        @Min(value = 1000, message = "Tokens per minute must be at least 1000")
        @Max(value = 1000000, message = "Tokens per minute cannot exceed 1000000")
        private int tokensPerMinute = 40000;

        // Cost tracking
        @DecimalMin(value = "0.0", message = "Cost per token cannot be negative")
        private double inputCostPerToken = 0.00003; // $0.03 per 1K tokens (GPT-4 default)

        @DecimalMin(value = "0.0", message = "Output cost per token cannot be negative")
        private double outputCostPerToken = 0.00006; // $0.06 per 1K tokens (GPT-4 default)

        private boolean enableCostTracking = true;

        // Model selection
        private List<String> supportedModels = new ArrayList<>();
        private String defaultModel;

        // Custom headers and parameters
        private Map<String, String> customHeaders = new HashMap<>();
        private Map<String, Object> customParameters = new HashMap<>();

        // Health check settings
        private boolean enableHealthCheck = true;
        private Duration healthCheckInterval = Duration.ofMinutes(5);
        private String healthCheckEndpoint;

        // Security settings
        private boolean enableTlsVerification = true;
        private String certificatePath;
        private boolean logRequestsAndResponses = false; // Security: disable by default

        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }

        public String getApiUrl() { return apiUrl; }
        public void setApiUrl(String apiUrl) { this.apiUrl = apiUrl; }

        public String getOrganization() { return organization; }
        public void setOrganization(String organization) { this.organization = organization; }

        public String getRegion() { return region; }
        public void setRegion(String region) { this.region = region; }

        public long getTimeoutMs() { return timeoutMs; }
        public void setTimeoutMs(long timeoutMs) { this.timeoutMs = timeoutMs; }

        public int getMaxRetries() { return maxRetries; }
        public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }

        public long getRetryDelayMs() { return retryDelayMs; }
        public void setRetryDelayMs(long retryDelayMs) { this.retryDelayMs = retryDelayMs; }

        public boolean isEnableExponentialBackoff() { return enableExponentialBackoff; }
        public void setEnableExponentialBackoff(boolean enableExponentialBackoff) { this.enableExponentialBackoff = enableExponentialBackoff; }

        public double getBackoffMultiplier() { return backoffMultiplier; }
        public void setBackoffMultiplier(double backoffMultiplier) { this.backoffMultiplier = backoffMultiplier; }

        public int getRequestsPerMinute() { return requestsPerMinute; }
        public void setRequestsPerMinute(int requestsPerMinute) { this.requestsPerMinute = requestsPerMinute; }

        public int getTokensPerMinute() { return tokensPerMinute; }
        public void setTokensPerMinute(int tokensPerMinute) { this.tokensPerMinute = tokensPerMinute; }

        public double getInputCostPerToken() { return inputCostPerToken; }
        public void setInputCostPerToken(double inputCostPerToken) { this.inputCostPerToken = inputCostPerToken; }

        public double getOutputCostPerToken() { return outputCostPerToken; }
        public void setOutputCostPerToken(double outputCostPerToken) { this.outputCostPerToken = outputCostPerToken; }

        public boolean isEnableCostTracking() { return enableCostTracking; }
        public void setEnableCostTracking(boolean enableCostTracking) { this.enableCostTracking = enableCostTracking; }

        public List<String> getSupportedModels() { return supportedModels; }
        public void setSupportedModels(List<String> supportedModels) { this.supportedModels = supportedModels; }

        public String getDefaultModel() { return defaultModel; }
        public void setDefaultModel(String defaultModel) { this.defaultModel = defaultModel; }

        public Map<String, String> getCustomHeaders() { return customHeaders; }
        public void setCustomHeaders(Map<String, String> customHeaders) { this.customHeaders = customHeaders; }

        public Map<String, Object> getCustomParameters() { return customParameters; }
        public void setCustomParameters(Map<String, Object> customParameters) { this.customParameters = customParameters; }

        public boolean isEnableHealthCheck() { return enableHealthCheck; }
        public void setEnableHealthCheck(boolean enableHealthCheck) { this.enableHealthCheck = enableHealthCheck; }

        public Duration getHealthCheckInterval() { return healthCheckInterval; }
        public void setHealthCheckInterval(Duration healthCheckInterval) { this.healthCheckInterval = healthCheckInterval; }

        public String getHealthCheckEndpoint() { return healthCheckEndpoint; }
        public void setHealthCheckEndpoint(String healthCheckEndpoint) { this.healthCheckEndpoint = healthCheckEndpoint; }

        public boolean isEnableTlsVerification() { return enableTlsVerification; }
        public void setEnableTlsVerification(boolean enableTlsVerification) { this.enableTlsVerification = enableTlsVerification; }

        public String getCertificatePath() { return certificatePath; }
        public void setCertificatePath(String certificatePath) { this.certificatePath = certificatePath; }

        public boolean isLogRequestsAndResponses() { return logRequestsAndResponses; }
        public void setLogRequestsAndResponses(boolean logRequestsAndResponses) { this.logRequestsAndResponses = logRequestsAndResponses; }
    }

    // === PROMPT ENGINEERING CONFIGURATION ===

    @Valid
    private PromptConfig prompts = new PromptConfig();

    public static class PromptConfig {
        private boolean enableDynamicPrompts = true;
        private boolean enableContextOptimization = true;
        private boolean enablePromptCaching = true;

        @Min(value = 100, message = "Maximum prompt length must be at least 100")
        @Max(value = 50000, message = "Maximum prompt length cannot exceed 50000")
        private int maxPromptLength = 8000;

        private String systemPrompt = """
            You are an expert software documentation assistant. Your task is to generate clear, 
            comprehensive, and professional documentation for Java code. Focus on:
            - Clear explanations of functionality
            - Practical usage examples
            - Best practices and patterns
            - Performance considerations
            - Security implications where relevant
            Keep responses concise but informative.
            """;

        // Task-specific prompt templates
        private Map<String, String> taskPrompts = new HashMap<>(Map.of(
                "enhance_method", """
                Analyze this Java method and provide comprehensive documentation:
                
                Method: {methodSignature}
                Code: {methodCode}
                Context: {classContext}
                
                Provide:
                1. Clear description of functionality
                2. Parameter explanations
                3. Return value description
                4. Usage example
                5. Any notable considerations
                """,

                "enhance_class", """
                Analyze this Java class and provide comprehensive documentation:
                
                Class: {className}
                Package: {packageName}
                Methods: {methodSummaries}
                Fields: {fieldSummaries}
                
                Provide:
                1. Class purpose and responsibility
                2. Key functionality overview
                3. Usage patterns and examples
                4. Relationship to other classes
                5. Design patterns used (if any)
                """,

                "enhance_endpoint", """
                Document this REST API endpoint:
                
                Endpoint: {httpMethod} {path}
                Controller: {controllerName}
                Method: {methodName}
                Parameters: {parameters}
                
                Provide:
                1. Endpoint purpose and functionality
                2. Request/response format
                3. Parameter descriptions
                4. Example requests and responses
                5. Error conditions and status codes
                """,

                "architecture_analysis", """
                Analyze the overall architecture of this Spring Boot project:
                
                Project: {projectName}
                Controllers: {controllerCount}
                Services: {serviceCount}
                Repositories: {repositoryCount}
                Entities: {entityCount}
                
                Key packages: {packages}
                Technologies: {technologies}
                
                Provide:
                1. Architectural overview
                2. Design patterns identified
                3. Technology stack analysis
                4. Best practices observed
                5. Potential improvements
                """
        ));

        // Context-aware prompt modifications
        private Map<String, String> contextModifiers = new HashMap<>(Map.of(
                "high_complexity", "Pay special attention to complex logic and provide detailed explanations.",
                "security_sensitive", "Focus on security implications and best practices.",
                "performance_critical", "Emphasize performance considerations and optimization opportunities.",
                "public_api", "Provide comprehensive documentation suitable for external consumers.",
                "deprecated", "Explain deprecation reasons and suggest alternatives."
        ));

        // Response formatting preferences
        private String responseFormat = "markdown";
        private boolean includeCodeExamples = true;
        private boolean includeUseCases = true;
        private boolean includeBestPractices = true;
        private int maxExamples = 3;

        // Getters and setters
        public boolean isEnableDynamicPrompts() { return enableDynamicPrompts; }
        public void setEnableDynamicPrompts(boolean enableDynamicPrompts) { this.enableDynamicPrompts = enableDynamicPrompts; }

        public boolean isEnableContextOptimization() { return enableContextOptimization; }
        public void setEnableContextOptimization(boolean enableContextOptimization) { this.enableContextOptimization = enableContextOptimization; }

        public boolean isEnablePromptCaching() { return enablePromptCaching; }
        public void setEnablePromptCaching(boolean enablePromptCaching) { this.enablePromptCaching = enablePromptCaching; }

        public int getMaxPromptLength() { return maxPromptLength; }
        public void setMaxPromptLength(int maxPromptLength) { this.maxPromptLength = maxPromptLength; }

        public String getSystemPrompt() { return systemPrompt; }
        public void setSystemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; }

        public Map<String, String> getTaskPrompts() { return taskPrompts; }
        public void setTaskPrompts(Map<String, String> taskPrompts) { this.taskPrompts = taskPrompts; }

        public Map<String, String> getContextModifiers() { return contextModifiers; }
        public void setContextModifiers(Map<String, String> contextModifiers) { this.contextModifiers = contextModifiers; }

        public String getResponseFormat() { return responseFormat; }
        public void setResponseFormat(String responseFormat) { this.responseFormat = responseFormat; }

        public boolean isIncludeCodeExamples() { return includeCodeExamples; }
        public void setIncludeCodeExamples(boolean includeCodeExamples) { this.includeCodeExamples = includeCodeExamples; }

        public boolean isIncludeUseCases() { return includeUseCases; }
        public void setIncludeUseCases(boolean includeUseCases) { this.includeUseCases = includeUseCases; }

        public boolean isIncludeBestPractices() { return includeBestPractices; }
        public void setIncludeBestPractices(boolean includeBestPractices) { this.includeBestPractices = includeBestPractices; }

        public int getMaxExamples() { return maxExamples; }
        public void setMaxExamples(int maxExamples) { this.maxExamples = maxExamples; }
    }

    // === COST AND BUDGET MANAGEMENT ===

    @Valid
    private CostConfig cost = new CostConfig();

    public static class CostConfig {
        private boolean enableCostTracking = true;
        private boolean enableBudgetLimits = true;

        @DecimalMin(value = "0.01", message = "Daily budget must be at least $0.01")
        @DecimalMax(value = "1000.00", message = "Daily budget cannot exceed $1000.00")
        private double dailyBudgetUsd = 10.0;

        @DecimalMin(value = "0.01", message = "Monthly budget must be at least $0.01")
        @DecimalMax(value = "10000.00", message = "Monthly budget cannot exceed $10000.00")
        private double monthlyBudgetUsd = 100.0;

        @DecimalMin(value = "0.01", message = "Per-request limit must be at least $0.01")
        @DecimalMax(value = "10.00", message = "Per-request limit cannot exceed $10.00")
        private double maxCostPerRequestUsd = 0.50;

        private boolean enableCostOptimization = true;
        private boolean enableCostAlerts = true;

        @DecimalMin(value = "0.1", message = "Alert threshold must be at least 10%")
        @DecimalMax(value = "1.0", message = "Alert threshold cannot exceed 100%")
        private double alertThreshold = 0.8; // 80% of budget

        private String alertEmail;
        private String alertWebhook;

        // Cost optimization strategies
        private boolean enableModelDowngrading = true; // Use cheaper models when appropriate
        private boolean enableTokenOptimization = true; // Optimize token usage
        private boolean enableBatchProcessing = true; // Batch requests to reduce costs
        private boolean enableResultCaching = true; // Cache results to avoid redundant requests

        // Usage analytics
        private boolean enableUsageTracking = true;
        private boolean enablePerformanceMetrics = true;
        private Duration reportingInterval = Duration.ofDays(1);

        // Getters and setters
        public boolean isEnableCostTracking() { return enableCostTracking; }
        public void setEnableCostTracking(boolean enableCostTracking) { this.enableCostTracking = enableCostTracking; }

        public boolean isEnableBudgetLimits() { return enableBudgetLimits; }
        public void setEnableBudgetLimits(boolean enableBudgetLimits) { this.enableBudgetLimits = enableBudgetLimits; }

        public double getDailyBudgetUsd() { return dailyBudgetUsd; }
        public void setDailyBudgetUsd(double dailyBudgetUsd) { this.dailyBudgetUsd = dailyBudgetUsd; }

        public double getMonthlyBudgetUsd() { return monthlyBudgetUsd; }
        public void setMonthlyBudgetUsd(double monthlyBudgetUsd) { this.monthlyBudgetUsd = monthlyBudgetUsd; }

        public double getMaxCostPerRequestUsd() { return maxCostPerRequestUsd; }
        public void setMaxCostPerRequestUsd(double maxCostPerRequestUsd) { this.maxCostPerRequestUsd = maxCostPerRequestUsd; }

        public boolean isEnableCostOptimization() { return enableCostOptimization; }
        public void setEnableCostOptimization(boolean enableCostOptimization) { this.enableCostOptimization = enableCostOptimization; }

        public boolean isEnableCostAlerts() { return enableCostAlerts; }
        public void setEnableCostAlerts(boolean enableCostAlerts) { this.enableCostAlerts = enableCostAlerts; }

        public double getAlertThreshold() { return alertThreshold; }
        public void setAlertThreshold(double alertThreshold) { this.alertThreshold = alertThreshold; }

        public String getAlertEmail() { return alertEmail; }
        public void setAlertEmail(String alertEmail) { this.alertEmail = alertEmail; }

        public String getAlertWebhook() { return alertWebhook; }
        public void setAlertWebhook(String alertWebhook) { this.alertWebhook = alertWebhook; }

        public boolean isEnableModelDowngrading() { return enableModelDowngrading; }
        public void setEnableModelDowngrading(boolean enableModelDowngrading) { this.enableModelDowngrading = enableModelDowngrading; }

        public boolean isEnableTokenOptimization() { return enableTokenOptimization; }
        public void setEnableTokenOptimization(boolean enableTokenOptimization) { this.enableTokenOptimization = enableTokenOptimization; }

        public boolean isEnableBatchProcessing() { return enableBatchProcessing; }
        public void setEnableBatchProcessing(boolean enableBatchProcessing) { this.enableBatchProcessing = enableBatchProcessing; }

        public boolean isEnableResultCaching() { return enableResultCaching; }
        public void setEnableResultCaching(boolean enableResultCaching) { this.enableResultCaching = enableResultCaching; }

        public boolean isEnableUsageTracking() { return enableUsageTracking; }
        public void setEnableUsageTracking(boolean enableUsageTracking) { this.enableUsageTracking = enableUsageTracking; }

        public boolean isEnablePerformanceMetrics() { return enablePerformanceMetrics; }
        public void setEnablePerformanceMetrics(boolean enablePerformanceMetrics) { this.enablePerformanceMetrics = enablePerformanceMetrics; }

        public Duration getReportingInterval() { return reportingInterval; }
        public void setReportingInterval(Duration reportingInterval) { this.reportingInterval = reportingInterval; }
    }

    // === PROCESSING CONFIGURATION ===

    @Valid
    private ProcessingConfig processing = new ProcessingConfig();

    public static class ProcessingConfig {
        @Min(value = 1, message = "Batch size must be at least 1")
        @Max(value = 100, message = "Batch size cannot exceed 100")
        private int batchSize = 5;

        @Min(value = 1, message = "Concurrent requests must be at least 1")
        @Max(value = 20, message = "Concurrent requests cannot exceed 20")
        private int maxConcurrentRequests = 3;

        @Min(value = 100, message = "Request delay must be at least 100ms")
        @Max(value = 30000, message = "Request delay cannot exceed 30 seconds")
        private long requestDelayMs = 1000;

        private boolean enableAdaptiveThrottling = true;
        private boolean enableQueueManagement = true;

        @Min(value = 10, message = "Queue size must be at least 10")
        @Max(value = 10000, message = "Queue size cannot exceed 10000")
        private int maxQueueSize = 1000;

        // Context management
        private boolean enableContextCompression = true;
        private boolean enableContextCaching = true;

        @Min(value = 1000, message = "Context cache size must be at least 1000")
        @Max(value = 100000, message = "Context cache size cannot exceed 100000")
        private int contextCacheSize = 10000;

        private Duration contextCacheTtl = Duration.ofHours(1);

        // Response processing
        private boolean enableResponseValidation = true;
        private boolean enableResponseFiltering = true;
        private boolean enableResponseEnrichment = true;

        @Min(value = 10, message = "Minimum response length must be at least 10")
        @Max(value = 10000, message = "Maximum response length cannot exceed 10000")
        private int minResponseLength = 50;

        @Min(value = 100, message = "Maximum response length must be at least 100")
        @Max(value = 50000, message = "Maximum response length cannot exceed 50000")
        private int maxResponseLength = 5000;

        // Quality control
        private boolean enableQualityFiltering = true;
        private double minQualityScore = 0.7;

        private List<String> forbiddenPatterns = Arrays.asList(
                "I cannot", "I don't know", "As an AI", "I'm not able to"
        );

        private List<String> requiredPatterns = new ArrayList<>();

        // Getters and setters
        public int getBatchSize() { return batchSize; }
        public void setBatchSize(int batchSize) { this.batchSize = batchSize; }

        public int getMaxConcurrentRequests() { return maxConcurrentRequests; }
        public void setMaxConcurrentRequests(int maxConcurrentRequests) { this.maxConcurrentRequests = maxConcurrentRequests; }

        public long getRequestDelayMs() { return requestDelayMs; }
        public void setRequestDelayMs(long requestDelayMs) { this.requestDelayMs = requestDelayMs; }

        public boolean isEnableAdaptiveThrottling() { return enableAdaptiveThrottling; }
        public void setEnableAdaptiveThrottling(boolean enableAdaptiveThrottling) { this.enableAdaptiveThrottling = enableAdaptiveThrottling; }

        public boolean isEnableQueueManagement() { return enableQueueManagement; }
        public void setEnableQueueManagement(boolean enableQueueManagement) { this.enableQueueManagement = enableQueueManagement; }

        public int getMaxQueueSize() { return maxQueueSize; }
        public void setMaxQueueSize(int maxQueueSize) { this.maxQueueSize = maxQueueSize; }

        public boolean isEnableContextCompression() { return enableContextCompression; }
        public void setEnableContextCompression(boolean enableContextCompression) { this.enableContextCompression = enableContextCompression; }

        public boolean isEnableContextCaching() { return enableContextCaching; }
        public void setEnableContextCaching(boolean enableContextCaching) { this.enableContextCaching = enableContextCaching; }

        public int getContextCacheSize() { return contextCacheSize; }
        public void setContextCacheSize(int contextCacheSize) { this.contextCacheSize = contextCacheSize; }

        public Duration getContextCacheTtl() { return contextCacheTtl; }
        public void setContextCacheTtl(Duration contextCacheTtl) { this.contextCacheTtl = contextCacheTtl; }

        public boolean isEnableResponseValidation() { return enableResponseValidation; }
        public void setEnableResponseValidation(boolean enableResponseValidation) { this.enableResponseValidation = enableResponseValidation; }

        public boolean isEnableResponseFiltering() { return enableResponseFiltering; }
        public void setEnableResponseFiltering(boolean enableResponseFiltering) { this.enableResponseFiltering = enableResponseFiltering; }

        public boolean isEnableResponseEnrichment() { return enableResponseEnrichment; }
        public void setEnableResponseEnrichment(boolean enableResponseEnrichment) { this.enableResponseEnrichment = enableResponseEnrichment; }

        public int getMinResponseLength() { return minResponseLength; }
        public void setMinResponseLength(int minResponseLength) { this.minResponseLength = minResponseLength; }

        public int getMaxResponseLength() { return maxResponseLength; }
        public void setMaxResponseLength(int maxResponseLength) { this.maxResponseLength = maxResponseLength; }

        public boolean isEnableQualityFiltering() { return enableQualityFiltering; }
        public void setEnableQualityFiltering(boolean enableQualityFiltering) { this.enableQualityFiltering = enableQualityFiltering; }

        public double getMinQualityScore() { return minQualityScore; }
        public void setMinQualityScore(double minQualityScore) { this.minQualityScore = minQualityScore; }

        public List<String> getForbiddenPatterns() { return forbiddenPatterns; }
        public void setForbiddenPatterns(List<String> forbiddenPatterns) { this.forbiddenPatterns = forbiddenPatterns; }

        public List<String> getRequiredPatterns() { return requiredPatterns; }
        public void setRequiredPatterns(List<String> requiredPatterns) { this.requiredPatterns = requiredPatterns; }
    }

    // === SECURITY AND PRIVACY CONFIGURATION ===

    @Valid
    private SecurityConfig security = new SecurityConfig();

    public static class SecurityConfig {
        private boolean enableDataPrivacy = true;
        private boolean enableDataSanitization = true;
        private boolean enableRequestLogging = false; // Disabled by default for security
        private boolean enableResponseLogging = false; // Disabled by default for security

        // Data filtering patterns
        private List<String> sensitivePatterns = Arrays.asList(
                "password", "secret", "token", "key", "credential",
                "ssn", "social security", "credit card", "phone",
                "email", "@", "http://", "https://"
        );

        private List<String> allowedDomains = new ArrayList<>();
        private List<String> blockedDomains = new ArrayList<>();

        // Encryption settings
        private boolean enableEncryption = false;
        private String encryptionAlgorithm = "AES-256-GCM";
        private String encryptionKey;

        // Audit and compliance
        private boolean enableAuditLogging = true;
        private String auditLogPath = "logs/ai-audit.log";

        private boolean enableComplianceMode = false; // GDPR, CCPA, etc.
        private List<String> complianceStandards = new ArrayList<>();

        // Data retention
        @Min(value = 1, message = "Data retention days must be at least 1")
        @Max(value = 365, message = "Data retention days cannot exceed 365")
        private int dataRetentionDays = 30;

        private boolean enableAutomaticDeletion = true;

        // Access control
        private boolean enableAccessControl = false;
        private List<String> authorizedUsers = new ArrayList<>();
        private List<String> authorizedRoles = new ArrayList<>();

        // Getters and setters
        public boolean isEnableDataPrivacy() { return enableDataPrivacy; }
        public void setEnableDataPrivacy(boolean enableDataPrivacy) { this.enableDataPrivacy = enableDataPrivacy; }

        public boolean isEnableDataSanitization() { return enableDataSanitization; }
        public void setEnableDataSanitization(boolean enableDataSanitization) { this.enableDataSanitization = enableDataSanitization; }

        public boolean isEnableRequestLogging() { return enableRequestLogging; }
        public void setEnableRequestLogging(boolean enableRequestLogging) { this.enableRequestLogging = enableRequestLogging; }

        public boolean isEnableResponseLogging() { return enableResponseLogging; }
        public void setEnableResponseLogging(boolean enableResponseLogging) { this.enableResponseLogging = enableResponseLogging; }

        public List<String> getSensitivePatterns() { return sensitivePatterns; }
        public void setSensitivePatterns(List<String> sensitivePatterns) { this.sensitivePatterns = sensitivePatterns; }

        public List<String> getAllowedDomains() { return allowedDomains; }
        public void setAllowedDomains(List<String> allowedDomains) { this.allowedDomains = allowedDomains; }

        public List<String> getBlockedDomains() { return blockedDomains; }
        public void setBlockedDomains(List<String> blockedDomains) { this.blockedDomains = blockedDomains; }

        public boolean isEnableEncryption() { return enableEncryption; }
        public void setEnableEncryption(boolean enableEncryption) { this.enableEncryption = enableEncryption; }

        public String getEncryptionAlgorithm() { return encryptionAlgorithm; }
        public void setEncryptionAlgorithm(String encryptionAlgorithm) { this.encryptionAlgorithm = encryptionAlgorithm; }

        public String getEncryptionKey() { return encryptionKey; }
        public void setEncryptionKey(String encryptionKey) { this.encryptionKey = encryptionKey; }

        public boolean isEnableAuditLogging() { return enableAuditLogging; }
        public void setEnableAuditLogging(boolean enableAuditLogging) { this.enableAuditLogging = enableAuditLogging; }

        public String getAuditLogPath() { return auditLogPath; }
        public void setAuditLogPath(String auditLogPath) { this.auditLogPath = auditLogPath; }

        public boolean isEnableComplianceMode() { return enableComplianceMode; }
        public void setEnableComplianceMode(boolean enableComplianceMode) { this.enableComplianceMode = enableComplianceMode; }

        public List<String> getComplianceStandards() { return complianceStandards; }
        public void setComplianceStandards(List<String> complianceStandards) { this.complianceStandards = complianceStandards; }

        public int getDataRetentionDays() { return dataRetentionDays; }
        public void setDataRetentionDays(int dataRetentionDays) { this.dataRetentionDays = dataRetentionDays; }

        public boolean isEnableAutomaticDeletion() { return enableAutomaticDeletion; }
        public void setEnableAutomaticDeletion(boolean enableAutomaticDeletion) { this.enableAutomaticDeletion = enableAutomaticDeletion; }

        public boolean isEnableAccessControl() { return enableAccessControl; }
        public void setEnableAccessControl(boolean enableAccessControl) { this.enableAccessControl = enableAccessControl; }

        public List<String> getAuthorizedUsers() { return authorizedUsers; }
        public void setAuthorizedUsers(List<String> authorizedUsers) { this.authorizedUsers = authorizedUsers; }

        public List<String> getAuthorizedRoles() { return authorizedRoles; }
        public void setAuthorizedRoles(List<String> authorizedRoles) { this.authorizedRoles = authorizedRoles; }
    }

    // === MAIN CONFIGURATION GETTERS AND SETTERS ===

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public boolean isEnhanceMethods() { return enhanceMethods; }
    public void setEnhanceMethods(boolean enhanceMethods) { this.enhanceMethods = enhanceMethods; }

    public boolean isEnhanceClasses() { return enhanceClasses; }
    public void setEnhanceClasses(boolean enhanceClasses) { this.enhanceClasses = enhanceClasses; }

    public boolean isEnhanceEndpoints() { return enhanceEndpoints; }
    public void setEnhanceEndpoints(boolean enhanceEndpoints) { this.enhanceEndpoints = enhanceEndpoints; }

    public boolean isEnhanceAccessors() { return enhanceAccessors; }
    public void setEnhanceAccessors(boolean enhanceAccessors) { this.enhanceAccessors = enhanceAccessors; }

    public boolean isIncludeArchitectureAnalysis() { return includeArchitectureAnalysis; }
    public void setIncludeArchitectureAnalysis(boolean includeArchitectureAnalysis) { this.includeArchitectureAnalysis = includeArchitectureAnalysis; }

    public boolean isIncludePerformanceRecommendations() { return includePerformanceRecommendations; }
    public void setIncludePerformanceRecommendations(boolean includePerformanceRecommendations) { this.includePerformanceRecommendations = includePerformanceRecommendations; }

    public boolean isIncludeSecurityAnalysis() { return includeSecurityAnalysis; }
    public void setIncludeSecurityAnalysis(boolean includeSecurityAnalysis) { this.includeSecurityAnalysis = includeSecurityAnalysis; }

    public boolean isIncludeBestPractices() { return includeBestPractices; }
    public void setIncludeBestPractices(boolean includeBestPractices) { this.includeBestPractices = includeBestPractices; }

    public boolean isIncludeCodeExamples() { return includeCodeExamples; }
    public void setIncludeCodeExamples(boolean includeCodeExamples) { this.includeCodeExamples = includeCodeExamples; }

    public boolean isIncludeUsagePatterns() { return includeUsagePatterns; }
    public void setIncludeUsagePatterns(boolean includeUsagePatterns) { this.includeUsagePatterns = includeUsagePatterns; }

    public String getPrimaryProvider() { return primaryProvider; }
    public void setPrimaryProvider(String primaryProvider) { this.primaryProvider = primaryProvider; }

    public List<String> getFallbackProviders() { return fallbackProviders; }
    public void setFallbackProviders(List<String> fallbackProviders) { this.fallbackProviders = fallbackProviders; }

    public boolean isEnableFallbackProviders() { return enableFallbackProviders; }
    public void setEnableFallbackProviders(boolean enableFallbackProviders) { this.enableFallbackProviders = enableFallbackProviders; }

    public boolean isEnableLoadBalancing() { return enableLoadBalancing; }
    public void setEnableLoadBalancing(boolean enableLoadBalancing) { this.enableLoadBalancing = enableLoadBalancing; }

    public Map<String, ProviderConfig> getProviders() { return providers; }
    public void setProviders(Map<String, ProviderConfig> providers) { this.providers = providers; }

    public ModelConfig getModel() { return model; }
    public void setModel(ModelConfig model) { this.model = model; }

    public PromptConfig getPrompts() { return prompts; }
    public void setPrompts(PromptConfig prompts) { this.prompts = prompts; }

    public CostConfig getCost() { return cost; }
    public void setCost(CostConfig cost) { this.cost = cost; }

    public ProcessingConfig getProcessing() { return processing; }
    public void setProcessing(ProcessingConfig processing) { this.processing = processing; }

    public SecurityConfig getSecurity() { return security; }
    public void setSecurity(SecurityConfig security) { this.security = security; }

    // === CONVENIENCE METHODS ===

    /**
     * Check if AI enhancement is properly configured
     */
    public boolean isProperlyConfigured() {
        if (!enabled) return false;

        // Check primary provider configuration
        ProviderConfig primary = providers.get(primaryProvider);
        if (primary == null) return false;

        return primary.getApiKey() != null && !primary.getApiKey().trim().isEmpty();
    }

    /**
     * Get the configuration for the primary provider
     */
    public ProviderConfig getPrimaryProviderConfig() {
        return providers.get(primaryProvider);
    }

    /**
     * Get all configured and available providers
     */
    public List<String> getAvailableProviders() {
        return providers.entrySet().stream()
                .filter(entry -> entry.getValue().getApiKey() != null && !entry.getValue().getApiKey().trim().isEmpty())
                .map(Map.Entry::getKey)
                .toList();
    }

    /**
     * Initialize default provider configurations
     */
    public void initializeDefaultProviders() {
        if (providers.isEmpty()) {
            // OpenAI GPT-4 Configuration
            ProviderConfig openai = new ProviderConfig();
            openai.setName("openai-gpt4");
            openai.setType("openai");
            openai.setApiUrl("https://api.openai.com/v1");
            openai.setRequestsPerMinute(60);
            openai.setTokensPerMinute(40000);
            openai.setInputCostPerToken(0.00003); // $0.03 per 1K tokens
            openai.setOutputCostPerToken(0.00006); // $0.06 per 1K tokens
            openai.setSupportedModels(Arrays.asList("gpt-4", "gpt-4-turbo", "gpt-4-turbo-preview"));
            openai.setDefaultModel("gpt-4");
            providers.put("openai-gpt4", openai);

            // Anthropic Claude Configuration
            ProviderConfig anthropic = new ProviderConfig();
            anthropic.setName("anthropic-claude");
            anthropic.setType("anthropic");
            anthropic.setApiUrl("https://api.anthropic.com/v1");
            anthropic.setRequestsPerMinute(50);
            anthropic.setTokensPerMinute(30000);
            anthropic.setInputCostPerToken(0.000025); // $0.025 per 1K tokens
            anthropic.setOutputCostPerToken(0.000075); // $0.075 per 1K tokens
            anthropic.setSupportedModels(Arrays.asList("claude-3-opus", "claude-3-sonnet", "claude-3-haiku"));
            anthropic.setDefaultModel("claude-3-sonnet");
            providers.put("anthropic-claude", anthropic);

            // Azure OpenAI Configuration
            ProviderConfig azure = new ProviderConfig();
            azure.setName("azure-openai");
            azure.setType("azure");
            azure.setRequestsPerMinute(120);
            azure.setTokensPerMinute(80000);
            azure.setInputCostPerToken(0.00003);
            azure.setOutputCostPerToken(0.00006);
            azure.setSupportedModels(Arrays.asList("gpt-4", "gpt-35-turbo"));
            azure.setDefaultModel("gpt-4");
            providers.put("azure-openai", azure);
        }
    }

    /**
     * Validate the AI configuration
     */
    public List<String> validateConfiguration() {
        List<String> errors = new ArrayList<>();

        if (!enabled) {
            return errors; // No validation needed if disabled
        }

        // Validate primary provider
        if (primaryProvider == null || primaryProvider.trim().isEmpty()) {
            errors.add("Primary provider must be specified when AI is enabled");
        } else {
            ProviderConfig primary = providers.get(primaryProvider);
            if (primary == null) {
                errors.add("Primary provider '" + primaryProvider + "' is not configured");
            } else if (primary.getApiKey() == null || primary.getApiKey().trim().isEmpty()) {
                errors.add("API key is required for primary provider '" + primaryProvider + "'");
            }
        }

        // Validate fallback providers
        if (enableFallbackProviders) {
            for (String fallback : fallbackProviders) {
                if (!providers.containsKey(fallback)) {
                    errors.add("Fallback provider '" + fallback + "' is not configured");
                }
            }
        }

        // Validate model configuration
        if (model.getMaxTokens() <= 0) {
            errors.add("Maximum tokens must be greater than 0");
        }

        if (model.getContextWindow() < model.getMaxTokens()) {
            errors.add("Context window must be larger than maximum tokens");
        }

        // Validate cost limits
        if (cost.isEnableBudgetLimits()) {
            if (cost.getDailyBudgetUsd() <= 0) {
                errors.add("Daily budget must be greater than 0 when budget limits are enabled");
            }

            if (cost.getMonthlyBudgetUsd() < cost.getDailyBudgetUsd() * 7) {
                errors.add("Monthly budget should be at least 7 times the daily budget");
            }
        }

        return errors;
    }

    /**
     * Create a summary of the AI configuration
     */
    public String getConfigurationSummary() {
        StringBuilder summary = new StringBuilder();

        summary.append("AI Configuration Summary:\n");
        summary.append("========================\n");
        summary.append("Enabled: ").append(enabled).append("\n");

        if (enabled) {
            summary.append("Primary Provider: ").append(primaryProvider).append("\n");
            summary.append("Model: ").append(model.getName()).append("\n");
            summary.append("Temperature: ").append(model.getTemperature()).append("\n");
            summary.append("Max Tokens: ").append(model.getMaxTokens()).append("\n");

            if (enableFallbackProviders && !fallbackProviders.isEmpty()) {
                summary.append("Fallback Providers: ").append(String.join(", ", fallbackProviders)).append("\n");
            }

            if (cost.isEnableBudgetLimits()) {
                summary.append("Daily Budget: $").append(cost.getDailyBudgetUsd()).append("\n");
                summary.append("Monthly Budget: $").append(cost.getMonthlyBudgetUsd()).append("\n");
            }

            summary.append("Batch Size: ").append(processing.getBatchSize()).append("\n");
            summary.append("Concurrent Requests: ").append(processing.getMaxConcurrentRequests()).append("\n");

            summary.append("Security Mode: ").append(security.isEnableDataPrivacy() ? "Enabled" : "Disabled").append("\n");

            summary.append("Available Providers: ").append(getAvailableProviders().size()).append("\n");
        }

        return summary.toString();
    }

    @Override
    public String toString() {
        return "AIConfig{" +
                "enabled=" + enabled +
                ", primaryProvider='" + primaryProvider + '\'' +
                ", model='" + model.getName() + '\'' +
                ", providers=" + providers.size() +
                ", costTrackingEnabled=" + cost.isEnableCostTracking() +
                ", securityEnabled=" + security.isEnableDataPrivacy() +
                '}';
    }
}

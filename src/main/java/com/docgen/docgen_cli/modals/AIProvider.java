package com.docgen.docgen_cli.modals;



/**
 * Enumeration of supported AI providers for DocGenCLI AI enhancement services.
 * Each provider represents a different AI service with specific capabilities,
 * pricing models, and integration requirements.
 *
 * Features:
 * - Support for major AI providers (OpenAI, Anthropic, Google, Local)
 * - Provider-specific configuration and capabilities
 * - Automatic provider detection from string names
 * - API key requirement checking
 * - Provider-specific model support
 * - Cost and token limit information
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public enum AIProvider {

    // OpenAI Providers
    OPENAI_GPT4("openai-gpt4", "OpenAI GPT-4", "gpt-4", true, true, 128000,
            "https://api.openai.com/v1", new double[]{0.03, 0.06}),

    OPENAI_GPT35("openai-gpt35", "OpenAI GPT-3.5 Turbo", "gpt-3.5-turbo", true, true, 16385,
            "https://api.openai.com/v1", new double[]{0.001, 0.002}),

    OPENAI_GPT4_TURBO("openai-gpt4-turbo", "OpenAI GPT-4 Turbo", "gpt-4-turbo-preview", true, true, 128000,
            "https://api.openai.com/v1", new double[]{0.01, 0.03}),

    // Anthropic Providers
    CLAUDE_3("claude-3", "Claude 3 Opus", "claude-3-opus-20240229", true, true, 200000,
            "https://api.anthropic.com/v1", new double[]{0.015, 0.075}),

    CLAUDE_3_SONNET("claude-3-sonnet", "Claude 3 Sonnet", "claude-3-sonnet-20240229", true, true, 200000,
            "https://api.anthropic.com/v1", new double[]{0.003, 0.015}),

    CLAUDE_3_HAIKU("claude-3-haiku", "Claude 3 Haiku", "claude-3-haiku-20240307", true, true, 200000,
            "https://api.anthropic.com/v1", new double[]{0.00025, 0.00125}),

    CLAUDE_INSTANT("claude-instant", "Claude Instant", "claude-instant-1.2", true, true, 100000,
            "https://api.anthropic.com/v1", new double[]{0.0008, 0.0024}),

    // Google AI Providers
    GEMINI_PRO("gemini-pro", "Google Gemini Pro", "gemini-pro", true, true, 32768,
            "https://generativelanguage.googleapis.com/v1", new double[]{0.001, 0.002}),

    GEMINI_PRO_VISION("gemini-pro-vision", "Google Gemini Pro Vision", "gemini-pro-vision", true, true, 16384,
            "https://generativelanguage.googleapis.com/v1", new double[]{0.001, 0.002}),

    // Azure OpenAI
    AZURE_OPENAI("azure-openai", "Azure OpenAI", "gpt-4", true, true, 128000,
            "https://your-resource.openai.azure.com", new double[]{0.03, 0.06}),

    // Local/Open Source Providers
    OLLAMA_LOCAL("ollama-local", "Ollama Local", "llama2", false, false, 4096,
            "http://localhost:11434", new double[]{0.0, 0.0}),

    OLLAMA_CODELLAMA("ollama-codellama", "Ollama Code Llama", "codellama", false, false, 4096,
            "http://localhost:11434", new double[]{0.0, 0.0}),

    OLLAMA_MISTRAL("ollama-mistral", "Ollama Mistral", "mistral", false, false, 8192,
            "http://localhost:11434", new double[]{0.0, 0.0}),

    OLLAMA_LLAMA3("ollama-llama3", "Ollama Llama 3", "llama3", false, false, 8192,
            "http://localhost:11434", new double[]{0.0, 0.0}),

    // Custom/Enterprise Providers
    CUSTOM_API("custom-api", "Custom API", "custom-model", true, true, 4096,
            "https://api.custom.com/v1", new double[]{0.01, 0.02});

    // Provider properties
    private final String id;
    private final String displayName;
    private final String defaultModel;
    private final boolean requiresApiKey;
    private final boolean supportsStreaming;
    private final int maxTokens;
    private final String defaultApiUrl;
    private final double[] tokenCosts; // [input_cost_per_1k, output_cost_per_1k]

    /**
     * Constructor for AI provider enum
     */
    AIProvider(String id, String displayName, String defaultModel, boolean requiresApiKey,
               boolean supportsStreaming, int maxTokens, String defaultApiUrl, double[] tokenCosts) {
        this.id = id;
        this.displayName = displayName;
        this.defaultModel = defaultModel;
        this.requiresApiKey = requiresApiKey;
        this.supportsStreaming = supportsStreaming;
        this.maxTokens = maxTokens;
        this.defaultApiUrl = defaultApiUrl;
        this.tokenCosts = tokenCosts.clone();
    }

    // === GETTERS ===

    public String getId() {
        return id;
    }

    public String getName() {
        return displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDefaultModel() {
        return defaultModel;
    }

    public boolean requiresApiKey() {
        return requiresApiKey;
    }

    public boolean isRequiresApiKey() {
        return requiresApiKey;
    }

    public boolean supportsStreaming() {
        return supportsStreaming;
    }

    public boolean isSupportsStreaming() {
        return supportsStreaming;
    }

    public int getMaxTokens() {
        return maxTokens;
    }

    public String getDefaultApiUrl() {
        return defaultApiUrl;
    }

    public double[] getTokenCosts() {
        return tokenCosts.clone();
    }

    public double getInputCostPer1K() {
        return tokenCosts[0];
    }

    public double getOutputCostPer1K() {
        return tokenCosts[1];
    }

    // === UTILITY METHODS ===

    /**
     * Get AI provider from string identifier
     * @param providerString The string identifier
     * @return AIProvider enum value or null if not found
     */
    public static AIProvider fromString(String providerString) {
        if (providerString == null || providerString.trim().isEmpty()) {
            return null;
        }

        String normalized = providerString.trim().toLowerCase();

        for (AIProvider provider : values()) {
            if (provider.getId().toLowerCase().equals(normalized) ||
                    provider.getDisplayName().toLowerCase().equals(normalized) ||
                    provider.name().toLowerCase().equals(normalized)) {
                return provider;
            }
        }

        // Handle common aliases and variations
        return switch (normalized) {
            case "openai", "gpt4", "gpt-4" -> OPENAI_GPT4;
            case "gpt35", "gpt-35", "gpt3.5", "gpt-3.5" -> OPENAI_GPT35;
            case "gpt4-turbo", "gpt4turbo", "turbo" -> OPENAI_GPT4_TURBO;
            case "claude", "claude3", "claude-3" -> CLAUDE_3;
            case "claude-sonnet", "sonnet" -> CLAUDE_3_SONNET;
            case "claude-haiku", "haiku" -> CLAUDE_3_HAIKU;
            case "claude-instant", "instant" -> CLAUDE_INSTANT;
            case "gemini", "gemini-pro", "google" -> GEMINI_PRO;
            case "gemini-vision", "vision" -> GEMINI_PRO_VISION;
            case "azure", "azure-openai" -> AZURE_OPENAI;
            case "ollama", "local" -> OLLAMA_LOCAL;
            case "codellama", "code-llama" -> OLLAMA_CODELLAMA;
            case "mistral" -> OLLAMA_MISTRAL;
            case "llama3", "llama-3" -> OLLAMA_LLAMA3;
            case "custom" -> CUSTOM_API;
            default -> null;
        };
    }

    /**
     * Check if provider is a cloud-based service
     */
    public boolean isCloudProvider() {
        return switch (this) {
            case OPENAI_GPT4, OPENAI_GPT35, OPENAI_GPT4_TURBO,
                    CLAUDE_3, CLAUDE_3_SONNET, CLAUDE_3_HAIKU, CLAUDE_INSTANT,
                    GEMINI_PRO, GEMINI_PRO_VISION, AZURE_OPENAI -> true;
            case OLLAMA_LOCAL, OLLAMA_CODELLAMA, OLLAMA_MISTRAL, OLLAMA_LLAMA3,
                    CUSTOM_API -> false;
        };
    }

    /**
     * Check if provider is local/self-hosted
     */
    public boolean isLocalProvider() {
        return !isCloudProvider();
    }

    /**
     * Check if provider supports code-specific tasks
     */
    public boolean isCodeOptimized() {
        return switch (this) {
            case OPENAI_GPT4, OPENAI_GPT4_TURBO, CLAUDE_3, CLAUDE_3_SONNET,
                    OLLAMA_CODELLAMA -> true;
            default -> false;
        };
    }

    /**
     * Check if provider is suitable for large context tasks
     */
    public boolean isLargeContext() {
        return maxTokens >= 100000;
    }

    /**
     * Check if provider is cost-effective for high-volume usage
     */
    public boolean isCostEffective() {
        return getInputCostPer1K() <= 0.001 || isLocalProvider();
    }

    /**
     * Get provider family/company
     */
    public String getProviderFamily() {
        return switch (this) {
            case OPENAI_GPT4, OPENAI_GPT35, OPENAI_GPT4_TURBO -> "OpenAI";
            case CLAUDE_3, CLAUDE_3_SONNET, CLAUDE_3_HAIKU, CLAUDE_INSTANT -> "Anthropic";
            case GEMINI_PRO, GEMINI_PRO_VISION -> "Google";
            case AZURE_OPENAI -> "Microsoft Azure";
            case OLLAMA_LOCAL, OLLAMA_CODELLAMA, OLLAMA_MISTRAL, OLLAMA_LLAMA3 -> "Ollama";
            case CUSTOM_API -> "Custom";
        };
    }

    /**
     * Calculate estimated cost for token usage
     * @param inputTokens Number of input tokens
     * @param outputTokens Number of output tokens
     * @return Estimated cost in USD
     */
    public double calculateCost(int inputTokens, int outputTokens) {
        double inputCost = (inputTokens / 1000.0) * getInputCostPer1K();
        double outputCost = (outputTokens / 1000.0) * getOutputCostPer1K();
        return inputCost + outputCost;
    }

    /**
     * Get recommended batch size for this provider
     */
    public int getRecommendedBatchSize() {
        return switch (this) {
            case OPENAI_GPT4, CLAUDE_3 -> 3; // Premium models, smaller batches
            case OPENAI_GPT35, CLAUDE_3_SONNET, CLAUDE_3_HAIKU, GEMINI_PRO -> 5; // Standard batching
            case CLAUDE_INSTANT -> 8; // Fast model, larger batches
            case OLLAMA_LOCAL, OLLAMA_CODELLAMA, OLLAMA_MISTRAL, OLLAMA_LLAMA3 -> 2; // Local processing
            default -> 5;
        };
    }

    /**
     * Get recommended retry delay in milliseconds
     */
    public long getRecommendedRetryDelayMs() {
        return switch (this) {
            case OPENAI_GPT4, CLAUDE_3 -> 5000L; // Premium models may have stricter limits
            case OPENAI_GPT35, CLAUDE_3_SONNET, GEMINI_PRO -> 3000L; // Standard delay
            case CLAUDE_3_HAIKU, CLAUDE_INSTANT -> 1000L; // Faster models
            case OLLAMA_LOCAL, OLLAMA_CODELLAMA, OLLAMA_MISTRAL, OLLAMA_LLAMA3 -> 500L; // Local, minimal delay
            default -> 3000L;
        };
    }

    /**
     * Check if provider supports function calling
     */
    public boolean supportsFunctionCalling() {
        return switch (this) {
            case OPENAI_GPT4, OPENAI_GPT35, OPENAI_GPT4_TURBO, AZURE_OPENAI -> true;
            default -> false;
        };
    }

    /**
     * Check if provider supports vision/image analysis
     */
    public boolean supportsVision() {
        return switch (this) {
            case OPENAI_GPT4, GEMINI_PRO_VISION -> true;
            default -> false;
        };
    }

    /**
     * Get all available providers as a list
     */
    public static java.util.List<AIProvider> getAllProviders() {
        return java.util.Arrays.asList(values());
    }

    /**
     * Get all cloud providers
     */
    public static java.util.List<AIProvider> getCloudProviders() {
        return java.util.Arrays.stream(values())
                .filter(AIProvider::isCloudProvider)
                .toList();
    }

    /**
     * Get all local providers
     */
    public static java.util.List<AIProvider> getLocalProviders() {
        return java.util.Arrays.stream(values())
                .filter(AIProvider::isLocalProvider)
                .toList();
    }

    /**
     * Get providers by family/company
     */
    public static java.util.List<AIProvider> getProvidersByFamily(String family) {
        return java.util.Arrays.stream(values())
                .filter(provider -> provider.getProviderFamily().equalsIgnoreCase(family))
                .toList();
    }

    /**
     * Get cost-effective providers
     */
    public static java.util.List<AIProvider> getCostEffectiveProviders() {
        return java.util.Arrays.stream(values())
                .filter(AIProvider::isCostEffective)
                .toList();
    }

    /**
     * Get code-optimized providers
     */
    public static java.util.List<AIProvider> getCodeOptimizedProviders() {
        return java.util.Arrays.stream(values())
                .filter(AIProvider::isCodeOptimized)
                .toList();
    }

    /**
     * Get fallback provider for the given provider
     */
    public AIProvider getFallbackProvider() {
        return switch (this) {
            case OPENAI_GPT4 -> OPENAI_GPT35;
            case CLAUDE_3 -> CLAUDE_3_SONNET;
            case CLAUDE_3_SONNET -> CLAUDE_3_HAIKU;
            case GEMINI_PRO -> GEMINI_PRO_VISION;
            case OLLAMA_LOCAL -> OLLAMA_LLAMA3;
            default -> null;
        };
    }

    /**
     * Get provider information as a formatted string
     */
    public String getInfo() {
        return String.format(
                "%s (%s) - Model: %s, Max Tokens: %d, Cost: $%.3f/$%.3f per 1K tokens, API Key: %s",
                getDisplayName(),
                getProviderFamily(),
                getDefaultModel(),
                getMaxTokens(),
                getInputCostPer1K(),
                getOutputCostPer1K(),
                requiresApiKey() ? "Required" : "Not Required"
        );
    }

    @Override
    public String toString() {
        return getDisplayName();
    }
}
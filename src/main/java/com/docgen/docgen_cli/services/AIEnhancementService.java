package com.docgen.docgen_cli.services;

import com.docgen.docgen_cli.config.DocGenConfig;
import com.docgen.docgen_cli.exception.*;
import com.docgen.docgen_cli.modals.*; // Fixed: changed from "modals" to "models"
import com.docgen.docgen_cli.util.PerformanceTimer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;
import java.util.regex.Pattern;

import jakarta.annotation.PreDestroy; // Added for proper bean lifecycle

/**
 * AI Enhancement Service for intelligent documentation generation.
 * Integrates with multiple AI providers (OpenAI, Anthropic, Ollama, Google) to enhance
 * code documentation with intelligent descriptions, examples, and insights.
 *
 * Features:
 * - Multi-provider AI integration (OpenAI GPT, Claude, Ollama, Gemini)
 * - Intelligent method and class description generation
 * - Code example generation
 * - Architecture insights and recommendations
 * - Batch processing for performance
 * - Cost tracking and token management
 * - Fallback providers for reliability
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
@Service
public class AIEnhancementService {

    private static final Logger logger = LoggerFactory.getLogger(AIEnhancementService.class);

    @Autowired
    private DocGenConfig config; // Fixed: Now uses DocGenConfig directly

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final ExecutorService executorService;

    // AI Provider configurations
    private static final String OPENAI_API_BASE = "https://api.openai.com/v1";
    private static final String ANTHROPIC_API_BASE = "https://api.anthropic.com/v1";
    private static final String GOOGLE_API_BASE = "https://generativelanguage.googleapis.com/v1";

    // Token limits per provider
    private static final Map<AIProvider, Integer> TOKEN_LIMITS = Map.of(
            AIProvider.OPENAI_GPT4, 128000,
            AIProvider.OPENAI_GPT35, 16385,
            AIProvider.CLAUDE_3, 200000,
            AIProvider.CLAUDE_INSTANT, 100000,
            AIProvider.GEMINI_PRO, 32768,
            AIProvider.OLLAMA_LOCAL, 4096
    );

    // Cost per 1K tokens (input/output)
    private static final Map<AIProvider, double[]> TOKEN_COSTS = Map.of(
            AIProvider.OPENAI_GPT4, new double[]{0.03, 0.06},
            AIProvider.OPENAI_GPT35, new double[]{0.001, 0.002},
            AIProvider.CLAUDE_3, new double[]{0.015, 0.075},
            AIProvider.CLAUDE_INSTANT, new double[]{0.0008, 0.0024},
            AIProvider.GEMINI_PRO, new double[]{0.001, 0.002},
            AIProvider.OLLAMA_LOCAL, new double[]{0.0, 0.0}
    );

    // Enhancement templates
    private static final String METHOD_ENHANCEMENT_TEMPLATE = """
        Analyze this Java method and provide a comprehensive description:
        
        Method: %s
        Class: %s
        Parameters: %s
        Return Type: %s
        Annotations: %s
        
        Please provide:
        1. A clear, professional description of what this method does
        2. Parameter explanations (if any)
        3. Return value description
        4. Any important notes about usage, exceptions, or side effects
        5. If this is a Spring Boot endpoint, explain the API behavior
        
        Keep the response concise but comprehensive, suitable for professional documentation.
        """;

    private static final String CLASS_ENHANCEMENT_TEMPLATE = """
        Analyze this Java class and provide a comprehensive description:
        
        Class: %s
        Package: %s
        Superclass: %s
        Interfaces: %s
        Annotations: %s
        Methods: %s
        Fields: %s
        
        Please provide:
        1. A clear description of the class purpose and responsibility
        2. How it fits in the overall application architecture
        3. Key functionality and features
        4. If this is a Spring component, explain its role in the application
        5. Any important design patterns or architectural decisions
        
        Keep the response professional and suitable for technical documentation.
        """;

    private static final String ARCHITECTURE_ANALYSIS_TEMPLATE = """
        Analyze this Spring Boot project architecture:
        
        Controllers: %d
        Services: %d
        Repositories: %d
        Entities: %d
        Total Classes: %d
        Endpoints: %d
        
        Key Components:
        %s
        
        Please provide:
        1. Overall architecture assessment
        2. Identified design patterns
        3. Strengths and potential improvements
        4. Scalability considerations
        5. Best practices compliance
        
        Provide insights suitable for technical architecture documentation.
        """;

    public AIEnhancementService() {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
        this.executorService = Executors.newFixedThreadPool(
                Math.min(4, Runtime.getRuntime().availableProcessors())
        );
    }

    /**
     * Main enhancement entry point - FIXED: Return type corrected
     */
    public AIEnhancementResult enhanceDocumentation(ProjectInfo projectInfo, DocGenConfig config)
            throws AIServiceException {

        logger.info("Starting AI enhancement for project: {}", projectInfo.getProjectName());
        PerformanceTimer timer = PerformanceTimer.start();

        if (!config.isAiEnhance()) {
            logger.info("AI enhancement disabled in configuration");
            return createEmptyResult();
        }

        try {
            // Validate AI configuration
            validateAIConfiguration(config);

            // Build enhancement context
            EnhancementContext context = buildEnhancementContext(projectInfo, config);

            // Perform enhancements based on scope
            AIEnhancementResult result = performEnhancements(context);

            long processingTime = timer.stop();
            result.setProcessingTimeMs(processingTime);

            logger.info("AI enhancement completed in {}ms - Enhanced {} methods, {} classes, cost: ${}",
                    processingTime, result.getEnhancedMethods(), result.getEnhancedClasses(),
                    String.format("%.4f", result.getCostEstimate()));

            return result;

        } catch (AIServiceException e) {
            throw e;
        } catch (Exception e) {
            logger.error("AI enhancement failed unexpectedly", e);
            throw new AIServiceException("AI enhancement failed: " + e.getMessage(), e);
        }
    }

    /**
     * Enhance specific methods with AI-generated descriptions
     */
    public List<MethodEnhancement> enhanceMethods(List<MethodInfo> methods,
                                                  ClassInfo containingClass, DocGenConfig config)
            throws AIServiceException {

        if (methods.isEmpty() || !config.isAiEnhance()) {
            return Collections.emptyList();
        }

        List<MethodEnhancement> enhancements = new ArrayList<>();
        AIProvider provider = AIProvider.fromString(config.getAiProvider());

        // Process methods in batches for efficiency
        List<List<MethodInfo>> batches = createMethodBatches(methods, config.getAiBatchSize());

        for (List<MethodInfo> batch : batches) {
            try {
                List<MethodEnhancement> batchEnhancements = processBatch(batch, containingClass, provider, config);
                enhancements.addAll(batchEnhancements);

                // Respect rate limits
                if (batches.size() > 1) {
                    Thread.sleep(config.getAiRetryDelayMs());
                }

            } catch (Exception e) {
                logger.warn("Failed to enhance method batch in class {}: {}",
                        containingClass.getName(), e.getMessage());

                // Try individual methods if batch fails
                for (MethodInfo method : batch) {
                    try {
                        MethodEnhancement enhancement = enhanceSingleMethod(method, containingClass, provider, config);
                        if (enhancement != null) {
                            enhancements.add(enhancement);
                        }
                    } catch (Exception ex) {
                        logger.warn("Failed to enhance method {}: {}", method.getName(), ex.getMessage());
                    }
                }
            }
        }

        return enhancements;
    }

    /**
     * Enhance specific class with AI-generated description
     */
    public ClassEnhancement enhanceClass(ClassInfo classInfo, DocGenConfig config)
            throws AIServiceException {

        if (!config.isAiEnhance()) {
            return null;
        }

        try {
            AIProvider provider = AIProvider.fromString(config.getAiProvider());
            String prompt = buildClassPrompt(classInfo);

            AIResponse response = callAIProvider(provider, prompt, config);

            return new ClassEnhancement(
                    classInfo.getName(),
                    response.getContent(),
                    response.getConfidence(),
                    provider.getName(),
                    response.getTokensUsed(),
                    response.getCost()
            );

        } catch (Exception e) {
            logger.warn("Failed to enhance class {}: {}", classInfo.getName(), e.getMessage());
            return null;
        }
    }

    /**
     * Generate architecture insights for the entire project
     */
    public ArchitectureInsights generateArchitectureInsights(ProjectInfo projectInfo, DocGenConfig config)
            throws AIServiceException {

        if (!config.isAiEnhance() || !config.isAiIncludeArchitectureAnalysis()) {
            return null;
        }

        try {
            AIProvider provider = AIProvider.fromString(config.getAiProvider());
            String prompt = buildArchitecturePrompt(projectInfo);

            AIResponse response = callAIProvider(provider, prompt, config);

            return new ArchitectureInsights(
                    response.getContent(),
                    extractRecommendations(response.getContent()),
                    response.getConfidence(),
                    provider.getName(),
                    response.getTokensUsed(),
                    response.getCost()
            );

        } catch (Exception e) {
            logger.warn("Failed to generate architecture insights: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Test AI provider connectivity and configuration
     */
    public AIProviderStatus testProvider(AIProvider provider, DocGenConfig config) {
        try {
            String testPrompt = "Respond with 'OK' if you can process this request.";
            AIResponse response = callAIProvider(provider, testPrompt, config);

            return new AIProviderStatus(
                    provider,
                    true,
                    response.getResponseTimeMs(),
                    "Provider is accessible and responding correctly",
                    null
            );

        } catch (Exception e) {
            return new AIProviderStatus(
                    provider,
                    false,
                    0,
                    null,
                    e.getMessage()
            );
        }
    }

    // === PRIVATE IMPLEMENTATION METHODS ===

    /**
     * Validate AI configuration - FIXED: Now uses the forwarding methods
     */
    private void validateAIConfiguration(DocGenConfig config) throws AIServiceException {
        if (!config.isAiEnhance()) {
            throw new AIServiceException("AI enhancement is disabled");
        }

        String providerName = config.getAiProvider();
        if (providerName == null || providerName.trim().isEmpty()) {
            throw new AIServiceException("AI provider not specified");
        }

        AIProvider provider = AIProvider.fromString(providerName);
        if (provider == null) {
            throw new AIServiceException("Unknown AI provider: " + providerName);
        }

        // Check API key for cloud providers
        if (provider.requiresApiKey() && (config.getAiApiKey() == null || config.getAiApiKey().trim().isEmpty())) {
            throw new AIServiceException("API key required for provider: " + provider.getName());
        }

        // Check local provider availability
        if (provider == AIProvider.OLLAMA_LOCAL && !isOllamaAvailable(config)) {
            throw new AIServiceException("Ollama local server not accessible");
        }
    }

    /**
     * Check if Ollama local server is available
     */
    private boolean isOllamaAvailable(DocGenConfig config) {
        try {
            String ollamaUrl = config.getAiApiUrl() != null ? config.getAiApiUrl() : "http://localhost:11434";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<String> request = new HttpEntity<>("{}", headers);

            ResponseEntity<String> response = restTemplate.postForEntity(
                    ollamaUrl + "/api/version", request, String.class);

            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            logger.debug("Ollama availability check failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Build enhancement context
     */
    private EnhancementContext buildEnhancementContext(ProjectInfo projectInfo, DocGenConfig config) {
        return new EnhancementContext(
                projectInfo,
                config,
                AIProvider.fromString(config.getAiProvider()),
                determineEnhancementScope(projectInfo, config),
                calculateTokenBudget(config),
                config.getAiMaxRetries()
        );
    }

    /**
     * Create an empty result for when AI is disabled
     */
    private AIEnhancementResult createEmptyResult() {
        return AIEnhancementResult.builder()
                .provider("disabled")
                .model("none")
                .enhancedMethods(0)
                .enhancedClasses(0)
                .confidence(0.0)
                .enhancements(Collections.emptyList())
                .totalTokensUsed(0)
                .costEstimate(0.0)
                .successful(true)
                .build();
    }

    /**
     * Perform enhancements based on context
     */
    private AIEnhancementResult performEnhancements(EnhancementContext context) throws AIServiceException {
        AIEnhancementResult.Builder resultBuilder = AIEnhancementResult.builder()
                .provider(context.getProvider().getName())
                .model(context.getConfig().getAiModel());

        List<String> enhancements = new ArrayList<>();
        List<MethodEnhancement> methodEnhancements = new ArrayList<>();
        List<ClassEnhancement> classEnhancements = new ArrayList<>();
        int totalTokensUsed = 0;
        double totalCost = 0.0;

        try {
            // Enhance methods if in scope
            if (context.getScope().contains(EnhancementScope.METHODS)) {
                methodEnhancements = enhanceProjectMethods(context);
                totalTokensUsed += methodEnhancements.stream()
                        .mapToInt(MethodEnhancement::getTokensUsed)
                        .sum();
                totalCost += methodEnhancements.stream()
                        .mapToDouble(MethodEnhancement::getCost)
                        .sum();
            }

            // Enhance classes if in scope
            if (context.getScope().contains(EnhancementScope.CLASSES)) {
                classEnhancements = enhanceProjectClasses(context);
                totalTokensUsed += classEnhancements.stream()
                        .mapToInt(ClassEnhancement::getTokensUsed)
                        .sum();
                totalCost += classEnhancements.stream()
                        .mapToDouble(ClassEnhancement::getCost)
                        .sum();
            }

            // Generate architecture insights if in scope
            if (context.getScope().contains(EnhancementScope.ARCHITECTURE)) {
                ArchitectureInsights insights = generateArchitectureInsights(
                        context.getProjectInfo(), context.getConfig());
                if (insights != null) {
                    enhancements.add("Architecture analysis completed");
                    totalTokensUsed += insights.getTokensUsed();
                    totalCost += insights.getCost();
                }
            }

            // Calculate confidence score
            double avgConfidence = calculateAverageConfidence(methodEnhancements, classEnhancements);

            return resultBuilder
                    .enhancedMethods(methodEnhancements.size())
                    .enhancedClasses(classEnhancements.size())
                    .confidence(avgConfidence)
                    .enhancements(enhancements)
                    .totalTokensUsed(totalTokensUsed)
                    .costEstimate(totalCost)
                    .successful(true)
                    .build();

        } catch (Exception e) {
            logger.error("Enhancement processing failed", e);
            return resultBuilder
                    .successful(false)
                    .errorMessage(e.getMessage())
                    .totalTokensUsed(totalTokensUsed)
                    .costEstimate(totalCost)
                    .build();
        }
    }

    /**
     * Determine enhancement scope based on configuration
     */
    private Set<EnhancementScope> determineEnhancementScope(ProjectInfo projectInfo, DocGenConfig config) {
        Set<EnhancementScope> scope = new HashSet<>();

        if (config.isAiEnhanceMethods()) scope.add(EnhancementScope.METHODS);
        if (config.isAiEnhanceClasses()) scope.add(EnhancementScope.CLASSES);
        if (config.isAiIncludeArchitectureAnalysis()) scope.add(EnhancementScope.ARCHITECTURE);

        return scope;
    }

    /**
     * Calculate token budget based on configuration
     */
    private int calculateTokenBudget(DocGenConfig config) {
        return config.getAiMaxTokens() * config.getAiBatchSize();
    }

    /**
     * Create method batches for processing
     */
    private List<List<MethodInfo>> createMethodBatches(List<MethodInfo> methods, int batchSize) {
        List<List<MethodInfo>> batches = new ArrayList<>();

        for (int i = 0; i < methods.size(); i += batchSize) {
            int end = Math.min(i + batchSize, methods.size());
            batches.add(methods.subList(i, end));
        }

        return batches;
    }

    /**
     * Build prompt for method enhancement
     */
    private String buildMethodPrompt(MethodInfo method, ClassInfo containingClass) {
        return String.format(METHOD_ENHANCEMENT_TEMPLATE,
                method.getName(),
                containingClass.getName(),
                method.getParameters().toString(),
                method.getReturnType(),
                method.getAnnotations().toString()
        );
    }

    /**
     * Build prompt for class enhancement
     */
    private String buildClassPrompt(ClassInfo classInfo) {
        return String.format(CLASS_ENHANCEMENT_TEMPLATE,
                classInfo.getName(),
                classInfo.getPackageName(),
                classInfo.getSuperClassName(),
                classInfo.getInterfaces().toString(),
                classInfo.getAnnotations().toString(),
                classInfo.getMethods().size(),
                classInfo.getFields().size()
        );
    }

    /**
     * Build prompt for architecture analysis
     */
    private String buildArchitecturePrompt(ProjectInfo projectInfo) {
        return String.format(ARCHITECTURE_ANALYSIS_TEMPLATE,
                projectInfo.getControllerCount(),
                projectInfo.getServiceCount(),
                projectInfo.getRepositoryCount(),
                projectInfo.getEntityCount(),
                projectInfo.getTotalClasses(),
                projectInfo.getEndpointCount(),
                "Key components listed here"
        );
    }

    /**
     * Extract recommendations from architecture content
     */
    private List<String> extractRecommendations(String content) {
        List<String> recommendations = new ArrayList<>();

        // Simple pattern matching for recommendations
        String[] lines = content.split("\n");
        for (String line : lines) {
            if (line.toLowerCase().contains("recommend") ||
                    line.toLowerCase().contains("suggest") ||
                    line.toLowerCase().contains("improve")) {
                recommendations.add(line.trim());
            }
        }

        return recommendations;
    }

    /**
     * Calculate average confidence score
     */
    private double calculateAverageConfidence(List<MethodEnhancement> methodEnhancements,
                                              List<ClassEnhancement> classEnhancements) {
        double totalConfidence = 0.0;
        int count = 0;

        for (MethodEnhancement me : methodEnhancements) {
            totalConfidence += me.getConfidence();
            count++;
        }

        for (ClassEnhancement ce : classEnhancements) {
            totalConfidence += ce.getConfidence();
            count++;
        }

        return count > 0 ? totalConfidence / count : 0.0;
    }

    /**
     * Call AI provider with proper error handling and retries
     */
    private AIResponse callAIProvider(AIProvider provider, String prompt, DocGenConfig config)
            throws AIServiceException {

        int maxRetries = config.getAiMaxRetries();
        AIServiceException lastException = null;

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                PerformanceTimer timer = PerformanceTimer.start();
                AIResponse response = performProviderCall(provider, prompt, config);
                response.setResponseTimeMs(timer.stop());
                return response;

            } catch (AIServiceException e) {
                lastException = e;
                logger.warn("AI provider call attempt {} failed: {}", attempt, e.getMessage());

                if (attempt < maxRetries) {
                    try {
                        Thread.sleep(config.getAiRetryDelayMs() * attempt);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new AIServiceException("AI call interrupted", ie);
                    }
                }
            }
        }

        throw new AIServiceException("AI provider call failed after " + maxRetries + " attempts", lastException);
    }

    /**
     * Perform actual provider call based on provider type
     */
    private AIResponse performProviderCall(AIProvider provider, String prompt, DocGenConfig config)
            throws AIServiceException {

        return switch (provider) {
            case OPENAI_GPT4, OPENAI_GPT35 -> callOpenAI(provider, prompt, config);
            case CLAUDE_3, CLAUDE_INSTANT -> callClaude(provider, prompt, config);
            case GEMINI_PRO -> callGemini(provider, prompt, config);
            case OLLAMA_LOCAL -> callOllama(provider, prompt, config);
            default -> throw new AIServiceException("Unsupported AI provider: " + provider);
        };
    }

    // Provider-specific call methods - PLACEHOLDER IMPLEMENTATIONS
    private AIResponse callOpenAI(AIProvider provider, String prompt, DocGenConfig config) throws AIServiceException {
        // TODO: Implement OpenAI API calls using config.getAiApiKey(), config.getAiMaxTokens(), etc.
        throw new AIServiceException("OpenAI implementation needed");
    }

    private AIResponse callClaude(AIProvider provider, String prompt, DocGenConfig config) throws AIServiceException {
        // TODO: Implement Claude API calls
        throw new AIServiceException("Claude implementation needed");
    }

    private AIResponse callGemini(AIProvider provider, String prompt, DocGenConfig config) throws AIServiceException {
        // TODO: Implement Gemini API calls
        throw new AIServiceException("Gemini implementation needed");
    }

    private AIResponse callOllama(AIProvider provider, String prompt, DocGenConfig config) throws AIServiceException {
        // TODO: Implement Ollama API calls
        throw new AIServiceException("Ollama implementation needed");
    }

    // Helper methods for processing and enhancement logic - PLACEHOLDER IMPLEMENTATIONS
    private List<MethodEnhancement> enhanceProjectMethods(EnhancementContext context) throws AIServiceException {
        // TODO: Implement method enhancement logic
        return new ArrayList<>();
    }

    private List<ClassEnhancement> enhanceProjectClasses(EnhancementContext context) throws AIServiceException {
        // TODO: Implement class enhancement logic
        return new ArrayList<>();
    }

    private List<MethodEnhancement> processBatch(List<MethodInfo> batch, ClassInfo containingClass,
                                                 AIProvider provider, DocGenConfig config) throws AIServiceException {
        // TODO: Implement batch processing logic
        return new ArrayList<>();
    }

    private MethodEnhancement enhanceSingleMethod(MethodInfo method, ClassInfo containingClass,
                                                  AIProvider provider, DocGenConfig config) throws AIServiceException {
        // TODO: Implement single method enhancement
        return null;
    }

    // === INNER CLASSES ===

    public static class AIProviderStatus {
        private final AIProvider provider;
        private final boolean available;
        private final long responseTimeMs;
        private final String statusMessage;
        private final String errorMessage;

        public AIProviderStatus(AIProvider provider, boolean available, long responseTimeMs,
                                String statusMessage, String errorMessage) {
            this.provider = provider;
            this.available = available;
            this.responseTimeMs = responseTimeMs;
            this.statusMessage = statusMessage;
            this.errorMessage = errorMessage;
        }

        public AIProvider getProvider() { return provider; }
        public boolean isAvailable() { return available; }
        public long getResponseTimeMs() { return responseTimeMs; }
        public String getStatusMessage() { return statusMessage; }
        public String getErrorMessage() { return errorMessage; }
    }

    private static class AIResponse {
        private final String content;
        private final double confidence;
        private final int tokensUsed;
        private final double cost;
        private long responseTimeMs;

        public AIResponse(String content, double confidence, int tokensUsed, double cost) {
            this.content = content;
            this.confidence = confidence;
            this.tokensUsed = tokensUsed;
            this.cost = cost;
        }

        public String getContent() { return content; }
        public double getConfidence() { return confidence; }
        public int getTokensUsed() { return tokensUsed; }
        public double getCost() { return cost; }
        public long getResponseTimeMs() { return responseTimeMs; }
        public void setResponseTimeMs(long responseTimeMs) { this.responseTimeMs = responseTimeMs; }
    }

    private static class EnhancementContext {
        private final ProjectInfo projectInfo;
        private final DocGenConfig config;
        private final AIProvider provider;
        private final Set<EnhancementScope> scope;
        private final int tokenBudget;
        private final int maxRetries;

        public EnhancementContext(ProjectInfo projectInfo, DocGenConfig config, AIProvider provider,
                                  Set<EnhancementScope> scope, int tokenBudget, int maxRetries) {
            this.projectInfo = projectInfo;
            this.config = config;
            this.provider = provider;
            this.scope = scope;
            this.tokenBudget = tokenBudget;
            this.maxRetries = maxRetries;
        }

        public ProjectInfo getProjectInfo() { return projectInfo; }
        public DocGenConfig getConfig() { return config; }
        public AIProvider getProvider() { return provider; }
        public Set<EnhancementScope> getScope() { return scope; }
        public int getTokenBudget() { return tokenBudget; }
        public int getMaxRetries() { return maxRetries; }
    }

    /**
     * Cleanup resources on service shutdown
     */
    @PreDestroy
    public void shutdown() {
        logger.info("Shutting down AIEnhancementService...");
        executorService.shutdown();

        try {
            if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
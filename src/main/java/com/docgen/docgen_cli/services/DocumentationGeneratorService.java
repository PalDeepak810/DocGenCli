package com.docgen.docgen_cli.services;

import com.docgen.docgen_cli.modals.*;
import com.docgen.docgen_cli.config.DocGenConfig;
import com.docgen.docgen_cli.exception.*;
import com.docgen.docgen_cli.util.PerformanceTimer;
import com.docgen.docgen_cli.util.FileUtils;

import freemarker.template.TemplateException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

/**
 * Main documentation generation orchestrator service.
 * Coordinates project analysis, AI enhancement, template processing, and multi-format export.
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
@Service
public class DocumentationGeneratorService {

    private static final Logger logger = LoggerFactory.getLogger(DocumentationGeneratorService.class);

    @Autowired
    private ProjectAnalyzerService projectAnalyzer;

    @Autowired
    private AIEnhancementService aiService;

    @Autowired
    private DiagramGeneratorService diagramGenerator;

    @Autowired
    private ExportService exportService;

    @Autowired
    private TemplateService templateService;

    @Autowired
    private ValidationService validationService;

    // Thread pool for parallel processing
    private final ExecutorService executorService;

    // Generation statistics tracking
    private final Map<String, Long> operationTimes = new ConcurrentHashMap<>();

    public DocumentationGeneratorService() {
        this.executorService = Executors.newFixedThreadPool(
                Runtime.getRuntime().availableProcessors()
        );
    }

    /**
     * Main documentation generation entry point
     */
    public DocumentationBundle generateDocumentation(DocGenConfig config) throws DocGenException {
        logger.info("Starting documentation generation for project: {}", config.getProjectPath());

        PerformanceTimer totalTimer = PerformanceTimer.start();
        DocumentationBundle.Builder bundleBuilder = DocumentationBundle.builder();

        try {
            // Phase 1: Project Analysis
            ProjectInfo projectInfo = performProjectAnalysis(config);
            bundleBuilder.projectInfo(projectInfo);

            // Phase 2: AI Enhancement (if enabled)
            AIEnhancementService.AIEnhancementResult aiResult = null;
            if (config.isAiEnhance()) {
                aiResult = performAIEnhancement(projectInfo, config);
                bundleBuilder.aiResult(convertAIResult(aiResult));
            }

            // Phase 3: Diagram Generation (if enabled)
            Map<DiagramType, List<String>> diagramPaths = new HashMap<>();
            Map<DiagramType, String> diagramContent = new HashMap<>();
            if (config.isIncludeDiagrams()) {
                performDiagramGeneration(projectInfo, config, diagramPaths, diagramContent);
                bundleBuilder.diagramPaths(diagramPaths).diagramContent(diagramContent);
            }

            // Phase 4: Multi-format Documentation Generation
            Map<ExportFormat, String> generatedContent = new HashMap<>();
            Map<ExportFormat, String> generatedFilePaths = new HashMap<>();
            performContentGeneration(projectInfo, aiResult, config, generatedContent, generatedFilePaths);
            bundleBuilder.generatedContent(generatedContent).generatedFilePaths(generatedFilePaths);

            // Phase 5: Quality Assessment
            QualityMetrics qualityMetrics = performQualityAnalysis(projectInfo, config);
            DocumentationBundle.QualityReport qualityReport = convertQualityMetrics(qualityMetrics);
            bundleBuilder.qualityReport(qualityReport);

            // Phase 6: Validation (if enabled)
            DocumentationBundle.ValidationResult validationResult = null;
            if (config.isValidateOutput()) {
                validationResult = performValidation(generatedFilePaths, config);
                bundleBuilder.validationResult(validationResult);
            }

            // Build final bundle
            DocumentationBundle bundle = bundleBuilder
                    .successful(true)
                    .statistics(buildStatistics(totalTimer.stop()))
                    .config(buildGenerationConfig(config))
                    .build();

            logger.info("Documentation generation completed successfully in {}ms",
                    totalTimer.getElapsedTimeMs());

            return bundle;

        } catch (DocGenException e) {
            logger.error("Documentation generation failed", e);

            return bundleBuilder
                    .successful(false)
                    .addError("Generation failed: " + e.getMessage())
                    .statistics(buildStatistics(totalTimer.stop()))
                    .config(buildGenerationConfig(config))
                    .build();

        } catch (Exception e) {
            logger.error("Unexpected error during documentation generation", e);

            return bundleBuilder
                    .successful(false)
                    .addError("Unexpected error: " + e.getMessage())
                    .statistics(buildStatistics(totalTimer.stop()))
                    .config(buildGenerationConfig(config))
                    .build();
        }
    }

    /**
     * Generate documentation for specific format only
     */
    public String generateSingleFormat(ProjectInfo projectInfo, ExportFormat format,
                                       DocGenConfig config) throws DocGenException {
        logger.info("Generating single format: {} for project: {}",
                format.getDisplayName(), projectInfo.getProjectName());

        try {
            // AI enhancement if needed
            AIEnhancementService.AIEnhancementResult aiResult = null;
            if (config.isAiEnhance()) {
                aiResult = performAIEnhancement(projectInfo, config);
            }

            // Generate content for specific format
            return templateService.processTemplate(projectInfo, format, config, aiResult);

        } catch (Exception e) {
            throw DocGenException.generationError(
                    "Failed to generate " + format.getDisplayName() + " documentation", e);
        }
    }

    /**
     * Validate existing documentation bundle
     */
    public DocumentationBundle validateBundle(DocumentationBundle bundle, DocGenConfig config)
            throws DocGenException {
        logger.info("Validating documentation bundle for project: {}",
                bundle.getProjectInfo().getProjectName());

        try {
            DocumentationBundle.ValidationResult validationResult =
                    performValidation(bundle.getGeneratedFilePaths(), config);

            return DocumentationBundle.builder()
                    .projectInfo(bundle.getProjectInfo())
                    .generatedContent(bundle.getGeneratedContent())
                    .generatedFilePaths(bundle.getGeneratedFilePaths())
                    .diagramPaths(bundle.getDiagramPaths())
                    .diagramContent(bundle.getDiagramContent())
                    .statistics(bundle.getStatistics())
                    .config(bundle.getConfig())
                    .aiResult(bundle.getAiResult())
                    .qualityReport(bundle.getQualityReport())
                    .validationResult(validationResult)
                    .successful(validationResult.isValid())
                    .build();

        } catch (Exception e) {
            throw DocGenException.validationError("Bundle validation failed", e);
        }
    }

    /**
     * Get generation progress (for async operations)
     */
    public GenerationProgress getGenerationProgress(String operationId) {
        // Implementation for tracking async generation progress
        return new GenerationProgress(operationId, GenerationStatus.COMPLETED, 100.0,
                "Generation completed", Collections.emptyList());
    }

    /**
     * Cancel ongoing generation (for async operations)
     */
    public void cancelGeneration(String operationId) {
        logger.info("Cancelling generation operation: {}", operationId);
        // Implementation for cancelling async operations
    }

    // === PRIVATE IMPLEMENTATION METHODS ===

    /**
     * Phase 1: Project Analysis
     */
    private ProjectInfo performProjectAnalysis(DocGenConfig config) throws DocGenException {
        logger.info("Phase 1: Analyzing project structure...");
        PerformanceTimer timer = PerformanceTimer.start();

        try {
            ProjectInfo projectInfo = projectAnalyzer.analyzeProject(config);
            operationTimes.put("analysis", timer.stop());

            logger.info("Project analysis completed - Found {} classes, {} endpoints",
                    projectInfo.getTotalClassCount(), projectInfo.getTotalEndpoints());

            return projectInfo;

        } catch (Exception e) {
            throw DocGenException.analysisError("Project analysis failed", e);
        }
    }

    /**
     * Phase 2: AI Enhancement
     */
    private AIEnhancementService.AIEnhancementResult performAIEnhancement(
            ProjectInfo projectInfo, DocGenConfig config) throws DocGenException {

        logger.info("Phase 2: Performing AI enhancement...");
        PerformanceTimer timer = PerformanceTimer.start();

        try {
            AIEnhancementService.AIEnhancementResult result =
                    aiService.enhanceDocumentation(projectInfo, config);

            operationTimes.put("aiEnhancement", timer.stop());

            logger.info("AI enhancement completed - Enhanced {} methods, {} classes",
                    result.getEnhancedMethods(), result.getEnhancedClasses());

            return result;

        } catch (Exception e) {
            logger.warn("AI enhancement failed, continuing without AI: {}", e.getMessage());
            return null; // Continue without AI enhancement
        }
    }

    /**
     * Phase 3: Diagram Generation
     */
    private void performDiagramGeneration(ProjectInfo projectInfo, DocGenConfig config,
                                          Map<DiagramType, List<String>> diagramPaths,
                                          Map<DiagramType, String> diagramContent) throws DocGenException {

        logger.info("Phase 3: Generating diagrams...");
        PerformanceTimer timer = PerformanceTimer.start();

        try {
            // Get recommended diagram types for project
            List<DiagramType> diagramTypes = DiagramType.getRecommendedForProject(projectInfo);

            // Filter by configuration
            diagramTypes = diagramTypes.stream()
                    .filter(type -> isDiagramEnabled(type, config))
                    .collect(Collectors.toList());

            if (config.isParallel() && diagramTypes.size() > 1) {
                // Parallel diagram generation
                generateDiagramsParallel(projectInfo, config, diagramTypes, diagramPaths, diagramContent);
            } else {
                // Sequential diagram generation
                generateDiagramsSequential(projectInfo, config, diagramTypes, diagramPaths, diagramContent);
            }

            operationTimes.put("diagramGeneration", timer.stop());

            logger.info("Diagram generation completed - Generated {} diagram types",
                    diagramPaths.size());

        } catch (Exception e) {
            logger.error("Diagram generation failed", e);
            // Don't fail entire process for diagram errors
        }
    }

    /**
     * Phase 4: Content Generation
     */
    private void performContentGeneration(ProjectInfo projectInfo,
                                          AIEnhancementService.AIEnhancementResult aiResult,
                                          DocGenConfig config,
                                          Map<ExportFormat, String> generatedContent,
                                          Map<ExportFormat, String> generatedFilePaths) throws DocGenException {

        logger.info("Phase 4: Generating documentation content...");
        PerformanceTimer timer = PerformanceTimer.start();

        try {
            Set<ExportFormat> formats = config.getFormats();

            if (config.isParallel() && formats.size() > 1) {
                // Parallel content generation
                generateContentParallel(projectInfo, aiResult, config, formats,
                        generatedContent, generatedFilePaths);
            } else {
                // Sequential content generation
                generateContentSequential(projectInfo, aiResult, config, formats,
                        generatedContent, generatedFilePaths);
            }

            operationTimes.put("contentGeneration", timer.stop());

            logger.info("Content generation completed - Generated {} formats", formats.size());

        } catch (Exception e) {
            throw DocGenException.generationError("Content generation failed", e);
        }
    }

    /**
     * Phase 5: Quality Analysis
     */
    private QualityMetrics performQualityAnalysis(ProjectInfo projectInfo, DocGenConfig config)
            throws DocGenException {

        if (!config.isIncludeQualityMetrics()) {
            return null;
        }

        logger.info("Phase 5: Performing quality analysis...");
        PerformanceTimer timer = PerformanceTimer.start();

        try {
            QualityMetrics metrics = projectAnalyzer.analyzeQuality(projectInfo, config);
            operationTimes.put("qualityAnalysis", timer.stop());

            logger.info("Quality analysis completed - Overall score: {}",
                    metrics.getOverallScore());

            return metrics;

        } catch (Exception e) {
            logger.warn("Quality analysis failed: {}", e.getMessage());
            return null; // Continue without quality metrics
        }
    }

    /**
     * Phase 6: Validation
     */
    private DocumentationBundle.ValidationResult performValidation(
            Map<ExportFormat, String> generatedFilePaths, DocGenConfig config) throws DocGenException {

        logger.info("Phase 6: Validating generated documentation...");
        PerformanceTimer timer = PerformanceTimer.start();

        try {
            List<String> filePaths = new ArrayList<>(generatedFilePaths.values());
            ValidationService.ValidationResult result = validationService.validateDocumentation(
                    filePaths, config);

            operationTimes.put("validation", timer.stop());

            logger.info("Validation completed - {} errors, {} warnings",
                    result.getErrorCount(), result.getWarningCount());

            return convertValidationResult(result);

        } catch (Exception e) {
            logger.error("Validation failed", e);
            throw DocGenException.validationError("Documentation validation failed", e);
        }
    }

    // === PARALLEL PROCESSING METHODS ===

    private void generateDiagramsParallel(ProjectInfo projectInfo, DocGenConfig config,
                                          List<DiagramType> diagramTypes,
                                          Map<DiagramType, List<String>> diagramPaths,
                                          Map<DiagramType, String> diagramContent) throws DocGenException {

        List<CompletableFuture<Void>> futures = diagramTypes.stream()
                .map(diagramType -> CompletableFuture.runAsync(() -> {
                    try {
                        generateSingleDiagram(projectInfo, config, diagramType, diagramPaths, diagramContent);
                    } catch (Exception e) {
                        logger.error("Failed to generate {} diagram", diagramType.getDisplayName(), e);
                    }
                }, executorService))
                .collect(Collectors.toList());

        // Wait for all diagrams to complete
        try {
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                    .get(config.getTimeoutMinutes(), TimeUnit.MINUTES);
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            throw DocGenException.generationError("Parallel diagram generation failed", e);
        }
    }

    private void generateDiagramsSequential(ProjectInfo projectInfo, DocGenConfig config,
                                            List<DiagramType> diagramTypes,
                                            Map<DiagramType, List<String>> diagramPaths,
                                            Map<DiagramType, String> diagramContent) throws DocGenException {

        for (DiagramType diagramType : diagramTypes) {
            try {
                generateSingleDiagram(projectInfo, config, diagramType, diagramPaths, diagramContent);
            } catch (Exception e) {
                logger.error("Failed to generate {} diagram", diagramType.getDisplayName(), e);
                // Continue with other diagrams
            }
        }
    }

    private void generateContentParallel(ProjectInfo projectInfo,
                                         AIEnhancementService.AIEnhancementResult aiResult,
                                         DocGenConfig config, Set<ExportFormat> formats,
                                         Map<ExportFormat, String> generatedContent,
                                         Map<ExportFormat, String> generatedFilePaths) throws DocGenException {

        Map<ExportFormat, CompletableFuture<Void>> futures = formats.stream()
                .collect(Collectors.toMap(
                        format -> format,
                        format -> CompletableFuture.runAsync(() -> {
                            try {
                                generateSingleFormatContent(projectInfo, aiResult, config, format,
                                        generatedContent, generatedFilePaths);
                            } catch (Exception e) {
                                logger.error("Failed to generate {} format", format.getDisplayName(), e);
                                throw new RuntimeException(e);
                            }
                        }, executorService)
                ));

        // Wait for all formats to complete
        try {
            CompletableFuture.allOf(futures.values().toArray(new CompletableFuture[0]))
                    .get(config.getTimeoutMinutes(), TimeUnit.MINUTES);
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            throw DocGenException.generationError("Parallel content generation failed", e);
        }
    }

    private void generateContentSequential(ProjectInfo projectInfo,
                                           AIEnhancementService.AIEnhancementResult aiResult,
                                           DocGenConfig config, Set<ExportFormat> formats,
                                           Map<ExportFormat, String> generatedContent,
                                           Map<ExportFormat, String> generatedFilePaths) throws DocGenException {

        // Process formats in optimal order
        List<ExportFormat> orderedFormats = ExportFormat.getProcessingOrder(formats);

        for (ExportFormat format : orderedFormats) {
            generateSingleFormatContent(projectInfo, aiResult, config, format,
                    generatedContent, generatedFilePaths);
        }
    }

    // === HELPER METHODS ===

    private void generateSingleDiagram(ProjectInfo projectInfo, DocGenConfig config,
                                       DiagramType diagramType,
                                       Map<DiagramType, List<String>> diagramPaths,
                                       Map<DiagramType, String> diagramContent) throws DocGenException {

        DiagramGeneratorService.DiagramResult result =
                diagramGenerator.generateDiagram(projectInfo, diagramType, config);

        synchronized (diagramPaths) {
            diagramPaths.put(diagramType, result.getFilePaths());
        }

        synchronized (diagramContent) {
            diagramContent.put(diagramType, result.getPlantUMLSource());
        }
    }

    private void generateSingleFormatContent(ProjectInfo projectInfo,
                                             AIEnhancementService.AIEnhancementResult aiResult,
                                             DocGenConfig config, ExportFormat format,
                                             Map<ExportFormat, String> generatedContent,
                                             Map<ExportFormat, String> generatedFilePaths) throws DocGenException, TemplateException {

        // Generate content
        String content = templateService.processTemplate(projectInfo, format, config, aiResult);

        synchronized (generatedContent) {
            generatedContent.put(format, content);
        }

        // Export to file
        String filePath = exportService.exportToFile(content, format, config);

        synchronized (generatedFilePaths) {
            generatedFilePaths.put(format, filePath);
        }
    }

    private boolean isDiagramEnabled(DiagramType diagramType, DocGenConfig config) {
        return switch (diagramType) {
            case CLASS -> config.isEnableClassDiagrams();
            case COMPONENT -> config.isEnableComponentDiagrams();
            case SEQUENCE -> config.isEnableSequenceDiagrams();
            case DATABASE -> config.isEnableDatabaseDiagrams();
            case ARCHITECTURE -> config.isEnableArchitectureDiagrams();
            case PACKAGE -> config.isEnablePackageDiagrams();
            default -> false;
        };
    }

    // === CONVERSION METHODS ===

    private DocumentationBundle.AIEnhancementResult convertAIResult(
            AIEnhancementService.AIEnhancementResult aiResult) {

        if (aiResult == null) return null;

        return new DocumentationBundle.AIEnhancementResult(
                aiResult.getProvider(),
                aiResult.getModel(),
                aiResult.getEnhancedMethods(),
                aiResult.getEnhancedClasses(),
                aiResult.getProcessingTimeMs(),
                aiResult.getConfidence(),
                aiResult.getEnhancements(),
                aiResult.getTotalTokensUsed(),
                aiResult.getCostEstimate()
        );
    }

    private DocumentationBundle.QualityReport convertQualityMetrics(QualityMetrics metrics) {
        if (metrics == null) return null;

        List<DocumentationBundle.QualityReport.QualityIssue> issues =
                metrics.getIssues().stream()
                        .map(issue -> new DocumentationBundle.QualityReport.QualityIssue(
                                issue.getSeverity().getDisplayName(),
                                issue.getCategory(),
                                issue.getMessage(),
                                issue.getLocation()
                        ))
                        .collect(Collectors.toList());

        return new DocumentationBundle.QualityReport(
                metrics.getOverallScore(),
                metrics.getCategoryScores(),
                issues,
                metrics.getRecommendations()
        );
    }

    private DocumentationBundle.ValidationResult convertValidationResult(
            ValidationService.ValidationResult validationResult) {

        return new DocumentationBundle.ValidationResult(
                validationResult.isValid(),
                validationResult.getQualityScore(),
                validationResult.getErrorCount(),
                validationResult.getWarningCount(),
                validationResult.getFilesChecked(),
                validationResult.getLinksChecked(),
                validationResult.getBrokenLinksCount(),
                validationResult.getImagesChecked(),
                validationResult.getMissingImagesCount(),
                validationResult.getAccessibilityIssues(),
                validationResult.getErrors(),
                validationResult.getWarnings(),
                validationResult.getMetrics()
        );
    }

    private DocumentationBundle.GenerationStatistics buildStatistics(long totalTimeMs) {
        return new DocumentationBundle.GenerationStatistics(
                totalTimeMs,
                operationTimes.getOrDefault("analysis", 0L),
                operationTimes.getOrDefault("aiEnhancement", 0L),
                operationTimes.getOrDefault("contentGeneration", 0L),
                operationTimes.getOrDefault("export", 0L),
                operationTimes.getOrDefault("diagramGeneration", 0L),
                operationTimes.getOrDefault("validation", 0L),
                calculateGeneratedFileCount(),
                calculateTotalLines(),
                calculatePerformanceScore(totalTimeMs)
        );
    }

    private DocumentationBundle.GenerationConfig buildGenerationConfig(DocGenConfig config) {
        return new DocumentationBundle.GenerationConfig(
                config.getFormats(),
                config.isAiEnhance(),
                config.isIncludeDiagrams(),
                config.isValidateOutput(),
                config.getTheme(),
                config.getAiProvider(),
                config.getAiModel(),
                config.isParallel(),
                Map.of(
                        "includeTests", config.isIncludeTests(),
                        "includePrivate", config.isIncludePrivate(),
                        "minQuality", config.getMinQuality(),
                        "maxClassesPerDiagram", config.getMaxClassesPerDiagram()
                )
        );
    }

    private int calculateGeneratedFileCount() {
        return operationTimes.size(); // Simplified calculation
    }

    private int calculateTotalLines() {
        return 0; // Will be calculated based on actual content
    }

    private double calculatePerformanceScore(long totalTimeMs) {
        // Performance score based on generation time
        if (totalTimeMs < 10000) return 10.0; // Under 10 seconds = excellent
        if (totalTimeMs < 30000) return 8.0;  // Under 30 seconds = good
        if (totalTimeMs < 60000) return 6.0;  // Under 1 minute = acceptable
        if (totalTimeMs < 300000) return 4.0; // Under 5 minutes = slow
        return 2.0; // Over 5 minutes = very slow
    }

    // === NESTED CLASSES ===

    /**
     * Generation progress tracking
     */
    public static class GenerationProgress {
        private final String operationId;
        private final GenerationStatus status;
        private final double progressPercentage;
        private final String currentPhase;
        private final List<String> messages;

        public GenerationProgress(String operationId, GenerationStatus status,
                                  double progressPercentage, String currentPhase,
                                  List<String> messages) {
            this.operationId = operationId;
            this.status = status;
            this.progressPercentage = progressPercentage;
            this.currentPhase = currentPhase;
            this.messages = List.copyOf(messages);
        }

        public String getOperationId() { return operationId; }
        public GenerationStatus getStatus() { return status; }
        public double getProgressPercentage() { return progressPercentage; }
        public String getCurrentPhase() { return currentPhase; }
        public List<String> getMessages() { return messages; }
    }

    /**
     * Generation status enumeration
     */
    public enum GenerationStatus {
        QUEUED,
        ANALYZING,
        ENHANCING,
        GENERATING_DIAGRAMS,
        GENERATING_CONTENT,
        EXPORTING,
        VALIDATING,
        COMPLETED,
        FAILED,
        CANCELLED
    }

    /**
     * Cleanup resources
     */
    public void shutdown() {
        logger.info("Shutting down DocumentationGeneratorService...");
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
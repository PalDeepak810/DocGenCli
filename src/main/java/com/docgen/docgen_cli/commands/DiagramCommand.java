package com.docgen.docgen_cli.commands;



import com.docgen.docgen_cli.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Comprehensive diagram generation command for DocGenCLI.
 * This command provides advanced diagram generation capabilities with support
 * for multiple diagram types, formats, and styles including PlantUML, Mermaid,
 * D2, Graphviz, and custom diagram formats with intelligent layout, theming,
 * and integration with documentation workflows.
 *
 * Features:
 * - Multiple diagram engines (PlantUML, Mermaid, D2, Graphviz, Draw.io)
 * - Auto-generation from code structures and APIs
 * - Smart template-based diagram creation
 * - Interactive diagram editing and preview
 * - Batch processing and parallel generation
 * - Multiple output formats (SVG, PNG, PDF, HTML)
 * - Theme and style customization
 * - Live preview and watch mode
 * - Documentation integration
 * - Version control and diff visualization
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
@Command(
        name = "diagram",
        description = "Generate diagrams from code, specifications, and templates",
        mixinStandardHelpOptions = true,
        subcommands = {
                DiagramCommand.GenerateCommand.class,
                DiagramCommand.ConvertCommand.class,
                DiagramCommand.PreviewCommand.class,
                DiagramCommand.AutoGenCommand.class,
                DiagramCommand.ValidateCommand.class
        }
)
public class DiagramCommand implements Callable<Integer> {

    private static final Logger logger = LoggerFactory.getLogger(DiagramCommand.class);

    // === MAIN COMMAND OPTIONS ===

    @Parameters(
            index = "0",
            paramLabel = "SOURCE_PATH",
            description = "Path to diagram source file or directory"
    )
    private Path sourcePath;

    @Option(
            names = {"-o", "--output"},
            paramLabel = "OUTPUT_PATH",
            description = "Output directory or file for generated diagrams"
    )
    private Path outputPath;

    @Option(
            names = {"-e", "--engine"},
            paramLabel = "ENGINE",
            description = "Diagram engine to use: ${COMPLETION-CANDIDATES} (default: auto-detect)",
            defaultValue = "auto"
    )
    private DiagramEngine engine;

    @Option(
            names = {"-f", "--format"},
            split = ",",
            paramLabel = "FORMATS",
            description = "Output formats: ${COMPLETION-CANDIDATES} (default: svg)",
            defaultValue = "svg"
    )
    private Set<OutputFormat> outputFormats;

    @Option(
            names = {"-t", "--type"},
            split = ",",
            paramLabel = "TYPES",
            description = "Diagram types to generate: ${COMPLETION-CANDIDATES}"
    )
    private Set<DiagramType> diagramTypes;

    @Option(
            names = {"--theme"},
            paramLabel = "THEME",
            description = "Diagram theme: ${COMPLETION-CANDIDATES} (default: default)",
            defaultValue = "default"
    )
    private DiagramTheme theme;

    @Option(
            names = {"--style"},
            paramLabel = "STYLE_FILE",
            description = "Custom style configuration file"
    )
    private Path styleFile;

    @Option(
            names = {"--template"},
            paramLabel = "TEMPLATE",
            description = "Diagram template to use"
    )
    private String template;

    @Option(
            names = {"--config"},
            paramLabel = "CONFIG_FILE",
            description = "Diagram configuration file"
    )
    private Path configFile;

    @Option(
            names = {"--width"},
            paramLabel = "WIDTH",
            description = "Diagram width in pixels (default: auto)",
            defaultValue = "0"
    )
    private int width;

    @Option(
            names = {"--height"},
            paramLabel = "HEIGHT",
            description = "Diagram height in pixels (default: auto)",
            defaultValue = "0"
    )
    private int height;

    @Option(
            names = {"--dpi"},
            paramLabel = "DPI",
            description = "Output DPI for raster formats (default: 300)",
            defaultValue = "300"
    )
    private int dpi;

    @Option(
            names = {"--background"},
            paramLabel = "COLOR",
            description = "Background color (default: transparent)",
            defaultValue = "transparent"
    )
    private String backgroundColor;

    @Option(
            names = {"--embed"},
            description = "Generate embeddable diagrams for documentation",
            defaultValue = "false"
    )
    private boolean embedInDocs;

    @Option(
            names = {"--interactive"},
            description = "Interactive mode with live preview",
            defaultValue = "false"
    )
    private boolean interactive;

    @Option(
            names = {"--watch"},
            description = "Watch for changes and regenerate automatically",
            defaultValue = "false"
    )
    private boolean watch;

    @Option(
            names = {"--preview"},
            description = "Launch preview server after generation",
            defaultValue = "false"
    )
    private boolean preview;

    @Option(
            names = {"--port"},
            paramLabel = "PORT",
            description = "Port for preview server (default: 8081)",
            defaultValue = "8081"
    )
    private int previewPort;

    @Option(
            names = {"--parallel"},
            description = "Enable parallel processing for multiple diagrams",
            defaultValue = "true"
    )
    private boolean parallel;

    @Option(
            names = {"--validate"},
            description = "Validate diagram syntax before generation",
            defaultValue = "true"
    )
    private boolean validate;

    @Option(
            names = {"--optimize"},
            description = "Optimize output files for size and performance",
            defaultValue = "true"
    )
    private boolean optimize;

    @Option(
            names = {"--metadata"},
            description = "Include metadata in generated diagrams",
            defaultValue = "true"
    )
    private boolean includeMetadata;

    @Option(
            names = {"--force"},
            description = "Force regeneration of existing diagrams",
            defaultValue = "false"
    )
    private boolean force;

    @Option(
            names = {"-v", "--verbose"},
            description = "Verbose output with detailed processing steps",
            defaultValue = "false"
    )
    private boolean verbose;

    @Option(
            names = {"--dry-run"},
            description = "Show what would be generated without creating files",
            defaultValue = "false"
    )
    private boolean dryRun;

    // === MAIN EXECUTION ===

    @Override
    public Integer call() throws Exception {
        try {
            logger.info("Starting diagram generation with DocGenCLI v3.0.0");

            // Validate inputs
            validateInputs();

            // Load configuration
            DiagramConfig config = loadConfiguration();

            // Auto-detect engine if needed
            if (engine == DiagramEngine.AUTO) {
                engine = detectDiagramEngine();
                if (verbose) {
                    System.out.println("🔍 Detected diagram engine: " + engine);
                }
            }

            // Create diagram context
            DiagramContext context = createDiagramContext(config);

            // Discover diagram sources
            List<DiagramSource> sources = discoverDiagramSources(context);

            if (sources.isEmpty()) {
                System.out.println("⚠️ No diagram sources found at: " + sourcePath);
                return 0;
            }

            if (verbose) {
                System.out.println("📄 Found " + sources.size() + " diagram source(s)");
            }

            // Generate diagrams
            DiagramGenerationResult result = generateDiagrams(sources, context);

            // Display results
            displayGenerationSummary(result);

            // Launch interactive mode if requested
            if (interactive) {
                runInteractiveMode(result, context);
            }

            // Launch preview server if requested
            if (preview) {
                startPreviewServer(result, context);
            }

            // Start watch mode if requested
            if (watch) {
                startWatchMode(context);
            }

            logger.info("Diagram generation completed successfully");
            return result.hasErrors() ? 1 : 0;

        } catch (Exception e) {
            logger.error("Diagram generation failed", e);
            System.err.println("❌ Diagram generation failed: " + e.getMessage());
            if (verbose) {
                e.printStackTrace();
            }
            return 1;
        }
    }

    // === VALIDATION AND SETUP ===

    private void validateInputs() {
        if (sourcePath == null) {
            throw new IllegalArgumentException("Source path is required");
        }

        if (!Files.exists(sourcePath)) {
            throw new IllegalArgumentException("Source path does not exist: " + sourcePath);
        }

        if (outputPath == null) {
            outputPath = sourcePath.getParent() != null ? sourcePath.getParent().resolve("diagrams") : Paths.get("diagrams");
        }

        if (width < 0 || height < 0) {
            throw new IllegalArgumentException("Width and height must be non-negative");
        }

        if (dpi < 72 || dpi > 600) {
            throw new IllegalArgumentException("DPI must be between 72 and 600");
        }

        if (previewPort < 1024 || previewPort > 65535) {
            throw new IllegalArgumentException("Preview port must be between 1024 and 65535");
        }
    }

    private DiagramConfig loadConfiguration() throws IOException {
        DiagramConfig config = new DiagramConfig();

        // Load from config file if provided
        if (configFile != null && Files.exists(configFile)) {
            config = loadConfigFromFile(configFile);
            if (verbose) {
                System.out.println("📋 Loaded diagram configuration from: " + configFile);
            }
        }

        // Load style file if provided
        if (styleFile != null && Files.exists(styleFile)) {
            String styleContent = Files.readString(styleFile);
            config.setCustomStyle(styleContent);
            if (verbose) {
                System.out.println("🎨 Loaded custom style from: " + styleFile);
            }
        }

        // Override with command line options
        applyCommandLineOptions(config);

        return config;
    }

    private DiagramConfig loadConfigFromFile(Path configPath) throws IOException {
        String content = Files.readString(configPath);
        String extension = getFileExtension(configPath.getFileName().toString());

        if ("json".equalsIgnoreCase(extension)) {
            return JsonUtils.parseJson(content, DiagramConfig.class);
        } else if ("yaml".equalsIgnoreCase(extension) || "yml".equalsIgnoreCase(extension)) {
            return YamlUtils.parseYaml(content, DiagramConfig.class);
        } else {
            throw new IllegalArgumentException("Unsupported config file format: " + extension);
        }
    }

    private void applyCommandLineOptions(DiagramConfig config) {
        config.setEngine(engine);
        config.setOutputFormats(outputFormats);
        config.setDiagramTypes(diagramTypes);
        config.setTheme(theme);
        config.setTemplate(template);
        config.setWidth(width);
        config.setHeight(height);
        config.setDpi(dpi);
        config.setBackgroundColor(backgroundColor);
        config.setEmbedInDocs(embedInDocs);
        config.setParallel(parallel);
        config.setValidate(validate);
        config.setOptimize(optimize);
        config.setIncludeMetadata(includeMetadata);
        config.setForce(force);
        config.setVerbose(verbose);
    }

    private DiagramEngine detectDiagramEngine() throws IOException {
        if (Files.isRegularFile(sourcePath)) {
            return detectEngineFromFile(sourcePath);
        } else if (Files.isDirectory(sourcePath)) {
            // Check files in directory
            try (Stream<Path> files = Files.walk(sourcePath)) {
                Optional<DiagramEngine> detectedEngine = files
                        .filter(Files::isRegularFile)
                        .map(this::detectEngineFromFile)
                        .filter(engine -> engine != DiagramEngine.AUTO)
                        .findFirst();

                return detectedEngine.orElse(DiagramEngine.PLANTUML); // Default fallback
            }
        }

        return DiagramEngine.PLANTUML; // Default fallback
    }

    private DiagramEngine detectEngineFromFile(Path file) {
        String fileName = file.getFileName().toString().toLowerCase();

        // Detect by file extension
        if (fileName.endsWith(".puml") || fileName.endsWith(".plantuml") || fileName.endsWith(".pu")) {
            return DiagramEngine.PLANTUML;
        }
        if (fileName.endsWith(".mmd") || fileName.endsWith(".mermaid")) {
            return DiagramEngine.MERMAID;
        }
        if (fileName.endsWith(".d2")) {
            return DiagramEngine.D2;
        }
        if (fileName.endsWith(".dot") || fileName.endsWith(".gv")) {
            return DiagramEngine.GRAPHVIZ;
        }
        if (fileName.endsWith(".drawio") || fileName.endsWith(".xml")) {
            return DiagramEngine.DRAWIO;
        }

        // Try to detect by content
        try {
            String content = Files.readString(file).trim().toLowerCase();

            if (content.startsWith("@startuml") || content.contains("!theme")) {
                return DiagramEngine.PLANTUML;
            }
            if (content.startsWith("graph") || content.startsWith("flowchart") ||
                    content.startsWith("sequencediagram") || content.startsWith("classDiagram")) {
                return DiagramEngine.MERMAID;
            }
            if (content.contains("shape:") || content.contains("style:") || content.contains("->")) {
                return DiagramEngine.D2;
            }
            if (content.startsWith("digraph") || content.startsWith("graph") || content.contains("->")) {
                return DiagramEngine.GRAPHVIZ;
            }
        } catch (IOException e) {
            // Ignore content detection errors
        }

        return DiagramEngine.AUTO;
    }

    // === DIAGRAM ORCHESTRATION ===

    private DiagramContext createDiagramContext(DiagramConfig config) {
        DiagramContext context = new DiagramContext();
        context.setSourcePath(sourcePath);
        context.setOutputPath(outputPath);
        context.setEngine(engine);
        context.setOutputFormats(outputFormats);
        context.setDiagramTypes(diagramTypes);
        context.setConfig(config);

        return context;
    }

    private List<DiagramSource> discoverDiagramSources(DiagramContext context) throws IOException {
        List<DiagramSource> sources = new ArrayList<>();

        if (Files.isRegularFile(sourcePath)) {
            DiagramSource source = createDiagramSource(sourcePath, context);
            if (source != null) {
                sources.add(source);
            }
        } else if (Files.isDirectory(sourcePath)) {
            try (Stream<Path> files = Files.walk(sourcePath)) {
                sources = files.filter(Files::isRegularFile)
                        .filter(path -> isDiagramFile(path, context))
                        .map(path -> createDiagramSource(path, context))
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList());
            }
        }

        return sources;
    }

    private boolean isDiagramFile(Path path, DiagramContext context) {
        String fileName = path.getFileName().toString().toLowerCase();

        // Check supported extensions
        return fileName.endsWith(".puml") || fileName.endsWith(".plantuml") || fileName.endsWith(".pu") ||
                fileName.endsWith(".mmd") || fileName.endsWith(".mermaid") ||
                fileName.endsWith(".d2") ||
                fileName.endsWith(".dot") || fileName.endsWith(".gv") ||
                fileName.endsWith(".drawio") || fileName.endsWith(".xml");
    }

    private DiagramSource createDiagramSource(Path path, DiagramContext context) {
        try {
            String content = Files.readString(path);
            DiagramEngine detectedEngine = detectEngineFromFile(path);

            if (detectedEngine == DiagramEngine.AUTO) {
                detectedEngine = context.getEngine();
            }

            DiagramType type = detectDiagramType(content, detectedEngine);

            return new DiagramSource(path, content, detectedEngine, type);
        } catch (IOException e) {
            if (context.getConfig().isVerbose()) {
                System.err.println("⚠️ Failed to read diagram source: " + path + " - " + e.getMessage());
            }
            return null;
        }
    }

    private DiagramType detectDiagramType(String content, DiagramEngine engine) {
        String lowerContent = content.toLowerCase();

        switch (engine) {
            case PLANTUML:
                if (lowerContent.contains("@startuml") && lowerContent.contains("@enduml")) {
                    if (lowerContent.contains("participant") || lowerContent.contains("actor")) {
                        return DiagramType.SEQUENCE;
                    }
                    if (lowerContent.contains("class ") || lowerContent.contains("interface ")) {
                        return DiagramType.CLASS;
                    }
                    if (lowerContent.contains("usecase") || lowerContent.contains("actor")) {
                        return DiagramType.USECASE;
                    }
                    if (lowerContent.contains("component") || lowerContent.contains("package")) {
                        return DiagramType.COMPONENT;
                    }
                    if (lowerContent.contains("state ") || lowerContent.contains("[*]")) {
                        return DiagramType.STATE;
                    }
                    if (lowerContent.contains("activity") || lowerContent.contains("start") || lowerContent.contains("stop")) {
                        return DiagramType.ACTIVITY;
                    }
                }
                return DiagramType.UML;

            case MERMAID:
                if (lowerContent.startsWith("graph") || lowerContent.startsWith("flowchart")) {
                    return DiagramType.FLOWCHART;
                }
                if (lowerContent.startsWith("sequencediagram")) {
                    return DiagramType.SEQUENCE;
                }
                if (lowerContent.startsWith("classdiagram")) {
                    return DiagramType.CLASS;
                }
                if (lowerContent.startsWith("statediagram")) {
                    return DiagramType.STATE;
                }
                if (lowerContent.startsWith("gantt")) {
                    return DiagramType.GANTT;
                }
                if (lowerContent.startsWith("pie")) {
                    return DiagramType.PIE;
                }
                return DiagramType.FLOWCHART;

            case D2:
                return DiagramType.ARCHITECTURE;

            case GRAPHVIZ:
                if (lowerContent.startsWith("digraph")) {
                    return DiagramType.DIRECTED_GRAPH;
                }
                if (lowerContent.startsWith("graph")) {
                    return DiagramType.UNDIRECTED_GRAPH;
                }
                return DiagramType.GRAPH;

            case DRAWIO:
                return DiagramType.MIXED;

            default:
                return DiagramType.GENERIC;
        }
    }

    private DiagramGenerationResult generateDiagrams(List<DiagramSource> sources, DiagramContext context) throws Exception {
        DiagramGenerationResult result = new DiagramGenerationResult();
        result.setGenerationDate(LocalDateTime.now());
        result.setTotalSources(sources.size());

        if (verbose) {
            System.out.println("🚀 Starting diagram generation...");
            System.out.println("📁 Output: " + context.getOutputPath());
            System.out.println("🎨 Engine: " + context.getEngine());
            System.out.println("📐 Formats: " + context.getOutputFormats());
        }

        // Create output directory
        if (!dryRun) {
            Files.createDirectories(outputPath);
        }

        // Setup parallel processing if enabled
        ExecutorService executor = null;
        if (context.getConfig().isParallel() && sources.size() > 1) {
            executor = Executors.newFixedThreadPool(Math.min(sources.size(), Runtime.getRuntime().availableProcessors()));
        }

        try {
            List<CompletableFuture<DiagramGenerationResult.DiagramResult>> futures = new ArrayList<>();

            for (DiagramSource source : sources) {
                CompletableFuture<DiagramGenerationResult.DiagramResult> future;

                if (executor != null) {
                    future = CompletableFuture.supplyAsync(() -> generateSingleDiagram(source, context), executor);
                } else {
                    future = CompletableFuture.completedFuture(generateSingleDiagram(source, context));
                }

                futures.add(future);
            }

            // Wait for all diagrams to be generated
            List<DiagramGenerationResult.DiagramResult> diagramResults = futures.stream()
                    .map(CompletableFuture::join)
                    .collect(Collectors.toList());

            result.setDiagramResults(diagramResults);

            // Calculate statistics
            calculateGenerationStatistics(result);

        } finally {
            if (executor != null) {
                executor.shutdown();
            }
        }

        return result;
    }

    private DiagramGenerationResult.DiagramResult generateSingleDiagram(DiagramSource source, DiagramContext context) {
        DiagramGenerationResult.DiagramResult result = new DiagramGenerationResult.DiagramResult();
        result.setSource(source);
        result.setStartTime(LocalDateTime.now());

        try {
            if (verbose) {
                System.out.println("📝 Processing: " + source.getPath().getFileName());
            }

            // Validate diagram if requested
            if (context.getConfig().isValidate()) {
                ValidationResult validation = validateDiagram(source, context);
                result.setValidation(validation);

                if (!validation.isValid() && validation.hasErrors()) {
                    result.setSuccess(false);
                    result.setError("Validation failed: " + validation.getErrors().get(0));
                    return result;
                }
            }

            // Generate diagram for each output format
            Map<OutputFormat, Path> generatedFiles = new HashMap<>();

            for (OutputFormat format : context.getOutputFormats()) {
                try {
                    Path outputFile = generateDiagramInFormat(source, format, context);
                    if (outputFile != null) {
                        generatedFiles.put(format, outputFile);

                        if (verbose) {
                            System.out.println("✅ Generated: " + outputFile.getFileName() + " (" + format + ")");
                        }
                    }
                } catch (Exception e) {
                    if (verbose) {
                        System.err.println("⚠️ Failed to generate " + format + " for " + source.getPath().getFileName() + ": " + e.getMessage());
                    }
                    result.getFormatErrors().put(format, e.getMessage());
                }
            }

            result.setGeneratedFiles(generatedFiles);
            result.setSuccess(!generatedFiles.isEmpty());

            if (generatedFiles.isEmpty()) {
                result.setError("No output formats could be generated");
            }

        } catch (Exception e) {
            result.setSuccess(false);
            result.setError(e.getMessage());
            if (verbose) {
                System.err.println("❌ Failed to process " + source.getPath().getFileName() + ": " + e.getMessage());
            }
        } finally {
            result.setEndTime(LocalDateTime.now());
        }

        return result;
    }

    // === ENGINE-SPECIFIC GENERATION ===

    private Path generateDiagramInFormat(DiagramSource source, OutputFormat format, DiagramContext context) throws Exception {
        String baseName = getBaseName(source.getPath());
        String outputFileName = baseName + "." + format.getExtension();
        Path outputFile = context.getOutputPath().resolve(outputFileName);

        // Skip if file exists and force is not enabled
        if (!context.getConfig().isForce() && Files.exists(outputFile)) {
            if (verbose) {
                System.out.println("⏭️ Skipping existing file: " + outputFileName);
            }
            return outputFile;
        }

        if (dryRun) {
            System.out.println("📋 Would generate: " + outputFile);
            return outputFile;
        }

        switch (context.getEngine()) {
            case PLANTUML:
                return generateWithPlantUML(source, outputFile, format, context);
            case MERMAID:
                return generateWithMermaid(source, outputFile, format, context);
            case D2:
                return generateWithD2(source, outputFile, format, context);
            case GRAPHVIZ:
                return generateWithGraphviz(source, outputFile, format, context);
            case DRAWIO:
                return generateWithDrawIO(source, outputFile, format, context);
            default:
                throw new IllegalArgumentException("Unsupported diagram engine: " + context.getEngine());
        }
    }

    private Path generateWithPlantUML(DiagramSource source, Path outputFile, OutputFormat format, DiagramContext context) throws Exception {
        PlantUMLGenerator generator = new PlantUMLGenerator();

        PlantUMLConfig config = new PlantUMLConfig();
        config.setFormat(format);
        config.setTheme(context.getConfig().getTheme());
        config.setWidth(context.getConfig().getWidth());
        config.setHeight(context.getConfig().getHeight());
        config.setDpi(context.getConfig().getDpi());
        config.setBackgroundColor(context.getConfig().getBackgroundColor());
        config.setOptimize(context.getConfig().isOptimize());
        config.setIncludeMetadata(context.getConfig().isIncludeMetadata());

        if (context.getConfig().getCustomStyle() != null) {
            config.setCustomStyle(context.getConfig().getCustomStyle());
        }

        byte[] diagramData = generator.generate(source.getContent(), config);
        Files.write(outputFile, diagramData);

        return outputFile;
    }

    private Path generateWithMermaid(DiagramSource source, Path outputFile, OutputFormat format, DiagramContext context) throws Exception {
        MermaidGenerator generator = new MermaidGenerator();

        MermaidConfig config = new MermaidConfig();
        config.setFormat(format);
        config.setTheme(context.getConfig().getTheme());
        config.setWidth(context.getConfig().getWidth());
        config.setHeight(context.getConfig().getHeight());
        config.setBackgroundColor(context.getConfig().getBackgroundColor());
        config.setOptimize(context.getConfig().isOptimize());

        byte[] diagramData = generator.generate(source.getContent(), config);
        Files.write(outputFile, diagramData);

        return outputFile;
    }

    private Path generateWithD2(DiagramSource source, Path outputFile, OutputFormat format, DiagramContext context) throws Exception {
        D2Generator generator = new D2Generator();

        D2Config config = new D2Config();
        config.setFormat(format);
        config.setTheme(context.getConfig().getTheme());
        config.setLayout("elk"); // Default layout engine
        config.setSketch(false);

        byte[] diagramData = generator.generate(source.getContent(), config);
        Files.write(outputFile, diagramData);

        return outputFile;
    }

    private Path generateWithGraphviz(DiagramSource source, Path outputFile, OutputFormat format, DiagramContext context) throws Exception {
        GraphvizGenerator generator = new GraphvizGenerator();

        GraphvizConfig config = new GraphvizConfig();
        config.setFormat(format);
        config.setEngine("dot"); // Default engine
        config.setDpi(context.getConfig().getDpi());
        config.setBackgroundColor(context.getConfig().getBackgroundColor());

        byte[] diagramData = generator.generate(source.getContent(), config);
        Files.write(outputFile, diagramData);

        return outputFile;
    }

    private Path generateWithDrawIO(DiagramSource source, Path outputFile, OutputFormat format, DiagramContext context) throws Exception {
        DrawIOGenerator generator = new DrawIOGenerator();

        DrawIOConfig config = new DrawIOConfig();
        config.setFormat(format);
        config.setQuality(context.getConfig().getDpi() / 72.0f); // Convert DPI to quality factor
        config.setTransparent("transparent".equals(context.getConfig().getBackgroundColor()));

        byte[] diagramData = generator.generate(source.getContent(), config);
        Files.write(outputFile, diagramData);

        return outputFile;
    }

    // === VALIDATION ===

    private ValidationResult validateDiagram(DiagramSource source, DiagramContext context) {
        ValidationResult result = new ValidationResult();

        try {
            switch (source.getEngine()) {
                case PLANTUML:
                    result = validatePlantUML(source.getContent());
                    break;
                case MERMAID:
                    result = validateMermaid(source.getContent());
                    break;
                case D2:
                    result = validateD2(source.getContent());
                    break;
                case GRAPHVIZ:
                    result = validateGraphviz(source.getContent());
                    break;
                case DRAWIO:
                    result = validateDrawIO(source.getContent());
                    break;
                default:
                    result.setValid(true);
            }
        } catch (Exception e) {
            result.setValid(false);
            result.addError("Validation failed: " + e.getMessage());
        }

        return result;
    }

    // === INTERACTIVE MODE ===

    private void runInteractiveMode(DiagramGenerationResult result, DiagramContext context) {
        System.out.println("\n🎯 Interactive Diagram Mode");
        System.out.println("============================");

        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println("\nOptions:");
            System.out.println("1. View generation summary");
            System.out.println("2. Edit diagram source");
            System.out.println("3. Regenerate specific diagram");
            System.out.println("4. Change output format");
            System.out.println("5. Preview diagrams");
            System.out.println("6. Export to documentation");
            System.out.println("0. Exit");

            System.out.print("Choose (0-6): ");
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    displayDetailedSummary(result);
                    break;
                case "2":
                    editDiagramSource(result, context, scanner);
                    break;
                case "3":
                    regenerateSpecificDiagram(result, context, scanner);
                    break;
                case "4":
                    changeOutputFormat(context, scanner);
                    break;
                case "5":
                    previewDiagrams(result);
                    break;
                case "6":
                    exportToDocumentation(result, context, scanner);
                    break;
                case "0":
                    return;
                default:
                    System.out.println("Invalid choice. Please try again.");
            }
        }
    }

    // === PREVIEW SERVER ===

    private void startPreviewServer(DiagramGenerationResult result, DiagramContext context) {
        System.out.println("🌐 Starting diagram preview server on port " + previewPort + "...");

        DiagramPreviewServer server = new DiagramPreviewServer(previewPort, outputPath, result);
        server.start();

        System.out.println("📂 Serving diagrams from: " + outputPath.toAbsolutePath());
        System.out.println("🔗 Open: http://localhost:" + previewPort);
    }

    // === HELPER METHODS ===

    private void calculateGenerationStatistics(DiagramGenerationResult result) {
        int successCount = (int) result.getDiagramResults().stream()
                .filter(DiagramGenerationResult.DiagramResult::isSuccess)
                .count();

        int errorCount = result.getTotalSources() - successCount;

        result.setSuccessCount(successCount);
        result.setErrorCount(errorCount);

        // Calculate format statistics
        Map<OutputFormat, Integer> formatCounts = new HashMap<>();
        for (DiagramGenerationResult.DiagramResult diagramResult : result.getDiagramResults()) {
            for (OutputFormat format : diagramResult.getGeneratedFiles().keySet()) {
                formatCounts.merge(format, 1, Integer::sum);
            }
        }
        result.setFormatCounts(formatCounts);

        // Calculate type statistics
        Map<DiagramType, Integer> typeCounts = new HashMap<>();
        for (DiagramGenerationResult.DiagramResult diagramResult : result.getDiagramResults()) {
            DiagramType type = diagramResult.getSource().getType();
            typeCounts.merge(type, 1, Integer::sum);
        }
        result.setTypeCounts(typeCounts);
    }

    private void displayGenerationSummary(DiagramGenerationResult result) {
        System.out.println("\n📊 Generation Summary");
        System.out.println("=====================");
        System.out.println("Total diagrams: " + result.getTotalSources());
        System.out.println("Successfully generated: " + result.getSuccessCount());

        if (result.getErrorCount() > 0) {
            System.out.println("❌ Failed: " + result.getErrorCount());
        }

        System.out.println("📁 Output directory: " + outputPath.toAbsolutePath());

        if (!result.getFormatCounts().isEmpty()) {
            System.out.println("\n📐 Formats generated:");
            result.getFormatCounts().forEach((format, count) ->
                    System.out.println("  " + format + ": " + count + " file(s)"));
        }

        if (!result.getTypeCounts().isEmpty()) {
            System.out.println("\n📊 Diagram types:");
            result.getTypeCounts().forEach((type, count) ->
                    System.out.println("  " + type + ": " + count + " diagram(s)"));
        }

        // Show errors if any
        List<DiagramGenerationResult.DiagramResult> failed = result.getDiagramResults().stream()
                .filter(dr -> !dr.isSuccess())
                .collect(Collectors.toList());

        if (!failed.isEmpty()) {
            System.out.println("\n❌ Failed diagrams:");
            for (DiagramGenerationResult.DiagramResult failure : failed) {
                System.out.println("  " + failure.getSource().getPath().getFileName() + ": " + failure.getError());
            }
        }
    }

    private String getBaseName(Path path) {
        String fileName = path.getFileName().toString();
        int lastDot = fileName.lastIndexOf('.');
        return lastDot > 0 ? fileName.substring(0, lastDot) : fileName;
    }

    private String getFileExtension(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        return lastDot > 0 ? fileName.substring(lastDot + 1) : "";
    }

    // === SUBCOMMANDS ===

    @Command(name = "generate", description = "Generate diagrams from source files")
    static class GenerateCommand implements Callable<Integer> {
        @Parameters(index = "0", description = "Source path")
        private Path sourcePath;

        @Option(names = {"-o", "--output"}, defaultValue = "diagrams")
        private Path outputPath;

        @Option(names = {"-e", "--engine"}, defaultValue = "auto")
        private DiagramEngine engine;

        @Override
        public Integer call() throws Exception {
            DiagramCommand parent = new DiagramCommand();
            parent.sourcePath = sourcePath;
            parent.outputPath = outputPath;
            parent.engine = engine;
            return parent.call();
        }
    }

    @Command(name = "convert", description = "Convert diagrams between formats")
    static class ConvertCommand implements Callable<Integer> {
        @Parameters(index = "0", description = "Source diagram file")
        private Path sourcePath;

        @Parameters(index = "1", description = "Target format")
        private OutputFormat targetFormat;

        @Option(names = {"-o", "--output"})
        private Path outputPath;

        @Override
        public Integer call() throws Exception {
            DiagramCommand parent = new DiagramCommand();
            parent.sourcePath = sourcePath;
            parent.outputPath = outputPath;
            parent.outputFormats = Set.of(targetFormat);
            return parent.call();
        }
    }

    @Command(name = "preview", description = "Launch diagram preview server")
    static class PreviewCommand implements Callable<Integer> {
        @Parameters(index = "0", description = "Diagrams directory")
        private Path diagramsPath;

        @Option(names = {"--port"}, defaultValue = "8081")
        private int port;

        @Override
        public Integer call() throws Exception {
            DiagramCommand parent = new DiagramCommand();
            parent.outputPath = diagramsPath;
            parent.previewPort = port;
            parent.preview = true;

            // Generate empty result for preview
            DiagramGenerationResult result = new DiagramGenerationResult();
            DiagramContext context = new DiagramContext();
            context.setOutputPath(diagramsPath);

            parent.startPreviewServer(result, context);

            // Keep server running
            System.out.println("Press Enter to stop the server...");
            new Scanner(System.in).nextLine();

            return 0;
        }
    }

    @Command(name = "auto-gen", description = "Auto-generate diagrams from code structure")
    static class AutoGenCommand implements Callable<Integer> {
        @Parameters(index = "0", description = "Project path")
        private Path projectPath;

        @Option(names = {"-o", "--output"}, defaultValue = "auto-diagrams")
        private Path outputPath;

        @Option(names = {"--type"}, split = ",")
        private Set<DiagramType> types;

        @Override
        public Integer call() throws Exception {
            System.out.println("🤖 Auto-generating diagrams from project structure...");
            System.out.println("📁 Project: " + projectPath);
            System.out.println("📊 Types: " + types);

            // This would implement automatic diagram generation from code
            // analyzing project structure, APIs, database schemas, etc.

            System.out.println("🚧 Auto-generation feature coming soon!");
            return 0;
        }
    }

    @Command(name = "validate", description = "Validate diagram source files")
    static class ValidateCommand implements Callable<Integer> {
        @Parameters(index = "0", description = "Diagram source path")
        private Path sourcePath;

        @Override
        public Integer call() throws Exception {
            DiagramCommand parent = new DiagramCommand();
            parent.sourcePath = sourcePath;
            parent.validate = true;
            parent.dryRun = true; // Only validate, don't generate

            return parent.call();
        }
    }

    // === ENUMS ===

    public enum DiagramEngine {
        AUTO, PLANTUML, MERMAID, D2, GRAPHVIZ, DRAWIO
    }

    public enum OutputFormat {
        SVG("svg"), PNG("png"), PDF("pdf"), HTML("html"), JPEG("jpg");

        private final String extension;

        OutputFormat(String extension) {
            this.extension = extension;
        }

        public String getExtension() {
            return extension;
        }
    }

    public enum DiagramType {
        UML, CLASS, SEQUENCE, USECASE, COMPONENT, STATE, ACTIVITY,
        FLOWCHART, GRAPH, DIRECTED_GRAPH, UNDIRECTED_GRAPH,
        ARCHITECTURE, NETWORK, DATABASE, GANTT, PIE,
        MIXED, GENERIC
    }

    public enum DiagramTheme {
        DEFAULT, DARK, LIGHT, BLUEPRINT, SKETCH, CORPORATE, MINIMAL
    }

    // === DATA CLASSES ===

    public static class DiagramContext {
        private Path sourcePath;
        private Path outputPath;
        private DiagramEngine engine;
        private Set<OutputFormat> outputFormats;
        private Set<DiagramType> diagramTypes;
        private DiagramConfig config;

        // Getters and setters
        public Path getSourcePath() { return sourcePath; }
        public void setSourcePath(Path sourcePath) { this.sourcePath = sourcePath; }

        public Path getOutputPath() { return outputPath; }
        public void setOutputPath(Path outputPath) { this.outputPath = outputPath; }

        public DiagramEngine getEngine() { return engine; }
        public void setEngine(DiagramEngine engine) { this.engine = engine; }

        public Set<OutputFormat> getOutputFormats() { return outputFormats; }
        public void setOutputFormats(Set<OutputFormat> outputFormats) { this.outputFormats = outputFormats; }

        public Set<DiagramType> getDiagramTypes() { return diagramTypes; }
        public void setDiagramTypes(Set<DiagramType> diagramTypes) { this.diagramTypes = diagramTypes; }

        public DiagramConfig getConfig() { return config; }
        public void setConfig(DiagramConfig config) { this.config = config; }
    }

    public static class DiagramSource {
        private final Path path;
        private final String content;
        private final DiagramEngine engine;
        private final DiagramType type;

        public DiagramSource(Path path, String content, DiagramEngine engine, DiagramType type) {
            this.path = path;
            this.content = content;
            this.engine = engine;
            this.type = type;
        }

        public Path getPath() { return path; }
        public String getContent() { return content; }
        public DiagramEngine getEngine() { return engine; }
        public DiagramType getType() { return type; }
    }

    public static class DiagramConfig {
        private DiagramEngine engine = DiagramEngine.AUTO;
        private Set<OutputFormat> outputFormats = Set.of(OutputFormat.SVG);
        private Set<DiagramType> diagramTypes = EnumSet.allOf(DiagramType.class);
        private DiagramTheme theme = DiagramTheme.DEFAULT;
        private String template;
        private int width = 0;
        private int height = 0;
        private int dpi = 300;
        private String backgroundColor = "transparent";
        private boolean embedInDocs = false;
        private boolean parallel = true;
        private boolean validate = true;
        private boolean optimize = true;
        private boolean includeMetadata = true;
        private boolean force = false;
        private boolean verbose = false;
        private String customStyle;

        // Getters and setters
        public DiagramEngine getEngine() { return engine; }
        public void setEngine(DiagramEngine engine) { this.engine = engine; }

        public Set<OutputFormat> getOutputFormats() { return outputFormats; }
        public void setOutputFormats(Set<OutputFormat> outputFormats) { this.outputFormats = outputFormats; }

        public Set<DiagramType> getDiagramTypes() { return diagramTypes; }
        public void setDiagramTypes(Set<DiagramType> diagramTypes) { this.diagramTypes = diagramTypes; }

        public DiagramTheme getTheme() { return theme; }
        public void setTheme(DiagramTheme theme) { this.theme = theme; }

        public String getTemplate() { return template; }
        public void setTemplate(String template) { this.template = template; }

        public int getWidth() { return width; }
        public void setWidth(int width) { this.width = width; }

        public int getHeight() { return height; }
        public void setHeight(int height) { this.height = height; }

        public int getDpi() { return dpi; }
        public void setDpi(int dpi) { this.dpi = dpi; }

        public String getBackgroundColor() { return backgroundColor; }
        public void setBackgroundColor(String backgroundColor) { this.backgroundColor = backgroundColor; }

        public boolean isEmbedInDocs() { return embedInDocs; }
        public void setEmbedInDocs(boolean embedInDocs) { this.embedInDocs = embedInDocs; }

        public boolean isParallel() { return parallel; }
        public void setParallel(boolean parallel) { this.parallel = parallel; }

        public boolean isValidate() { return validate; }
        public void setValidate(boolean validate) { this.validate = validate; }

        public boolean isOptimize() { return optimize; }
        public void setOptimize(boolean optimize) { this.optimize = optimize; }

        public boolean isIncludeMetadata() { return includeMetadata; }
        public void setIncludeMetadata(boolean includeMetadata) { this.includeMetadata = includeMetadata; }

        public boolean isForce() { return force; }
        public void setForce(boolean force) { this.force = force; }

        public boolean isVerbose() { return verbose; }
        public void setVerbose(boolean verbose) { this.verbose = verbose; }

        public String getCustomStyle() { return customStyle; }
        public void setCustomStyle(String customStyle) { this.customStyle = customStyle; }
    }

    public static class DiagramGenerationResult {
        private LocalDateTime generationDate;
        private int totalSources;
        private int successCount;
        private int errorCount;
        private List<DiagramResult> diagramResults = new ArrayList<>();
        private Map<OutputFormat, Integer> formatCounts = new HashMap<>();
        private Map<DiagramType, Integer> typeCounts = new HashMap<>();

        public boolean hasErrors() {
            return errorCount > 0;
        }

        public static class DiagramResult {
            private DiagramSource source;
            private LocalDateTime startTime;
            private LocalDateTime endTime;
            private boolean success;
            private String error;
            private ValidationResult validation;
            private Map<OutputFormat, Path> generatedFiles = new HashMap<>();
            private Map<OutputFormat, String> formatErrors = new HashMap<>();

            // Getters and setters
            public DiagramSource getSource() { return source; }
            public void setSource(DiagramSource source) { this.source = source; }

            public LocalDateTime getStartTime() { return startTime; }
            public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

            public LocalDateTime getEndTime() { return endTime; }
            public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

            public boolean isSuccess() { return success; }
            public void setSuccess(boolean success) { this.success = success; }

            public String getError() { return error; }
            public void setError(String error) { this.error = error; }

            public ValidationResult getValidation() { return validation; }
            public void setValidation(ValidationResult validation) { this.validation = validation; }

            public Map<OutputFormat, Path> getGeneratedFiles() { return generatedFiles; }
            public void setGeneratedFiles(Map<OutputFormat, Path> generatedFiles) { this.generatedFiles = generatedFiles; }

            public Map<OutputFormat, String> getFormatErrors() { return formatErrors; }
            public void setFormatErrors(Map<OutputFormat, String> formatErrors) { this.formatErrors = formatErrors; }
        }

        // Getters and setters
        public LocalDateTime getGenerationDate() { return generationDate; }
        public void setGenerationDate(LocalDateTime generationDate) { this.generationDate = generationDate; }

        public int getTotalSources() { return totalSources; }
        public void setTotalSources(int totalSources) { this.totalSources = totalSources; }

        public int getSuccessCount() { return successCount; }
        public void setSuccessCount(int successCount) { this.successCount = successCount; }

        public int getErrorCount() { return errorCount; }
        public void setErrorCount(int errorCount) { this.errorCount = errorCount; }

        public List<DiagramResult> getDiagramResults() { return diagramResults; }
        public void setDiagramResults(List<DiagramResult> diagramResults) { this.diagramResults = diagramResults; }

        public Map<OutputFormat, Integer> getFormatCounts() { return formatCounts; }
        public void setFormatCounts(Map<OutputFormat, Integer> formatCounts) { this.formatCounts = formatCounts; }

        public Map<DiagramType, Integer> getTypeCounts() { return typeCounts; }
        public void setTypeCounts(Map<DiagramType, Integer> typeCounts) { this.typeCounts = typeCounts; }
    }

    public static class ValidationResult {
        private boolean valid = true;
        private List<String> errors = new ArrayList<>();
        private List<String> warnings = new ArrayList<>();

        public boolean isValid() { return valid; }
        public void setValid(boolean valid) { this.valid = valid; }

        public List<String> getErrors() { return errors; }
        public void addError(String error) {
            this.errors.add(error);
            this.valid = false;
        }

        public List<String> getWarnings() { return warnings; }
        public void addWarning(String warning) { this.warnings.add(warning); }

        public boolean hasErrors() { return !errors.isEmpty(); }
        public boolean hasWarnings() { return !warnings.isEmpty(); }
    }

    // === PLACEHOLDER IMPLEMENTATIONS ===
    // (These would be fully implemented with actual diagram generation libraries)

    private void startWatchMode(DiagramContext context) {}
    private void displayDetailedSummary(DiagramGenerationResult result) {}
    private void editDiagramSource(DiagramGenerationResult result, DiagramContext context, Scanner scanner) {}
    private void regenerateSpecificDiagram(DiagramGenerationResult result, DiagramContext context, Scanner scanner) {}
    private void changeOutputFormat(DiagramContext context, Scanner scanner) {}
    private void previewDiagrams(DiagramGenerationResult result) {}
    private void exportToDocumentation(DiagramGenerationResult result, DiagramContext context, Scanner scanner) {}

    private ValidationResult validatePlantUML(String content) { return new ValidationResult(); }
    private ValidationResult validateMermaid(String content) { return new ValidationResult(); }
    private ValidationResult validateD2(String content) { return new ValidationResult(); }
    private ValidationResult validateGraphviz(String content) { return new ValidationResult(); }
    private ValidationResult validateDrawIO(String content) { return new ValidationResult(); }

    // Placeholder generator classes
    private static class PlantUMLGenerator {
        public byte[] generate(String content, PlantUMLConfig config) { return new byte[0]; }
    }

    private static class MermaidGenerator {
        public byte[] generate(String content, MermaidConfig config) { return new byte[0]; }
    }

    private static class D2Generator {
        public byte[] generate(String content, D2Config config) { return new byte[0]; }
    }

    private static class GraphvizGenerator {
        public byte[] generate(String content, GraphvizConfig config) { return new byte[0]; }
    }

    private static class DrawIOGenerator {
        public byte[] generate(String content, DrawIOConfig config) { return new byte[0]; }
    }

    private static class DiagramPreviewServer {
        public DiagramPreviewServer(int port, Path outputPath, DiagramGenerationResult result) {}
        public void start() {}
    }

    // Config classes
    private static class PlantUMLConfig {
        private OutputFormat format;
        private DiagramTheme theme;
        private int width, height, dpi;
        private String backgroundColor, customStyle;
        private boolean optimize, includeMetadata;

        public void setFormat(OutputFormat format) { this.format = format; }
        public void setTheme(DiagramTheme theme) { this.theme = theme; }
        public void setWidth(int width) { this.width = width; }
        public void setHeight(int height) { this.height = height; }
        public void setDpi(int dpi) { this.dpi = dpi; }
        public void setBackgroundColor(String backgroundColor) { this.backgroundColor = backgroundColor; }
        public void setCustomStyle(String customStyle) { this.customStyle = customStyle; }
        public void setOptimize(boolean optimize) { this.optimize = optimize; }
        public void setIncludeMetadata(boolean includeMetadata) { this.includeMetadata = includeMetadata; }
    }

    private static class MermaidConfig {
        private OutputFormat format;
        private DiagramTheme theme;
        private int width, height;
        private String backgroundColor;
        private boolean optimize;

        public void setFormat(OutputFormat format) { this.format = format; }
        public void setTheme(DiagramTheme theme) { this.theme = theme; }
        public void setWidth(int width) { this.width = width; }
        public void setHeight(int height) { this.height = height; }
        public void setBackgroundColor(String backgroundColor) { this.backgroundColor = backgroundColor; }
        public void setOptimize(boolean optimize) { this.optimize = optimize; }
    }

    private static class D2Config {
        private OutputFormat format;
        private DiagramTheme theme;
        private String layout;
        private boolean sketch;

        public void setFormat(OutputFormat format) { this.format = format; }
        public void setTheme(DiagramTheme theme) { this.theme = theme; }
        public void setLayout(String layout) { this.layout = layout; }
        public void setSketch(boolean sketch) { this.sketch = sketch; }
    }

    private static class GraphvizConfig {
        private OutputFormat format;
        private String engine;
        private int dpi;
        private String backgroundColor;

        public void setFormat(OutputFormat format) { this.format = format; }
        public void setEngine(String engine) { this.engine = engine; }
        public void setDpi(int dpi) { this.dpi = dpi; }
        public void setBackgroundColor(String backgroundColor) { this.backgroundColor = backgroundColor; }
    }

    private static class DrawIOConfig {
        private OutputFormat format;
        private float quality;
        private boolean transparent;

        public void setFormat(OutputFormat format) { this.format = format; }
        public void setQuality(float quality) { this.quality = quality; }
        public void setTransparent(boolean transparent) { this.transparent = transparent; }
    }

    // Utility classes
    private static class JsonUtils {
        public static <T> T parseJson(String json, Class<T> type) { return null; }
    }

    private static class YamlUtils {
        public static <T> T parseYaml(String yaml, Class<T> type) { return null; }
    }
}
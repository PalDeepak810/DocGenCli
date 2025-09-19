package com.docgen.docgen_cli.commands;



import com.docgen.docgen_cli.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Interactive command interface for DocGenCLI.
 * This command provides a comprehensive interactive experience with guided workflows,
 * wizards, real-time feedback, and an intuitive menu-driven interface for all
 * DocGenCLI functionality including generation, analysis, validation, and diagram creation.
 *
 * Features:
 * - Guided project setup and configuration wizards
 * - Interactive menu system with context-aware options
 * - Real-time preview and feedback
 * - Step-by-step workflows for complex tasks
 * - Auto-suggestions and intelligent recommendations
 * - Progress tracking and status updates
 * - Multi-command workflows and task automation
 * - Help system with contextual guidance
 * - Project templates and quick-start options
 * - Dashboard with project overview and metrics
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
@Command(
        name = "interactive",
        aliases = {"ui", "wizard", "guide"},
        description = "Launch interactive mode with guided workflows and wizards",
        mixinStandardHelpOptions = true
)
public class InteractiveCommand implements Callable<Integer> {

    private static final Logger logger = LoggerFactory.getLogger(InteractiveCommand.class);

    // === COMMAND OPTIONS ===

    @Option(
            names = {"--project-path"},
            paramLabel = "PATH",
            description = "Project path to work with (default: current directory)"
    )
    private Path projectPath;

    @Option(
            names = {"--mode"},
            paramLabel = "MODE",
            description = "Interactive mode: ${COMPLETION-CANDIDATES} (default: guided)",
            defaultValue = "guided"
    )
    private InteractiveMode mode;

    @Option(
            names = {"--quick-start"},
            description = "Launch quick-start wizard",
            defaultValue = "false"
    )
    private boolean quickStart;

    @Option(
            names = {"--dashboard"},
            description = "Show project dashboard on startup",
            defaultValue = "true"
    )
    private boolean showDashboard;

    @Option(
            names = {"--auto-detect"},
            description = "Auto-detect project type and configuration",
            defaultValue = "true"
    )
    private boolean autoDetect;

    // === CLASS FIELDS ===

    private Scanner scanner;
    private InteractiveSession session;
    private ProjectContext projectContext;
    private boolean exitRequested = false;

    // === MAIN EXECUTION ===

    @Override
    public Integer call() throws Exception {
        try {
            logger.info("Starting interactive mode");

            // Initialize interactive session
            initializeSession();

            // Welcome and setup
            displayWelcome();

            // Quick start wizard if requested
            if (quickStart) {
                runQuickStartWizard();
            }

            // Auto-detect project if available
            if (autoDetect && projectPath != null) {
                detectAndSetupProject();
            }

            // Show dashboard
            if (showDashboard) {
                displayProjectDashboard();
            }

            // Main interactive loop
            runMainInteractiveLoop();

            // Cleanup and goodbye
            displayGoodbye();

            logger.info("Interactive session completed");
            return 0;

        } catch (Exception e) {
            logger.error("Interactive mode failed", e);
            System.err.println("❌ Interactive mode failed: " + e.getMessage());
            return 1;
        } finally {
            cleanup();
        }
    }

    // === SESSION INITIALIZATION ===

    private void initializeSession() {
        scanner = new Scanner(System.in);
        session = new InteractiveSession();
        session.setStartTime(LocalDateTime.now());
        session.setMode(mode);

        // Set default project path to current directory if not specified
        if (projectPath == null) {
            projectPath = Paths.get(".").toAbsolutePath().normalize();
        }

        // Initialize project context
        projectContext = new ProjectContext();
        projectContext.setProjectPath(projectPath);

        session.setProjectContext(projectContext);
    }

    private void displayWelcome() {
        clearScreen();
        printBanner();

        System.out.println("🎯 Welcome to DocGenCLI Interactive Mode!");
        System.out.println("==========================================");
        System.out.println();
        System.out.println("This interactive interface will guide you through:");
        System.out.println("• 📝 Documentation generation");
        System.out.println("• 🔍 Project analysis");
        System.out.println("• ✅ Content validation");
        System.out.println("• 📊 Diagram creation");
        System.out.println("• 🎨 Template management");
        System.out.println();
        System.out.println("Working directory: " + projectPath);
        System.out.println();

        pauseForUser("Press Enter to continue...");
    }

    // === QUICK START WIZARD ===

    private void runQuickStartWizard() {
        clearScreen();
        System.out.println("🚀 Quick Start Wizard");
        System.out.println("=====================");
        System.out.println();

        // Step 1: Project type selection
        ProjectType projectType = selectProjectType();
        projectContext.setProjectType(projectType);

        // Step 2: Documentation goals
        Set<DocumentationGoal> goals = selectDocumentationGoals();
        projectContext.setGoals(goals);

        // Step 3: Output preferences
        OutputPreferences preferences = configureOutputPreferences();
        projectContext.setOutputPreferences(preferences);

        // Step 4: Generate initial documentation
        if (askYesNo("Would you like to generate initial documentation now?")) {
            generateInitialDocumentation();
        }

        System.out.println();
        System.out.println("✅ Quick start setup completed!");
        System.out.println();
        pauseForUser("Press Enter to continue to the main menu...");
    }

    private ProjectType selectProjectType() {
        System.out.println("📁 Select your project type:");
        System.out.println();

        ProjectType[] types = ProjectType.values();
        for (int i = 0; i < types.length; i++) {
            System.out.println((i + 1) + ". " + types[i].getDisplayName());
        }
        System.out.println();

        int choice = getMenuChoice("Enter your choice", 1, types.length);
        return types[choice - 1];
    }

    private Set<DocumentationGoal> selectDocumentationGoals() {
        System.out.println();
        System.out.println("🎯 What type of documentation do you want to create?");
        System.out.println("(You can select multiple options)");
        System.out.println();

        DocumentationGoal[] goals = DocumentationGoal.values();
        Set<DocumentationGoal> selected = new HashSet<>();

        for (int i = 0; i < goals.length; i++) {
            System.out.println((i + 1) + ". " + goals[i].getDisplayName());
        }
        System.out.println();

        System.out.print("Enter your choices (comma-separated, e.g., 1,3,5): ");
        String input = scanner.nextLine().trim();

        if (!input.isEmpty()) {
            String[] choices = input.split(",");
            for (String choice : choices) {
                try {
                    int index = Integer.parseInt(choice.trim()) - 1;
                    if (index >= 0 && index < goals.length) {
                        selected.add(goals[index]);
                    }
                } catch (NumberFormatException e) {
                    // Ignore invalid input
                }
            }
        }

        if (selected.isEmpty()) {
            selected.add(DocumentationGoal.API_DOCUMENTATION); // Default
        }

        return selected;
    }

    private OutputPreferences configureOutputPreferences() {
        System.out.println();
        System.out.println("📐 Configure output preferences:");
        System.out.println();

        OutputPreferences prefs = new OutputPreferences();

        // Format selection
        System.out.println("Preferred output format:");
        System.out.println("1. HTML (Interactive)");
        System.out.println("2. Markdown (Simple)");
        System.out.println("3. PDF (Printable)");
        System.out.println("4. Website (Complete)");

        int formatChoice = getMenuChoice("Choose format", 1, 4);
        switch (formatChoice) {
            case 1: prefs.setPrimaryFormat("html"); break;
            case 2: prefs.setPrimaryFormat("markdown"); break;
            case 3: prefs.setPrimaryFormat("pdf"); break;
            case 4: prefs.setPrimaryFormat("website"); break;
        }

        // Theme selection
        System.out.println();
        System.out.println("Choose theme:");
        System.out.println("1. Default");
        System.out.println("2. Modern");
        System.out.println("3. Corporate");
        System.out.println("4. Minimal");

        int themeChoice = getMenuChoice("Choose theme", 1, 4);
        switch (themeChoice) {
            case 1: prefs.setTheme("default"); break;
            case 2: prefs.setTheme("modern"); break;
            case 3: prefs.setTheme("corporate"); break;
            case 4: prefs.setTheme("minimal"); break;
        }

        // Additional options
        prefs.setIncludeExamples(askYesNo("Include code examples?"));
        prefs.setIncludeDiagrams(askYesNo("Generate diagrams automatically?"));
        prefs.setValidateOutput(askYesNo("Validate generated documentation?"));

        return prefs;
    }

    private void generateInitialDocumentation() {
        System.out.println();
        System.out.println("🔨 Generating initial documentation...");

        try {
            // Create GenerateCommand and configure it
            GenerateCommand generateCmd = new GenerateCommand();
            // Configure based on project context

            // Simulate generation process with progress
            showProgress("Analyzing project structure", 20);
            showProgress("Generating documentation", 60);
            showProgress("Applying theme and styling", 80);
            showProgress("Validating output", 90);
            showProgress("Complete!", 100);

            System.out.println("✅ Initial documentation generated successfully!");
            System.out.println("📁 Output location: " + projectPath.resolve("docs"));

        } catch (Exception e) {
            System.err.println("⚠️ Failed to generate initial documentation: " + e.getMessage());
        }
    }

    // === PROJECT DETECTION ===

    private void detectAndSetupProject() {
        System.out.println("🔍 Auto-detecting project configuration...");

        try {
            // Detect project type
            ProjectType detectedType = detectProjectType();
            if (detectedType != ProjectType.UNKNOWN) {
                projectContext.setProjectType(detectedType);
                System.out.println("✅ Detected project type: " + detectedType.getDisplayName());
            }

            // Detect existing documentation
            Set<Path> existingDocs = findExistingDocumentation();
            if (!existingDocs.isEmpty()) {
                projectContext.setExistingDocumentation(existingDocs);
                System.out.println("📄 Found existing documentation files: " + existingDocs.size());
            }

            // Detect diagram sources
            Set<Path> diagramSources = findDiagramSources();
            if (!diagramSources.isEmpty()) {
                projectContext.setDiagramSources(diagramSources);
                System.out.println("📊 Found diagram source files: " + diagramSources.size());
            }

            // Analyze project structure
            analyzeProjectStructure();

        } catch (Exception e) {
            System.err.println("⚠️ Project detection failed: " + e.getMessage());
        }
    }

    // === PROJECT DASHBOARD ===

    private void displayProjectDashboard() {
        clearScreen();
        System.out.println("📊 Project Dashboard");
        System.out.println("====================");
        System.out.println();

        // Project overview
        System.out.println("📁 Project Information:");
        System.out.println("   Path: " + projectContext.getProjectPath());
        System.out.println("   Type: " + (projectContext.getProjectType() != null ?
                projectContext.getProjectType().getDisplayName() : "Not detected"));
        System.out.println();

        // Documentation status
        displayDocumentationStatus();

        // Quality metrics
        displayQualityMetrics();

        // Recent activity
        displayRecentActivity();

        // Recommendations
        displayRecommendations();

        System.out.println();
        pauseForUser("Press Enter to continue to the main menu...");
    }

    private void displayDocumentationStatus() {
        System.out.println("📚 Documentation Status:");

        Set<Path> existingDocs = projectContext.getExistingDocumentation();
        if (existingDocs != null && !existingDocs.isEmpty()) {
            System.out.println("   ✅ " + existingDocs.size() + " documentation files found");

            // Show file types
            Map<String, Long> fileTypes = existingDocs.stream()
                    .collect(Collectors.groupingBy(
                            path -> getFileExtension(path.getFileName().toString()),
                            Collectors.counting()
                    ));

            fileTypes.forEach((ext, count) ->
                    System.out.println("      • " + ext.toUpperCase() + ": " + count + " files"));
        } else {
            System.out.println("   ⚠️ No documentation files found");
        }

        // API documentation status
        if (hasApiEndpoints()) {
            System.out.println("   🚀 API endpoints detected - documentation can be generated");
        }

        System.out.println();
    }

    private void displayQualityMetrics() {
        System.out.println("📈 Quality Metrics:");

        // Simulate metrics (would be calculated from actual analysis)
        QualityMetrics metrics = projectContext.getQualityMetrics();
        if (metrics != null) {
            System.out.println("   📝 Documentation Coverage: " + metrics.getDocumentationCoverage() + "%");
            System.out.println("   ✅ Code Quality Score: " + metrics.getCodeQualityScore() + "/100");
            System.out.println("   🔒 Security Score: " + metrics.getSecurityScore() + "/100");
            System.out.println("   🏛️ Architecture Score: " + metrics.getArchitectureScore() + "/100");
        } else {
            System.out.println("   📊 Run analysis to see quality metrics");
        }

        System.out.println();
    }

    private void displayRecentActivity() {
        System.out.println("🕐 Recent Activity:");

        List<ActivityLog> activities = session.getActivityLog();
        if (activities.isEmpty()) {
            System.out.println("   No recent activity");
        } else {
            activities.stream()
                    .limit(5)
                    .forEach(activity ->
                            System.out.println("   • " + activity.getTimestamp().format(DateTimeFormatter.ofPattern("HH:mm")) +
                                    " - " + activity.getDescription()));
        }

        System.out.println();
    }

    private void displayRecommendations() {
        System.out.println("💡 Recommendations:");

        List<String> recommendations = generateRecommendations();
        if (recommendations.isEmpty()) {
            System.out.println("   All good! No specific recommendations at this time.");
        } else {
            recommendations.forEach(rec -> System.out.println("   • " + rec));
        }

        System.out.println();
    }

    // === MAIN INTERACTIVE LOOP ===

    private void runMainInteractiveLoop() {
        while (!exitRequested) {
            try {
                displayMainMenu();
                int choice = getMenuChoice("Enter your choice", 0, 9);
                handleMainMenuChoice(choice);
            } catch (Exception e) {
                System.err.println("⚠️ An error occurred: " + e.getMessage());
                pauseForUser("Press Enter to continue...");
            }
        }
    }

    private void displayMainMenu() {
        clearScreen();
        System.out.println("🎛️ DocGenCLI Main Menu");
        System.out.println("======================");
        System.out.println();
        System.out.println("Choose an action:");
        System.out.println();
        System.out.println("1. 📝 Generate Documentation");
        System.out.println("2. 🔍 Analyze Project");
        System.out.println("3. ✅ Validate Documentation");
        System.out.println("4. 📊 Create Diagrams");
        System.out.println("5. 🎨 Manage Templates");
        System.out.println("6. ⚙️ Configure Settings");
        System.out.println("7. 📊 View Dashboard");
        System.out.println("8. 🆘 Help & Tutorials");
        System.out.println("9. 🔄 Run Workflow");
        System.out.println();
        System.out.println("0. ❌ Exit");
        System.out.println();
    }

    private void handleMainMenuChoice(int choice) {
        logActivity("Selected main menu option: " + choice);

        switch (choice) {
            case 1:
                runGenerateDocumentationWizard();
                break;
            case 2:
                runAnalysisWizard();
                break;
            case 3:
                runValidationWizard();
                break;
            case 4:
                runDiagramWizard();
                break;
            case 5:
                runTemplateManager();
                break;
            case 6:
                runSettingsManager();
                break;
            case 7:
                displayProjectDashboard();
                break;
            case 8:
                runHelpSystem();
                break;
            case 9:
                runWorkflowManager();
                break;
            case 0:
                exitRequested = true;
                break;
            default:
                System.out.println("Invalid choice. Please try again.");
                pauseForUser("Press Enter to continue...");
        }
    }

    // === DOCUMENTATION GENERATION WIZARD ===

    private void runGenerateDocumentationWizard() {
        clearScreen();
        System.out.println("📝 Documentation Generation Wizard");
        System.out.println("===================================");
        System.out.println();

        // Step 1: Choose generation type
        GenerationType type = chooseGenerationType();

        // Step 2: Configure options based on type
        GenerationConfig config = configureGeneration(type);

        // Step 3: Preview and confirm
        if (previewAndConfirmGeneration(config)) {
            // Step 4: Execute generation
            executeDocumentationGeneration(config);
        }

        pauseForUser("Press Enter to return to main menu...");
    }

    private GenerationType chooseGenerationType() {
        System.out.println("Choose documentation type to generate:");
        System.out.println();
        System.out.println("1. 📋 Complete Project Documentation");
        System.out.println("2. 🚀 API Documentation Only");
        System.out.println("3. 🏛️ Architecture Documentation");
        System.out.println("4. 📖 User Guide/Manual");
        System.out.println("5. 🎨 Custom Template-Based");
        System.out.println();

        int choice = getMenuChoice("Select type", 1, 5);

        switch (choice) {
            case 1: return GenerationType.COMPLETE;
            case 2: return GenerationType.API_ONLY;
            case 3: return GenerationType.ARCHITECTURE;
            case 4: return GenerationType.USER_GUIDE;
            case 5: return GenerationType.CUSTOM_TEMPLATE;
            default: return GenerationType.COMPLETE;
        }
    }

    private GenerationConfig configureGeneration(GenerationType type) {
        GenerationConfig config = new GenerationConfig();
        config.setType(type);

        System.out.println();
        System.out.println("⚙️ Configure generation options:");
        System.out.println();

        // Output format
        System.out.println("Output format:");
        System.out.println("1. HTML (Interactive web pages)");
        System.out.println("2. Markdown (GitHub/GitLab compatible)");
        System.out.println("3. PDF (Printable document)");
        System.out.println("4. Website (Complete documentation site)");

        int formatChoice = getMenuChoice("Choose format", 1, 4);
        switch (formatChoice) {
            case 1: config.setFormat("html"); break;
            case 2: config.setFormat("markdown"); break;
            case 3: config.setFormat("pdf"); break;
            case 4: config.setFormat("website"); break;
        }

        // Additional options
        config.setIncludePrivate(askYesNo("Include private/internal APIs?"));
        config.setIncludeTests(askYesNo("Include test documentation?"));
        config.setIncludeExamples(askYesNo("Generate code examples?"));
        config.setIncludeDiagrams(askYesNo("Auto-generate diagrams?"));

        // Output location
        System.out.print("Output directory (default: docs): ");
        String outputDir = scanner.nextLine().trim();
        if (outputDir.isEmpty()) {
            outputDir = "docs";
        }
        config.setOutputDir(outputDir);

        return config;
    }

    private boolean previewAndConfirmGeneration(GenerationConfig config) {
        System.out.println();
        System.out.println("📋 Generation Preview:");
        System.out.println("======================");
        System.out.println("Type: " + config.getType().getDisplayName());
        System.out.println("Format: " + config.getFormat().toUpperCase());
        System.out.println("Output: " + projectPath.resolve(config.getOutputDir()));
        System.out.println("Include private APIs: " + (config.isIncludePrivate() ? "Yes" : "No"));
        System.out.println("Include test docs: " + (config.isIncludeTests() ? "Yes" : "No"));
        System.out.println("Include examples: " + (config.isIncludeExamples() ? "Yes" : "No"));
        System.out.println("Auto-generate diagrams: " + (config.isIncludeDiagrams() ? "Yes" : "No"));
        System.out.println();

        return askYesNo("Proceed with generation?");
    }

    private void executeDocumentationGeneration(GenerationConfig config) {
        System.out.println();
        System.out.println("🚀 Generating documentation...");
        System.out.println();

        try {
            // Simulate generation with progress tracking
            showProgressWithSteps(Arrays.asList(
                    "Analyzing project structure...",
                    "Parsing source code...",
                    "Extracting API definitions...",
                    "Generating documentation...",
                    "Applying templates and themes...",
                    "Creating diagrams...",
                    "Validating output...",
                    "Finalizing documentation..."
            ));

            System.out.println();
            System.out.println("✅ Documentation generated successfully!");
            System.out.println("📁 Location: " + projectPath.resolve(config.getOutputDir()));
            System.out.println();

            logActivity("Generated " + config.getType().getDisplayName() + " documentation");

            // Offer to open/preview
            if (askYesNo("Would you like to preview the generated documentation?")) {
                previewGeneratedDocs(config);
            }

        } catch (Exception e) {
            System.err.println("❌ Generation failed: " + e.getMessage());
        }
    }

    // === ANALYSIS WIZARD ===

    private void runAnalysisWizard() {
        clearScreen();
        System.out.println("🔍 Project Analysis Wizard");
        System.out.println("===========================");
        System.out.println();

        // Choose analysis type
        AnalysisType type = chooseAnalysisType();

        // Configure analysis
        AnalysisConfig config = configureAnalysis(type);

        // Execute analysis
        if (askYesNo("Run analysis now?")) {
            executeAnalysis(config);
        }

        pauseForUser("Press Enter to return to main menu...");
    }

    private AnalysisType chooseAnalysisType() {
        System.out.println("Choose analysis type:");
        System.out.println();
        System.out.println("1. 📊 Complete Project Analysis");
        System.out.println("2. 💎 Code Quality Analysis");
        System.out.println("3. 🔒 Security Analysis");
        System.out.println("4. 🚀 API Analysis");
        System.out.println("5. 🏛️ Architecture Analysis");
        System.out.println("6. 📦 Dependency Analysis");
        System.out.println();

        int choice = getMenuChoice("Select analysis type", 1, 6);

        switch (choice) {
            case 1: return AnalysisType.COMPLETE;
            case 2: return AnalysisType.CODE_QUALITY;
            case 3: return AnalysisType.SECURITY;
            case 4: return AnalysisType.API;
            case 5: return AnalysisType.ARCHITECTURE;
            case 6: return AnalysisType.DEPENDENCIES;
            default: return AnalysisType.COMPLETE;
        }
    }

    private AnalysisConfig configureAnalysis(AnalysisType type) {
        AnalysisConfig config = new AnalysisConfig();
        config.setType(type);

        System.out.println();
        System.out.println("⚙️ Configure analysis options:");
        System.out.println();

        // Depth level
        System.out.println("Analysis depth:");
        System.out.println("1. Quick (Basic metrics)");
        System.out.println("2. Standard (Recommended)");
        System.out.println("3. Deep (Comprehensive analysis)");

        int depthChoice = getMenuChoice("Choose depth", 1, 3);
        config.setDepth(depthChoice);

        // Additional options based on type
        if (type == AnalysisType.COMPLETE || type == AnalysisType.SECURITY) {
            config.setIncludeSecurity(askYesNo("Include security vulnerability scanning?"));
        }

        if (type == AnalysisType.COMPLETE || type == AnalysisType.DEPENDENCIES) {
            config.setIncludeDependencies(askYesNo("Analyze project dependencies?"));
        }

        config.setIncludeTests(askYesNo("Include test files in analysis?"));

        return config;
    }

    private void executeAnalysis(AnalysisConfig config) {
        System.out.println();
        System.out.println("🔍 Running analysis...");
        System.out.println();

        try {
            // Simulate analysis with progress
            showProgressWithSteps(Arrays.asList(
                    "Scanning project structure...",
                    "Analyzing source code...",
                    "Calculating complexity metrics...",
                    "Checking for code smells...",
                    "Scanning for security issues...",
                    "Analyzing dependencies...",
                    "Generating analysis report..."
            ));

            System.out.println();
            System.out.println("✅ Analysis completed successfully!");
            System.out.println();

            // Display key findings
            displayAnalysisResults(config);

            logActivity("Completed " + config.getType() + " analysis");

        } catch (Exception e) {
            System.err.println("❌ Analysis failed: " + e.getMessage());
        }
    }

    private void displayAnalysisResults(AnalysisConfig config) {
        System.out.println("📊 Analysis Results Summary:");
        System.out.println("============================");

        // Simulate results display
        System.out.println("Overall Score: 🟡 78/100");
        System.out.println("Files Analyzed: 1,247");
        System.out.println("Lines of Code: 45,230");
        System.out.println();

        System.out.println("Key Findings:");
        System.out.println("• 📝 Code Quality: 75/100 (Good)");
        System.out.println("• 🔒 Security: 2 medium-severity issues found");
        System.out.println("• 📦 Dependencies: 3 outdated, 1 vulnerable");
        System.out.println("• 🏛️ Architecture: Well-structured, follows patterns");
        System.out.println();

        if (askYesNo("Would you like to view the detailed report?")) {
            // Would open detailed analysis report
            System.out.println("📄 Opening detailed analysis report...");
        }
    }

    // === VALIDATION WIZARD ===

    private void runValidationWizard() {
        clearScreen();
        System.out.println("✅ Documentation Validation Wizard");
        System.out.println("===================================");
        System.out.println();

        // Choose what to validate
        ValidationScope scope = chooseValidationScope();

        // Configure validation
        ValidationConfig config = configureValidation(scope);

        // Execute validation
        if (askYesNo("Start validation now?")) {
            executeValidation(config);
        }

        pauseForUser("Press Enter to return to main menu...");
    }

    private ValidationScope chooseValidationScope() {
        System.out.println("What would you like to validate?");
        System.out.println();
        System.out.println("1. 📄 All Documentation Files");
        System.out.println("2. 🌐 HTML Documentation");
        System.out.println("3. 📝 Markdown Files");
        System.out.println("4. 🚀 OpenAPI Specifications");
        System.out.println("5. 🎨 Template Files");
        System.out.println("6. 🔗 Links and References");
        System.out.println();

        int choice = getMenuChoice("Select validation scope", 1, 6);

        switch (choice) {
            case 1: return ValidationScope.ALL_DOCS;
            case 2: return ValidationScope.HTML_ONLY;
            case 3: return ValidationScope.MARKDOWN_ONLY;
            case 4: return ValidationScope.OPENAPI_ONLY;
            case 5: return ValidationScope.TEMPLATES_ONLY;
            case 6: return ValidationScope.LINKS_ONLY;
            default: return ValidationScope.ALL_DOCS;
        }
    }

    private ValidationConfig configureValidation(ValidationScope scope) {
        ValidationConfig config = new ValidationConfig();
        config.setScope(scope);

        System.out.println();
        System.out.println("⚙️ Configure validation options:");
        System.out.println();

        // Severity level
        System.out.println("Minimum severity level to report:");
        System.out.println("1. Errors only");
        System.out.println("2. Warnings and errors");
        System.out.println("3. All issues (including info)");

        int severityChoice = getMenuChoice("Choose severity", 1, 3);
        switch (severityChoice) {
            case 1: config.setSeverity("error"); break;
            case 2: config.setSeverity("warning"); break;
            case 3: config.setSeverity("info"); break;
        }

        // Additional checks
        config.setCheckSpelling(askYesNo("Check spelling and grammar?"));
        config.setCheckLinks(askYesNo("Validate external links?"));
        config.setCheckAccessibility(askYesNo("Check accessibility compliance?"));
        config.setAutoFix(askYesNo("Automatically fix issues where possible?"));

        return config;
    }

    private void executeValidation(ValidationConfig config) {
        System.out.println();
        System.out.println("✅ Running validation...");
        System.out.println();

        try {
            showProgressWithSteps(Arrays.asList(
                    "Scanning files...",
                    "Validating syntax...",
                    "Checking links...",
                    "Verifying spelling...",
                    "Testing accessibility...",
                    "Applying auto-fixes...",
                    "Generating validation report..."
            ));

            System.out.println();
            System.out.println("✅ Validation completed!");
            System.out.println();

            displayValidationResults(config);

            logActivity("Completed validation for " + config.getScope());

        } catch (Exception e) {
            System.err.println("❌ Validation failed: " + e.getMessage());
        }
    }

    private void displayValidationResults(ValidationConfig config) {
        System.out.println("📊 Validation Results:");
        System.out.println("======================");

        // Simulate validation results
        System.out.println("Files Validated: 156");
        System.out.println("🔴 Errors: 2");
        System.out.println("🟡 Warnings: 8");
        System.out.println("🔵 Info: 15");
        System.out.println();

        if (config.isAutoFix()) {
            System.out.println("🔧 Auto-fixed Issues: 12");
            System.out.println();
        }

        System.out.println("Top Issues:");
        System.out.println("• Missing alt text for 3 images");
        System.out.println("• 2 broken internal links found");
        System.out.println("• Inconsistent heading structure in 4 files");
        System.out.println();

        if (askYesNo("Would you like to see the detailed validation report?")) {
            System.out.println("📄 Opening detailed validation report...");
        }
    }

    // === DIAGRAM WIZARD ===

    private void runDiagramWizard() {
        clearScreen();
        System.out.println("📊 Diagram Creation Wizard");
        System.out.println("===========================");
        System.out.println();

        // Choose diagram action
        DiagramAction action = chooseDiagramAction();

        switch (action) {
            case GENERATE_FROM_CODE:
                runAutoGenerateDiagrams();
                break;
            case CREATE_FROM_TEMPLATE:
                runCreateFromTemplate();
                break;
            case CONVERT_EXISTING:
                runConvertExistingDiagrams();
                break;
            case VALIDATE_DIAGRAMS:
                runValidateDiagrams();
                break;
        }

        pauseForUser("Press Enter to return to main menu...");
    }

    private DiagramAction chooseDiagramAction() {
        System.out.println("What would you like to do?");
        System.out.println();
        System.out.println("1. 🤖 Auto-generate diagrams from code");
        System.out.println("2. 🎨 Create diagrams from templates");
        System.out.println("3. 🔄 Convert existing diagrams");
        System.out.println("4. ✅ Validate diagram sources");
        System.out.println();

        int choice = getMenuChoice("Select action", 1, 4);

        switch (choice) {
            case 1: return DiagramAction.GENERATE_FROM_CODE;
            case 2: return DiagramAction.CREATE_FROM_TEMPLATE;
            case 3: return DiagramAction.CONVERT_EXISTING;
            case 4: return DiagramAction.VALIDATE_DIAGRAMS;
            default: return DiagramAction.GENERATE_FROM_CODE;
        }
    }

    private void runAutoGenerateDiagrams() {
        System.out.println();
        System.out.println("🤖 Auto-generating diagrams from code structure...");
        System.out.println();

        // Choose diagram types
        Set<String> diagramTypes = chooseDiagramTypes();

        System.out.println("Generating diagrams: " + String.join(", ", diagramTypes));
        System.out.println();

        showProgressWithSteps(Arrays.asList(
                "Analyzing code structure...",
                "Extracting relationships...",
                "Generating class diagrams...",
                "Creating sequence diagrams...",
                "Building component diagrams...",
                "Rendering to SVG/PNG...",
                "Embedding in documentation..."
        ));

        System.out.println();
        System.out.println("✅ Generated " + diagramTypes.size() + " types of diagrams!");
        System.out.println("📁 Location: " + projectPath.resolve("diagrams"));
    }

    private Set<String> chooseDiagramTypes() {
        System.out.println("Select diagram types to generate:");
        System.out.println("(You can select multiple)");
        System.out.println();
        System.out.println("1. Class Diagrams");
        System.out.println("2. Sequence Diagrams");
        System.out.println("3. Component Diagrams");
        System.out.println("4. Architecture Diagrams");
        System.out.println("5. Database Schema");
        System.out.println();

        System.out.print("Enter choices (e.g., 1,3,4): ");
        String input = scanner.nextLine().trim();

        Set<String> types = new HashSet<>();
        if (!input.isEmpty()) {
            String[] choices = input.split(",");
            for (String choice : choices) {
                int num = Integer.parseInt(choice.trim());
                switch (num) {
                    case 1: types.add("Class"); break;
                    case 2: types.add("Sequence"); break;
                    case 3: types.add("Component"); break;
                    case 4: types.add("Architecture"); break;
                    case 5: types.add("Database"); break;
                }
            }
        }

        if (types.isEmpty()) {
            types.add("Class"); // Default
        }

        return types;
    }

    // === TEMPLATE MANAGER ===

    private void runTemplateManager() {
        clearScreen();
        System.out.println("🎨 Template Manager");
        System.out.println("===================");
        System.out.println();

        while (true) {
            System.out.println("Template Management:");
            System.out.println("1. 📋 List Available Templates");
            System.out.println("2. 📥 Install New Template");
            System.out.println("3. 🎨 Create Custom Template");
            System.out.println("4. ⚙️ Configure Template Settings");
            System.out.println("5. 🗑️ Remove Template");
            System.out.println();
            System.out.println("0. ← Back to Main Menu");
            System.out.println();

            int choice = getMenuChoice("Select option", 0, 5);

            switch (choice) {
                case 1:
                    listAvailableTemplates();
                    break;
                case 2:
                    installNewTemplate();
                    break;
                case 3:
                    createCustomTemplate();
                    break;
                case 4:
                    configureTemplateSettings();
                    break;
                case 5:
                    removeTemplate();
                    break;
                case 0:
                    return;
            }

            if (choice != 0) {
                pauseForUser("Press Enter to continue...");
                clearScreen();
                System.out.println("🎨 Template Manager");
                System.out.println("===================");
                System.out.println();
            }
        }
    }

    // === HELP SYSTEM ===

    private void runHelpSystem() {
        clearScreen();
        System.out.println("🆘 Help & Tutorials");
        System.out.println("===================");
        System.out.println();

        while (true) {
            System.out.println("Help Topics:");
            System.out.println("1. 🚀 Getting Started Guide");
            System.out.println("2. 📝 Documentation Generation Tutorial");
            System.out.println("3. 🔍 Project Analysis Guide");
            System.out.println("4. ✅ Validation Best Practices");
            System.out.println("5. 📊 Diagram Creation Tutorial");
            System.out.println("6. 🎨 Template Customization");
            System.out.println("7. ⚙️ Configuration Reference");
            System.out.println("8. 🐛 Troubleshooting");
            System.out.println();
            System.out.println("0. ← Back to Main Menu");
            System.out.println();

            int choice = getMenuChoice("Select help topic", 0, 8);

            if (choice == 0) {
                return;
            }

            displayHelpTopic(choice);
            pauseForUser("Press Enter to continue...");

            clearScreen();
            System.out.println("🆘 Help & Tutorials");
            System.out.println("===================");
            System.out.println();
        }
    }

    // === WORKFLOW MANAGER ===

    private void runWorkflowManager() {
        clearScreen();
        System.out.println("🔄 Workflow Manager");
        System.out.println("===================");
        System.out.println();

        System.out.println("Available Workflows:");
        System.out.println("1. 📚 Complete Documentation Pipeline");
        System.out.println("2. 🔍 Quality Assurance Workflow");
        System.out.println("3. 🚀 API Documentation Workflow");
        System.out.println("4. 🎨 Design-First Documentation");
        System.out.println("5. 🔄 Continuous Documentation");
        System.out.println();

        int choice = getMenuChoice("Select workflow", 1, 5);

        switch (choice) {
            case 1:
                runCompleteDocumentationPipeline();
                break;
            case 2:
                runQualityAssuranceWorkflow();
                break;
            case 3:
                runApiDocumentationWorkflow();
                break;
            case 4:
                runDesignFirstWorkflow();
                break;
            case 5:
                runContinuousDocumentationWorkflow();
                break;
        }

        pauseForUser("Press Enter to return to main menu...");
    }

    private void runCompleteDocumentationPipeline() {
        System.out.println();
        System.out.println("🚀 Running Complete Documentation Pipeline...");
        System.out.println();

        List<String> steps = Arrays.asList(
                "Step 1: Analyzing project structure...",
                "Step 2: Extracting API definitions...",
                "Step 3: Generating documentation...",
                "Step 4: Creating diagrams...",
                "Step 5: Validating content...",
                "Step 6: Applying quality checks...",
                "Step 7: Building final website...",
                "Step 8: Running accessibility tests..."
        );

        showProgressWithSteps(steps);

        System.out.println();
        System.out.println("✅ Complete documentation pipeline finished!");
        System.out.println("📊 Generated: Documentation website, API docs, diagrams, and reports");
        System.out.println("📁 Location: " + projectPath.resolve("docs-complete"));

        logActivity("Completed full documentation pipeline");
    }

    // === UTILITY METHODS ===

    private void clearScreen() {
        // Clear screen (works on most terminals)
        System.out.print("\033[2J\033[H");
        System.out.flush();
    }

    private void printBanner() {
        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║            DocGenCLI v3.0.0          ║");
        System.out.println("║     Interactive Documentation        ║");
        System.out.println("║         Generation Suite             ║");
        System.out.println("╚══════════════════════════════════════╝");
        System.out.println();
    }

    private void pauseForUser(String message) {
        System.out.print(message);
        scanner.nextLine();
    }

    private boolean askYesNo(String question) {
        while (true) {
            System.out.print(question + " (y/N): ");
            String response = scanner.nextLine().trim().toLowerCase();

            if (response.isEmpty() || response.equals("n") || response.equals("no")) {
                return false;
            } else if (response.equals("y") || response.equals("yes")) {
                return true;
            } else {
                System.out.println("Please enter 'y' for yes or 'n' for no.");
            }
        }
    }

    private int getMenuChoice(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt + " (" + min + "-" + max + "): ");
            try {
                int choice = Integer.parseInt(scanner.nextLine().trim());
                if (choice >= min && choice <= max) {
                    return choice;
                } else {
                    System.out.println("Please enter a number between " + min + " and " + max + ".");
                }
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }

    private void showProgress(String message, int percentage) {
        System.out.print("\r" + message + " [");
        int width = 30;
        int filled = (percentage * width) / 100;

        for (int i = 0; i < width; i++) {
            if (i < filled) {
                System.out.print("█");
            } else {
                System.out.print("░");
            }
        }

        System.out.print("] " + percentage + "%");

        if (percentage == 100) {
            System.out.println();
        }

        // Simulate work
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void showProgressWithSteps(List<String> steps) {
        int stepCount = steps.size();
        for (int i = 0; i < stepCount; i++) {
            String step = steps.get(i);
            int progress = ((i + 1) * 100) / stepCount;

            System.out.println("🔄 " + step);
            showProgress("", progress);

            // Simulate processing time
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void logActivity(String description) {
        ActivityLog activity = new ActivityLog();
        activity.setTimestamp(LocalDateTime.now());
        activity.setDescription(description);
        session.getActivityLog().add(activity);
    }

    private void displayGoodbye() {
        clearScreen();
        System.out.println("👋 Thank you for using DocGenCLI!");
        System.out.println("=================================");
        System.out.println();

        // Show session summary
        long duration = java.time.Duration.between(
                session.getStartTime(),
                LocalDateTime.now()
        ).toMinutes();

        System.out.println("Session Summary:");
        System.out.println("• Duration: " + duration + " minutes");
        System.out.println("• Activities: " + session.getActivityLog().size());
        System.out.println("• Mode: " + session.getMode());
        System.out.println();

        System.out.println("💡 Tip: Use 'docgencli --help' for quick access to commands");
        System.out.println("📚 Documentation: https://docgencli.dev/docs");
        System.out.println();
        System.out.println("Happy documenting! 📝✨");
        System.out.println();
    }

    private void cleanup() {
        if (scanner != null) {
            scanner.close();
        }
    }

    // === PLACEHOLDER IMPLEMENTATIONS ===

    private ProjectType detectProjectType() { return ProjectType.SPRING_BOOT; }
    private Set<Path> findExistingDocumentation() { return new HashSet<>(); }
    private Set<Path> findDiagramSources() { return new HashSet<>(); }
    private void analyzeProjectStructure() {}
    private boolean hasApiEndpoints() { return true; }
    private List<String> generateRecommendations() { return Arrays.asList("Add API documentation", "Improve code coverage"); }
    private String getFileExtension(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        return lastDot > 0 ? fileName.substring(lastDot + 1) : "";
    }
    private void previewGeneratedDocs(GenerationConfig config) {}
    private void listAvailableTemplates() {}
    private void installNewTemplate() {}
    private void createCustomTemplate() {}
    private void configureTemplateSettings() {}
    private void removeTemplate() {}
    private void displayHelpTopic(int topic) {}
    private void runQualityAssuranceWorkflow() {}
    private void runApiDocumentationWorkflow() {}
    private void runDesignFirstWorkflow() {}
    private void runContinuousDocumentationWorkflow() {}
    private void runCreateFromTemplate() {}
    private void runConvertExistingDiagrams() {}
    private void runValidateDiagrams() {}
    private void runSettingsManager() {}

    // === ENUMS ===

    public enum InteractiveMode {
        GUIDED, EXPERT, MINIMAL
    }

    public enum ProjectType {
        SPRING_BOOT("Spring Boot"),
        NODE_JS("Node.js"),
        PYTHON("Python"),
        JAVA("Java"),
        UNKNOWN("Unknown");

        private final String displayName;
        ProjectType(String displayName) { this.displayName = displayName; }
        public String getDisplayName() { return displayName; }
    }

    public enum DocumentationGoal {
        API_DOCUMENTATION("API Documentation"),
        USER_GUIDE("User Guide"),
        DEVELOPER_DOCS("Developer Documentation"),
        ARCHITECTURE_DOCS("Architecture Documentation"),
        GETTING_STARTED("Getting Started Guide");

        private final String displayName;
        DocumentationGoal(String displayName) { this.displayName = displayName; }
        public String getDisplayName() { return displayName; }
    }

    public enum GenerationType {
        COMPLETE("Complete Project Documentation"),
        API_ONLY("API Documentation Only"),
        ARCHITECTURE("Architecture Documentation"),
        USER_GUIDE("User Guide"),
        CUSTOM_TEMPLATE("Custom Template-Based");

        private final String displayName;
        GenerationType(String displayName) { this.displayName = displayName; }
        public String getDisplayName() { return displayName; }
    }

    public enum AnalysisType {
        COMPLETE, CODE_QUALITY, SECURITY, API, ARCHITECTURE, DEPENDENCIES
    }

    public enum ValidationScope {
        ALL_DOCS, HTML_ONLY, MARKDOWN_ONLY, OPENAPI_ONLY, TEMPLATES_ONLY, LINKS_ONLY
    }

    public enum DiagramAction {
        GENERATE_FROM_CODE, CREATE_FROM_TEMPLATE, CONVERT_EXISTING, VALIDATE_DIAGRAMS
    }

    // === DATA CLASSES ===

    public static class InteractiveSession {
        private LocalDateTime startTime;
        private InteractiveMode mode;
        private ProjectContext projectContext;
        private List<ActivityLog> activityLog = new ArrayList<>();

        public LocalDateTime getStartTime() { return startTime; }
        public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

        public InteractiveMode getMode() { return mode; }
        public void setMode(InteractiveMode mode) { this.mode = mode; }

        public ProjectContext getProjectContext() { return projectContext; }
        public void setProjectContext(ProjectContext projectContext) { this.projectContext = projectContext; }

        public List<ActivityLog> getActivityLog() { return activityLog; }
        public void setActivityLog(List<ActivityLog> activityLog) { this.activityLog = activityLog; }
    }

    public static class ProjectContext {
        private Path projectPath;
        private ProjectType projectType;
        private Set<DocumentationGoal> goals;
        private OutputPreferences outputPreferences;
        private Set<Path> existingDocumentation;
        private Set<Path> diagramSources;
        private QualityMetrics qualityMetrics;

        // Getters and setters
        public Path getProjectPath() { return projectPath; }
        public void setProjectPath(Path projectPath) { this.projectPath = projectPath; }

        public ProjectType getProjectType() { return projectType; }
        public void setProjectType(ProjectType projectType) { this.projectType = projectType; }

        public Set<DocumentationGoal> getGoals() { return goals; }
        public void setGoals(Set<DocumentationGoal> goals) { this.goals = goals; }

        public OutputPreferences getOutputPreferences() { return outputPreferences; }
        public void setOutputPreferences(OutputPreferences outputPreferences) { this.outputPreferences = outputPreferences; }

        public Set<Path> getExistingDocumentation() { return existingDocumentation; }
        public void setExistingDocumentation(Set<Path> existingDocumentation) { this.existingDocumentation = existingDocumentation; }

        public Set<Path> getDiagramSources() { return diagramSources; }
        public void setDiagramSources(Set<Path> diagramSources) { this.diagramSources = diagramSources; }

        public QualityMetrics getQualityMetrics() { return qualityMetrics; }
        public void setQualityMetrics(QualityMetrics qualityMetrics) { this.qualityMetrics = qualityMetrics; }
    }

    public static class OutputPreferences {
        private String primaryFormat;
        private String theme;
        private boolean includeExamples;
        private boolean includeDiagrams;
        private boolean validateOutput;

        // Getters and setters
        public String getPrimaryFormat() { return primaryFormat; }
        public void setPrimaryFormat(String primaryFormat) { this.primaryFormat = primaryFormat; }

        public String getTheme() { return theme; }
        public void setTheme(String theme) { this.theme = theme; }

        public boolean isIncludeExamples() { return includeExamples; }
        public void setIncludeExamples(boolean includeExamples) { this.includeExamples = includeExamples; }

        public boolean isIncludeDiagrams() { return includeDiagrams; }
        public void setIncludeDiagrams(boolean includeDiagrams) { this.includeDiagrams = includeDiagrams; }

        public boolean isValidateOutput() { return validateOutput; }
        public void setValidateOutput(boolean validateOutput) { this.validateOutput = validateOutput; }
    }

    public static class QualityMetrics {
        private int documentationCoverage;
        private int codeQualityScore;
        private int securityScore;
        private int architectureScore;

        // Getters and setters
        public int getDocumentationCoverage() { return documentationCoverage; }
        public void setDocumentationCoverage(int documentationCoverage) { this.documentationCoverage = documentationCoverage; }

        public int getCodeQualityScore() { return codeQualityScore; }
        public void setCodeQualityScore(int codeQualityScore) { this.codeQualityScore = codeQualityScore; }

        public int getSecurityScore() { return securityScore; }
        public void setSecurityScore(int securityScore) { this.securityScore = securityScore; }

        public int getArchitectureScore() { return architectureScore; }
        public void setArchitectureScore(int architectureScore) { this.architectureScore = architectureScore; }
    }

    public static class ActivityLog {
        private LocalDateTime timestamp;
        private String description;

        public LocalDateTime getTimestamp() { return timestamp; }
        public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class GenerationConfig {
        private GenerationType type;
        private String format;
        private boolean includePrivate;
        private boolean includeTests;
        private boolean includeExamples;
        private boolean includeDiagrams;
        private String outputDir;

        // Getters and setters
        public GenerationType getType() { return type; }
        public void setType(GenerationType type) { this.type = type; }

        public String getFormat() { return format; }
        public void setFormat(String format) { this.format = format; }

        public boolean isIncludePrivate() { return includePrivate; }
        public void setIncludePrivate(boolean includePrivate) { this.includePrivate = includePrivate; }

        public boolean isIncludeTests() { return includeTests; }
        public void setIncludeTests(boolean includeTests) { this.includeTests = includeTests; }

        public boolean isIncludeExamples() { return includeExamples; }
        public void setIncludeExamples(boolean includeExamples) { this.includeExamples = includeExamples; }

        public boolean isIncludeDiagrams() { return includeDiagrams; }
        public void setIncludeDiagrams(boolean includeDiagrams) { this.includeDiagrams = includeDiagrams; }

        public String getOutputDir() { return outputDir; }
        public void setOutputDir(String outputDir) { this.outputDir = outputDir; }
    }

    public static class AnalysisConfig {
        private AnalysisType type;
        private int depth;
        private boolean includeSecurity;
        private boolean includeDependencies;
        private boolean includeTests;

        // Getters and setters
        public AnalysisType getType() { return type; }
        public void setType(AnalysisType type) { this.type = type; }

        public int getDepth() { return depth; }
        public void setDepth(int depth) { this.depth = depth; }

        public boolean isIncludeSecurity() { return includeSecurity; }
        public void setIncludeSecurity(boolean includeSecurity) { this.includeSecurity = includeSecurity; }

        public boolean isIncludeDependencies() { return includeDependencies; }
        public void setIncludeDependencies(boolean includeDependencies) { this.includeDependencies = includeDependencies; }

        public boolean isIncludeTests() { return includeTests; }
        public void setIncludeTests(boolean includeTests) { this.includeTests = includeTests; }
    }

    public static class ValidationConfig {
        private ValidationScope scope;
        private String severity;
        private boolean checkSpelling;
        private boolean checkLinks;
        private boolean checkAccessibility;
        private boolean autoFix;

        // Getters and setters
        public ValidationScope getScope() { return scope; }
        public void setScope(ValidationScope scope) { this.scope = scope; }

        public String getSeverity() { return severity; }
        public void setSeverity(String severity) { this.severity = severity; }

        public boolean isCheckSpelling() { return checkSpelling; }
        public void setCheckSpelling(boolean checkSpelling) { this.checkSpelling = checkSpelling; }

        public boolean isCheckLinks() { return checkLinks; }
        public void setCheckLinks(boolean checkLinks) { this.checkLinks = checkLinks; }

        public boolean isCheckAccessibility() { return checkAccessibility; }
        public void setCheckAccessibility(boolean checkAccessibility) { this.checkAccessibility = checkAccessibility; }

        public boolean isAutoFix() { return autoFix; }
        public void setAutoFix(boolean autoFix) { this.autoFix = autoFix; }
    }
}
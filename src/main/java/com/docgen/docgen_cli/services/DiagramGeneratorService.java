package com.docgen.docgen_cli.services;




import com.docgen.docgen_cli.config.DocGenConfig;
import com.docgen.docgen_cli.exception.*;
import com.docgen.docgen_cli.modals.*;
import com.docgen.docgen_cli.util.PerformanceTimer;
import com.docgen.docgen_cli.util.FileUtils;

import net.sourceforge.plantuml.SourceStringReader;
import net.sourceforge.plantuml.FileFormat;
import net.sourceforge.plantuml.FileFormatOption;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

/**
 * Diagram generation service using PlantUML for creating visual documentation.
 * Generates various types of UML diagrams from project analysis data including:
 * - Class diagrams with relationships and inheritance
 * - Component diagrams for architecture overview
 * - Sequence diagrams for API interactions
 * - Database ERD diagrams from JPA entities
 * - Package dependency diagrams
 * - Deployment and architecture diagrams
 *
 * Features:
 * - Multi-format output (SVG, PNG, PDF, PlantUML source)
 * - Intelligent diagram splitting for large projects
 * - Customizable styling and themes
 * - Package grouping and filtering
 * - Spring Boot component categorization
 * - Automatic relationship detection
 * - Parallel diagram generation
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
@Service
public class DiagramGeneratorService {

    private static final Logger logger = LoggerFactory.getLogger(DiagramGeneratorService.class);

    private final ExecutorService executorService;

    // PlantUML styling templates
    private static final String CLASS_DIAGRAM_STYLE = """
        !theme plain
        skinparam classAttributeIconSize 0
        skinparam classFontSize 11
        skinparam classFontName Arial
        skinparam classBackgroundColor White
        skinparam classBorderColor Black
        skinparam classArrowColor Black
        skinparam stereotypeCBackgroundColor YellowGreen
        skinparam stereotypeABackgroundColor Bisque
        skinparam stereotypeIBackgroundColor LightBlue
        skinparam stereotypeEBackgroundColor Pink
        hide empty members
        """;

    private static final String COMPONENT_DIAGRAM_STYLE = """
        !theme plain
        skinparam component {
            BackgroundColor LightBlue
            BorderColor Black
            FontSize 12
        }
        skinparam package {
            BackgroundColor LightGray
            BorderColor Black
            FontStyle bold
        }
        """;

    private static final String SEQUENCE_DIAGRAM_STYLE = """
        !theme plain
        skinparam sequence {
            ArrowColor Black
            ActorBorderColor Black
            LifeLineBorderColor Blue
            ParticipantBorderColor Black
            ParticipantBackgroundColor LightBlue
            ParticipantFontSize 12
        }
        """;

    private static final String DATABASE_DIAGRAM_STYLE = """
        !theme plain
        skinparam entity {
            BackgroundColor Wheat
            BorderColor Black
            FontSize 11
        }
        skinparam relationship {
            LineColor Black
        }
        """;

    // Maximum entities per diagram to avoid overcrowding
    private static final Map<DiagramType, Integer> MAX_ENTITIES_PER_DIAGRAM = Map.of(
            DiagramType.CLASS, 15,
            DiagramType.COMPONENT, 8,
            DiagramType.DATABASE, 12,
            DiagramType.PACKAGE, 20,
            DiagramType.SEQUENCE, 6
    );

    public DiagramGeneratorService() {
        this.executorService = Executors.newFixedThreadPool(
                Math.max(2, Runtime.getRuntime().availableProcessors() / 2)
        );
    }

    /**
     * Generate diagram for specific type
     */
    public DiagramResult generateDiagram(ProjectInfo projectInfo, DiagramType diagramType,
                                         DocGenConfig config) throws DocGenException {

        logger.info("Generating {} diagram for project: {}",
                diagramType.getDisplayName(), projectInfo.getProjectName());

        PerformanceTimer timer = PerformanceTimer.start();

        try {
            // Check if diagram is suitable for project
            if (!diagramType.isSuitableForProject(projectInfo)) {
                logger.warn("Diagram type {} not suitable for project {}",
                        diagramType.getDisplayName(), projectInfo.getProjectName());
                return createEmptyResult(diagramType);
            }

            // Generate PlantUML source
            String plantUMLSource = generatePlantUMLSource(projectInfo, diagramType, config);

            if (plantUMLSource == null || plantUMLSource.trim().isEmpty()) {
                logger.warn("No content generated for {} diagram", diagramType.getDisplayName());
                return createEmptyResult(diagramType);
            }

            // Generate diagram files in requested formats
            List<String> filePaths = generateDiagramFiles(plantUMLSource, diagramType,
                    projectInfo.getProjectName(), config);

            long processingTime = timer.stop();

            logger.info("Generated {} diagram in {}ms - {} files",
                    diagramType.getDisplayName(), processingTime, filePaths.size());

            return new DiagramResult(
                    diagramType,
                    plantUMLSource,
                    filePaths,
                    processingTime,
                    true,
                    null
            );

        } catch (DocGenException e) {
            long processingTime = timer.stop();
            logger.error("Failed to generate {} diagram: {}", diagramType.getDisplayName(), e.getMessage());

            return new DiagramResult(
                    diagramType,
                    null,
                    Collections.emptyList(),
                    processingTime,
                    false,
                    e.getMessage()
            );

        } catch (Exception e) {
            long processingTime = timer.stop();
            logger.error("Unexpected error generating {} diagram", diagramType.getDisplayName(), e);

            return new DiagramResult(
                    diagramType,
                    null,
                    Collections.emptyList(),
                    processingTime,
                    false,
                    "Unexpected error: " + e.getMessage()
            );
        }
    }

    /**
     * Generate multiple diagrams in parallel
     */
    public Map<DiagramType, DiagramResult> generateDiagrams(ProjectInfo projectInfo,
                                                            Set<DiagramType> diagramTypes,
                                                            DocGenConfig config) throws DocGenException {

        logger.info("Generating {} diagrams for project: {}",
                diagramTypes.size(), projectInfo.getProjectName());

        if (diagramTypes.isEmpty()) {
            return Collections.emptyMap();
        }

        // Filter suitable diagrams
        List<DiagramType> suitableDiagrams = diagramTypes.stream()
                .filter(type -> type.isSuitableForProject(projectInfo))
                .sorted(Comparator.comparingInt(DiagramType::getGenerationPriority))
                .collect(Collectors.toList());

        if (suitableDiagrams.isEmpty()) {
            logger.warn("No suitable diagrams found for project");
            return Collections.emptyMap();
        }

        Map<DiagramType, DiagramResult> results = new ConcurrentHashMap<>();

        if (config.isParallel() && suitableDiagrams.size() > 1) {
            // Parallel generation
            List<CompletableFuture<Void>> futures = suitableDiagrams.stream()
                    .map(diagramType -> CompletableFuture.runAsync(() -> {
                        try {
                            DiagramResult result = generateDiagram(projectInfo, diagramType, config);
                            results.put(diagramType, result);
                        } catch (Exception e) {
                            logger.error("Failed to generate {} diagram in parallel",
                                    diagramType.getDisplayName(), e);
                            results.put(diagramType, new DiagramResult(
                                    diagramType, null, Collections.emptyList(), 0, false, e.getMessage()));
                        }
                    }, executorService))
                    .collect(Collectors.toList());

            // Wait for completion
            try {
                CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                        .get(config.getTimeoutMinutes(), TimeUnit.MINUTES);
            } catch (InterruptedException | ExecutionException | TimeoutException e) {
                logger.error("Parallel diagram generation failed", e);
                throw new DocGenException("Parallel diagram generation failed", e);
            }

        } else {
            // Sequential generation
            for (DiagramType diagramType : suitableDiagrams) {
                DiagramResult result = generateDiagram(projectInfo, diagramType, config);
                results.put(diagramType, result);
            }
        }

        logger.info("Completed diagram generation - {} successful, {} failed",
                results.values().stream().mapToInt(r -> r.isSuccessful() ? 1 : 0).sum(),
                results.values().stream().mapToInt(r -> r.isSuccessful() ? 0 : 1).sum());

        return results;
    }

    /**
     * Generate all recommended diagrams for project
     */
    public Map<DiagramType, DiagramResult> generateRecommendedDiagrams(ProjectInfo projectInfo,
                                                                       DocGenConfig config) throws DocGenException {

        List<DiagramType> recommendedTypes = DiagramType.getRecommendedForProject(projectInfo);
        Set<DiagramType> enabledTypes = filterEnabledDiagrams(recommendedTypes, config);

        logger.info("Generating {} recommended diagrams: {}",
                enabledTypes.size(),
                enabledTypes.stream().map(DiagramType::getDisplayName).collect(Collectors.joining(", ")));

        return generateDiagrams(projectInfo, enabledTypes, config);
    }

    /**
     * Generate class diagram with intelligent splitting
     */
    public List<DiagramResult> generateClassDiagrams(ProjectInfo projectInfo, DocGenConfig config)
            throws DocGenException {

        List<ClassInfo> allClasses = projectInfo.getAllClasses();

        if (allClasses.isEmpty()) {
            return Collections.emptyList();
        }

        // Group classes for diagram splitting
        List<List<ClassInfo>> classGroups = splitClassesForDiagrams(allClasses, config);

        List<DiagramResult> results = new ArrayList<>();

        for (int i = 0; i < classGroups.size(); i++) {
            List<ClassInfo> classGroup = classGroups.get(i);
            String suffix = classGroups.size() > 1 ? "_part" + (i + 1) : "";

            try {
                String plantUMLSource = generateClassDiagramSource(classGroup, projectInfo, config, suffix);
                List<String> filePaths = generateDiagramFiles(plantUMLSource, DiagramType.CLASS,
                        projectInfo.getProjectName() + suffix, config);

                results.add(new DiagramResult(
                        DiagramType.CLASS, plantUMLSource, filePaths, 0, true, null
                ));

            } catch (Exception e) {
                logger.error("Failed to generate class diagram part {}: {}", i + 1, e.getMessage());
            }
        }

        return results;
    }

    // === PRIVATE IMPLEMENTATION METHODS ===

    /**
     * Generate PlantUML source for specific diagram type
     */
    private String generatePlantUMLSource(ProjectInfo projectInfo, DiagramType diagramType,
                                          DocGenConfig config) throws DocGenException {

        return switch (diagramType) {
            case CLASS -> generateClassDiagramSource(projectInfo.getAllClasses(), projectInfo, config, "");
            case COMPONENT -> generateComponentDiagramSource(projectInfo, config);
            case SEQUENCE -> generateSequenceDiagramSource(projectInfo, config);
            case DATABASE -> generateDatabaseDiagramSource(projectInfo, config);
            case PACKAGE -> generatePackageDiagramSource(projectInfo, config);
            case ARCHITECTURE -> generateArchitectureDiagramSource(projectInfo, config);
            case DEPLOYMENT -> generateDeploymentDiagramSource(projectInfo, config);
            case ACTIVITY -> generateActivityDiagramSource(projectInfo, config);
            case STATE -> generateStateDiagramSource(projectInfo, config);
            case USE_CASE -> generateUseCaseDiagramSource(projectInfo, config);
        };
    }

    /**
     * Generate class diagram PlantUML source
     */
    private String generateClassDiagramSource(List<ClassInfo> classes, ProjectInfo projectInfo,
                                              DocGenConfig config, String suffix) throws DocGenException {

        if (classes.isEmpty()) {
            return null;
        }

        StringBuilder plantUML = new StringBuilder();

        // Header and styling
        plantUML.append("@startuml\n");
        plantUML.append(CLASS_DIAGRAM_STYLE);
        plantUML.append("\ntitle Class Diagram");
        if (!suffix.isEmpty()) {
            plantUML.append(suffix.replace("_", " "));
        }
        plantUML.append(" - ").append(projectInfo.getProjectName()).append("\n\n");

        // Group classes by package if enabled
        if (config.isDiagramGroupByPackage()) {
            generateClassDiagramWithPackages(plantUML, classes, config);
        } else {
            generateClassDiagramFlat(plantUML, classes, config);
        }

        // Add relationships
        generateClassRelationships(plantUML, classes, config);

        // Footer
        plantUML.append("\n@enduml");

        return plantUML.toString();
    }

    /**
     * Generate component diagram PlantUML source
     */
    private String generateComponentDiagramSource(ProjectInfo projectInfo, DocGenConfig config)
            throws DocGenException {

        StringBuilder plantUML = new StringBuilder();

        // Header
        plantUML.append("@startuml\n");
        plantUML.append(COMPONENT_DIAGRAM_STYLE);
        plantUML.append("\ntitle Component Diagram - ").append(projectInfo.getProjectName()).append("\n\n");

        // Spring Boot components
        if (projectInfo.isSpringBootProject()) {
            // Controllers
            if (!projectInfo.getControllers().isEmpty()) {
                plantUML.append("package \"Controllers\" {\n");
                for (ClassInfo controller : projectInfo.getControllers()) {
                    plantUML.append("  [").append(controller.getName()).append("] <<Controller>>\n");
                }
                plantUML.append("}\n\n");
            }

            // Services
            if (!projectInfo.getServices().isEmpty()) {
                plantUML.append("package \"Services\" {\n");
                for (ClassInfo service : projectInfo.getServices()) {
                    plantUML.append("  [").append(service.getName()).append("] <<Service>>\n");
                }
                plantUML.append("}\n\n");
            }

            // Repositories
            if (!projectInfo.getRepositories().isEmpty()) {
                plantUML.append("package \"Repositories\" {\n");
                for (ClassInfo repository : projectInfo.getRepositories()) {
                    plantUML.append("  [").append(repository.getName()).append("] <<Repository>>\n");
                }
                plantUML.append("}\n\n");
            }

            // Add basic relationships
            generateComponentRelationships(plantUML, projectInfo);
        }

        plantUML.append("\n@enduml");
        return plantUML.toString();
    }

    /**
     * Generate sequence diagram for REST endpoints
     */
    private String generateSequenceDiagramSource(ProjectInfo projectInfo, DocGenConfig config)
            throws DocGenException {

        List<EndpointInfo> endpoints = projectInfo.getEndpoints();
        if (endpoints.isEmpty()) {
            return null;
        }

        StringBuilder plantUML = new StringBuilder();

        // Header
        plantUML.append("@startuml\n");
        plantUML.append(SEQUENCE_DIAGRAM_STYLE);
        plantUML.append("\ntitle API Sequence Diagram - ").append(projectInfo.getProjectName()).append("\n\n");

        // Participants
        plantUML.append("participant \"Client\" as C\n");
        plantUML.append("participant \"Controller\" as CTRL\n");
        plantUML.append("participant \"Service\" as SVC\n");
        plantUML.append("participant \"Repository\" as REPO\n");
        plantUML.append("participant \"Database\" as DB\n\n");

        // Generate sequence for each endpoint (limit to avoid overcrowding)
        List<EndpointInfo> limitedEndpoints = endpoints.stream()
                .limit(MAX_ENTITIES_PER_DIAGRAM.get(DiagramType.SEQUENCE))
                .collect(Collectors.toList());

        for (EndpointInfo endpoint : limitedEndpoints) {
            generateEndpointSequence(plantUML, endpoint, config);
            plantUML.append("\n");
        }

        plantUML.append("\n@enduml");
        return plantUML.toString();
    }

    /**
     * Generate database diagram from JPA entities
     */
    private String generateDatabaseDiagramSource(ProjectInfo projectInfo, DocGenConfig config)
            throws DocGenException {

        List<ClassInfo> entities = projectInfo.getEntities();
        if (entities.isEmpty()) {
            return null;
        }

        StringBuilder plantUML = new StringBuilder();

        // Header
        plantUML.append("@startuml\n");
        plantUML.append(DATABASE_DIAGRAM_STYLE);
        plantUML.append("\ntitle Database Schema - ").append(projectInfo.getProjectName()).append("\n\n");

        // Generate entities
        for (ClassInfo entity : entities) {
            generateEntityDefinition(plantUML, entity, config);
        }

        // Generate relationships
        generateEntityRelationships(plantUML, entities, config);

        plantUML.append("\n@enduml");
        return plantUML.toString();
    }

    /**
     * Generate package dependency diagram
     */
    private String generatePackageDiagramSource(ProjectInfo projectInfo, DocGenConfig config)
            throws DocGenException {

        Set<String> packages = projectInfo.getPackages();
        if (packages.size() < 2) {
            return null;
        }

        StringBuilder plantUML = new StringBuilder();

        // Header
        plantUML.append("@startuml\n");
        plantUML.append("!theme plain\n");
        plantUML.append("title Package Dependencies - ").append(projectInfo.getProjectName()).append("\n\n");

        // Generate packages
        for (String packageName : packages) {
            plantUML.append("package \"").append(packageName).append("\" {\n");

            // Add classes in package (limited)
            List<ClassInfo> classesInPackage = projectInfo.getAllClasses().stream()
                    .filter(c -> packageName.equals(c.getPackageName()))
                    .limit(5)
                    .collect(Collectors.toList());

            for (ClassInfo classInfo : classesInPackage) {
                plantUML.append("  class ").append(classInfo.getName()).append("\n");
            }

            plantUML.append("}\n\n");
        }

        // Add dependencies (simplified)
        generatePackageDependencies(plantUML, packages, projectInfo);

        plantUML.append("\n@enduml");
        return plantUML.toString();
    }

    /**
     * Generate architecture overview diagram
     */
    private String generateArchitectureDiagramSource(ProjectInfo projectInfo, DocGenConfig config)
            throws DocGenException {

        if (!projectInfo.isSpringBootProject()) {
            return null;
        }

        StringBuilder plantUML = new StringBuilder();

        // Header
        plantUML.append("@startuml\n");
        plantUML.append("!include <C4/C4_Container>\n");
        plantUML.append("title System Architecture - ").append(projectInfo.getProjectName()).append("\n\n");

        // System boundary
        plantUML.append("System_Boundary(app, \"").append(projectInfo.getProjectName()).append("\") {\n");

        // Web layer
        if (!projectInfo.getControllers().isEmpty()) {
            plantUML.append("  Container(web, \"Web Layer\", \"Spring MVC\", \"REST Controllers\")\n");
        }

        // Service layer
        if (!projectInfo.getServices().isEmpty()) {
            plantUML.append("  Container(service, \"Service Layer\", \"Spring Services\", \"Business Logic\")\n");
        }

        // Data layer
        if (!projectInfo.getRepositories().isEmpty()) {
            plantUML.append("  Container(data, \"Data Layer\", \"Spring Data\", \"Data Access\")\n");
        }

        plantUML.append("}\n\n");

        // External systems
        plantUML.append("ContainerDb(db, \"Database\", \"Database\", \"Data Storage\")\n\n");

        // Relationships
        if (!projectInfo.getControllers().isEmpty() && !projectInfo.getServices().isEmpty()) {
            plantUML.append("Rel(web, service, \"Uses\")\n");
        }
        if (!projectInfo.getServices().isEmpty() && !projectInfo.getRepositories().isEmpty()) {
            plantUML.append("Rel(service, data, \"Uses\")\n");
        }
        if (!projectInfo.getRepositories().isEmpty()) {
            plantUML.append("Rel(data, db, \"Reads from/Writes to\")\n");
        }

        plantUML.append("\n@enduml");
        return plantUML.toString();
    }

    /**
     * Generate deployment diagram template
     */
    private String generateDeploymentDiagramSource(ProjectInfo projectInfo, DocGenConfig config)
            throws DocGenException {

        StringBuilder plantUML = new StringBuilder();

        // Header
        plantUML.append("@startuml\n");
        plantUML.append("!theme plain\n");
        plantUML.append("title Deployment Diagram - ").append(projectInfo.getProjectName()).append("\n\n");

        // Deployment nodes
        plantUML.append("node \"Web Server\" {\n");
        plantUML.append("  artifact \"").append(projectInfo.getProjectName()).append(".jar\" as app\n");
        plantUML.append("}\n\n");

        plantUML.append("database \"Database Server\" {\n");
        plantUML.append("  storage \"Database\" as db\n");
        plantUML.append("}\n\n");

        plantUML.append("cloud \"External Services\" {\n");
        plantUML.append("  interface \"REST APIs\" as apis\n");
        plantUML.append("}\n\n");

        // Connections
        plantUML.append("app --> db : JDBC\n");
        plantUML.append("app --> apis : HTTP/HTTPS\n");

        plantUML.append("\n@enduml");
        return plantUML.toString();
    }

    /**
     * Generate activity diagram template
     */
    private String generateActivityDiagramSource(ProjectInfo projectInfo, DocGenConfig config)
            throws DocGenException {

        StringBuilder plantUML = new StringBuilder();

        // Header
        plantUML.append("@startuml\n");
        plantUML.append("!theme plain\n");
        plantUML.append("title Business Process Flow - ").append(projectInfo.getProjectName()).append("\n\n");

        // Basic activity flow
        plantUML.append("start\n");
        plantUML.append(":Receive Request;\n");
        plantUML.append(":Validate Input;\n");
        plantUML.append("if (Valid?) then (yes)\n");
        plantUML.append("  :Process Business Logic;\n");
        plantUML.append("  :Return Success Response;\n");
        plantUML.append("else (no)\n");
        plantUML.append("  :Return Error Response;\n");
        plantUML.append("endif\n");
        plantUML.append("stop\n");

        plantUML.append("\n@enduml");
        return plantUML.toString();
    }

    /**
     * Generate state diagram for entities
     */
    private String generateStateDiagramSource(ProjectInfo projectInfo, DocGenConfig config)
            throws DocGenException {

        StringBuilder plantUML = new StringBuilder();

        // Header
        plantUML.append("@startuml\n");
        plantUML.append("!theme plain\n");
        plantUML.append("title Entity State Diagram - ").append(projectInfo.getProjectName()).append("\n\n");

        // Generic state diagram
        plantUML.append("[*] --> Created\n");
        plantUML.append("Created --> Active : activate\n");
        plantUML.append("Active --> Inactive : deactivate\n");
        plantUML.append("Active --> Updated : update\n");
        plantUML.append("Updated --> Active\n");
        plantUML.append("Inactive --> Active : reactivate\n");
        plantUML.append("Active --> Deleted : delete\n");
        plantUML.append("Deleted --> [*]\n");

        plantUML.append("\n@enduml");
        return plantUML.toString();
    }

    /**
     * Generate use case diagram
     */
    private String generateUseCaseDiagramSource(ProjectInfo projectInfo, DocGenConfig config)
            throws DocGenException {

        List<EndpointInfo> endpoints = projectInfo.getEndpoints();
        if (endpoints.isEmpty()) {
            return null;
        }

        StringBuilder plantUML = new StringBuilder();

        // Header
        plantUML.append("@startuml\n");
        plantUML.append("!theme plain\n");
        plantUML.append("title Use Cases - ").append(projectInfo.getProjectName()).append("\n\n");

        // Actors
        plantUML.append("actor User\n");
        plantUML.append("actor Admin\n\n");

        // System boundary
        plantUML.append("rectangle \"").append(projectInfo.getProjectName()).append("\" {\n");

        // Generate use cases from endpoints
        Set<String> useCases = new HashSet<>();
        for (EndpointInfo endpoint : endpoints.stream().limit(10).collect(Collectors.toList())) {
            String useCase = generateUseCaseFromEndpoint(endpoint);
            useCases.add(useCase);
            plantUML.append("  usecase \"").append(useCase).append("\"\n");
        }

        plantUML.append("}\n\n");

        // Relationships
        for (String useCase : useCases) {
            plantUML.append("User --> \"").append(useCase).append("\"\n");
        }

        plantUML.append("\n@enduml");
        return plantUML.toString();
    }

    // === DIAGRAM GENERATION HELPERS ===

    /**
     * Generate class diagram with package grouping
     */
    private void generateClassDiagramWithPackages(StringBuilder plantUML, List<ClassInfo> classes, DocGenConfig config) {
        Map<String, List<ClassInfo>> classesByPackage = classes.stream()
                .collect(Collectors.groupingBy(ClassInfo::getPackageName));

        for (Map.Entry<String, List<ClassInfo>> entry : classesByPackage.entrySet()) {
            String packageName = entry.getKey();
            List<ClassInfo> packageClasses = entry.getValue();

            if (!packageName.isEmpty()) {
                plantUML.append("package \"").append(packageName).append("\" {\n");
            }

            for (ClassInfo classInfo : packageClasses) {
                generateClassDefinition(plantUML, classInfo, config, packageName.isEmpty() ? "" : "  ");
            }

            if (!packageName.isEmpty()) {
                plantUML.append("}\n\n");
            }
        }
    }

    /**
     * Generate class diagram without package grouping
     */
    private void generateClassDiagramFlat(StringBuilder plantUML, List<ClassInfo> classes, DocGenConfig config) {
        for (ClassInfo classInfo : classes) {
            generateClassDefinition(plantUML, classInfo, config, "");
        }
    }

    /**
     * Generate class definition
     */
    private void generateClassDefinition(StringBuilder plantUML, ClassInfo classInfo, DocGenConfig config, String indent) {
        // Class declaration with stereotype
        String stereotype = determineClassStereotype(classInfo);
        String classType = determineClassType(classInfo);

        plantUML.append(indent).append(classType).append(" ")
                .append(classInfo.getName());

        if (!stereotype.isEmpty()) {
            plantUML.append(" <<").append(stereotype).append(">>");
        }

        plantUML.append(" {\n");

        // Fields (if not hiding details)
        if (config.isDiagramShowFields()) {
            for (FieldInfo field : classInfo.getFields()) {
                if (shouldShowField(field, config)) {
                    generateFieldDefinition(plantUML, field, indent + "  ");
                }
            }

            if (!classInfo.getFields().isEmpty() && !classInfo.getMethods().isEmpty()) {
                plantUML.append(indent).append("  --\n");
            }
        }

        // Methods (if not hiding details)
        if (config.isDiagramShowMethods()) {
            for (MethodInfo method : classInfo.getMethods()) {
                if (shouldShowMethod(method, config)) {
                    generateMethodDefinition(plantUML, method, indent + "  ");
                }
            }
        }

        plantUML.append(indent).append("}\n\n");
    }

    /**
     * Generate class relationships
     */
    private void generateClassRelationships(StringBuilder plantUML, List<ClassInfo> classes, DocGenConfig config) {
        for (ClassInfo classInfo : classes) {
            // Inheritance
            if (classInfo.getSuperClass() != null && !classInfo.getSuperClass().equals("Object")) {
                String superClassName = extractSimpleClassName(classInfo.getSuperClass());
                if (containsClass(classes, superClassName)) {
                    plantUML.append(superClassName).append(" <|-- ").append(classInfo.getName()).append("\n");
                }
            }

            // Interface implementation
            for (String interfaceName : classInfo.getInterfaces()) {
                String simpleInterfaceName = extractSimpleClassName(interfaceName);
                if (containsClass(classes, simpleInterfaceName)) {
                    plantUML.append(simpleInterfaceName).append(" <|.. ").append(classInfo.getName()).append("\n");
                }
            }

            // Composition/Aggregation (simplified based on field types)
            if (config.isDiagramShowRelationships()) {
                generateFieldRelationships(plantUML, classInfo, classes);
            }
        }
    }

    /**
     * Generate component relationships
     */
    private void generateComponentRelationships(StringBuilder plantUML, ProjectInfo projectInfo) {
        // Controllers use Services
        for (ClassInfo controller : projectInfo.getControllers()) {
            for (ClassInfo service : projectInfo.getServices()) {
                if (hasRelationship(controller, service)) {
                    plantUML.append("[").append(controller.getName()).append("] --> [")
                            .append(service.getName()).append("]\n");
                }
            }
        }

        // Services use Repositories
        for (ClassInfo service : projectInfo.getServices()) {
            for (ClassInfo repository : projectInfo.getRepositories()) {
                if (hasRelationship(service, repository)) {
                    plantUML.append("[").append(service.getName()).append("] --> [")
                            .append(repository.getName()).append("]\n");
                }
            }
        }
    }

    /**
     * Generate endpoint sequence
     */
    private void generateEndpointSequence(StringBuilder plantUML, EndpointInfo endpoint, DocGenConfig config) {
        String httpMethod = endpoint.getHttpMethod();
        String path = endpoint.getPath();
        String methodName = endpoint.getMethodName();

        plantUML.append("== ").append(httpMethod).append(" ").append(path).append(" ==\n");
        plantUML.append("C -> CTRL : ").append(httpMethod).append(" ").append(path).append("\n");
        plantUML.append("activate CTRL\n");
        plantUML.append("CTRL -> SVC : ").append(methodName).append("()\n");
        plantUML.append("activate SVC\n");
        plantUML.append("SVC -> REPO : findBy...()\n");
        plantUML.append("activate REPO\n");
        plantUML.append("REPO -> DB : SELECT/INSERT/UPDATE/DELETE\n");
        plantUML.append("DB --> REPO : result\n");
        plantUML.append("deactivate REPO\n");
        plantUML.append("REPO --> SVC : entity\n");
        plantUML.append("deactivate SVC\n");
        plantUML.append("SVC --> CTRL : response\n");
        plantUML.append("deactivate CTRL\n");
        plantUML.append("CTRL --> C : HTTP Response\n");
    }

    /**
     * Generate entity definition
     */
    private void generateEntityDefinition(StringBuilder plantUML, ClassInfo entity, DocGenConfig config) {
        plantUML.append("entity \"").append(entity.getName()).append("\" {\n");

        for (FieldInfo field : entity.getFields()) {
            if (isEntityField(field)) {
                String fieldDef = generateEntityFieldDefinition(field);
                plantUML.append("  ").append(fieldDef).append("\n");
            }
        }

        plantUML.append("}\n\n");
    }

    /**
     * Generate entity relationships
     */
    private void generateEntityRelationships(StringBuilder plantUML, List<ClassInfo> entities, DocGenConfig config) {
        for (ClassInfo entity : entities) {
            for (FieldInfo field : entity.getFields()) {
                String relationshipType = getRelationshipType(field);
                if (relationshipType != null) {
                    String targetEntity = extractEntityType(field.getType());
                    if (containsEntity(entities, targetEntity)) {
                        String relationshipSymbol = getRelationshipSymbol(relationshipType);
                        plantUML.append(entity.getName()).append(" ")
                                .append(relationshipSymbol).append(" ")
                                .append(targetEntity).append("\n");
                    }
                }
            }
        }
    }

    /**
     * Generate package dependencies
     */
    private void generatePackageDependencies(StringBuilder plantUML, Set<String> packages, ProjectInfo projectInfo) {
        // Simplified dependency detection based on imports
        for (String packageName : packages) {
            List<ClassInfo> classesInPackage = projectInfo.getAllClasses().stream()
                    .filter(c -> packageName.equals(c.getPackageName()))
                    .collect(Collectors.toList());

            Set<String> referencedPackages = new HashSet<>();
            for (ClassInfo classInfo : classesInPackage) {
                for (String importName : classInfo.getImports()) {
                    String importPackage = extractPackageFromImport(importName);
                    if (packages.contains(importPackage) && !importPackage.equals(packageName)) {
                        referencedPackages.add(importPackage);
                    }
                }
            }

            for (String referencedPackage : referencedPackages) {
                plantUML.append("\"").append(packageName).append("\" --> \"")
                        .append(referencedPackage).append("\"\n");
            }
        }
    }

    // === DIAGRAM FILE GENERATION ===

    /**
     * Generate diagram files in multiple formats
     */
    private List<String> generateDiagramFiles(String plantUMLSource, DiagramType diagramType,
                                              String baseName, DocGenConfig config) throws DocGenException {

        List<String> filePaths = new ArrayList<>();

        // Get output directory
        Path outputDir = getOutputDirectory(config, diagramType);
        FileUtils.createDirectories(outputDir);

        // Get requested formats
        List<String> formats = diagramType.getRecommendedFormats();
        if (config.getDiagramFormats() != null && !config.getDiagramFormats().isEmpty()) {
            formats = config.getDiagramFormats();
        }

        // Generate PlantUML source file
        String sourceFileName = diagramType.getFileNamePrefix() + baseName + ".puml";
        Path sourceFile = outputDir.resolve(sourceFileName);

        try {
            Files.writeString(sourceFile, plantUMLSource);
            filePaths.add(sourceFile.toString());
        } catch (IOException e) {
            throw new DocGenException("Failed to write PlantUML source file", e);
        }

        // Generate image files
        for (String format : formats) {
            try {
                String imageFileName = diagramType.getFileNamePrefix() + baseName + "." + format;
                Path imageFile = outputDir.resolve(imageFileName);

                generateImageFile(plantUMLSource, imageFile, format);
                filePaths.add(imageFile.toString());

            } catch (Exception e) {
                logger.warn("Failed to generate {} format for {}: {}", format, diagramType.getDisplayName(), e.getMessage());
                // Continue with other formats
            }
        }

        return filePaths;
    }

    /**
     * Generate image file using PlantUML
     */
    private void generateImageFile(String plantUMLSource, Path outputFile, String format) throws DocGenException {
        try {
            SourceStringReader reader = new SourceStringReader(plantUMLSource);
            FileFormat fileFormat = getPlantUMLFileFormat(format);

            try (OutputStream os = Files.newOutputStream(outputFile)) {
                reader.outputImage(os, new FileFormatOption(fileFormat));
            }

        } catch (IOException e) {
            throw new DocGenException("Failed to generate diagram image: " + outputFile, e);
        }
    }

    // === UTILITY METHODS ===

    private DiagramResult createEmptyResult(DiagramType diagramType) {
        return new DiagramResult(
                diagramType, null, Collections.emptyList(), 0, false,
                "No suitable content for diagram type"
        );
    }

    private Set<DiagramType> filterEnabledDiagrams(List<DiagramType> recommendedTypes, DocGenConfig config) {
        return recommendedTypes.stream()
                .filter(type -> isDiagramTypeEnabled(type, config))
                .collect(Collectors.toSet());
    }

    private boolean isDiagramTypeEnabled(DiagramType diagramType, DocGenConfig config) {
        return switch (diagramType) {
            case CLASS -> config.isEnableClassDiagrams();
            case COMPONENT -> config.isEnableComponentDiagrams();
            case SEQUENCE -> config.isEnableSequenceDiagrams();
            case DATABASE -> config.isEnableDatabaseDiagrams();
            case PACKAGE -> config.isEnablePackageDiagrams();
            case ARCHITECTURE -> config.isEnableArchitectureDiagrams();
            default -> false;
        };
    }

    private List<List<ClassInfo>> splitClassesForDiagrams(List<ClassInfo> allClasses, DocGenConfig config) {
        int maxClassesPerDiagram = config.getMaxClassesPerDiagram() > 0 ?
                config.getMaxClassesPerDiagram() : MAX_ENTITIES_PER_DIAGRAM.get(DiagramType.CLASS);

        if (allClasses.size() <= maxClassesPerDiagram) {
            return List.of(allClasses);
        }

        List<List<ClassInfo>> groups = new ArrayList<>();

        // Group by package first, then split if needed
        Map<String, List<ClassInfo>> classesByPackage = allClasses.stream()
                .collect(Collectors.groupingBy(ClassInfo::getPackageName));

        for (List<ClassInfo> packageClasses : classesByPackage.values()) {
            if (packageClasses.size() <= maxClassesPerDiagram) {
                groups.add(packageClasses);
            } else {
                // Split large packages
                for (int i = 0; i < packageClasses.size(); i += maxClassesPerDiagram) {
                    int end = Math.min(i + maxClassesPerDiagram, packageClasses.size());
                    groups.add(packageClasses.subList(i, end));
                }
            }
        }

        return groups;
    }

    private String determineClassStereotype(ClassInfo classInfo) {
        if (classInfo.isController()) return "Controller";
        if (classInfo.isService()) return "Service";
        if (classInfo.isRepository()) return "Repository";
        if (classInfo.isEntity()) return "Entity";
        if (classInfo.isConfiguration()) return "Configuration";
        if (classInfo.isInterface()) return "Interface";
        if (classInfo.isEnum()) return "Enum";
        if (classInfo.isRecord()) return "Record";
        return "";
    }

    private String determineClassType(ClassInfo classInfo) {
        if (classInfo.isInterface()) return "interface";
        if (classInfo.isEnum()) return "enum";
        if (classInfo.isRecord()) return "class";  // PlantUML doesn't have record type
        if (classInfo.isAbstract()) return "abstract class";
        return "class";
    }

    private boolean shouldShowField(FieldInfo field, DocGenConfig config) {
        if (!config.isIncludePrivate() && field.isPrivate()) {
            return false;
        }
        return !field.isStatic() || config.isDiagramShowStaticMembers();
    }

    private boolean shouldShowMethod(MethodInfo method, DocGenConfig config) {
        if (!config.isIncludePrivate() && method.isPrivate()) {
            return false;
        }
        if ((method.isGetter() || method.isSetter()) && !config.isDiagramShowAccessors()) {
            return false;
        }
        return !method.isStatic() || config.isDiagramShowStaticMembers();
    }

    private void generateFieldDefinition(StringBuilder plantUML, FieldInfo field, String indent) {
        plantUML.append(indent);

        // Visibility
        if (field.isPrivate()) plantUML.append("-");
        else if (field.isProtected()) plantUML.append("#");
        else if (field.isPublic()) plantUML.append("+");
        else plantUML.append("~");

        // Static/Final modifiers
        if (field.isStatic()) plantUML.append("{static} ");
        if (field.isFinal()) plantUML.append("{readonly} ");

        // Field name and type
        plantUML.append(field.getName()).append(" : ").append(field.getType());

        plantUML.append("\n");
    }

    private void generateMethodDefinition(StringBuilder plantUML, MethodInfo method, String indent) {
        plantUML.append(indent);

        // Visibility
        if (method.isPrivate()) plantUML.append("-");
        else if (method.isProtected()) plantUML.append("#");
        else if (method.isPublic()) plantUML.append("+");
        else plantUML.append("~");

        // Static/Abstract modifiers
        if (method.isStatic()) plantUML.append("{static} ");
        if (method.isAbstract()) plantUML.append("{abstract} ");

        // Method signature
        plantUML.append(method.getName()).append("(");

        // Parameters (simplified)
        String params = method.getParameters().stream()
                .map(p -> p.getName() + ": " + p.getType())
                .collect(Collectors.joining(", "));
        plantUML.append(params);

        plantUML.append(") : ").append(method.getReturnType());

        plantUML.append("\n");
    }

    private void generateFieldRelationships(StringBuilder plantUML, ClassInfo classInfo, List<ClassInfo> allClasses) {
        for (FieldInfo field : classInfo.getFields()) {
            String fieldType = extractSimpleClassName(field.getType());

            if (containsClass(allClasses, fieldType) && !fieldType.equals(classInfo.getName())) {
                // Determine relationship type
                if (field.getType().contains("List<") || field.getType().contains("Set<")) {
                    plantUML.append(classInfo.getName()).append(" \"1\" *-- \"*\" ").append(fieldType).append("\n");
                } else {
                    plantUML.append(classInfo.getName()).append(" --> ").append(fieldType).append("\n");
                }
            }
        }
    }

    private String extractSimpleClassName(String fullClassName) {
        if (fullClassName.contains("<")) {
            fullClassName = fullClassName.substring(0, fullClassName.indexOf("<"));
        }

        int lastDot = fullClassName.lastIndexOf(".");
        return lastDot >= 0 ? fullClassName.substring(lastDot + 1) : fullClassName;
    }

    private boolean containsClass(List<ClassInfo> classes, String className) {
        return classes.stream().anyMatch(c -> c.getName().equals(className));
    }

    private boolean containsEntity(List<ClassInfo> entities, String entityName) {
        return entities.stream().anyMatch(e -> e.getName().equals(entityName));
    }

    private boolean hasRelationship(ClassInfo source, ClassInfo target) {
        // Simplified relationship detection based on field types
        return source.getFields().stream()
                .anyMatch(field -> field.getType().contains(target.getName()));
    }

    private boolean isEntityField(FieldInfo field) {
        // Check if field has JPA annotations
        return field.getAnnotations().stream()
                .anyMatch(ann -> Set.of("Id", "Column", "GeneratedValue", "JoinColumn",
                                "OneToMany", "ManyToOne", "OneToOne", "ManyToMany")
                        .contains(ann.getName()));
    }

    private String generateEntityFieldDefinition(FieldInfo field) {
        StringBuilder def = new StringBuilder();

        // Check for ID field
        boolean isPrimaryKey = field.getAnnotations().stream()
                .anyMatch(ann -> "Id".equals(ann.getName()));

        if (isPrimaryKey) {
            def.append("* ");
        }

        def.append(field.getName()).append(" : ").append(field.getType());

        return def.toString();
    }

    private String getRelationshipType(FieldInfo field) {
        return field.getAnnotations().stream()
                .map(AnnotationInfo::getName)
                .filter(name -> Set.of("OneToMany", "ManyToOne", "OneToOne", "ManyToMany").contains(name))
                .findFirst()
                .orElse(null);
    }

    private String extractEntityType(String fieldType) {
        // Extract entity type from generic collections
        if (fieldType.contains("<") && fieldType.contains(">")) {
            int start = fieldType.indexOf("<") + 1;
            int end = fieldType.lastIndexOf(">");
            return fieldType.substring(start, end);
        }
        return fieldType;
    }

    private String getRelationshipSymbol(String relationshipType) {
        return switch (relationshipType) {
            case "OneToOne" -> "||--||";
            case "OneToMany" -> "||--o{";
            case "ManyToOne" -> "}o--||";
            case "ManyToMany" -> "}o--o{";
            default -> "--";
        };
    }

    private String extractPackageFromImport(String importName) {
        int lastDot = importName.lastIndexOf(".");
        return lastDot >= 0 ? importName.substring(0, lastDot) : "";
    }

    private String generateUseCaseFromEndpoint(EndpointInfo endpoint) {
        String path = endpoint.getPath();
        String method = endpoint.getHttpMethod();

        // Convert REST endpoint to use case name
        String useCase = path.replaceAll("/\\{[^}]+\\}", "")
                .replaceAll("/", " ")
                .trim();

        if (useCase.isEmpty()) {
            useCase = method + " Operation";
        }

        return method + " " + useCase;
    }

    private Path getOutputDirectory(DocGenConfig config, DiagramType diagramType) {
        Path baseOutputDir = config.getOutputPath().resolve("diagrams");
        return baseOutputDir.resolve(diagramType.getName());
    }

    private FileFormat getPlantUMLFileFormat(String format) {
        return switch (format.toLowerCase()) {
            case "svg" -> FileFormat.SVG;
            case "png" -> FileFormat.PNG;
            case "pdf" -> FileFormat.PDF;
            case "eps" -> FileFormat.EPS;
            default -> FileFormat.PNG;
        };
    }

    // === RESULT CLASS ===

    public static class DiagramResult {
        private final DiagramType diagramType;
        private final String plantUMLSource;
        private final List<String> filePaths;
        private final long processingTimeMs;
        private final boolean successful;
        private final String errorMessage;

        public DiagramResult(DiagramType diagramType, String plantUMLSource, List<String> filePaths,
                             long processingTimeMs, boolean successful, String errorMessage) {
            this.diagramType = diagramType;
            this.plantUMLSource = plantUMLSource;
            this.filePaths = List.copyOf(filePaths);
            this.processingTimeMs = processingTimeMs;
            this.successful = successful;
            this.errorMessage = errorMessage;
        }

        public DiagramType getDiagramType() { return diagramType; }
        public String getPlantUMLSource() { return plantUMLSource; }
        public List<String> getFilePaths() { return filePaths; }
        public long getProcessingTimeMs() { return processingTimeMs; }
        public boolean isSuccessful() { return successful; }
        public String getErrorMessage() { return errorMessage; }

        public String getFormattedProcessingTime() {
            if (processingTimeMs < 1000) return processingTimeMs + "ms";
            return String.format("%.1fs", processingTimeMs / 1000.0);
        }
    }

    /**
     * Cleanup resources
     */
    public void shutdown() {
        logger.info("Shutting down DiagramGeneratorService...");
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
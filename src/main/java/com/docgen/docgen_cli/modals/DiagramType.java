package com.docgen.docgen_cli.modals;

import java.util.*;

/**
 * Diagram type enumeration for PlantUML diagram generation.
 * Defines all supported diagram types with their characteristics and PlantUML directives.
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public enum DiagramType {

    CLASS("class", "Class Diagram", "uml",
            "Shows classes, interfaces, and their relationships",
            true, true, true, "Detailed class structure and inheritance"),

    COMPONENT("component", "Component Diagram", "uml",
            "Shows components and their dependencies",
            true, false, false, "High-level system architecture"),

    SEQUENCE("sequence", "Sequence Diagram", "uml",
            "Shows interactions between objects over time",
            true, false, false, "API call flows and method interactions"),

    ARCHITECTURE("architecture", "Architecture Diagram", "uml",
            "High-level system architecture overview",
            false, false, false, "Overall system design and layers"),

    DATABASE("database", "Database Diagram", "erd",
            "Entity-relationship diagram from JPA entities",
            true, true, false, "Database schema and relationships"),

    PACKAGE("package", "Package Diagram", "uml",
            "Shows package structure and dependencies",
            true, false, false, "Package organization and dependencies"),

    ACTIVITY("activity", "Activity Diagram", "uml",
            "Shows workflow and business process",
            false, false, false, "Business logic flow and processes"),

    STATE("state", "State Diagram", "uml",
            "Shows state transitions and behavior",
            false, false, false, "Object lifecycle and state changes"),

    USE_CASE("usecase", "Use Case Diagram", "uml",
            "Shows system functionality from user perspective",
            false, false, false, "System features and user interactions"),

    DEPLOYMENT("deployment", "Deployment Diagram", "uml",
            "Shows system deployment and infrastructure",
            false, false, false, "Infrastructure and deployment topology");

    private final String name;
    private final String displayName;
    private final String diagramCategory;
    private final String description;
    private final boolean supportsPackageGrouping;
    private final boolean supportsDetailLevels;
    private final boolean autoGenerable;
    private final String primaryUseCase;

    DiagramType(String name, String displayName, String diagramCategory,
                String description, boolean supportsPackageGrouping,
                boolean supportsDetailLevels, boolean autoGenerable, String primaryUseCase) {
        this.name = name;
        this.displayName = displayName;
        this.diagramCategory = diagramCategory;
        this.description = description;
        this.supportsPackageGrouping = supportsPackageGrouping;
        this.supportsDetailLevels = supportsDetailLevels;
        this.autoGenerable = autoGenerable;
        this.primaryUseCase = primaryUseCase;
    }

    // === GETTERS ===

    public String getName() { return name; }
    public String getDisplayName() { return displayName; }
    public String getDiagramCategory() { return diagramCategory; }
    public String getDescription() { return description; }
    public boolean supportsPackageGrouping() { return supportsPackageGrouping; }
    public boolean supportsDetailLevels() { return supportsDetailLevels; }
    public boolean isAutoGenerable() { return autoGenerable; }
    public String getPrimaryUseCase() { return primaryUseCase; }

    // === CONVENIENCE METHODS ===

    /**
     * Get diagram type by name (case-insensitive)
     */
    public static DiagramType fromName(String name) {
        if (name == null) return null;

        for (DiagramType type : values()) {
            if (type.name.equalsIgnoreCase(name) ||
                    type.displayName.equalsIgnoreCase(name)) {
                return type;
            }
        }

        throw new IllegalArgumentException("Unknown diagram type: " + name);
    }

    /**
     * Get all diagram type names
     */
    public static String[] getNames() {
        return Arrays.stream(values())
                .map(DiagramType::getName)
                .toArray(String[]::new);
    }

    /**
     * Get all display names
     */
    public static String[] getDisplayNames() {
        return Arrays.stream(values())
                .map(DiagramType::getDisplayName)
                .toArray(String[]::new);
    }

    /**
     * Get diagrams that can be auto-generated from code
     */
    public static List<DiagramType> getAutoGenerableDiagrams() {
        return Arrays.stream(values())
                .filter(DiagramType::isAutoGenerable)
                .toList();
    }

    /**
     * Get diagrams by category
     */
    public static List<DiagramType> getByCategory(String category) {
        return Arrays.stream(values())
                .filter(type -> type.diagramCategory.equalsIgnoreCase(category))
                .toList();
    }

    /**
     * Get PlantUML diagram directive
     */
    public String getPlantUMLDirective() {
        return switch (this) {
            case CLASS -> "@startuml";
            case COMPONENT -> "@startuml\n!include <C4/C4_Component>";
            case SEQUENCE -> "@startuml";
            case ARCHITECTURE -> "@startuml\n!include <C4/C4_Context>\n!include <C4/C4_Container>";
            case DATABASE -> "@startuml";
            case PACKAGE -> "@startuml";
            case ACTIVITY -> "@startuml";
            case STATE -> "@startuml";
            case USE_CASE -> "@startuml";
            case DEPLOYMENT -> "@startuml\n!include <C4/C4_Deployment>";
        };
    }

    /**
     * Get PlantUML ending directive
     */
    public String getPlantUMLEnding() {
        return "@enduml";
    }

    /**
     * Get recommended file name prefix
     */
    public String getFileNamePrefix() {
        return switch (this) {
            case CLASS -> "class_";
            case COMPONENT -> "component_";
            case SEQUENCE -> "sequence_";
            case ARCHITECTURE -> "architecture_";
            case DATABASE -> "database_";
            case PACKAGE -> "package_";
            case ACTIVITY -> "activity_";
            case STATE -> "state_";
            case USE_CASE -> "usecase_";
            case DEPLOYMENT -> "deployment_";
        };
    }

    /**
     * Get typical diagram complexity (1-5 scale)
     */
    public int getComplexity() {
        return switch (this) {
            case PACKAGE -> 1;      // Simple package relationships
            case COMPONENT -> 2;    // Component relationships
            case ARCHITECTURE -> 2; // High-level overview
            case USE_CASE -> 2;     // User interactions
            case DATABASE -> 3;     // Entity relationships
            case CLASS -> 3;        // Class details and relationships
            case DEPLOYMENT -> 3;   // Infrastructure layout
            case ACTIVITY -> 4;     // Workflow complexity
            case STATE -> 4;        // State transitions
            case SEQUENCE -> 5;     // Detailed interactions
        };
    }

    /**
     * Get generation priority (lower number = higher priority)
     */
    public int getGenerationPriority() {
        return switch (this) {
            case CLASS -> 1;        // Most important for code documentation
            case COMPONENT -> 2;    // Architecture overview
            case DATABASE -> 3;     // Data model
            case PACKAGE -> 4;      // Code organization
            case SEQUENCE -> 5;     // API interactions
            case ARCHITECTURE -> 6; // System design
            case DEPLOYMENT -> 7;   // Infrastructure
            case ACTIVITY -> 8;     // Business processes
            case STATE -> 9;        // Object behavior
            case USE_CASE -> 10;    // User requirements
        };
    }

    /**
     * Check if diagram is suitable for project type
     */
    public boolean isSuitableForProject(ProjectInfo projectInfo) {
        return switch (this) {
            case CLASS -> true; // Always suitable
            case COMPONENT -> projectInfo.getTotalClassCount() > 10; // For larger projects
            case SEQUENCE -> projectInfo.hasRestEndpoints(); // For API projects
            case ARCHITECTURE -> projectInfo.isSpringBootProject(); // For Spring Boot
            case DATABASE -> projectInfo.hasJpaEntities(); // For JPA projects
            case PACKAGE -> projectInfo.getPackages().size() > 3; // For multi-package projects
            case ACTIVITY -> projectInfo.isSpringBootProject(); // For business logic
            case STATE -> projectInfo.hasJpaEntities(); // For entity lifecycle
            case USE_CASE -> projectInfo.hasRestEndpoints(); // For user-facing features
            case DEPLOYMENT -> projectInfo.isSpringBootProject() && projectInfo.getTotalClassCount() > 20;
        };
    }

    /**
     * Get recommended formats for this diagram type
     */
    public List<String> getRecommendedFormats() {
        return switch (this) {
            case CLASS, DATABASE -> List.of("svg", "png"); // Detailed diagrams
            case COMPONENT, ARCHITECTURE -> List.of("svg", "pdf"); // Professional presentations
            case SEQUENCE -> List.of("png", "svg"); // API documentation
            case PACKAGE -> List.of("svg"); // Simple structure
            case ACTIVITY, STATE -> List.of("png", "svg"); // Process documentation
            case USE_CASE -> List.of("png", "pdf"); // Requirements documentation
            case DEPLOYMENT -> List.of("svg", "pdf"); // Infrastructure documentation
        };
    }

    /**
     * Get maximum recommended entities per diagram
     */
    public int getMaxRecommendedEntities() {
        return switch (this) {
            case CLASS -> 15;       // Classes per diagram
            case COMPONENT -> 8;    // Components per diagram
            case SEQUENCE -> 6;     // Participants per sequence
            case ARCHITECTURE -> 10; // System components
            case DATABASE -> 12;    // Entities per ERD
            case PACKAGE -> 20;     // Packages
            case ACTIVITY -> 10;    // Activities
            case STATE -> 8;        // States
            case USE_CASE -> 12;    // Use cases
            case DEPLOYMENT -> 6;   // Deployment nodes
        };
    }

    /**
     * Get PlantUML styling hints
     */
    public List<String> getStylingHints() {
        return switch (this) {
            case CLASS -> List.of(
                    "skinparam classAttributeIconSize 0",
                    "skinparam backgroundColor white",
                    "skinparam classBorderColor black",
                    "skinparam classBackgroundColor lightblue"
            );
            case COMPONENT -> List.of(
                    "skinparam component {",
                    "  BackgroundColor lightgreen",
                    "  BorderColor black",
                    "}"
            );
            case SEQUENCE -> List.of(
                    "skinparam sequence {",
                    "  ArrowColor black",
                    "  ActorBorderColor black",
                    "  LifeLineBorderColor blue",
                    "}"
            );
            case DATABASE -> List.of(
                    "skinparam entity {",
                    "  BackgroundColor wheat",
                    "  BorderColor black",
                    "}"
            );
            default -> List.of(
                    "skinparam backgroundColor white",
                    "skinparam defaultFontSize 10"
            );
        };
    }

    /**
     * Get diagram-specific PlantUML configuration
     */
    public PlantUMLConfig getPlantUMLConfig() {
        return new PlantUMLConfig(
                getPlantUMLDirective(),
                getPlantUMLEnding(),
                getStylingHints(),
                getRecommendedFormats(),
                getMaxRecommendedEntities(),
                supportsPackageGrouping,
                supportsDetailLevels
        );
    }

    /**
     * Get generation strategy for this diagram type
     */
    public GenerationStrategy getGenerationStrategy() {
        return switch (this) {
            case CLASS -> GenerationStrategy.CODE_BASED;
            case COMPONENT -> GenerationStrategy.PACKAGE_BASED;
            case SEQUENCE -> GenerationStrategy.ENDPOINT_BASED;
            case ARCHITECTURE -> GenerationStrategy.LAYER_BASED;
            case DATABASE -> GenerationStrategy.ENTITY_BASED;
            case PACKAGE -> GenerationStrategy.PACKAGE_BASED;
            case ACTIVITY -> GenerationStrategy.MANUAL_TEMPLATE;
            case STATE -> GenerationStrategy.ENTITY_BASED;
            case USE_CASE -> GenerationStrategy.ENDPOINT_BASED;
            case DEPLOYMENT -> GenerationStrategy.MANUAL_TEMPLATE;
        };
    }

    /**
     * Get related diagram types (often generated together)
     */
    public List<DiagramType> getRelatedDiagrams() {
        return switch (this) {
            case CLASS -> List.of(COMPONENT, DATABASE);
            case COMPONENT -> List.of(CLASS, ARCHITECTURE);
            case SEQUENCE -> List.of(CLASS, COMPONENT);
            case ARCHITECTURE -> List.of(COMPONENT, DEPLOYMENT);
            case DATABASE -> List.of(CLASS, STATE);
            case PACKAGE -> List.of(COMPONENT, CLASS);
            case ACTIVITY -> List.of(STATE, SEQUENCE);
            case STATE -> List.of(CLASS, DATABASE);
            case USE_CASE -> List.of(SEQUENCE, ACTIVITY);
            case DEPLOYMENT -> List.of(ARCHITECTURE, COMPONENT);
        };
    }

    // === NESTED CLASSES ===

    /**
     * PlantUML configuration for diagram generation
     */
    public static class PlantUMLConfig {
        private final String startDirective;
        private final String endDirective;
        private final List<String> stylingHints;
        private final List<String> recommendedFormats;
        private final int maxEntities;
        private final boolean supportsGrouping;
        private final boolean supportsDetailLevels;

        public PlantUMLConfig(String startDirective, String endDirective,
                              List<String> stylingHints, List<String> recommendedFormats,
                              int maxEntities, boolean supportsGrouping,
                              boolean supportsDetailLevels) {
            this.startDirective = startDirective;
            this.endDirective = endDirective;
            this.stylingHints = List.copyOf(stylingHints);
            this.recommendedFormats = List.copyOf(recommendedFormats);
            this.maxEntities = maxEntities;
            this.supportsGrouping = supportsGrouping;
            this.supportsDetailLevels = supportsDetailLevels;
        }

        public String getStartDirective() { return startDirective; }
        public String getEndDirective() { return endDirective; }
        public List<String> getStylingHints() { return stylingHints; }
        public List<String> getRecommendedFormats() { return recommendedFormats; }
        public int getMaxEntities() { return maxEntities; }
        public boolean supportsGrouping() { return supportsGrouping; }
        public boolean supportsDetailLevels() { return supportsDetailLevels; }

        public String generateHeader() {
            StringBuilder header = new StringBuilder(startDirective).append("\n");
            stylingHints.forEach(hint -> header.append(hint).append("\n"));
            return header.toString();
        }

        public String generateFooter() {
            return endDirective;
        }
    }

    /**
     * Generation strategy enumeration
     */
    public enum GenerationStrategy {
        CODE_BASED("Generated from code analysis"),
        PACKAGE_BASED("Generated from package structure"),
        ENDPOINT_BASED("Generated from REST endpoints"),
        ENTITY_BASED("Generated from JPA entities"),
        LAYER_BASED("Generated from architectural layers"),
        MANUAL_TEMPLATE("Uses predefined templates");

        private final String description;

        GenerationStrategy(String description) {
            this.description = description;
        }

        public String getDescription() { return description; }
    }

    // === UTILITY METHODS ===

    /**
     * Get recommended diagrams for project
     */
    public static List<DiagramType> getRecommendedForProject(ProjectInfo projectInfo) {
        List<DiagramType> recommended = new ArrayList<>();

        // Always include class diagrams
        recommended.add(CLASS);

        // Add based on project characteristics
        if (projectInfo.getTotalClassCount() > 10) {
            recommended.add(COMPONENT);
        }

        if (projectInfo.hasRestEndpoints()) {
            recommended.add(SEQUENCE);
        }

        if (projectInfo.hasJpaEntities()) {
            recommended.add(DATABASE);
        }

        if (projectInfo.getPackages().size() > 5) {
            recommended.add(PACKAGE);
        }

        if (projectInfo.isSpringBootProject() && projectInfo.getTotalClassCount() > 20) {
            recommended.add(ARCHITECTURE);
        }

        // Sort by generation priority
        recommended.sort(Comparator.comparingInt(DiagramType::getGenerationPriority));

        return recommended;
    }

    /**
     * Get processing order for diagram generation
     */
    public static List<DiagramType> getProcessingOrder(Set<DiagramType> diagramTypes) {
        return diagramTypes.stream()
                .sorted(Comparator.comparingInt(DiagramType::getGenerationPriority))
                .toList();
    }

    /**
     * Validate diagram type combination
     */
    public static boolean isValidCombination(Set<DiagramType> diagramTypes) {
        // Basic validation
        if (diagramTypes.isEmpty()) return false;

        // Check for conflicting or redundant combinations
        // Currently no conflicts defined, but could add rules like:
        // - Don't generate both COMPONENT and ARCHITECTURE for small projects

        return true;
    }

    /**
     * Get estimated generation time (in seconds)
     */
    public int getEstimatedGenerationTime(int entityCount) {
        int baseTime = switch (this) {
            case CLASS -> 2;        // 2 seconds base
            case COMPONENT -> 1;    // 1 second base
            case SEQUENCE -> 3;     // 3 seconds base (more complex)
            case ARCHITECTURE -> 1; // 1 second base
            case DATABASE -> 2;     // 2 seconds base
            case PACKAGE -> 1;      // 1 second base
            case ACTIVITY -> 1;     // 1 second base (template-based)
            case STATE -> 2;        // 2 seconds base
            case USE_CASE -> 1;     // 1 second base
            case DEPLOYMENT -> 1;   // 1 second base (template-based)
        };

        // Add time based on entity count
        int additionalTime = Math.max(0, (entityCount - 5) / 5); // +1 second per 5 entities above 5

        return baseTime + additionalTime;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
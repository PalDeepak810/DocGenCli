package com.docgen.docgen_cli.modals;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Comprehensive project information model containing all analyzed data.
 * Central data structure for Java/Spring Boot project analysis results.
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public class ProjectInfo {

    // Basic project information
    private final String projectName;
    private final String version;
    private final String description;
    private final Path projectPath;
    private final LocalDateTime analyzedAt;

    // Project type and configuration
    private final boolean isSpringBootProject;
    private final String buildTool; // Maven, Gradle
    private final String javaVersion;
    private final String springBootVersion;
    private final Set<String> springModules;

    // Project structure
    private final String basePackage;
    private final Set<String> packages;
    private final int totalClassCount;

    // Spring Boot components
    private final List<ClassInfo> controllers;
    private final List<ClassInfo> services;
    private final List<ClassInfo> repositories;
    private final List<ClassInfo> entities;
    private final List<ClassInfo> configurations;
    private final List<ClassInfo> components;
    private final List<ClassInfo> allClasses;

    // API information
    private final List<EndpointInfo> endpoints;
    private final int totalEndpoints;

    // Quality and metrics
    private final QualityMetrics qualityMetrics;
    private final Map<String, Object> additionalMetrics;

    // Security information
    private final boolean hasSecurityConfiguration;
    private final List<String> securityFeatures;

    // Dependencies and technologies
    private final Set<String> dependencies;
    private final Set<String> technologies;

    // Testing information
    private final boolean hasTestClasses;
    private final int testClassCount;
    private final List<String> testFrameworks;

    // Private constructor - use Builder
    private ProjectInfo(Builder builder) {
        this.projectName = builder.projectName;
        this.version = builder.version;
        this.description = builder.description;
        this.projectPath = builder.projectPath;
        this.analyzedAt = builder.analyzedAt != null ? builder.analyzedAt : LocalDateTime.now();

        this.isSpringBootProject = builder.isSpringBootProject;
        this.buildTool = builder.buildTool;
        this.javaVersion = builder.javaVersion;
        this.springBootVersion = builder.springBootVersion;
        this.springModules = Set.copyOf(builder.springModules);

        this.basePackage = builder.basePackage;
        this.packages = Set.copyOf(builder.packages);
        this.totalClassCount = builder.allClasses.size();

        this.controllers = List.copyOf(builder.controllers);
        this.services = List.copyOf(builder.services);
        this.repositories = List.copyOf(builder.repositories);
        this.entities = List.copyOf(builder.entities);
        this.configurations = List.copyOf(builder.configurations);
        this.components = List.copyOf(builder.components);
        this.allClasses = List.copyOf(builder.allClasses);

        this.endpoints = List.copyOf(builder.endpoints);
        this.totalEndpoints = this.endpoints.size();

        this.qualityMetrics = builder.qualityMetrics;
        this.additionalMetrics = Map.copyOf(builder.additionalMetrics);

        this.hasSecurityConfiguration = builder.hasSecurityConfiguration;
        this.securityFeatures = List.copyOf(builder.securityFeatures);

        this.dependencies = Set.copyOf(builder.dependencies);
        this.technologies = Set.copyOf(builder.technologies);

        this.hasTestClasses = builder.allClasses.stream().anyMatch(ClassInfo::isTestClass);
        this.testClassCount = (int) builder.allClasses.stream().mapToInt(c -> c.isTestClass() ? 1 : 0).sum();
        this.testFrameworks = List.copyOf(builder.testFrameworks);
    }

    // === GETTERS ===

    // Basic information
    public String getProjectName() { return projectName; }
    public String getVersion() { return version; }
    public String getDescription() { return description; }
    public Path getProjectPath() { return projectPath; }
    public LocalDateTime getAnalyzedAt() { return analyzedAt; }

    // Project type
    public boolean isSpringBootProject() { return isSpringBootProject; }
    public String getBuildTool() { return buildTool; }
    public String getJavaVersion() { return javaVersion; }
    public String getSpringBootVersion() { return springBootVersion; }
    public Set<String> getSpringModules() { return springModules; }

    // Structure
    public String getBasePackage() { return basePackage; }
    public Set<String> getPackages() { return packages; }
    public int getTotalClassCount() { return totalClassCount; }

    // Spring components
    public List<ClassInfo> getControllers() { return controllers; }
    public List<ClassInfo> getServices() { return services; }
    public List<ClassInfo> getRepositories() { return repositories; }
    public List<ClassInfo> getEntities() { return entities; }
    public List<ClassInfo> getConfigurations() { return configurations; }
    public List<ClassInfo> getComponents() { return components; }
    public List<ClassInfo> getAllClasses() { return allClasses; }

    // Counts for convenience
    public int getControllerCount() { return controllers.size(); }
    public int getServiceCount() { return services.size(); }
    public int getRepositoryCount() { return repositories.size(); }
    public int getEntityCount() { return entities.size(); }
    public int getConfigurationCount() { return configurations.size(); }
    public int getComponentCount() { return components.size(); }

    // API information
    public List<EndpointInfo> getEndpoints() { return endpoints; }
    public int getTotalEndpoints() { return totalEndpoints; }

    // Quality metrics
    public QualityMetrics getQualityMetrics() { return qualityMetrics; }
    public Map<String, Object> getAdditionalMetrics() { return additionalMetrics; }

    // Security
    public boolean hasSecurityConfiguration() { return hasSecurityConfiguration; }
    public List<String> getSecurityFeatures() { return securityFeatures; }

    // Dependencies
    public Set<String> getDependencies() { return dependencies; }
    public Set<String> getTechnologies() { return technologies; }

    // Testing
    public boolean hasTestClasses() { return hasTestClasses; }
    public int getTestClassCount() { return testClassCount; }
    public List<String> getTestFrameworks() { return testFrameworks; }

    // === CONVENIENCE METHODS ===

    public boolean hasControllers() { return !controllers.isEmpty(); }
    public boolean hasServices() { return !services.isEmpty(); }
    public boolean hasRepositories() { return !repositories.isEmpty(); }
    public boolean hasJpaEntities() { return !entities.isEmpty(); }
    public boolean hasRestEndpoints() { return totalEndpoints > 0; }
    public boolean hasSpringBoot() { return isSpringBootProject; }

    /**
     * Get classes by type
     */
    public List<ClassInfo> getClassesByType(String type) {
        return switch (type.toLowerCase()) {
            case "controller" -> controllers;
            case "service" -> services;
            case "repository" -> repositories;
            case "entity" -> entities;
            case "configuration" -> configurations;
            case "component" -> components;
            default -> List.of();
        };
    }

    /**
     * Get classes in a specific package
     */
    public List<ClassInfo> getClassesInPackage(String packageName) {
        return allClasses.stream()
                .filter(cls -> cls.getPackageName().equals(packageName))
                .toList();
    }

    /**
     * Find class by name
     */
    public Optional<ClassInfo> findClassByName(String className) {
        return allClasses.stream()
                .filter(cls -> cls.getName().equals(className) ||
                        cls.getFullyQualifiedName().equals(className))
                .findFirst();
    }

    /**
     * Get endpoints for a specific controller
     */
    public List<EndpointInfo> getEndpointsForController(String controllerName) {
        return endpoints.stream()
                .filter(endpoint -> endpoint.getControllerName().equals(controllerName))
                .toList();
    }

    /**
     * Get all REST endpoints grouped by controller
     */
    public Map<String, List<EndpointInfo>> getEndpointsByController() {
        Map<String, List<EndpointInfo>> endpointMap = new LinkedHashMap<>();

        for (EndpointInfo endpoint : endpoints) {
            String controllerName = endpoint.getControllerName();
            endpointMap.computeIfAbsent(controllerName, k -> new ArrayList<>()).add(endpoint);
        }

        return endpointMap;
    }

    /**
     * Get endpoints by HTTP method
     */
    public List<EndpointInfo> getEndpointsByHttpMethod(String httpMethod) {
        return endpoints.stream()
                .filter(endpoint -> httpMethod.equalsIgnoreCase(endpoint.getHttpMethod()))
                .toList();
    }

    /**
     * Get architectural summary
     */
    public ArchitecturalSummary getArchitecturalSummary() {
        return ArchitecturalSummary.builder()
                .totalClasses(totalClassCount)
                .totalPackages(packages.size())
                .controllerCount(getControllerCount())
                .serviceCount(getServiceCount())
                .repositoryCount(getRepositoryCount())
                .entityCount(getEntityCount())
                .componentCount(getComponentCount())
                .endpointCount(totalEndpoints)
                .hasLayeredArchitecture(hasServices() && hasRepositories())
                .hasDomainModel(hasJpaEntities())
                .hasRestApi(hasRestEndpoints())
                .hasTestCoverage(hasTestClasses())
                .build();
    }

    /**
     * Get technology stack summary
     */
    public Map<String, String> getTechnologyStack() {
        Map<String, String> stack = new LinkedHashMap<>();

        stack.put("Language", "Java " + (javaVersion != null ? javaVersion : "Unknown"));
        stack.put("Build Tool", buildTool != null ? buildTool : "Unknown");

        if (isSpringBootProject) {
            stack.put("Framework", "Spring Boot " +
                    (springBootVersion != null ? springBootVersion : "Unknown"));
        }

        if (!springModules.isEmpty()) {
            stack.put("Spring Modules", String.join(", ", springModules));
        }

        if (hasJpaEntities()) {
            stack.put("Data Layer", "JPA/Hibernate");
        }

        if (hasRestEndpoints()) {
            stack.put("API", "REST");
        }

        if (hasSecurityConfiguration()) {
            stack.put("Security", "Spring Security");
        }

        if (hasTestClasses()) {
            stack.put("Testing", String.join(", ", testFrameworks));
        }

        return stack;
    }

    /**
     * Get project complexity assessment
     */
    public ProjectComplexity getProjectComplexity() {
        int complexityScore = 0;

        // Size factors
        if (totalClassCount > 100) complexityScore += 3;
        else if (totalClassCount > 50) complexityScore += 2;
        else if (totalClassCount > 20) complexityScore += 1;

        // Architecture factors
        if (hasServices() && hasRepositories()) complexityScore += 2; // Layered architecture
        if (hasRestEndpoints()) complexityScore += 1;
        if (hasSecurityConfiguration()) complexityScore += 1;
        if (packages.size() > 10) complexityScore += 1;
        if (totalEndpoints > 20) complexityScore += 1;

        // Technology factors
        if (isSpringBootProject) complexityScore += 1;
        if (springModules.size() > 3) complexityScore += 1;

        return ProjectComplexity.fromScore(complexityScore);
    }

    /**
     * Get package hierarchy
     */
    public Map<String, List<String>> getPackageHierarchy() {
        Map<String, List<String>> hierarchy = new TreeMap<>();

        for (String packageName : packages) {
            String[] parts = packageName.split("\\.");
            StringBuilder currentPackage = new StringBuilder();

            for (int i = 0; i < parts.length; i++) {
                if (i > 0) currentPackage.append(".");
                currentPackage.append(parts[i]);

                String parent = i > 0 ?
                        String.join(".", Arrays.copyOf(parts, i)) :
                        "root";

                hierarchy.computeIfAbsent(parent, k -> new ArrayList<>())
                        .add(currentPackage.toString());
            }
        }

        return hierarchy;
    }

    /**
     * Get project statistics
     */
    public Map<String, Object> getProjectStatistics() {
        Map<String, Object> stats = new LinkedHashMap<>();

        // Basic counts
        stats.put("totalClasses", totalClassCount);
        stats.put("totalPackages", packages.size());
        stats.put("totalMethods", allClasses.stream().mapToInt(ClassInfo::getMethodCount).sum());
        stats.put("totalFields", allClasses.stream().mapToInt(ClassInfo::getFieldCount).sum());
        stats.put("totalEndpoints", totalEndpoints);

        // Spring components
        stats.put("controllers", getControllerCount());
        stats.put("services", getServiceCount());
        stats.put("repositories", getRepositoryCount());
        stats.put("entities", getEntityCount());
        stats.put("configurations", getConfigurationCount());
        stats.put("components", getComponentCount());

        // Quality metrics
        if (qualityMetrics != null) {
            stats.put("overallQuality", qualityMetrics.getOverallScore());
            stats.put("documentationCoverage", qualityMetrics.getDocumentationCoverage());
            stats.put("testCoverage", qualityMetrics.getTestCoverage());
            stats.put("complexity", qualityMetrics.getAverageComplexity());
        }

        // Technology info
        stats.put("isSpringBoot", isSpringBootProject);
        stats.put("javaVersion", javaVersion);
        stats.put("buildTool", buildTool);
        stats.put("hasTests", hasTestClasses());
        stats.put("hasSecurity", hasSecurityConfiguration());

        return stats;
    }

    /**
     * Get classes with most methods (complexity indicators)
     */
    public List<ClassInfo> getMostComplexClasses(int limit) {
        return allClasses.stream()
                .sorted((a, b) -> Integer.compare(b.getMethodCount(), a.getMethodCount()))
                .limit(limit)
                .toList();
    }

    /**
     * Get classes with most endpoints (for controllers)
     */
    public List<ClassInfo> getControllersWithMostEndpoints(int limit) {
        return controllers.stream()
                .sorted((a, b) -> Integer.compare(b.getEndpoints().size(), a.getEndpoints().size()))
                .limit(limit)
                .toList();
    }

    /**
     * Get Spring Boot main class
     */
    public Optional<ClassInfo> getSpringBootMainClass() {
        return allClasses.stream()
                .filter(ClassInfo::isSpringBootApplication)
                .findFirst();
    }

    /**
     * Get test classes
     */
    public List<ClassInfo> getTestClasses() {
        return allClasses.stream()
                .filter(ClassInfo::isTestClass)
                .toList();
    }

    /**
     * Check if project follows standard package structure
     */
    public boolean hasStandardPackageStructure() {
        if (basePackage == null || basePackage.isEmpty()) return false;

        // Check for common package patterns
        Set<String> standardPackages = Set.of(
                basePackage + ".controller",
                basePackage + ".service",
                basePackage + ".repository",
                basePackage + ".model",
                basePackage + ".entity",
                basePackage + ".config"
        );

        return packages.stream().anyMatch(standardPackages::contains);
    }

    // === NESTED CLASSES ===

    /**
     * Architectural summary for high-level project insights
     */
    public static class ArchitecturalSummary {
        private final int totalClasses;
        private final int totalPackages;
        private final int controllerCount;
        private final int serviceCount;
        private final int repositoryCount;
        private final int entityCount;
        private final int componentCount;
        private final int endpointCount;
        private final boolean hasLayeredArchitecture;
        private final boolean hasDomainModel;
        private final boolean hasRestApi;
        private final boolean hasTestCoverage;

        private ArchitecturalSummary(Builder builder) {
            this.totalClasses = builder.totalClasses;
            this.totalPackages = builder.totalPackages;
            this.controllerCount = builder.controllerCount;
            this.serviceCount = builder.serviceCount;
            this.repositoryCount = builder.repositoryCount;
            this.entityCount = builder.entityCount;
            this.componentCount = builder.componentCount;
            this.endpointCount = builder.endpointCount;
            this.hasLayeredArchitecture = builder.hasLayeredArchitecture;
            this.hasDomainModel = builder.hasDomainModel;
            this.hasRestApi = builder.hasRestApi;
            this.hasTestCoverage = builder.hasTestCoverage;
        }

        // Getters
        public int getTotalClasses() { return totalClasses; }
        public int getTotalPackages() { return totalPackages; }
        public int getControllerCount() { return controllerCount; }
        public int getServiceCount() { return serviceCount; }
        public int getRepositoryCount() { return repositoryCount; }
        public int getEntityCount() { return entityCount; }
        public int getComponentCount() { return componentCount; }
        public int getEndpointCount() { return endpointCount; }
        public boolean hasLayeredArchitecture() { return hasLayeredArchitecture; }
        public boolean hasDomainModel() { return hasDomainModel; }
        public boolean hasRestApi() { return hasRestApi; }
        public boolean hasTestCoverage() { return hasTestCoverage; }

        public static Builder builder() { return new Builder(); }

        public static class Builder {
            private int totalClasses;
            private int totalPackages;
            private int controllerCount;
            private int serviceCount;
            private int repositoryCount;
            private int entityCount;
            private int componentCount;
            private int endpointCount;
            private boolean hasLayeredArchitecture;
            private boolean hasDomainModel;
            private boolean hasRestApi;
            private boolean hasTestCoverage;

            public Builder totalClasses(int totalClasses) { this.totalClasses = totalClasses; return this; }
            public Builder totalPackages(int totalPackages) { this.totalPackages = totalPackages; return this; }
            public Builder controllerCount(int controllerCount) { this.controllerCount = controllerCount; return this; }
            public Builder serviceCount(int serviceCount) { this.serviceCount = serviceCount; return this; }
            public Builder repositoryCount(int repositoryCount) { this.repositoryCount = repositoryCount; return this; }
            public Builder entityCount(int entityCount) { this.entityCount = entityCount; return this; }
            public Builder componentCount(int componentCount) { this.componentCount = componentCount; return this; }
            public Builder endpointCount(int endpointCount) { this.endpointCount = endpointCount; return this; }
            public Builder hasLayeredArchitecture(boolean hasLayeredArchitecture) { this.hasLayeredArchitecture = hasLayeredArchitecture; return this; }
            public Builder hasDomainModel(boolean hasDomainModel) { this.hasDomainModel = hasDomainModel; return this; }
            public Builder hasRestApi(boolean hasRestApi) { this.hasRestApi = hasRestApi; return this; }
            public Builder hasTestCoverage(boolean hasTestCoverage) { this.hasTestCoverage = hasTestCoverage; return this; }

            public ArchitecturalSummary build() { return new ArchitecturalSummary(this); }
        }
    }

    /**
     * Project complexity enumeration
     */
    public enum ProjectComplexity {
        SIMPLE("Simple", 0, 3),
        MODERATE("Moderate", 4, 7),
        COMPLEX("Complex", 8, 12),
        VERY_COMPLEX("Very Complex", 13, Integer.MAX_VALUE);

        private final String displayName;
        private final int minScore;
        private final int maxScore;

        ProjectComplexity(String displayName, int minScore, int maxScore) {
            this.displayName = displayName;
            this.minScore = minScore;
            this.maxScore = maxScore;
        }

        public String getDisplayName() { return displayName; }
        public int getMinScore() { return minScore; }
        public int getMaxScore() { return maxScore; }

        public static ProjectComplexity fromScore(int score) {
            for (ProjectComplexity complexity : values()) {
                if (score >= complexity.minScore && score <= complexity.maxScore) {
                    return complexity;
                }
            }
            return VERY_COMPLEX;
        }
    }

    // === BUILDER PATTERN ===

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        // Basic information
        private String projectName;
        private String version;
        private String description;
        private Path projectPath;
        private LocalDateTime analyzedAt;

        // Project type
        private boolean isSpringBootProject = false;
        private String buildTool;
        private String javaVersion;
        private String springBootVersion;
        private Set<String> springModules = new HashSet<>();

        // Structure
        private String basePackage;
        private Set<String> packages = new HashSet<>();

        // Spring components
        private List<ClassInfo> controllers = new ArrayList<>();
        private List<ClassInfo> services = new ArrayList<>();
        private List<ClassInfo> repositories = new ArrayList<>();
        private List<ClassInfo> entities = new ArrayList<>();
        private List<ClassInfo> configurations = new ArrayList<>();
        private List<ClassInfo> components = new ArrayList<>();
        private List<ClassInfo> allClasses = new ArrayList<>();

        // API information
        private List<EndpointInfo> endpoints = new ArrayList<>();

        // Quality metrics
        private QualityMetrics qualityMetrics;
        private Map<String, Object> additionalMetrics = new HashMap<>();

        // Security
        private boolean hasSecurityConfiguration = false;
        private List<String> securityFeatures = new ArrayList<>();

        // Dependencies
        private Set<String> dependencies = new HashSet<>();
        private Set<String> technologies = new HashSet<>();

        // Testing
        private List<String> testFrameworks = new ArrayList<>();

        // Basic information setters
        public Builder projectName(String projectName) { this.projectName = projectName; return this; }
        public Builder version(String version) { this.version = version; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder projectPath(Path projectPath) { this.projectPath = projectPath; return this; }
        public Builder analyzedAt(LocalDateTime analyzedAt) { this.analyzedAt = analyzedAt; return this; }

        // Project type setters
        public Builder springBootProject(boolean isSpringBoot) { this.isSpringBootProject = isSpringBoot; return this; }
        public Builder buildTool(String buildTool) { this.buildTool = buildTool; return this; }
        public Builder javaVersion(String javaVersion) { this.javaVersion = javaVersion; return this; }
        public Builder springBootVersion(String springBootVersion) { this.springBootVersion = springBootVersion; return this; }
        public Builder springModules(Set<String> springModules) { this.springModules = new HashSet<>(springModules); return this; }
        public Builder addSpringModule(String module) { this.springModules.add(module); return this; }

        // Structure setters
        public Builder basePackage(String basePackage) { this.basePackage = basePackage; return this; }
        public Builder packages(Set<String> packages) { this.packages = new HashSet<>(packages); return this; }
        public Builder addPackage(String packageName) { this.packages.add(packageName); return this; }

        // Component setters
        public Builder controllers(List<ClassInfo> controllers) { this.controllers = new ArrayList<>(controllers); return this; }
        public Builder services(List<ClassInfo> services) { this.services = new ArrayList<>(services); return this; }
        public Builder repositories(List<ClassInfo> repositories) { this.repositories = new ArrayList<>(repositories); return this; }
        public Builder entities(List<ClassInfo> entities) { this.entities = new ArrayList<>(entities); return this; }
        public Builder configurations(List<ClassInfo> configurations) { this.configurations = new ArrayList<>(configurations); return this; }
        public Builder components(List<ClassInfo> components) { this.components = new ArrayList<>(components); return this; }
        public Builder allClasses(List<ClassInfo> allClasses) { this.allClasses = new ArrayList<>(allClasses); return this; }

        // API setters
        public Builder endpoints(List<EndpointInfo> endpoints) { this.endpoints = new ArrayList<>(endpoints); return this; }
        public Builder addEndpoint(EndpointInfo endpoint) { this.endpoints.add(endpoint); return this; }

        // Quality setters
        public Builder qualityMetrics(QualityMetrics qualityMetrics) { this.qualityMetrics = qualityMetrics; return this; }
        public Builder additionalMetrics(Map<String, Object> metrics) { this.additionalMetrics = new HashMap<>(metrics); return this; }
        public Builder addMetric(String key, Object value) { this.additionalMetrics.put(key, value); return this; }

        // Security setters
        public Builder hasSecurityConfiguration(boolean hasSecurity) { this.hasSecurityConfiguration = hasSecurity; return this; }
        public Builder securityFeatures(List<String> features) { this.securityFeatures = new ArrayList<>(features); return this; }
        public Builder addSecurityFeature(String feature) { this.securityFeatures.add(feature); return this; }

        // Dependencies setters
        public Builder dependencies(Set<String> dependencies) { this.dependencies = new HashSet<>(dependencies); return this; }
        public Builder addDependency(String dependency) { this.dependencies.add(dependency); return this; }
        public Builder technologies(Set<String> technologies) { this.technologies = new HashSet<>(technologies); return this; }
        public Builder addTechnology(String technology) { this.technologies.add(technology); return this; }

        // Testing setters
        public Builder testFrameworks(List<String> frameworks) { this.testFrameworks = new ArrayList<>(frameworks); return this; }
        public Builder addTestFramework(String framework) { this.testFrameworks.add(framework); return this; }

        public ProjectInfo build() {
            // Validation
            if (projectPath == null) {
                throw new IllegalArgumentException("Project path cannot be null");
            }

            // Auto-detect project name if not set
            if (projectName == null || projectName.trim().isEmpty()) {
                projectName = projectPath.getFileName().toString();
            }

            // Auto-detect technologies based on components
            if (isSpringBootProject && technologies.isEmpty()) {
                technologies.add("Spring Boot");
                if (!controllers.isEmpty()) technologies.add("Spring Web");
                if (!repositories.isEmpty()) technologies.add("Spring Data");
                if (!entities.isEmpty()) technologies.add("JPA");
                if (hasSecurityConfiguration) technologies.add("Spring Security");
            }

            return new ProjectInfo(this);
        }
    }

    @Override
    public String toString() {
        return String.format("ProjectInfo{name='%s', version='%s', classes=%d, springBoot=%s}",
                projectName, version, totalClassCount, isSpringBootProject);
    }
}
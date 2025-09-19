package com.docgen.docgen_cli.models;


import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Main project information container.
 * Holds all analyzed data about a Java project.
 */
public class ProjectInfo {
    private final String name;
    private final Path rootPath;
    private final LocalDateTime analysisTime;

    private String version = "1.0.0";
    private String description;

    private final List<ClassInfo> classes = new ArrayList<>();
    private final List<EndpointInfo> endpoints = new ArrayList<>();
    private final Map<String, Object> metadata = new HashMap<>();

    public ProjectInfo(String name, Path rootPath) {
        this.name = name;
        this.rootPath = rootPath;
        this.analysisTime = LocalDateTime.now();
    }

    // Getters
    public String getName() { return name; }
    public Path getRootPath() { return rootPath; }
    public LocalDateTime getAnalysisTime() { return analysisTime; }
    public String getVersion() { return version; }
    public String getDescription() { return description; }
    public List<ClassInfo> getClasses() { return classes; }
    public List<EndpointInfo> getEndpoints() { return endpoints; }
    public Map<String, Object> getMetadata() { return metadata; }

    // Setters
    public void setVersion(String version) { this.version = version; }
    public void setDescription(String description) { this.description = description; }

    // Convenience methods
    public void addClass(ClassInfo classInfo) { classes.add(classInfo); }
    public void addEndpoint(EndpointInfo endpoint) { endpoints.add(endpoint); }

    public int getTotalClassCount() { return classes.size(); }
    public int getEndpointCount() { return endpoints.size(); }

    public List<ClassInfo> getControllers() {
        return classes.stream().filter(ClassInfo::isController).toList();
    }

    public List<ClassInfo> getServices() {
        return classes.stream().filter(ClassInfo::isService).toList();
    }

    public List<ClassInfo> getRepositories() {
        return classes.stream().filter(ClassInfo::isRepository).toList();
    }

    public List<ClassInfo> getEntities() {
        return classes.stream().filter(ClassInfo::isEntity).toList();
    }

    public int getControllerCount() { return getControllers().size(); }
    public int getServiceCount() { return getServices().size(); }
    public int getRepositoryCount() { return getRepositories().size(); }
    public int getEntityCount() { return getEntities().size(); }

    public boolean isSpringBootProject() {
        return classes.stream().anyMatch(c ->
                c.hasAnnotation("SpringBootApplication") ||
                        c.hasAnnotation("Controller") ||
                        c.hasAnnotation("RestController") ||
                        c.hasAnnotation("Service") ||
                        c.hasAnnotation("Repository")
        );
    }

    public boolean hasRestEndpoints() {
        return !endpoints.isEmpty();
    }

    @Override
    public String toString() {
        return String.format("ProjectInfo{name='%s', classes=%d, endpoints=%d}",
                name, getTotalClassCount(), getEndpointCount());
    }
}

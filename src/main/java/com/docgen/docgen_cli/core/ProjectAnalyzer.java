package com.docgen.docgen_cli.core;


import com.docgen.docgen_cli.models.*;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.*;
import com.github.javaparser.ast.expr.AnnotationExpr;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Analyzes Java projects using JavaParser to extract documentation information.
 * This is the core engine that parses real Java files and populates our models.
 */
public class ProjectAnalyzer {

    private static final Logger logger = LoggerFactory.getLogger(ProjectAnalyzer.class);
    private final JavaParser javaParser;

    public ProjectAnalyzer() {
        this.javaParser = new JavaParser();
    }

    /**
     * Analyze a Java project and extract all documentation-relevant information.
     *
     * @param projectPath Path to the Java project directory
     * @param projectName Name of the project
     * @return ProjectInfo containing all analyzed data
     */
    public ProjectInfo analyzeProject(Path projectPath, String projectName) {
        System.out.println("🔍 Starting analysis of project: " + projectName + " at " + projectPath);

        ProjectInfo projectInfo = new ProjectInfo(projectName, projectPath);

        try {
            // Find all Java files in the project
            List<Path> javaFiles = findJavaFiles(projectPath);
            System.out.println("📁 Found " + javaFiles.size() + " Java files");

            // Analyze each Java file
            int analyzed = 0;
            for (Path javaFile : javaFiles) {
                try {
                    ClassInfo classInfo = analyzeJavaFile(javaFile, projectPath);
                    if (classInfo != null) {
                        projectInfo.addClass(classInfo);
                        analyzed++;

                        // Extract REST endpoints from controllers
                        if (classInfo.isController()) {
                            extractEndpoints(classInfo, projectInfo);
                        }

                        System.out.println("  ✅ Analyzed: " + classInfo.getName() + " (" + classInfo.getPackageName() + ")");
                    }
                } catch (Exception e) {
                    System.out.println("  ⚠️  Failed to analyze file " + javaFile + ": " + e.getMessage());
                }
            }

            System.out.println("🎉 Analysis complete!");
            System.out.println("  📊 Total files: " + javaFiles.size());
            System.out.println("  ✅ Successfully analyzed: " + analyzed);
            System.out.println("  🎮 Controllers: " + projectInfo.getControllerCount());
            System.out.println("  ⚙️  Services: " + projectInfo.getServiceCount());
            System.out.println("  🗄️  Repositories: " + projectInfo.getRepositoryCount());
            System.out.println("  📋 Entities: " + projectInfo.getEntityCount());

            return projectInfo;

        } catch (IOException e) {
            throw new RuntimeException("Failed to analyze project: " + e.getMessage(), e);
        }
    }

    /**
     * Find all Java files in the project directory.
     * Looks for standard Maven/Gradle structure first, then falls back to scanning entire directory.
     */
    private List<Path> findJavaFiles(Path projectPath) throws IOException {
        List<Path> javaFiles = new ArrayList<>();

        // Look for standard Maven/Gradle structure first
        Path srcMainJava = projectPath.resolve("src/main/java");
        if (Files.exists(srcMainJava)) {
            System.out.println("📂 Found Maven/Gradle structure: src/main/java");
            try (Stream<Path> paths = Files.walk(srcMainJava)) {
                paths.filter(path -> path.toString().endsWith(".java"))
                        .forEach(javaFiles::add);
            }
        } else {
            // Fallback: search entire directory
            System.out.println("📂 No standard structure found, scanning entire directory for Java files");
            try (Stream<Path> paths = Files.walk(projectPath)) {
                paths.filter(path -> path.toString().endsWith(".java"))
                        .filter(path -> !path.toString().contains("target"))  // Skip Maven target
                        .filter(path -> !path.toString().contains("build"))   // Skip Gradle build
                        .filter(path -> !path.toString().contains(".git"))    // Skip git files
                        .forEach(javaFiles::add);
            }
        }

        return javaFiles;
    }

    /**
     * Analyze a single Java file using JavaParser.
     */
    private ClassInfo analyzeJavaFile(Path javaFile, Path projectRoot) {
        try {
            // Parse the Java file
            ParseResult<CompilationUnit> parseResult = javaParser.parse(javaFile);

            if (!parseResult.isSuccessful()) {
                System.out.println("🚫 Failed to parse " + javaFile + ": " + parseResult.getProblems());
                return null;
            }

            CompilationUnit cu = parseResult.getResult().orElse(null);
            if (cu == null) {
                return null;
            }

            // Find the primary class in the compilation unit
            Optional<ClassOrInterfaceDeclaration> primaryClass = cu.findFirst(ClassOrInterfaceDeclaration.class);

            if (primaryClass.isPresent()) {
                return analyzeClass(primaryClass.get(), cu, javaFile);
            }

            // Check for enum declarations
            Optional<EnumDeclaration> enumDecl = cu.findFirst(EnumDeclaration.class);
            if (enumDecl.isPresent()) {
                return analyzeEnum(enumDecl.get(), cu, javaFile);
            }

        } catch (IOException e) {
            System.out.println("💥 Error reading file " + javaFile + ": " + e.getMessage());
        }

        return null;
    }

    /**
     * Analyze a class or interface declaration.
     */
    private ClassInfo analyzeClass(ClassOrInterfaceDeclaration classDecl, CompilationUnit cu, Path javaFile) {
        // Get package name
        String packageName = cu.getPackageDeclaration()
                .map(pd -> pd.getNameAsString())
                .orElse("");

        ClassInfo classInfo = new ClassInfo(classDecl.getNameAsString(), packageName);

        // Set class properties
        classInfo.setInterface(classDecl.isInterface());
        classInfo.setAbstract(classDecl.isAbstract());

        // Extract superclass
        classDecl.getExtendedTypes().forEach(extendedType ->
                classInfo.setSuperClass(extendedType.getNameAsString())
        );

        // Extract implemented interfaces
        classDecl.getImplementedTypes().forEach(implementedType ->
                classInfo.addInterface(implementedType.getNameAsString())
        );

        // Extract imports
        cu.getImports().forEach(importDecl ->
                classInfo.addImport(importDecl.getNameAsString())
        );

        // Extract class annotations
        classDecl.getAnnotations().forEach(annotation -> {
            AnnotationInfo annotationInfo = new AnnotationInfo(annotation.getNameAsString());
            classInfo.addAnnotation(annotationInfo);
        });

        // Extract methods
        classDecl.getMethods().forEach(method -> {
            MethodInfo methodInfo = analyzeMethod(method);
            classInfo.addMethod(methodInfo);
        });

        // Extract fields
        classDecl.getFields().forEach(field -> {
            field.getVariables().forEach(variable -> {
                FieldInfo fieldInfo = new FieldInfo(variable.getNameAsString(), field.getElementType().asString());
                classInfo.addField(fieldInfo);
            });
        });

        // Extract class Javadoc
        classDecl.getJavadocComment().ifPresent(javadoc ->
                classInfo.setJavadoc(javadoc.getContent())
        );

        return classInfo;
    }

    /**
     * Analyze an enum declaration.
     */
    private ClassInfo analyzeEnum(EnumDeclaration enumDecl, CompilationUnit cu, Path javaFile) {
        String packageName = cu.getPackageDeclaration()
                .map(pd -> pd.getNameAsString())
                .orElse("");

        ClassInfo classInfo = new ClassInfo(enumDecl.getNameAsString(), packageName);
        classInfo.setEnum(true);

        // Extract annotations
        enumDecl.getAnnotations().forEach(annotation -> {
            AnnotationInfo annotationInfo = new AnnotationInfo(annotation.getNameAsString());
            classInfo.addAnnotation(annotationInfo);
        });

        // Extract enum constants as fields
        enumDecl.getEntries().forEach(entry -> {
            FieldInfo fieldInfo = new FieldInfo(entry.getNameAsString(), enumDecl.getNameAsString());
            classInfo.addField(fieldInfo);
        });

        return classInfo;
    }

    /**
     * Analyze a method declaration.
     */
    private MethodInfo analyzeMethod(MethodDeclaration method) {
        MethodInfo methodInfo = new MethodInfo(
                method.getNameAsString(),
                method.getType().asString()
        );

        // Extract parameters
        method.getParameters().forEach(param -> {
            ParameterInfo paramInfo = new ParameterInfo(
                    param.getNameAsString(),
                    param.getType().asString()
            );
            methodInfo.addParameter(paramInfo);
        });

        // Extract method annotations
        method.getAnnotations().forEach(annotation -> {
            AnnotationInfo annotationInfo = new AnnotationInfo(annotation.getNameAsString());
            methodInfo.addAnnotation(annotationInfo);
        });

        // Extract Javadoc
        method.getJavadocComment().ifPresent(javadoc ->
                methodInfo.setJavadoc(javadoc.getContent())
        );

        return methodInfo;
    }

    /**
     * Extract REST endpoints from controller classes.
     */
    private void extractEndpoints(ClassInfo controller, ProjectInfo projectInfo) {
        // Get base mapping from class-level @RequestMapping
        String baseMapping = getRequestMapping(controller);

        controller.getMethods().forEach(method -> {
            method.getAnnotations().forEach(annotation -> {
                String annotationName = annotation.getName();
                if (isRestAnnotation(annotationName)) {
                    EndpointInfo endpoint = new EndpointInfo();
                    endpoint.setControllerName(controller.getName());
                    endpoint.setMethodName(method.getName());
                    endpoint.setHttpMethod(getHttpMethod(annotationName));
                    endpoint.setPath(combinePaths(baseMapping, getPathFromAnnotation(annotation)));

                    // Add parameters
                    method.getParameters().forEach(param ->
                            endpoint.addParameter(param)
                    );

                    projectInfo.addEndpoint(endpoint);

                    System.out.println("    🌐 Found endpoint: " + endpoint.getHttpMethod() + " " + endpoint.getPath());
                }
            });
        });
    }

    private String getRequestMapping(ClassInfo controller) {
        return controller.getAnnotations().stream()
                .filter(ann -> ann.getName().contains("RequestMapping"))
                .findFirst()
                .map(ann -> "/api") // Simplified - in real implementation, parse annotation value
                .orElse("");
    }

    private boolean isRestAnnotation(String annotationName) {
        return annotationName.contains("Mapping") &&
                (annotationName.equals("RequestMapping") ||
                        annotationName.equals("GetMapping") ||
                        annotationName.equals("PostMapping") ||
                        annotationName.equals("PutMapping") ||
                        annotationName.equals("DeleteMapping") ||
                        annotationName.equals("PatchMapping"));
    }

    private String getHttpMethod(String annotationName) {
        switch (annotationName) {
            case "GetMapping":
                return "GET";
            case "PostMapping":
                return "POST";
            case "PutMapping":
                return "PUT";
            case "DeleteMapping":
                return "DELETE";
            case "PatchMapping":
                return "PATCH";
            default:
                return "GET"; // Default for RequestMapping
        }
    }


    private String getPathFromAnnotation(AnnotationInfo annotation) {
        // Simplified - in real implementation, parse annotation parameters
        String name = annotation.getName();
        if (name.equals("RequestMapping")) return "";
        return "/" + name.toLowerCase().replace("mapping", "");
    }

    private String combinePaths(String basePath, String methodPath) {
        if (basePath.isEmpty()) return methodPath;
        if (methodPath.isEmpty()) return basePath;

        String combined = basePath;
        if (!basePath.endsWith("/") && !methodPath.startsWith("/")) {
            combined += "/";
        }
        combined += methodPath.startsWith("/") ? methodPath.substring(1) : methodPath;

        return combined;
    }
}

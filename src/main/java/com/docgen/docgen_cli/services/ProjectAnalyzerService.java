package com.docgen.docgen_cli.services;


import com.docgen.docgen_cli.config.DocGenConfig;
import com.docgen.docgen_cli.exception.*;
import com.docgen.docgen_cli.modals.*;
import com.docgen.docgen_cli.util.*;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.PackageDeclaration;
import com.github.javaparser.ast.body.*;
import com.github.javaparser.ast.comments.JavadocComment;
import com.github.javaparser.ast.expr.*;
import com.github.javaparser.ast.type.Type;
import com.github.javaparser.symbolsolver.JavaSymbolSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.CombinedTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.ReflectionTypeSolver;
import com.github.javaparser.symbolsolver.resolution.typesolvers.JavaParserTypeSolver;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Advanced project analyzer service using JavaParser for AST analysis.
 * Provides comprehensive analysis of Java/Spring Boot projects including:
 * - Class structure and relationships
 * - Method signatures and complexity
 * - Annotation processing
 * - Spring Boot component detection
 * - REST endpoint mapping
 * - Quality metrics calculation
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
@Service
public class ProjectAnalyzerService {

    private static final Logger logger = LoggerFactory.getLogger(ProjectAnalyzerService.class);

    // Java file patterns
    private static final Pattern JAVA_FILE_PATTERN = Pattern.compile(".*\\.java$");
    private static final Pattern TEST_FILE_PATTERN = Pattern.compile(".*[Tt]est.*\\.java$");

    // Spring Boot detection patterns
    private static final Set<String> SPRING_BOOT_ANNOTATIONS = Set.of(
            "SpringBootApplication", "EnableAutoConfiguration", "ComponentScan",
            "Controller", "RestController", "Service", "Repository", "Component",
            "Configuration", "EnableWebMvc", "EnableJpaRepositories"
    );

    private static final Set<String> SPRING_DATA_ANNOTATIONS = Set.of(
            "Entity", "Table", "Column", "Id", "GeneratedValue", "OneToMany",
            "ManyToOne", "OneToOne", "ManyToMany", "JoinColumn", "Embeddable"
    );

    private static final Set<String> SPRING_WEB_ANNOTATIONS = Set.of(
            "RequestMapping", "GetMapping", "PostMapping", "PutMapping",
            "DeleteMapping", "PatchMapping", "PathVariable", "RequestParam",
            "RequestBody", "ResponseBody", "CrossOrigin"
    );

    // Parser configuration
    private final JavaParser javaParser;
    private final CombinedTypeSolver typeSolver;

    // Analysis caches
    private final Map<Path, CompilationUnit> compilationUnitCache = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> packageDependencyCache = new ConcurrentHashMap<>();

    public ProjectAnalyzerService() {
        // Configure type solver for symbol resolution
        this.typeSolver = new CombinedTypeSolver();
        this.typeSolver.add(new ReflectionTypeSolver());

        // Configure parser with symbol solver
        JavaSymbolSolver symbolSolver = new JavaSymbolSolver(typeSolver);
        this.javaParser = new JavaParser();
        this.javaParser.getParserConfiguration().setSymbolResolver(symbolSolver);
    }

    /**
     * Main project analysis entry point
     */
    public ProjectInfo analyzeProject(DocGenConfig config) throws ProjectAnalysisException {
        logger.info("Starting project analysis for: {}", config.getProjectPath());
        PerformanceTimer timer = PerformanceTimer.start();

        try {
            // Setup type solver for this project
            setupProjectTypeSolver(config.getProjectPath());

            // Discover and parse Java files
            List<Path> javaFiles = discoverJavaFiles(config);
            logger.info("Found {} Java files for analysis", javaFiles.size());

            if (javaFiles.isEmpty()) {
                throw new ProjectAnalysisException("No Java files found in project: " + config.getProjectPath());
            }

            // Parse all compilation units
            Map<Path, CompilationUnit> compilationUnits = parseJavaFiles(javaFiles);
            logger.info("Successfully parsed {} compilation units", compilationUnits.size());

            // Analyze project structure
            ProjectStructureInfo structureInfo = analyzeProjectStructure(config, compilationUnits);

            // Analyze classes and build class info
            List<ClassInfo> allClasses = analyzeClasses(compilationUnits, config);
            logger.info("Analyzed {} classes", allClasses.size());

            // Categorize Spring Boot components
            SpringComponentAnalysis componentAnalysis = categorizeSpringComponents(allClasses);

            // Analyze REST endpoints
            List<EndpointInfo> endpoints = analyzeRestEndpoints(allClasses, config);
            logger.info("Found {} REST endpoints", endpoints.size());

            // Build final project info
            ProjectInfo projectInfo = buildProjectInfo(
                    config, structureInfo, allClasses, componentAnalysis, endpoints);

            logger.info("Project analysis completed in {}ms - {} classes, {} endpoints",
                    timer.stop(), allClasses.size(), endpoints.size());

            return projectInfo;

        } catch (ProjectAnalysisException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Project analysis failed", e);
            throw new ProjectAnalysisException("Failed to analyze project: " + e.getMessage(), e);
        }
    }

    /**
     * Analyze code quality metrics
     */
    public QualityMetrics analyzeQuality(ProjectInfo projectInfo, DocGenConfig config)
            throws ProjectAnalysisException {
        logger.info("Analyzing quality metrics for project: {}", projectInfo.getProjectName());

        try {
            QualityMetrics.Builder metricsBuilder = QualityMetrics.builder();

            // Documentation coverage analysis
            DocumentationAnalysis docAnalysis = analyzeDocumentationCoverage(projectInfo);
            metricsBuilder
                    .documentationCoverage(docAnalysis.getOverallCoverage())
                    .documentedClasses(docAnalysis.getDocumentedClasses())
                    .totalClasses(docAnalysis.getTotalClasses())
                    .documentedMethods(docAnalysis.getDocumentedMethods())
                    .totalMethods(docAnalysis.getTotalMethods())
                    .documentedFields(docAnalysis.getDocumentedFields())
                    .totalFields(docAnalysis.getTotalFields());

            // Complexity analysis
            ComplexityAnalysis complexityAnalysis = analyzeComplexity(projectInfo);
            metricsBuilder
                    .averageComplexity(complexityAnalysis.getAverageComplexity())
                    .maxComplexity(complexityAnalysis.getMaxComplexity())
                    .cognitiveComplexity(complexityAnalysis.getCognitiveComplexity())
                    .totalLinesOfCode(complexityAnalysis.getTotalLinesOfCode());

            // Code quality analysis
            CodeQualityAnalysis qualityAnalysis = analyzeCodeQuality(projectInfo);
            metricsBuilder
                    .codeQuality(qualityAnalysis.getOverallQuality())
                    .maintainabilityScore(qualityAnalysis.getMaintainabilityScore())
                    .reliabilityScore(qualityAnalysis.getReliabilityScore())
                    .duplicationPercentage(qualityAnalysis.getDuplicationPercentage())
                    .duplicatedLines(qualityAnalysis.getDuplicatedLines());

            // Architecture analysis
            ArchitectureAnalysis archAnalysis = analyzeArchitecture(projectInfo);
            metricsBuilder
                    .cohesionScore(archAnalysis.getCohesionScore())
                    .couplingScore(archAnalysis.getCouplingScore())
                    .packageTangles(archAnalysis.getPackageTangles())
                    .circularDependencies(archAnalysis.getCircularDependencies())
                    .abstractionLevel(archAnalysis.getAbstractionLevel())
                    .instabilityIndex(archAnalysis.getInstabilityIndex());

            // Issue detection
            IssueAnalysis issueAnalysis = detectCodeIssues(projectInfo);
            metricsBuilder
                    .criticalIssues(issueAnalysis.getCriticalIssues())
                    .majorIssues(issueAnalysis.getMajorIssues())
                    .minorIssues(issueAnalysis.getMinorIssues())
                    .infoIssues(issueAnalysis.getInfoIssues())
                    .issues(issueAnalysis.getIssues())
                    .recommendations(issueAnalysis.getRecommendations());

            // Calculate overall score
            double overallScore = calculateOverallQualityScore(
                    docAnalysis, complexityAnalysis, qualityAnalysis, issueAnalysis);
            metricsBuilder.overallScore(overallScore);

            // Technical debt calculation
            TechnicalDebtAnalysis debtAnalysis = calculateTechnicalDebt(
                    complexityAnalysis, qualityAnalysis, issueAnalysis);
            metricsBuilder
                    .technicalDebtMinutes(debtAnalysis.getDebtMinutes())
                    .technicalDebtRating(debtAnalysis.getDebtRating())
                    .maintainabilityRating(debtAnalysis.getMaintainabilityRating());

            return metricsBuilder
                    .analyzedAt(LocalDateTime.now())
                    .analysisVersion("3.0.0")
                    .build();

        } catch (Exception e) {
            logger.error("Quality analysis failed", e);
            throw new ProjectAnalysisException("Failed to analyze quality metrics", e);
        }
    }

    /**
     * Analyze single class file
     */
    public ClassInfo analyzeClass(Path javaFile, DocGenConfig config) throws ProjectAnalysisException {
        try {
            CompilationUnit cu = parseJavaFile(javaFile);
            return cu.getPrimaryType()
                    .map(typeDeclaration -> analyzeClassDeclaration(typeDeclaration, cu, config))
                    .orElseThrow(() -> new ProjectAnalysisException("No primary type found in: " + javaFile));

        } catch (Exception e) {
            throw new ProjectAnalysisException("Failed to analyze class: " + javaFile, e);
        }
    }

    // === PRIVATE IMPLEMENTATION METHODS ===

    /**
     * Setup project-specific type solver
     */
    private void setupProjectTypeSolver(Path projectPath) {
        try {
            // Add source directories to type solver
            Path srcMainJava = projectPath.resolve("src/main/java");
            if (Files.exists(srcMainJava)) {
                typeSolver.add(new JavaParserTypeSolver(srcMainJava));
            }

            Path srcTestJava = projectPath.resolve("src/test/java");
            if (Files.exists(srcTestJava)) {
                typeSolver.add(new JavaParserTypeSolver(srcTestJava));
            }

        } catch (Exception e) {
            logger.warn("Failed to setup project type solver: {}", e.getMessage());
        }
    }

    /**
     * Discover all Java files in project
     */
    private List<Path> discoverJavaFiles(DocGenConfig config) throws IOException {
        Path projectPath = config.getProjectPath();

        List<Path> javaFiles = new ArrayList<>();

        // Main source files
        Path srcMainJava = projectPath.resolve("src/main/java");
        if (Files.exists(srcMainJava)) {
            javaFiles.addAll(findJavaFiles(srcMainJava, false));
        }

        // Test files (if configured)
        if (config.isIncludeTests()) {
            Path srcTestJava = projectPath.resolve("src/test/java");
            if (Files.exists(srcTestJava)) {
                javaFiles.addAll(findJavaFiles(srcTestJava, true));
            }
        }

        // Additional source directories (for non-standard layouts)
        if (javaFiles.isEmpty()) {
            try (Stream<Path> paths = Files.walk(projectPath, 10)) {
                javaFiles.addAll(
                        paths.filter(path -> JAVA_FILE_PATTERN.matcher(path.toString()).matches())
                                .filter(path -> !path.toString().contains("target/"))
                                .filter(path -> !path.toString().contains("build/"))
                                .collect(Collectors.toList())
                );
            }
        }

        return javaFiles;
    }

    /**
     * Find Java files in directory
     */
    private List<Path> findJavaFiles(Path directory, boolean isTestDirectory) throws IOException {
        if (!Files.exists(directory)) {
            return Collections.emptyList();
        }

        try (Stream<Path> paths = Files.walk(directory)) {
            return paths.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .collect(Collectors.toList());
        }
    }

    /**
     * Parse all Java files into compilation units
     */
    private Map<Path, CompilationUnit> parseJavaFiles(List<Path> javaFiles) throws ProjectAnalysisException {
        Map<Path, CompilationUnit> compilationUnits = new ConcurrentHashMap<>();
        List<String> parseErrors = new ArrayList<>();

        // Parse files (can be parallelized for large projects)
        for (Path javaFile : javaFiles) {
            try {
                CompilationUnit cu = parseJavaFile(javaFile);
                compilationUnits.put(javaFile, cu);
            } catch (Exception e) {
                String error = "Failed to parse " + javaFile + ": " + e.getMessage();
                parseErrors.add(error);
                logger.warn(error);
            }
        }

        if (compilationUnits.isEmpty()) {
            throw new ProjectAnalysisException("No files could be parsed. Errors: " +
                    String.join(", ", parseErrors));
        }

        if (!parseErrors.isEmpty() && parseErrors.size() > javaFiles.size() / 2) {
            logger.warn("High number of parse errors: {}/{}", parseErrors.size(), javaFiles.size());
        }

        return compilationUnits;
    }

    /**
     * Parse single Java file
     */
    private CompilationUnit parseJavaFile(Path javaFile) throws ProjectAnalysisException {
        // Check cache first
        CompilationUnit cached = compilationUnitCache.get(javaFile);
        if (cached != null) {
            return cached;
        }

        try {
            ParseResult<CompilationUnit> parseResult = javaParser.parse(javaFile);

            if (!parseResult.isSuccessful()) {
                List<String> errors = parseResult.getProblems().stream()
                        .map(problem -> problem.getMessage())
                        .collect(Collectors.toList());
                throw new ProjectAnalysisException("Parse errors: " + String.join(", ", errors));
            }

            CompilationUnit cu = parseResult.getResult().orElseThrow(
                    () -> new ProjectAnalysisException("No compilation unit result"));

            // Cache the result
            compilationUnitCache.put(javaFile, cu);

            return cu;

        } catch (IOException e) {
            throw new ProjectAnalysisException("Failed to read file: " + javaFile, e);
        }
    }

    /**
     * Analyze project structure
     */
    private ProjectStructureInfo analyzeProjectStructure(DocGenConfig config,
                                                         Map<Path, CompilationUnit> compilationUnits) {

        // Detect build tool
        String buildTool = detectBuildTool(config.getProjectPath());

        // Extract packages
        Set<String> packages = compilationUnits.values().stream()
                .map(cu -> cu.getPackageDeclaration()
                        .map(pd -> pd.getNameAsString())
                        .orElse(""))
                .filter(pkg -> !pkg.isEmpty())
                .collect(Collectors.toSet());

        // Determine base package
        String basePackage = determineBasePackage(packages);

        // Detect Spring Boot
        boolean isSpringBoot = detectSpringBootProject(compilationUnits);

        // Extract project metadata
        ProjectMetadata metadata = extractProjectMetadata(config.getProjectPath(), buildTool);

        return new ProjectStructureInfo(
                metadata.getProjectName(),
                metadata.getVersion(),
                metadata.getDescription(),
                buildTool,
                metadata.getJavaVersion(),
                metadata.getSpringBootVersion(),
                isSpringBoot,
                basePackage,
                packages,
                metadata.getDependencies(),
                metadata.getSpringModules()
        );
    }

    /**
     * Analyze all classes
     */
    private List<ClassInfo> analyzeClasses(Map<Path, CompilationUnit> compilationUnits,
                                           DocGenConfig config) {

        List<ClassInfo> classes = new ArrayList<>();

        for (Map.Entry<Path, CompilationUnit> entry : compilationUnits.entrySet()) {
            Path filePath = entry.getKey();
            CompilationUnit cu = entry.getValue();

            // Analyze all type declarations in the compilation unit
            cu.findAll(TypeDeclaration.class).forEach(typeDecl -> {
                try {
                    ClassInfo classInfo = analyzeClassDeclaration(typeDecl, cu, config);
                    classes.add(classInfo);
                } catch (Exception e) {
                    logger.warn("Failed to analyze class in {}: {}", filePath, e.getMessage());
                }
            });
        }

        return classes;
    }

    /**
     * Analyze individual class declaration
     */
    private ClassInfo analyzeClassDeclaration(TypeDeclaration<?> typeDecl,
                                              CompilationUnit cu, DocGenConfig config) {

        ClassInfo.Builder classBuilder = ClassInfo.builder();

        // Basic information
        classBuilder.name(typeDecl.getNameAsString());

        String packageName = cu.getPackageDeclaration()
                .map(pd -> pd.getNameAsString())
                .orElse("");
        classBuilder.packageName(packageName);

        // Class characteristics
        classBuilder.isPublic(typeDecl.hasModifier(Modifier.Keyword.PUBLIC))
                .isPrivate(typeDecl.hasModifier(Modifier.Keyword.PRIVATE))
                .isProtected(typeDecl.hasModifier(Modifier.Keyword.PROTECTED))
                .isStatic(typeDecl.hasModifier(Modifier.Keyword.STATIC))
                .isFinal(typeDecl.hasModifier(Modifier.Keyword.FINAL))
                .isAbstract(typeDecl.hasModifier(Modifier.Keyword.ABSTRACT));

        // Type-specific characteristics
        if (typeDecl instanceof ClassOrInterfaceDeclaration) {
            ClassOrInterfaceDeclaration classDecl = (ClassOrInterfaceDeclaration) typeDecl;
            classBuilder.isInterface(classDecl.isInterface());

            // Inheritance
            classDecl.getExtendedTypes().stream()
                    .findFirst()
                    .map(type -> type.getNameAsString())
                    .ifPresent(classBuilder::superClass);

            // Interfaces
            List<String> interfaces = classDecl.getImplementedTypes().stream()
                    .map(type -> type.getNameAsString())
                    .collect(Collectors.toList());
            classBuilder.interfaces(interfaces);

        } else if (typeDecl instanceof EnumDeclaration) {
            classBuilder.isEnum(true);
        } else if (typeDecl instanceof AnnotationDeclaration) {
            classBuilder.isAnnotation(true);
        } else if (typeDecl instanceof RecordDeclaration) {
            classBuilder.isRecord(true);
        }

        // Documentation
        typeDecl.getJavadocComment()
                .map(JavadocComment::getContent)
                .ifPresent(classBuilder::javadoc);

        // Annotations
        List<AnnotationInfo> annotations = analyzeAnnotations(typeDecl.getAnnotations());
        classBuilder.annotations(annotations);

        // Fields
        List<FieldInfo> fields = analyzeFields(typeDecl);
        classBuilder.fields(fields);

        // Methods
        List<MethodInfo> methods = analyzeMethods(typeDecl);
        classBuilder.methods(methods);

        // Constructors
        List<ConstructorInfo> constructors = analyzeConstructors(typeDecl);
        classBuilder.constructors(constructors);

        // Imports and dependencies
        Set<String> imports = cu.getImports().stream()
                .map(importDecl -> importDecl.getNameAsString())
                .collect(Collectors.toSet());
        classBuilder.imports(imports);

        // REST endpoints (for controllers)
        List<EndpointInfo> endpoints = extractClassEndpoints(typeDecl, packageName);
        classBuilder.endpoints(endpoints);

        // Calculate metrics
        int linesOfCode = calculateLinesOfCode(typeDecl);
        int complexity = calculateClassComplexity(methods);

        classBuilder.linesOfCode(linesOfCode)
                .cyclomaticComplexity(complexity);

        return classBuilder.build();
    }

    /**
     * Analyze method declarations
     */
    private List<MethodInfo> analyzeMethods(TypeDeclaration<?> typeDecl) {
        return typeDecl.findAll(MethodDeclaration.class).stream()
                .map(this::analyzeMethodDeclaration)
                .collect(Collectors.toList());
    }

    /**
     * Analyze single method declaration
     */
    private MethodInfo analyzeMethodDeclaration(MethodDeclaration methodDecl) {
        MethodInfo.Builder methodBuilder = MethodInfo.builder();

        // Basic information
        methodBuilder.name(methodDecl.getNameAsString())
                .returnType(methodDecl.getTypeAsString());

        // Modifiers
        methodBuilder.isPublic(methodDecl.hasModifier(Modifier.Keyword.PUBLIC))
                .isPrivate(methodDecl.hasModifier(Modifier.Keyword.PRIVATE))
                .isProtected(methodDecl.hasModifier(Modifier.Keyword.PROTECTED))
                .isStatic(methodDecl.hasModifier(Modifier.Keyword.STATIC))
                .isFinal(methodDecl.hasModifier(Modifier.Keyword.FINAL))
                .isAbstract(methodDecl.hasModifier(Modifier.Keyword.ABSTRACT))
                .isSynchronized(methodDecl.hasModifier(Modifier.Keyword.SYNCHRONIZED))
                .isNative(methodDecl.hasModifier(Modifier.Keyword.NATIVE));

        // Documentation
        methodDecl.getJavadocComment()
                .map(JavadocComment::getContent)
                .ifPresent(methodBuilder::javadoc);

        // Parameters
        List<MethodInfo.ParameterInfo> parameters = methodDecl.getParameters().stream()
                .map(param -> new MethodInfo.ParameterInfo(
                        param.getNameAsString(),
                        param.getTypeAsString(),
                        analyzeAnnotations(param.getAnnotations())
                ))
                .collect(Collectors.toList());
        methodBuilder.parameters(parameters);

        // Exceptions
        List<String> exceptions = methodDecl.getThrownExceptions().stream()
                .map(type -> type.asString())
                .collect(Collectors.toList());
        methodBuilder.exceptions(exceptions);

        // Annotations
        List<AnnotationInfo> annotations = analyzeAnnotations(methodDecl.getAnnotations());
        methodBuilder.annotations(annotations);

        // REST endpoint analysis
        EndpointInfo endpointInfo = analyzeMethodEndpoint(methodDecl);
        if (endpointInfo != null) {
            methodBuilder.endpointInfo(endpointInfo);
        }

        // Complexity metrics
        int linesOfCode = calculateMethodLinesOfCode(methodDecl);
        int complexity = calculateCyclomaticComplexity(methodDecl);

        methodBuilder.linesOfCode(linesOfCode)
                .cyclomaticComplexity(complexity);

        return methodBuilder.build();
    }

    /**
     * Analyze field declarations
     */
    private List<FieldInfo> analyzeFields(TypeDeclaration<?> typeDecl) {
        return typeDecl.findAll(FieldDeclaration.class).stream()
                .flatMap(fieldDecl -> fieldDecl.getVariables().stream()
                        .map(variable -> analyzeFieldVariable(fieldDecl, variable)))
                .collect(Collectors.toList());
    }

    /**
     * Analyze single field variable
     */
    private FieldInfo analyzeFieldVariable(FieldDeclaration fieldDecl, VariableDeclarator variable) {
        FieldInfo.Builder fieldBuilder = FieldInfo.builder();

        // Basic information
        fieldBuilder.name(variable.getNameAsString())
                .type(variable.getTypeAsString());

        // Modifiers
        fieldBuilder.isPublic(fieldDecl.hasModifier(Modifier.Keyword.PUBLIC))
                .isPrivate(fieldDecl.hasModifier(Modifier.Keyword.PRIVATE))
                .isProtected(fieldDecl.hasModifier(Modifier.Keyword.PROTECTED))
                .isStatic(fieldDecl.hasModifier(Modifier.Keyword.STATIC))
                .isFinal(fieldDecl.hasModifier(Modifier.Keyword.FINAL))
                .isTransient(fieldDecl.hasModifier(Modifier.Keyword.TRANSIENT))
                .isVolatile(fieldDecl.hasModifier(Modifier.Keyword.VOLATILE));

        // Documentation
        fieldDecl.getJavadocComment()
                .map(JavadocComment::getContent)
                .ifPresent(fieldBuilder::javadoc);

        // Initial value
        variable.getInitializer()
                .map(expr -> expr.toString())
                .ifPresent(fieldBuilder::initialValue);

        // Annotations
        List<AnnotationInfo> annotations = analyzeAnnotations(fieldDecl.getAnnotations());
        fieldBuilder.annotations(annotations);

        return fieldBuilder.build();
    }

    /**
     * Analyze constructor declarations
     */
    private List<ConstructorInfo> analyzeConstructors(TypeDeclaration<?> typeDecl) {
        return typeDecl.findAll(ConstructorDeclaration.class).stream()
                .map(this::analyzeConstructorDeclaration)
                .collect(Collectors.toList());
    }

    /**
     * Analyze single constructor declaration
     */
    private ConstructorInfo analyzeConstructorDeclaration(ConstructorDeclaration constructorDecl) {
        ConstructorInfo.Builder constructorBuilder = ConstructorInfo.builder();

        // Basic information
        constructorBuilder.name(constructorDecl.getNameAsString());

        // Modifiers
        constructorBuilder.isPublic(constructorDecl.hasModifier(Modifier.Keyword.PUBLIC))
                .isPrivate(constructorDecl.hasModifier(Modifier.Keyword.PRIVATE))
                .isProtected(constructorDecl.hasModifier(Modifier.Keyword.PROTECTED));

        // Documentation
        constructorDecl.getJavadocComment()
                .map(JavadocComment::getContent)
                .ifPresent(constructorBuilder::javadoc);

        // Parameters
        List<ConstructorInfo.ParameterInfo> parameters = constructorDecl.getParameters().stream()
                .map(param -> new ConstructorInfo.ParameterInfo(
                        param.getNameAsString(),
                        param.getTypeAsString(),
                        analyzeAnnotations(param.getAnnotations())
                ))
                .collect(Collectors.toList());
        constructorBuilder.parameters(parameters);

        // Exceptions
        List<String> exceptions = constructorDecl.getThrownExceptions().stream()
                .map(type -> type.asString())
                .collect(Collectors.toList());
        constructorBuilder.exceptions(exceptions);

        // Annotations
        List<AnnotationInfo> annotations = analyzeAnnotations(constructorDecl.getAnnotations());
        constructorBuilder.annotations(annotations);

        // Complexity
        int linesOfCode = calculateConstructorLinesOfCode(constructorDecl);
        int complexity = calculateConstructorComplexity(constructorDecl);

        constructorBuilder.linesOfCode(linesOfCode)
                .cyclomaticComplexity(complexity);

        return constructorBuilder.build();
    }

    /**
     * Analyze annotations
     */
    private List<AnnotationInfo> analyzeAnnotations(List<AnnotationExpr> annotationExprs) {
        return annotationExprs.stream()
                .map(this::analyzeAnnotation)
                .collect(Collectors.toList());
    }

    /**
     * Analyze single annotation
     */
    private AnnotationInfo analyzeAnnotation(AnnotationExpr annotationExpr) {
        AnnotationInfo.Builder annotationBuilder = AnnotationInfo.builder();

        String name = annotationExpr.getNameAsString();
        annotationBuilder.name(name);

        // Determine annotation type and scope
        AnnotationInfo.AnnotationType type = determineAnnotationType(name);
        annotationBuilder.annotationType(type);

        AnnotationInfo.AnnotationScope scope = determineAnnotationScope(name);
        annotationBuilder.scope(scope);

        // Extract parameters/values
        Map<String, String> parameters = new HashMap<>();
        if (annotationExpr instanceof SingleMemberAnnotationExpr) {
            SingleMemberAnnotationExpr singleMember = (SingleMemberAnnotationExpr) annotationExpr;
            parameters.put("value", singleMember.getMemberValue().toString());
        } else if (annotationExpr instanceof NormalAnnotationExpr) {
            NormalAnnotationExpr normal = (NormalAnnotationExpr) annotationExpr;
            for (MemberValuePair pair : normal.getPairs()) {
                parameters.put(pair.getNameAsString(), pair.getValue().toString());
            }
        }
        annotationBuilder.parameters(parameters);

        // Generate purpose/description
        String purpose = generateAnnotationPurpose(name, parameters);
        annotationBuilder.purpose(purpose);

        return annotationBuilder.build();
    }

    // === ANALYSIS HELPER METHODS ===

    /**
     * Categorize Spring Boot components
     */
    private SpringComponentAnalysis categorizeSpringComponents(List<ClassInfo> allClasses) {
        List<ClassInfo> controllers = new ArrayList<>();
        List<ClassInfo> services = new ArrayList<>();
        List<ClassInfo> repositories = new ArrayList<>();
        List<ClassInfo> entities = new ArrayList<>();
        List<ClassInfo> configurations = new ArrayList<>();
        List<ClassInfo> components = new ArrayList<>();

        for (ClassInfo classInfo : allClasses) {
            String stereotype = classInfo.getSpringStereotype();
            if (stereotype != null) {
                switch (stereotype) {
                    case "RestController", "Controller" -> controllers.add(classInfo);
                    case "Service" -> services.add(classInfo);
                    case "Repository" -> repositories.add(classInfo);
                    case "Entity" -> entities.add(classInfo);
                    case "Configuration" -> configurations.add(classInfo);
                    case "Component" -> components.add(classInfo);
                }
            }
        }

        return new SpringComponentAnalysis(
                controllers, services, repositories, entities, configurations, components
        );
    }

    /**
     * Analyze REST endpoints
     */
    private List<EndpointInfo> analyzeRestEndpoints(List<ClassInfo> allClasses, DocGenConfig config) {
        return allClasses.stream()
                .filter(ClassInfo::isController)
                .flatMap(controller -> controller.getEndpoints().stream())
                .collect(Collectors.toList());
    }

    /**
     * Extract endpoints from class
     */
    private List<EndpointInfo> extractClassEndpoints(TypeDeclaration<?> typeDecl, String packageName) {
        List<EndpointInfo> endpoints = new ArrayList<>();

        // Check if class is a controller
        boolean isController = typeDecl.getAnnotations().stream()
                .anyMatch(ann -> {
                    String name = ann.getNameAsString();
                    return "Controller".equals(name) || "RestController".equals(name);
                });

        if (!isController) {
            return endpoints;
        }

        // Extract base path from class-level RequestMapping
        String basePath = extractBasePath(typeDecl);
        String controllerName = typeDecl.getNameAsString();

        // Analyze methods for endpoints
        typeDecl.findAll(MethodDeclaration.class).forEach(method -> {
            EndpointInfo endpoint = analyzeMethodEndpoint(method);
            if (endpoint != null) {
                // Combine base path with method path
                String fullPath = combinePaths(basePath, endpoint.getPath());

                EndpointInfo fullEndpoint = EndpointInfo.builder()
                        .path(fullPath)
                        .httpMethod(endpoint.getHttpMethod())
                        .methodName(endpoint.getMethodName())
                        .controllerName(controllerName)
                        .description(endpoint.getDescription())
                        .parameters(endpoint.getParameters())
                        .returnType(endpoint.getReturnType())
                        .requestBodyType(endpoint.getRequestBodyType())
                        .responseContentType(endpoint.getResponseContentType())
                        .produces(endpoint.getProduces())
                        .consumes(endpoint.getConsumes())
                        .authenticated(endpoint.isAuthenticated())
                        .deprecated(endpoint.isDeprecated())
                        .build();

                endpoints.add(fullEndpoint);
            }
        });

        return endpoints;
    }

    /**
     * Analyze method for REST endpoint
     */
    private EndpointInfo analyzeMethodEndpoint(MethodDeclaration method) {
        // Check for REST mapping annotations
        Optional<AnnotationExpr> mappingAnnotation = method.getAnnotations().stream()
                .filter(ann -> SPRING_WEB_ANNOTATIONS.contains(ann.getNameAsString()))
                .findFirst();

        if (mappingAnnotation.isEmpty()) {
            return null;
        }

        AnnotationExpr annotation = mappingAnnotation.get();
        String annotationName = annotation.getNameAsString();

        EndpointInfo.Builder endpointBuilder = EndpointInfo.builder();

        // Determine HTTP method
        String httpMethod = mapAnnotationToHttpMethod(annotationName);
        endpointBuilder.httpMethod(httpMethod);

        // Extract path
        String path = extractPathFromAnnotation(annotation);
        endpointBuilder.path(path);

        // Method information
        endpointBuilder.methodName(method.getNameAsString())
                .returnType(method.getTypeAsString());

        // Description from JavaDoc
        method.getJavadocComment()
                .map(JavadocComment::getContent)
                .ifPresent(endpointBuilder::description);

        // Analyze parameters
        List<EndpointInfo.ParameterInfo> parameters = method.getParameters().stream()
                .map(param -> analyzeEndpointParameter(param))
                .collect(Collectors.toList());
        endpointBuilder.parameters(parameters);

        // Check for authentication requirements
        boolean authenticated = method.getAnnotations().stream()
                .anyMatch(ann -> "PreAuthorize".equals(ann.getNameAsString()) ||
                        "Secured".equals(ann.getNameAsString()));
        endpointBuilder.authenticated(authenticated);

        // Check if deprecated
        boolean deprecated = method.getAnnotations().stream()
                .anyMatch(ann -> "Deprecated".equals(ann.getNameAsString()));
        endpointBuilder.deprecated(deprecated);

        // Extract produces/consumes
        extractProducesConsumes(annotation, endpointBuilder);

        return endpointBuilder.build();
    }

    // === QUALITY ANALYSIS METHODS ===

    private DocumentationAnalysis analyzeDocumentationCoverage(ProjectInfo projectInfo) {
        List<ClassInfo> allClasses = projectInfo.getAllClasses();

        int documentedClasses = 0;
        int documentedMethods = 0;
        int documentedFields = 0;
        int totalMethods = 0;
        int totalFields = 0;

        for (ClassInfo classInfo : allClasses) {
            if (classInfo.hasJavadoc()) documentedClasses++;

            for (MethodInfo method : classInfo.getMethods()) {
                totalMethods++;
                if (method.hasJavadoc()) documentedMethods++;
            }

            for (FieldInfo field : classInfo.getPublicFields()) {
                totalFields++;
                if (field.hasJavadoc()) documentedFields++;
            }
        }

        double overallCoverage = 0.0;
        int totalElements = allClasses.size() + totalMethods + totalFields;
        int documentedElements = documentedClasses + documentedMethods + documentedFields;

        if (totalElements > 0) {
            overallCoverage = (double) documentedElements / totalElements * 100.0;
        }

        return new DocumentationAnalysis(
                overallCoverage, documentedClasses, allClasses.size(),
                documentedMethods, totalMethods, documentedFields, totalFields
        );
    }

    private ComplexityAnalysis analyzeComplexity(ProjectInfo projectInfo) {
        List<ClassInfo> allClasses = projectInfo.getAllClasses();

        int totalComplexity = 0;
        int maxComplexity = 0;
        int methodCount = 0;
        int totalLinesOfCode = 0;

        for (ClassInfo classInfo : allClasses) {
            totalLinesOfCode += classInfo.getLinesOfCode();

            for (MethodInfo method : classInfo.getMethods()) {
                int methodComplexity = method.getCyclomaticComplexity();
                totalComplexity += methodComplexity;
                maxComplexity = Math.max(maxComplexity, methodComplexity);
                methodCount++;
            }
        }

        double averageComplexity = methodCount > 0 ? (double) totalComplexity / methodCount : 0.0;

        return new ComplexityAnalysis(
                averageComplexity, maxComplexity, totalComplexity, totalLinesOfCode
        );
    }

    private CodeQualityAnalysis analyzeCodeQuality(ProjectInfo projectInfo) {
        // Simplified quality analysis - in real implementation would use tools like SonarQube
        double maintainability = 8.0; // Would be calculated from actual metrics
        double reliability = 7.5;
        double overallQuality = (maintainability + reliability) / 2.0;

        return new CodeQualityAnalysis(
                overallQuality, maintainability, reliability, 0.0, 0
        );
    }

    private ArchitectureAnalysis analyzeArchitecture(ProjectInfo projectInfo) {
        // Simplified architecture analysis
        double cohesion = calculateCohesionScore(projectInfo);
        double coupling = calculateCouplingScore(projectInfo);

        return new ArchitectureAnalysis(
                cohesion, coupling, 0, 0, 0.5, 0.3
        );
    }

    private IssueAnalysis detectCodeIssues(ProjectInfo projectInfo) {
        List<QualityMetrics.QualityIssue> issues = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();

        // Simple issue detection
        int criticalIssues = 0;
        int majorIssues = 0;
        int minorIssues = 0;
        int infoIssues = 0;

        // Check for missing documentation
        if (projectInfo.getAllClasses().stream().anyMatch(c -> !c.hasJavadoc())) {
            issues.add(new QualityMetrics.QualityIssue(
                    QualityMetrics.IssueSeverity.MINOR, "Documentation",
                    "JAVADOC001", "Missing class documentation",
                    "", 0, 0, "Add JavaDoc comments to classes", 15.0
            ));
            minorIssues++;
            recommendations.add("Add JavaDoc documentation to classes");
        }

        return new IssueAnalysis(
                criticalIssues, majorIssues, minorIssues, infoIssues, issues, recommendations
        );
    }

    // === CALCULATION HELPER METHODS ===

    private double calculateOverallQualityScore(DocumentationAnalysis docAnalysis,
                                                ComplexityAnalysis complexityAnalysis,
                                                CodeQualityAnalysis qualityAnalysis,
                                                IssueAnalysis issueAnalysis) {

        double docScore = Math.min(10.0, docAnalysis.getOverallCoverage() / 10.0);
        double complexityScore = Math.max(0.0, 10.0 - (complexityAnalysis.getAverageComplexity() - 1.0));
        double qualityScore = qualityAnalysis.getOverallQuality();
        double issueScore = Math.max(0.0, 10.0 - (issueAnalysis.getCriticalIssues() * 2 +
                issueAnalysis.getMajorIssues()));

        return (docScore + complexityScore + qualityScore + issueScore) / 4.0;
    }

    private TechnicalDebtAnalysis calculateTechnicalDebt(ComplexityAnalysis complexityAnalysis,
                                                         CodeQualityAnalysis qualityAnalysis,
                                                         IssueAnalysis issueAnalysis) {

        // Simplified debt calculation
        long debtMinutes = (long) (complexityAnalysis.getAverageComplexity() * 30 +
                issueAnalysis.getCriticalIssues() * 60 +
                issueAnalysis.getMajorIssues() * 30);

        String debtRating = debtMinutes < 240 ? "A" :
                debtMinutes < 480 ? "B" :
                        debtMinutes < 960 ? "C" :
                                debtMinutes < 1920 ? "D" : "E";

        String maintainabilityRating = qualityAnalysis.getMaintainabilityScore() >= 8.0 ? "A" :
                qualityAnalysis.getMaintainabilityScore() >= 6.0 ? "B" :
                        qualityAnalysis.getMaintainabilityScore() >= 4.0 ? "C" :
                                qualityAnalysis.getMaintainabilityScore() >= 2.0 ? "D" : "E";

        return new TechnicalDebtAnalysis(debtMinutes, debtRating, maintainabilityRating);
    }

    // === UTILITY METHODS ===

    private String detectBuildTool(Path projectPath) {
        if (Files.exists(projectPath.resolve("pom.xml"))) {
            return "Maven";
        } else if (Files.exists(projectPath.resolve("build.gradle")) ||
                Files.exists(projectPath.resolve("build.gradle.kts"))) {
            return "Gradle";
        }
        return "Unknown";
    }

    private boolean detectSpringBootProject(Map<Path, CompilationUnit> compilationUnits) {
        return compilationUnits.values().stream()
                .anyMatch(cu -> cu.findAll(AnnotationExpr.class).stream()
                        .anyMatch(ann -> SPRING_BOOT_ANNOTATIONS.contains(ann.getNameAsString())));
    }

    private String determineBasePackage(Set<String> packages) {
        if (packages.isEmpty()) return "";

        // Find common prefix of all packages
        String first = packages.iterator().next();
        String basePackage = first;

        for (String pkg : packages) {
            while (!pkg.startsWith(basePackage) && !basePackage.isEmpty()) {
                int lastDot = basePackage.lastIndexOf('.');
                if (lastDot == -1) {
                    basePackage = "";
                    break;
                }
                basePackage = basePackage.substring(0, lastDot);
            }
        }

        return basePackage;
    }

    private ProjectMetadata extractProjectMetadata(Path projectPath, String buildTool) {
        // Simplified metadata extraction - would parse pom.xml/build.gradle in real implementation
        String projectName = projectPath.getFileName().toString();

        return new ProjectMetadata(
                projectName, "1.0.0", "Generated by DocGenCLI", "17",
                null, Set.of(), Set.of()
        );
    }

    // === COMPLEXITY CALCULATION METHODS ===

    private int calculateLinesOfCode(TypeDeclaration<?> typeDecl) {
        return typeDecl.getRange()
                .map(range -> range.end.line - range.begin.line + 1)
                .orElse(0);
    }

    private int calculateMethodLinesOfCode(MethodDeclaration method) {
        return method.getRange()
                .map(range -> range.end.line - range.begin.line + 1)
                .orElse(0);
    }

    private int calculateConstructorLinesOfCode(ConstructorDeclaration constructor) {
        return constructor.getRange()
                .map(range -> range.end.line - range.begin.line + 1)
                .orElse(0);
    }

    private int calculateCyclomaticComplexity(MethodDeclaration method) {
        // Simplified complexity calculation
        int complexity = 1; // Base complexity

        // Count decision points
        complexity += method.findAll(com.github.javaparser.ast.stmt.IfStmt.class).size();
        complexity += method.findAll(com.github.javaparser.ast.stmt.WhileStmt.class).size();
        complexity += method.findAll(com.github.javaparser.ast.stmt.ForStmt.class).size();
        complexity += method.findAll(com.github.javaparser.ast.stmt.ForEachStmt.class).size();
        complexity += method.findAll(com.github.javaparser.ast.stmt.SwitchStmt.class).size();
        complexity += method.findAll(com.github.javaparser.ast.stmt.TryStmt.class).size();
        complexity += method.findAll(com.github.javaparser.ast.stmt.CatchClause.class).size();

        return complexity;
    }

    private int calculateConstructorComplexity(ConstructorDeclaration constructor) {
        // Similar to method complexity calculation
        return 1; // Simplified for now
    }

    private int calculateClassComplexity(List<MethodInfo> methods) {
        return methods.stream()
                .mapToInt(MethodInfo::getCyclomaticComplexity)
                .sum();
    }

    private double calculateCohesionScore(ProjectInfo projectInfo) {
        // Simplified cohesion calculation
        return 7.5;
    }

    private double calculateCouplingScore(ProjectInfo projectInfo) {
        // Simplified coupling calculation
        return 3.2;
    }

    // === ANNOTATION ANALYSIS METHODS ===

    private AnnotationInfo.AnnotationType determineAnnotationType(String name) {
        if (SPRING_BOOT_ANNOTATIONS.contains(name)) return AnnotationInfo.AnnotationType.SPRING;
        if (SPRING_DATA_ANNOTATIONS.contains(name)) return AnnotationInfo.AnnotationType.PERSISTENCE;
        if (SPRING_WEB_ANNOTATIONS.contains(name)) return AnnotationInfo.AnnotationType.WEB;
        if (name.startsWith("Valid") || name.endsWith("Valid")) return AnnotationInfo.AnnotationType.VALIDATION;
        if (name.equals("Override") || name.equals("Deprecated")) return AnnotationInfo.AnnotationType.JAVA_STANDARD;
        return AnnotationInfo.AnnotationType.CUSTOM;
    }

    private AnnotationInfo.AnnotationScope determineAnnotationScope(String name) {
        if (Set.of("Entity", "Table", "Controller", "Service", "Repository", "Component").contains(name)) {
            return AnnotationInfo.AnnotationScope.TYPE;
        }
        if (Set.of("RequestMapping", "GetMapping", "PostMapping", "Test").contains(name)) {
            return AnnotationInfo.AnnotationScope.METHOD;
        }
        if (Set.of("PathVariable", "RequestParam", "RequestBody", "Autowired").contains(name)) {
            return AnnotationInfo.AnnotationScope.PARAMETER;
        }
        return AnnotationInfo.AnnotationScope.FIELD;
    }

    private String generateAnnotationPurpose(String name, Map<String, String> parameters) {
        return switch (name) {
            case "Controller" -> "Marks class as Spring MVC controller";
            case "RestController" -> "Marks class as REST API controller";
            case "Service" -> "Marks class as service layer component";
            case "Repository" -> "Marks class as data access layer component";
            case "Entity" -> "Marks class as JPA entity";
            case "RequestMapping" -> "Maps HTTP requests to handler methods";
            case "GetMapping" -> "Maps HTTP GET requests to handler methods";
            case "PostMapping" -> "Maps HTTP POST requests to handler methods";
            default -> "Custom annotation: " + name;
        };
    }

    // === ENDPOINT ANALYSIS METHODS ===

    private String extractBasePath(TypeDeclaration<?> typeDecl) {
        return typeDecl.getAnnotations().stream()
                .filter(ann -> "RequestMapping".equals(ann.getNameAsString()))
                .findFirst()
                .map(this::extractPathFromAnnotation)
                .orElse("");
    }

    private String extractPathFromAnnotation(AnnotationExpr annotation) {
        if (annotation instanceof SingleMemberAnnotationExpr) {
            SingleMemberAnnotationExpr single = (SingleMemberAnnotationExpr) annotation;
            return cleanPath(single.getMemberValue().toString());
        } else if (annotation instanceof NormalAnnotationExpr) {
            NormalAnnotationExpr normal = (NormalAnnotationExpr) annotation;
            return normal.getPairs().stream()
                    .filter(pair -> "value".equals(pair.getNameAsString()) ||
                            "path".equals(pair.getNameAsString()))
                    .findFirst()
                    .map(pair -> cleanPath(pair.getValue().toString()))
                    .orElse("");
        }
        return "";
    }

    private String cleanPath(String path) {
        if (path.startsWith("\"") && path.endsWith("\"")) {
            path = path.substring(1, path.length() - 1);
        }
        if (!path.startsWith("/")) {
            path = "/" + path;
        }
        return path;
    }

    private String combinePaths(String basePath, String methodPath) {
        if (basePath.isEmpty()) return methodPath;
        if (methodPath.isEmpty()) return basePath;

        String combined = basePath;
        if (!combined.endsWith("/")) combined += "/";
        if (methodPath.startsWith("/")) methodPath = methodPath.substring(1);

        return combined + methodPath;
    }

    private String mapAnnotationToHttpMethod(String annotationName) {
        return switch (annotationName) {
            case "GetMapping" -> "GET";
            case "PostMapping" -> "POST";
            case "PutMapping" -> "PUT";
            case "DeleteMapping" -> "DELETE";
            case "PatchMapping" -> "PATCH";
            case "RequestMapping" -> "GET"; // Default
            default -> "GET";
        };
    }

    private EndpointInfo.ParameterInfo analyzeEndpointParameter(com.github.javaparser.ast.body.Parameter param) {
        String name = param.getNameAsString();
        String type = param.getTypeAsString();

        EndpointInfo.ParameterType parameterType = EndpointInfo.ParameterType.QUERY; // Default

        for (AnnotationExpr annotation : param.getAnnotations()) {
            String annotationName = annotation.getNameAsString();
            parameterType = switch (annotationName) {
                case "PathVariable" -> EndpointInfo.ParameterType.PATH;
                case "RequestBody" -> EndpointInfo.ParameterType.BODY;
                case "RequestHeader" -> EndpointInfo.ParameterType.HEADER;
                default -> EndpointInfo.ParameterType.QUERY;
            };
        }

        boolean required = true; // Default
        String defaultValue = null;

        return new EndpointInfo.ParameterInfo(name, type, parameterType, required, defaultValue, null);
    }

    private void extractProducesConsumes(AnnotationExpr annotation, EndpointInfo.Builder builder) {
        if (annotation instanceof NormalAnnotationExpr) {
            NormalAnnotationExpr normal = (NormalAnnotationExpr) annotation;

            normal.getPairs().stream()
                    .filter(pair -> "produces".equals(pair.getNameAsString()))
                    .findFirst()
                    .map(pair -> pair.getValue().toString())
                    .ifPresent(produces -> builder.produces(List.of(cleanPath(produces))));

            normal.getPairs().stream()
                    .filter(pair -> "consumes".equals(pair.getNameAsString()))
                    .findFirst()
                    .map(pair -> pair.getValue().toString())
                    .ifPresent(consumes -> builder.consumes(List.of(cleanPath(consumes))));
        }
    }

    private ProjectInfo buildProjectInfo(DocGenConfig config,
                                         ProjectStructureInfo structureInfo,
                                         List<ClassInfo> allClasses,
                                         SpringComponentAnalysis componentAnalysis,
                                         List<EndpointInfo> endpoints) {

        return ProjectInfo.builder()
                .projectName(structureInfo.getProjectName())
                .version(structureInfo.getVersion())
                .description(structureInfo.getDescription())
                .projectPath(config.getProjectPath())
                .springBootProject(structureInfo.isSpringBootProject())
                .buildTool(structureInfo.getBuildTool())
                .javaVersion(structureInfo.getJavaVersion())
                .springBootVersion(structureInfo.getSpringBootVersion())
                .springModules(structureInfo.getSpringModules())
                .basePackage(structureInfo.getBasePackage())
                .packages(structureInfo.getPackages())
                .allClasses(allClasses)
                .controllers(componentAnalysis.getControllers())
                .services(componentAnalysis.getServices())
                .repositories(componentAnalysis.getRepositories())
                .entities(componentAnalysis.getEntities())
                .configurations(componentAnalysis.getConfigurations())
                .components(componentAnalysis.getComponents())
                .endpoints(endpoints)
                .dependencies(structureInfo.getDependencies())
                .technologies(detectTechnologies(structureInfo, componentAnalysis))
                .build();
    }

    private Set<String> detectTechnologies(ProjectStructureInfo structureInfo,
                                           SpringComponentAnalysis componentAnalysis) {
        Set<String> technologies = new HashSet<>();

        if (structureInfo.isSpringBootProject()) {
            technologies.add("Spring Boot");
            if (!componentAnalysis.getControllers().isEmpty()) {
                technologies.add("Spring Web");
            }
            if (!componentAnalysis.getRepositories().isEmpty()) {
                technologies.add("Spring Data");
            }
            if (!componentAnalysis.getEntities().isEmpty()) {
                technologies.add("JPA");
            }
        }

        return technologies;
    }

    // === NESTED CLASSES FOR ANALYSIS RESULTS ===

    private static class ProjectStructureInfo {
        private final String projectName;
        private final String version;
        private final String description;
        private final String buildTool;
        private final String javaVersion;
        private final String springBootVersion;
        private final boolean isSpringBootProject;
        private final String basePackage;
        private final Set<String> packages;
        private final Set<String> dependencies;
        private final Set<String> springModules;

        public ProjectStructureInfo(String projectName, String version, String description,
                                    String buildTool, String javaVersion, String springBootVersion,
                                    boolean isSpringBootProject, String basePackage, Set<String> packages,
                                    Set<String> dependencies, Set<String> springModules) {
            this.projectName = projectName;
            this.version = version;
            this.description = description;
            this.buildTool = buildTool;
            this.javaVersion = javaVersion;
            this.springBootVersion = springBootVersion;
            this.isSpringBootProject = isSpringBootProject;
            this.basePackage = basePackage;
            this.packages = packages;
            this.dependencies = dependencies;
            this.springModules = springModules;
        }

        // Getters
        public String getProjectName() { return projectName; }
        public String getVersion() { return version; }
        public String getDescription() { return description; }
        public String getBuildTool() { return buildTool; }
        public String getJavaVersion() { return javaVersion; }
        public String getSpringBootVersion() { return springBootVersion; }
        public boolean isSpringBootProject() { return isSpringBootProject; }
        public String getBasePackage() { return basePackage; }
        public Set<String> getPackages() { return packages; }
        public Set<String> getDependencies() { return dependencies; }
        public Set<String> getSpringModules() { return springModules; }
    }

    private static class SpringComponentAnalysis {
        private final List<ClassInfo> controllers;
        private final List<ClassInfo> services;
        private final List<ClassInfo> repositories;
        private final List<ClassInfo> entities;
        private final List<ClassInfo> configurations;
        private final List<ClassInfo> components;

        public SpringComponentAnalysis(List<ClassInfo> controllers, List<ClassInfo> services,
                                       List<ClassInfo> repositories, List<ClassInfo> entities,
                                       List<ClassInfo> configurations, List<ClassInfo> components) {
            this.controllers = controllers;
            this.services = services;
            this.repositories = repositories;
            this.entities = entities;
            this.configurations = configurations;
            this.components = components;
        }

        public List<ClassInfo> getControllers() { return controllers; }
        public List<ClassInfo> getServices() { return services; }
        public List<ClassInfo> getRepositories() { return repositories; }
        public List<ClassInfo> getEntities() { return entities; }
        public List<ClassInfo> getConfigurations() { return configurations; }
        public List<ClassInfo> getComponents() { return components; }
    }

    private static class ProjectMetadata {
        private final String projectName;
        private final String version;
        private final String description;
        private final String javaVersion;
        private final String springBootVersion;
        private final Set<String> dependencies;
        private final Set<String> springModules;

        public ProjectMetadata(String projectName, String version, String description,
                               String javaVersion, String springBootVersion,
                               Set<String> dependencies, Set<String> springModules) {
            this.projectName = projectName;
            this.version = version;
            this.description = description;
            this.javaVersion = javaVersion;
            this.springBootVersion = springBootVersion;
            this.dependencies = dependencies;
            this.springModules = springModules;
        }

        public String getProjectName() { return projectName; }
        public String getVersion() { return version; }
        public String getDescription() { return description; }
        public String getJavaVersion() { return javaVersion; }
        public String getSpringBootVersion() { return springBootVersion; }
        public Set<String> getDependencies() { return dependencies; }
        public Set<String> getSpringModules() { return springModules; }
    }

    // Quality analysis result classes
    private static class DocumentationAnalysis {
        private final double overallCoverage;
        private final int documentedClasses;
        private final int totalClasses;
        private final int documentedMethods;
        private final int totalMethods;
        private final int documentedFields;
        private final int totalFields;

        public DocumentationAnalysis(double overallCoverage, int documentedClasses, int totalClasses,
                                     int documentedMethods, int totalMethods,
                                     int documentedFields, int totalFields) {
            this.overallCoverage = overallCoverage;
            this.documentedClasses = documentedClasses;
            this.totalClasses = totalClasses;
            this.documentedMethods = documentedMethods;
            this.totalMethods = totalMethods;
            this.documentedFields = documentedFields;
            this.totalFields = totalFields;
        }

        public double getOverallCoverage() { return overallCoverage; }
        public int getDocumentedClasses() { return documentedClasses; }
        public int getTotalClasses() { return totalClasses; }
        public int getDocumentedMethods() { return documentedMethods; }
        public int getTotalMethods() { return totalMethods; }
        public int getDocumentedFields() { return documentedFields; }
        public int getTotalFields() { return totalFields; }
    }

    private static class ComplexityAnalysis {
        private final double averageComplexity;
        private final int maxComplexity;
        private final int cognitiveComplexity;
        private final int totalLinesOfCode;

        public ComplexityAnalysis(double averageComplexity, int maxComplexity,
                                  int cognitiveComplexity, int totalLinesOfCode) {
            this.averageComplexity = averageComplexity;
            this.maxComplexity = maxComplexity;
            this.cognitiveComplexity = cognitiveComplexity;
            this.totalLinesOfCode = totalLinesOfCode;
        }

        public double getAverageComplexity() { return averageComplexity; }
        public int getMaxComplexity() { return maxComplexity; }
        public int getCognitiveComplexity() { return cognitiveComplexity; }
        public int getTotalLinesOfCode() { return totalLinesOfCode; }
    }

    private static class CodeQualityAnalysis {
        private final double overallQuality;
        private final double maintainabilityScore;
        private final double reliabilityScore;
        private final double duplicationPercentage;
        private final int duplicatedLines;

        public CodeQualityAnalysis(double overallQuality, double maintainabilityScore,
                                   double reliabilityScore, double duplicationPercentage,
                                   int duplicatedLines) {
            this.overallQuality = overallQuality;
            this.maintainabilityScore = maintainabilityScore;
            this.reliabilityScore = reliabilityScore;
            this.duplicationPercentage = duplicationPercentage;
            this.duplicatedLines = duplicatedLines;
        }

        public double getOverallQuality() { return overallQuality; }
        public double getMaintainabilityScore() { return maintainabilityScore; }
        public double getReliabilityScore() { return reliabilityScore; }
        public double getDuplicationPercentage() { return duplicationPercentage; }
        public int getDuplicatedLines() { return duplicatedLines; }
    }

    private static class ArchitectureAnalysis {
        private final double cohesionScore;
        private final double couplingScore;
        private final int packageTangles;
        private final int circularDependencies;
        private final double abstractionLevel;
        private final double instabilityIndex;

        public ArchitectureAnalysis(double cohesionScore, double couplingScore,
                                    int packageTangles, int circularDependencies,
                                    double abstractionLevel, double instabilityIndex) {
            this.cohesionScore = cohesionScore;
            this.couplingScore = couplingScore;
            this.packageTangles = packageTangles;
            this.circularDependencies = circularDependencies;
            this.abstractionLevel = abstractionLevel;
            this.instabilityIndex = instabilityIndex;
        }

        public double getCohesionScore() { return cohesionScore; }
        public double getCouplingScore() { return couplingScore; }
        public int getPackageTangles() { return packageTangles; }
        public int getCircularDependencies() { return circularDependencies; }
        public double getAbstractionLevel() { return abstractionLevel; }
        public double getInstabilityIndex() { return instabilityIndex; }
    }

    private static class IssueAnalysis {
        private final int criticalIssues;
        private final int majorIssues;
        private final int minorIssues;
        private final int infoIssues;
        private final List<QualityMetrics.QualityIssue> issues;
        private final List<String> recommendations;

        public IssueAnalysis(int criticalIssues, int majorIssues, int minorIssues,
                             int infoIssues, List<QualityMetrics.QualityIssue> issues,
                             List<String> recommendations) {
            this.criticalIssues = criticalIssues;
            this.majorIssues = majorIssues;
            this.minorIssues = minorIssues;
            this.infoIssues = infoIssues;
            this.issues = issues;
            this.recommendations = recommendations;
        }

        public int getCriticalIssues() { return criticalIssues; }
        public int getMajorIssues() { return majorIssues; }
        public int getMinorIssues() { return minorIssues; }
        public int getInfoIssues() { return infoIssues; }
        public List<QualityMetrics.QualityIssue> getIssues() { return issues; }
        public List<String> getRecommendations() { return recommendations; }
    }

    private static class TechnicalDebtAnalysis {
        private final long debtMinutes;
        private final String debtRating;
        private final String maintainabilityRating;

        public TechnicalDebtAnalysis(long debtMinutes, String debtRating, String maintainabilityRating) {
            this.debtMinutes = debtMinutes;
            this.debtRating = debtRating;
            this.maintainabilityRating = maintainabilityRating;
        }

        public long getDebtMinutes() { return debtMinutes; }
        public String getDebtRating() { return debtRating; }
        public String getMaintainabilityRating() { return maintainabilityRating; }
    }
}
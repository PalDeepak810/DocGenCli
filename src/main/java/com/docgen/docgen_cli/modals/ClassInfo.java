package com.docgen.docgen_cli.modals;

import java.nio.file.Path;
import java.util.*;

/**
 * Comprehensive class information model for Java classes.
 * Contains detailed metadata about class structure, annotations, and relationships.
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public class ClassInfo {

    // Basic class information
    private final String name;
    private final String packageName;
    private final String fullyQualifiedName;
    private final Path filePath;

    // Class characteristics
    private final boolean isInterface;
    private final boolean isAbstract;
    private final boolean isEnum;
    private final boolean isAnnotation;
    private final boolean isRecord;
    private final boolean isPublic;
    private final boolean isPrivate;
    private final boolean isProtected;
    private final boolean isStatic;
    private final boolean isFinal;

    // Modifiers
    private final Set<String> modifiers;

    // Documentation
    private final String javadoc;
    private final String description; // AI-enhanced description

    // Class relationships
    private final String superClass;
    private final List<String> interfaces;
    private final List<String> innerClasses;

    // Class members
    private final List<FieldInfo> fields;
    private final List<MethodInfo> methods;
    private final List<ConstructorInfo> constructors;
    private final List<AnnotationInfo> annotations;

    // Spring-specific information
    private final String springStereotype; // @Controller, @Service, etc.
    private final List<EndpointInfo> endpoints; // For controllers

    // Code quality metrics
    private final int linesOfCode;
    private final int cyclomaticComplexity;
    private final double documentationCoverage;

    // Dependencies
    private final Set<String> imports;
    private final Set<String> dependencies; // Classes this class depends on

    // Private constructor - use Builder
    private ClassInfo(Builder builder) {
        this.name = builder.name;
        this.packageName = builder.packageName;
        this.fullyQualifiedName = packageName.isEmpty() ? name : packageName + "." + name;
        this.filePath = builder.filePath;

        this.isInterface = builder.isInterface;
        this.isAbstract = builder.isAbstract;
        this.isEnum = builder.isEnum;
        this.isAnnotation = builder.isAnnotation;
        this.isRecord = builder.isRecord;
        this.isPublic = builder.isPublic;
        this.isPrivate = builder.isPrivate;
        this.isProtected = builder.isProtected;
        this.isStatic = builder.isStatic;
        this.isFinal = builder.isFinal;

        this.modifiers = Set.copyOf(builder.modifiers);
        this.javadoc = builder.javadoc;
        this.description = builder.description;

        this.superClass = builder.superClass;
        this.interfaces = List.copyOf(builder.interfaces);
        this.innerClasses = List.copyOf(builder.innerClasses);

        this.fields = List.copyOf(builder.fields);
        this.methods = List.copyOf(builder.methods);
        this.constructors = List.copyOf(builder.constructors);
        this.annotations = List.copyOf(builder.annotations);

        this.springStereotype = detectSpringStereotype(builder.annotations);
        this.endpoints = List.copyOf(builder.endpoints);

        this.linesOfCode = builder.linesOfCode;
        this.cyclomaticComplexity = builder.cyclomaticComplexity;
        this.documentationCoverage = calculateDocumentationCoverage();

        this.imports = Set.copyOf(builder.imports);
        this.dependencies = Set.copyOf(builder.dependencies);
    }

    // === GETTERS ===

    // Basic information
    public String getName() { return name; }
    public String getPackageName() { return packageName; }
    public String getFullyQualifiedName() { return fullyQualifiedName; }
    public Path getFilePath() { return filePath; }

    // Class characteristics
    public boolean isInterface() { return isInterface; }
    public boolean isAbstract() { return isAbstract; }
    public boolean isEnum() { return isEnum; }
    public boolean isAnnotation() { return isAnnotation; }
    public boolean isRecord() { return isRecord; }
    public boolean isPublic() { return isPublic; }
    public boolean isPrivate() { return isPrivate; }
    public boolean isProtected() { return isProtected; }
    public boolean isStatic() { return isStatic; }
    public boolean isFinal() { return isFinal; }

    public boolean isConcrete() { return !isAbstract && !isInterface; }
    public boolean isAccessible() { return isPublic || isProtected; }

    // Modifiers and documentation
    public Set<String> getModifiers() { return modifiers; }
    public String getJavadoc() { return javadoc; }
    public String getDescription() { return description; }
    public boolean hasJavadoc() { return javadoc != null && !javadoc.trim().isEmpty(); }

    // Relationships
    public String getSuperClass() { return superClass; }
    public List<String> getInterfaces() { return interfaces; }
    public List<String> getInnerClasses() { return innerClasses; }
    public boolean hasSuperClass() { return superClass != null && !superClass.isEmpty(); }
    public boolean hasInterfaces() { return !interfaces.isEmpty(); }

    // Members
    public List<FieldInfo> getFields() { return fields; }
    public List<MethodInfo> getMethods() { return methods; }
    public List<ConstructorInfo> getConstructors() { return constructors; }
    public List<AnnotationInfo> getAnnotations() { return annotations; }

    // Counts for convenience
    public int getFieldCount() { return fields.size(); }
    public int getMethodCount() { return methods.size(); }
    public int getConstructorCount() { return constructors.size(); }
    public int getAnnotationCount() { return annotations.size(); }
    public int getTotalMemberCount() { return fields.size() + methods.size(); }

    // Spring information
    public String getSpringStereotype() { return springStereotype; }
    public List<EndpointInfo> getEndpoints() { return endpoints; }
    public boolean isSpringComponent() { return springStereotype != null; }
    public boolean isController() { return "Controller".equals(springStereotype) || "RestController".equals(springStereotype); }
    public boolean isService() { return "Service".equals(springStereotype); }
    public boolean isRepository() { return "Repository".equals(springStereotype); }
    public boolean isEntity() { return "Entity".equals(springStereotype); }
    public boolean isConfiguration() { return "Configuration".equals(springStereotype); }

    // Quality metrics
    public int getLinesOfCode() { return linesOfCode; }
    public int getCyclomaticComplexity() { return cyclomaticComplexity; }
    public double getDocumentationCoverage() { return documentationCoverage; }

    // Dependencies
    public Set<String> getImports() { return imports; }
    public Set<String> getDependencies() { return dependencies; }

    // === CONVENIENCE METHODS ===

    /**
     * Get all public methods
     */
    public List<MethodInfo> getPublicMethods() {
        return methods.stream()
                .filter(MethodInfo::isPublic)
                .toList();
    }

    /**
     * Get all public fields
     */
    public List<FieldInfo> getPublicFields() {
        return fields.stream()
                .filter(FieldInfo::isPublic)
                .toList();
    }

    /**
     * Get methods with specific annotation
     */
    public List<MethodInfo> getMethodsWithAnnotation(String annotationName) {
        return methods.stream()
                .filter(method -> method.hasAnnotation(annotationName))
                .toList();
    }

    /**
     * Get fields with specific annotation
     */
    public List<FieldInfo> getFieldsWithAnnotation(String annotationName) {
        return fields.stream()
                .filter(field -> field.hasAnnotation(annotationName))
                .toList();
    }

    /**
     * Check if class has specific annotation
     */
    public boolean hasAnnotation(String annotationName) {
        return annotations.stream()
                .anyMatch(ann -> ann.getName().equals(annotationName) ||
                        ann.getName().endsWith("." + annotationName));
    }

    /**
     * Get annotation by name
     */
    public Optional<AnnotationInfo> getAnnotation(String annotationName) {
        return annotations.stream()
                .filter(ann -> ann.getName().equals(annotationName) ||
                        ann.getName().endsWith("." + annotationName))
                .findFirst();
    }

    /**
     * Check if this is a Spring Boot main class
     */
    public boolean isSpringBootApplication() {
        return hasAnnotation("SpringBootApplication");
    }

    /**
     * Check if this is a test class
     */
    public boolean isTestClass() {
        return name.endsWith("Test") || name.endsWith("Tests") ||
                hasAnnotation("Test") || hasAnnotation("TestClass") ||
                (filePath != null && filePath.toString().contains("/test/"));
    }

    /**
     * Get REST endpoints (for controllers)
     */
    public List<EndpointInfo> getRestEndpoints() {
        return endpoints;
    }

    /**
     * Check if class has REST endpoints
     */
    public boolean hasRestEndpoints() {
        return !endpoints.isEmpty();
    }

    /**
     * Get getter methods
     */
    public List<MethodInfo> getGetterMethods() {
        return methods.stream()
                .filter(MethodInfo::isGetter)
                .toList();
    }

    /**
     * Get setter methods
     */
    public List<MethodInfo> getSetterMethods() {
        return methods.stream()
                .filter(MethodInfo::isSetter)
                .toList();
    }

    /**
     * Get business logic methods (non-accessor methods)
     */
    public List<MethodInfo> getBusinessMethods() {
        return methods.stream()
                .filter(method -> !method.isAccessor())
                .toList();
    }

    /**
     * Get class complexity rating
     */
    public String getComplexityRating() {
        if (cyclomaticComplexity <= 5) return "Low";
        if (cyclomaticComplexity <= 10) return "Moderate";
        if (cyclomaticComplexity <= 20) return "High";
        return "Very High";
    }

    /**
     * Get class size category
     */
    public String getSizeCategory() {
        int totalMembers = fields.size() + methods.size();
        if (totalMembers <= 10) return "Small";
        if (totalMembers <= 25) return "Medium";
        if (totalMembers <= 50) return "Large";
        return "Very Large";
    }

    /**
     * Get class responsibility summary
     */
    public String getResponsibilitySummary() {
        if (isController()) {
            return "Handles HTTP requests and responses for " +
                    (endpoints.isEmpty() ? "web operations" : endpoints.size() + " endpoints");
        } else if (isService()) {
            return "Provides business logic and service operations";
        } else if (isRepository()) {
            return "Manages data persistence and database operations";
        } else if (isEntity()) {
            return "Represents domain model and data structure";
        } else if (isConfiguration()) {
            return "Provides application configuration and bean definitions";
        } else if (isInterface()) {
            return "Defines contract with " + methods.size() + " method" + (methods.size() == 1 ? "" : "s");
        } else if (isEnum()) {
            return "Defines enumerated constants with " + fields.size() + " value" + (fields.size() == 1 ? "" : "s");
        } else if (isRecord()) {
            return "Immutable data record with " + fields.size() + " field" + (fields.size() == 1 ? "" : "s");
        } else {
            return "General purpose class with " + methods.size() + " methods";
        }
    }

    /**
     * Get class type description
     */
    public String getClassType() {
        if (isInterface()) return "interface";
        if (isEnum()) return "enum";
        if (isRecord()) return "record";
        if (isAnnotation()) return "@interface";
        if (isAbstract()) return "abstract class";
        return "class";
    }

    /**
     * Get primary constructor (default or with most parameters)
     */
    public Optional<ConstructorInfo> getPrimaryConstructor() {
        if (constructors.isEmpty()) return Optional.empty();

        // Return public constructor with most parameters
        return constructors.stream()
                .filter(ConstructorInfo::isPublic)
                .max(Comparator.comparingInt(ConstructorInfo::getParameterCount));
    }

    /**
     * Check if class follows JavaBean conventions
     */
    public boolean isJavaBean() {
        // Has default constructor
        boolean hasDefaultConstructor = constructors.stream()
                .anyMatch(c -> c.getParameterCount() == 0 && c.isPublic());

        // Has getter/setter pairs
        List<String> getterProps = getGetterMethods().stream()
                .map(m -> m.getPropertyName().orElse(""))
                .filter(prop -> !prop.isEmpty())
                .toList();

        List<String> setterProps = getSetterMethods().stream()
                .map(m -> m.getPropertyName().orElse(""))
                .filter(prop -> !prop.isEmpty())
                .toList();

        return hasDefaultConstructor && !getterProps.isEmpty() &&
                getterProps.stream().anyMatch(setterProps::contains);
    }

    /**
     * Get validation annotations on class
     */
    public List<AnnotationInfo> getValidationAnnotations() {
        return annotations.stream()
                .filter(ann -> ann.getAnnotationType() == AnnotationInfo.AnnotationType.VALIDATION)
                .toList();
    }

    /**
     * Get JPA/persistence annotations
     */
    public List<AnnotationInfo> getPersistenceAnnotations() {
        return annotations.stream()
                .filter(ann -> ann.getAnnotationType() == AnnotationInfo.AnnotationType.PERSISTENCE)
                .toList();
    }

    /**
     * Check if class is a JPA entity
     */
    public boolean isJpaEntity() {
        return hasAnnotation("Entity") || hasAnnotation("Embeddable") || hasAnnotation("MappedSuperclass");
    }

    /**
     * Check if class is immutable
     */
    public boolean isImmutable() {
        if (isRecord()) return true; // Records are immutable by design

        // Class is final and all fields are final
        return isFinal() && fields.stream().allMatch(FieldInfo::isFinal);
    }

    /**
     * Get dependency injection fields
     */
    public List<FieldInfo> getInjectedFields() {
        return fields.stream()
                .filter(FieldInfo::isInjected)
                .toList();
    }

    /**
     * Get constants (static final fields)
     */
    public List<FieldInfo> getConstants() {
        return fields.stream()
                .filter(field -> field.isStatic() && field.isFinal())
                .toList();
    }

    // === PRIVATE HELPER METHODS ===

    private String detectSpringStereotype(List<AnnotationInfo> annotations) {
        for (AnnotationInfo annotation : annotations) {
            String name = annotation.getName();
            String simpleName = name.contains(".") ? name.substring(name.lastIndexOf(".") + 1) : name;

            switch (simpleName) {
                case "Controller", "RestController" -> { return "RestController"; }
                case "Service" -> { return "Service"; }
                case "Repository" -> { return "Repository"; }
                case "Entity", "Document" -> { return "Entity"; }
                case "Configuration" -> { return "Configuration"; }
                case "Component" -> { return "Component"; }
            }
        }
        return null;
    }

    private double calculateDocumentationCoverage() {
        int documentedItems = 0;
        int totalItems = 1; // The class itself

        // Count class documentation
        if (hasJavadoc()) documentedItems++;

        // Count method documentation
        totalItems += methods.size();
        documentedItems += (int) methods.stream().mapToInt(m -> m.hasJavadoc() ? 1 : 0).sum();

        // Count field documentation (public fields only)
        List<FieldInfo> publicFields = getPublicFields();
        totalItems += publicFields.size();
        documentedItems += (int) publicFields.stream().mapToInt(f -> f.hasJavadoc() ? 1 : 0).sum();

        return totalItems == 0 ? 0.0 : (double) documentedItems / totalItems * 100.0;
    }

    // === BUILDER PATTERN ===

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        // Basic information
        private String name;
        private String packageName = "";
        private Path filePath;

        // Class characteristics
        private boolean isInterface = false;
        private boolean isAbstract = false;
        private boolean isEnum = false;
        private boolean isAnnotation = false;
        private boolean isRecord = false;
        private boolean isPublic = false;
        private boolean isPrivate = false;
        private boolean isProtected = false;
        private boolean isStatic = false;
        private boolean isFinal = false;

        // Collections
        private Set<String> modifiers = new HashSet<>();
        private String javadoc;
        private String description;

        // Relationships
        private String superClass;
        private List<String> interfaces = new ArrayList<>();
        private List<String> innerClasses = new ArrayList<>();

        // Members
        private List<FieldInfo> fields = new ArrayList<>();
        private List<MethodInfo> methods = new ArrayList<>();
        private List<ConstructorInfo> constructors = new ArrayList<>();
        private List<AnnotationInfo> annotations = new ArrayList<>();
        private List<EndpointInfo> endpoints = new ArrayList<>();

        // Metrics
        private int linesOfCode = 0;
        private int cyclomaticComplexity = 1;

        // Dependencies
        private Set<String> imports = new HashSet<>();
        private Set<String> dependencies = new HashSet<>();

        // Basic setters
        public Builder name(String name) { this.name = name; return this; }
        public Builder packageName(String packageName) { this.packageName = packageName; return this; }
        public Builder filePath(Path filePath) { this.filePath = filePath; return this; }

        // Characteristics
        public Builder isInterface(boolean isInterface) { this.isInterface = isInterface; return this; }
        public Builder isAbstract(boolean isAbstract) { this.isAbstract = isAbstract; return this; }
        public Builder isEnum(boolean isEnum) { this.isEnum = isEnum; return this; }
        public Builder isAnnotation(boolean isAnnotation) { this.isAnnotation = isAnnotation; return this; }
        public Builder isRecord(boolean isRecord) { this.isRecord = isRecord; return this; }
        public Builder isPublic(boolean isPublic) { this.isPublic = isPublic; return this; }
        public Builder isPrivate(boolean isPrivate) { this.isPrivate = isPrivate; return this; }
        public Builder isProtected(boolean isProtected) { this.isProtected = isProtected; return this; }
        public Builder isStatic(boolean isStatic) { this.isStatic = isStatic; return this; }
        public Builder isFinal(boolean isFinal) { this.isFinal = isFinal; return this; }

        // Collections
        public Builder modifiers(Set<String> modifiers) { this.modifiers = new HashSet<>(modifiers); return this; }
        public Builder addModifier(String modifier) { this.modifiers.add(modifier); return this; }
        public Builder javadoc(String javadoc) { this.javadoc = javadoc; return this; }
        public Builder description(String description) { this.description = description; return this; }

        // Relationships
        public Builder superClass(String superClass) { this.superClass = superClass; return this; }
        public Builder interfaces(List<String> interfaces) { this.interfaces = new ArrayList<>(interfaces); return this; }
        public Builder addInterface(String interfaceName) { this.interfaces.add(interfaceName); return this; }
        public Builder innerClasses(List<String> innerClasses) { this.innerClasses = new ArrayList<>(innerClasses); return this; }
        public Builder addInnerClass(String innerClass) { this.innerClasses.add(innerClass); return this; }

        // Members
        public Builder fields(List<FieldInfo> fields) { this.fields = new ArrayList<>(fields); return this; }
        public Builder addField(FieldInfo field) { this.fields.add(field); return this; }
        public Builder methods(List<MethodInfo> methods) { this.methods = new ArrayList<>(methods); return this; }
        public Builder addMethod(MethodInfo method) { this.methods.add(method); return this; }
        public Builder constructors(List<ConstructorInfo> constructors) { this.constructors = new ArrayList<>(constructors); return this; }
        public Builder addConstructor(ConstructorInfo constructor) { this.constructors.add(constructor); return this; }
        public Builder annotations(List<AnnotationInfo> annotations) { this.annotations = new ArrayList<>(annotations); return this; }
        public Builder addAnnotation(AnnotationInfo annotation) { this.annotations.add(annotation); return this; }
        public Builder endpoints(List<EndpointInfo> endpoints) { this.endpoints = new ArrayList<>(endpoints); return this; }
        public Builder addEndpoint(EndpointInfo endpoint) { this.endpoints.add(endpoint); return this; }

        // Metrics
        public Builder linesOfCode(int linesOfCode) { this.linesOfCode = linesOfCode; return this; }
        public Builder cyclomaticComplexity(int complexity) { this.cyclomaticComplexity = complexity; return this; }

        // Dependencies
        public Builder imports(Set<String> imports) { this.imports = new HashSet<>(imports); return this; }
        public Builder addImport(String importName) { this.imports.add(importName); return this; }
        public Builder dependencies(Set<String> dependencies) { this.dependencies = new HashSet<>(dependencies); return this; }
        public Builder addDependency(String dependency) { this.dependencies.add(dependency); return this; }

        public ClassInfo build() {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("Class name cannot be null or empty");
            }

            return new ClassInfo(this);
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();

        // Modifiers
        if (isPublic()) sb.append("public ");
        if (isPrivate()) sb.append("private ");
        if (isProtected()) sb.append("protected ");
        if (isAbstract()) sb.append("abstract ");
        if (isFinal()) sb.append("final ");
        if (isStatic()) sb.append("static ");

        // Class type and name
        sb.append(getClassType()).append(" ").append(name);

        // Inheritance
        if (hasSuperClass()) {
            sb.append(" extends ").append(superClass);
        }

        if (hasInterfaces()) {
            sb.append(isInterface() ? " extends " : " implements ");
            sb.append(String.join(", ", interfaces));
        }

        return sb.toString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        ClassInfo classInfo = (ClassInfo) obj;
        return Objects.equals(fullyQualifiedName, classInfo.fullyQualifiedName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fullyQualifiedName);
    }
}
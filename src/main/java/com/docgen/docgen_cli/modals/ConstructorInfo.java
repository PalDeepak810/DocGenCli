package com.docgen.docgen_cli.modals;

import java.util.*;

/**
 * Constructor information model for Java class constructors.
 * Contains detailed metadata about constructor structure, parameters, and behavior.
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public class ConstructorInfo {

    // Basic constructor information
    private final String name; // Usually class name
    private final String signature;

    // Constructor characteristics
    private final boolean isPublic;
    private final boolean isPrivate;
    private final boolean isProtected;

    // Modifiers
    private final Set<String> modifiers;

    // Documentation and description
    private final String javadoc;
    private final String description; // AI-enhanced description

    // Parameters and exceptions
    private final List<ParameterInfo> parameters;
    private final List<String> exceptions;
    private final int parameterCount;

    // Annotations
    private final List<AnnotationInfo> annotations;

    // Spring-specific information
    private final boolean isInjected; // @Autowired constructor

    // Code quality metrics
    private final int linesOfCode;
    private final int cyclomaticComplexity;

    // Constructor categorization
    private final ConstructorType constructorType;

    // Private constructor - use Builder
    private ConstructorInfo(Builder builder) {
        this.name = builder.name;
        this.signature = generateSignature(builder.name, builder.parameters);

        this.isPublic = builder.isPublic;
        this.isPrivate = builder.isPrivate;
        this.isProtected = builder.isProtected;

        this.modifiers = Set.copyOf(builder.modifiers);
        this.javadoc = builder.javadoc;
        this.description = builder.description;

        this.parameters = List.copyOf(builder.parameters);
        this.exceptions = List.copyOf(builder.exceptions);
        this.parameterCount = this.parameters.size();

        this.annotations = List.copyOf(builder.annotations);

        this.isInjected = detectInjection(builder.annotations);

        this.linesOfCode = builder.linesOfCode;
        this.cyclomaticComplexity = builder.cyclomaticComplexity;

        this.constructorType = determineConstructorType();
    }

    // === GETTERS ===

    // Basic information
    public String getName() { return name; }
    public String getSignature() { return signature; }

    // Constructor characteristics
    public boolean isPublic() { return isPublic; }
    public boolean isPrivate() { return isPrivate; }
    public boolean isProtected() { return isProtected; }

    public boolean isAccessible() { return isPublic || isProtected; }
    public boolean isPackagePrivate() { return !isPublic && !isPrivate && !isProtected; }

    // Modifiers and documentation
    public Set<String> getModifiers() { return modifiers; }
    public String getJavadoc() { return javadoc; }
    public String getDescription() { return description; }
    public boolean hasJavadoc() { return javadoc != null && !javadoc.trim().isEmpty(); }

    // Parameters and exceptions
    public List<ParameterInfo> getParameters() { return parameters; }
    public List<String> getExceptions() { return exceptions; }
    public int getParameterCount() { return parameterCount; }
    public boolean hasParameters() { return !parameters.isEmpty(); }
    public boolean hasExceptions() { return !exceptions.isEmpty(); }

    // Annotations
    public List<AnnotationInfo> getAnnotations() { return annotations; }
    public boolean hasAnnotations() { return !annotations.isEmpty(); }

    // Spring information
    public boolean isInjected() { return isInjected; }

    // Quality metrics
    public int getLinesOfCode() { return linesOfCode; }
    public int getCyclomaticComplexity() { return cyclomaticComplexity; }

    // Constructor categorization
    public ConstructorType getConstructorType() { return constructorType; }

    // === CONVENIENCE METHODS ===

    /**
     * Check if constructor has specific annotation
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
     * Check if this is a default constructor (no parameters)
     */
    public boolean isDefaultConstructor() {
        return parameters.isEmpty();
    }

    /**
     * Check if this is a copy constructor
     */
    public boolean isCopyConstructor() {
        return parameters.size() == 1 &&
                parameters.get(0).getType().equals(name);
    }

    /**
     * Get parameter types as array
     */
    public String[] getParameterTypes() {
        return parameters.stream()
                .map(ParameterInfo::getType)
                .toArray(String[]::new);
    }

    /**
     * Get parameter names as array
     */
    public String[] getParameterNames() {
        return parameters.stream()
                .map(ParameterInfo::getName)
                .toArray(String[]::new);
    }

    /**
     * Get parameters with specific annotation
     */
    public List<ParameterInfo> getParametersWithAnnotation(String annotationName) {
        return parameters.stream()
                .filter(param -> param.hasAnnotation(annotationName))
                .toList();
    }

    /**
     * Get complexity rating
     */
    public String getComplexityRating() {
        if (cyclomaticComplexity <= 3) return "Simple";
        if (cyclomaticComplexity <= 7) return "Moderate";
        if (cyclomaticComplexity <= 15) return "Complex";
        return "Very Complex";
    }

    /**
     * Get constructor purpose summary
     */
    public String getPurposeSummary() {
        if (isDefaultConstructor()) {
            return "Default constructor with no parameters";
        } else if (isCopyConstructor()) {
            return "Copy constructor for creating instances from existing objects";
        } else if (isInjected()) {
            return "Dependency injection constructor with " + parameterCount + " dependencies";
        } else if (constructorType == ConstructorType.BUILDER_PATTERN) {
            return "Builder pattern constructor";
        } else if (constructorType == ConstructorType.ALL_ARGS) {
            return "Constructor with all " + parameterCount + " parameters";
        } else {
            return "Constructor with " + parameterCount + " parameter" +
                    (parameterCount == 1 ? "" : "s");
        }
    }

    /**
     * Get visibility level
     */
    public String getVisibilityLevel() {
        if (isPublic()) return "public";
        if (isProtected()) return "protected";
        if (isPrivate()) return "private";
        return "package-private";
    }

    // === PRIVATE HELPER METHODS ===

    private String generateSignature(String constructorName, List<ParameterInfo> params) {
        if (params.isEmpty()) {
            return constructorName + "()";
        }

        StringBuilder sb = new StringBuilder(constructorName).append("(");
        for (int i = 0; i < params.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(params.get(i).getType());
        }
        sb.append(")");

        return sb.toString();
    }

    private boolean detectInjection(List<AnnotationInfo> annotations) {
        return annotations.stream()
                .anyMatch(ann -> {
                    String name = ann.getName();
                    return name.equals("Autowired") || name.equals("Inject") ||
                            name.endsWith(".Autowired") || name.endsWith(".Inject");
                });
    }

    private ConstructorType determineConstructorType() {
        if (isDefaultConstructor()) return ConstructorType.DEFAULT;
        if (isCopyConstructor()) return ConstructorType.COPY;
        if (isInjected()) return ConstructorType.DEPENDENCY_INJECTION;
        if (parameterCount >= 5) return ConstructorType.ALL_ARGS;
        if (hasBuilderPatternIndicators()) return ConstructorType.BUILDER_PATTERN;
        return ConstructorType.PARAMETERIZED;
    }

    private boolean hasBuilderPatternIndicators() {
        // Check if parameters include typical builder pattern types
        return parameters.stream()
                .anyMatch(param -> param.getType().contains("Builder") ||
                        param.getName().equals("builder"));
    }

    // === NESTED CLASSES ===

    /**
     * Constructor parameter information
     */
    public static class ParameterInfo {
        private final String name;
        private final String type;
        private final List<AnnotationInfo> annotations;

        public ParameterInfo(String name, String type, List<AnnotationInfo> annotations) {
            this.name = name;
            this.type = type;
            this.annotations = List.copyOf(annotations);
        }

        public String getName() { return name; }
        public String getType() { return type; }
        public List<AnnotationInfo> getAnnotations() { return annotations; }

        public boolean hasAnnotation(String annotationName) {
            return annotations.stream()
                    .anyMatch(ann -> ann.getName().equals(annotationName) ||
                            ann.getName().endsWith("." + annotationName));
        }

        public Optional<AnnotationInfo> getAnnotation(String annotationName) {
            return annotations.stream()
                    .filter(ann -> ann.getName().equals(annotationName) ||
                            ann.getName().endsWith("." + annotationName))
                    .findFirst();
        }

        @Override
        public String toString() {
            return type + " " + name;
        }
    }

    /**
     * Constructor type enumeration
     */
    public enum ConstructorType {
        DEFAULT("Default Constructor"),
        PARAMETERIZED("Parameterized Constructor"),
        COPY("Copy Constructor"),
        DEPENDENCY_INJECTION("Dependency Injection Constructor"),
        ALL_ARGS("All Arguments Constructor"),
        BUILDER_PATTERN("Builder Pattern Constructor");

        private final String displayName;

        ConstructorType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() { return displayName; }
    }

    // === BUILDER PATTERN ===

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        // Basic information
        private String name;

        // Constructor characteristics
        private boolean isPublic = false;
        private boolean isPrivate = false;
        private boolean isProtected = false;

        // Collections
        private Set<String> modifiers = new HashSet<>();
        private String javadoc;
        private String description;

        // Parameters and exceptions
        private List<ParameterInfo> parameters = new ArrayList<>();
        private List<String> exceptions = new ArrayList<>();

        // Annotations
        private List<AnnotationInfo> annotations = new ArrayList<>();

        // Metrics
        private int linesOfCode = 0;
        private int cyclomaticComplexity = 1;

        // Basic setters
        public Builder name(String name) { this.name = name; return this; }

        // Characteristics
        public Builder isPublic(boolean isPublic) { this.isPublic = isPublic; return this; }
        public Builder isPrivate(boolean isPrivate) { this.isPrivate = isPrivate; return this; }
        public Builder isProtected(boolean isProtected) { this.isProtected = isProtected; return this; }

        // Collections
        public Builder modifiers(Set<String> modifiers) { this.modifiers = new HashSet<>(modifiers); return this; }
        public Builder javadoc(String javadoc) { this.javadoc = javadoc; return this; }
        public Builder description(String description) { this.description = description; return this; }

        // Parameters and exceptions
        public Builder parameters(List<ParameterInfo> parameters) { this.parameters = new ArrayList<>(parameters); return this; }
        public Builder addParameter(ParameterInfo parameter) { this.parameters.add(parameter); return this; }
        public Builder addParameter(String name, String type) {
            this.parameters.add(new ParameterInfo(name, type, new ArrayList<>()));
            return this;
        }
        public Builder exceptions(List<String> exceptions) { this.exceptions = new ArrayList<>(exceptions); return this; }

        // Annotations
        public Builder annotations(List<AnnotationInfo> annotations) { this.annotations = new ArrayList<>(annotations); return this; }
        public Builder addAnnotation(AnnotationInfo annotation) { this.annotations.add(annotation); return this; }

        // Metrics
        public Builder linesOfCode(int linesOfCode) { this.linesOfCode = linesOfCode; return this; }
        public Builder cyclomaticComplexity(int complexity) { this.cyclomaticComplexity = complexity; return this; }

        public ConstructorInfo build() {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("Constructor name cannot be null or empty");
            }

            return new ConstructorInfo(this);
        }
    }

    @Override
    public String toString() {
        return String.format("ConstructorInfo{name='%s', params=%d, type=%s}",
                name, parameterCount, constructorType.getDisplayName());
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        ConstructorInfo that = (ConstructorInfo) obj;
        return Objects.equals(signature, that.signature);
    }

    @Override
    public int hashCode() {
        return Objects.hash(signature);
    }
}
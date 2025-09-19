package com.docgen.docgen_cli.modals;

import java.util.*;

/**
 * Method information model for Java methods.
 * Contains detailed metadata about method structure, parameters, and behavior.
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public class MethodInfo {

    // Basic method information
    private final String name;
    private final String returnType;
    private final String signature;

    // Method characteristics
    private final boolean isPublic;
    private final boolean isPrivate;
    private final boolean isProtected;
    private final boolean isStatic;
    private final boolean isFinal;
    private final boolean isAbstract;
    private final boolean isSynchronized;
    private final boolean isNative;

    // Modifiers
    private final Set<String> modifiers;

    // Documentation and description
    private final String javadoc;
    private final String description; // AI-enhanced description

    // Parameters and return
    private final List<ParameterInfo> parameters;
    private final List<String> exceptions;
    private final boolean hasReturnValue;

    // Annotations
    private final List<AnnotationInfo> annotations;

    // Spring-specific information
    private final EndpointInfo endpointInfo; // For REST endpoints

    // Code quality metrics
    private final int linesOfCode;
    private final int cyclomaticComplexity;
    private final boolean isOverridden;
    private final boolean isOverloaded;

    // Method categorization
    private final MethodType methodType;

    // Private constructor - use Builder
    private MethodInfo(Builder builder) {
        this.name = builder.name;
        this.returnType = builder.returnType;
        this.signature = generateSignature(builder.name, builder.parameters);

        this.isPublic = builder.isPublic;
        this.isPrivate = builder.isPrivate;
        this.isProtected = builder.isProtected;
        this.isStatic = builder.isStatic;
        this.isFinal = builder.isFinal;
        this.isAbstract = builder.isAbstract;
        this.isSynchronized = builder.isSynchronized;
        this.isNative = builder.isNative;

        this.modifiers = Set.copyOf(builder.modifiers);
        this.javadoc = builder.javadoc;
        this.description = builder.description;

        this.parameters = List.copyOf(builder.parameters);
        this.exceptions = List.copyOf(builder.exceptions);
        this.hasReturnValue = !("void".equals(returnType) || returnType == null);

        this.annotations = List.copyOf(builder.annotations);
        this.endpointInfo = builder.endpointInfo;

        this.linesOfCode = builder.linesOfCode;
        this.cyclomaticComplexity = builder.cyclomaticComplexity;
        this.isOverridden = builder.isOverridden;
        this.isOverloaded = builder.isOverloaded;

        this.methodType = determineMethodType();
    }

    // === GETTERS ===

    // Basic information
    public String getName() { return name; }
    public String getReturnType() { return returnType; }
    public String getSignature() { return signature; }

    // Method characteristics
    public boolean isPublic() { return isPublic; }
    public boolean isPrivate() { return isPrivate; }
    public boolean isProtected() { return isProtected; }
    public boolean isStatic() { return isStatic; }
    public boolean isFinal() { return isFinal; }
    public boolean isAbstract() { return isAbstract; }
    public boolean isSynchronized() { return isSynchronized; }
    public boolean isNative() { return isNative; }

    public boolean isAccessible() { return isPublic || isProtected; }
    public boolean isOverridable() { return !isFinal && !isStatic && !isPrivate; }

    // Modifiers and documentation
    public Set<String> getModifiers() { return modifiers; }
    public String getJavadoc() { return javadoc; }
    public String getDescription() { return description; }
    public boolean hasJavadoc() { return javadoc != null && !javadoc.trim().isEmpty(); }

    // Parameters and return
    public List<ParameterInfo> getParameters() { return parameters; }
    public List<String> getExceptions() { return exceptions; }
    public boolean hasReturnValue() { return hasReturnValue; }
    public boolean hasParameters() { return !parameters.isEmpty(); }
    public int getParameterCount() { return parameters.size(); }

    // Annotations
    public List<AnnotationInfo> getAnnotations() { return annotations; }
    public boolean hasAnnotations() { return !annotations.isEmpty(); }

    // Spring information
    public EndpointInfo getEndpointInfo() { return endpointInfo; }
    public boolean isRestEndpoint() { return endpointInfo != null; }

    // Quality metrics
    public int getLinesOfCode() { return linesOfCode; }
    public int getCyclomaticComplexity() { return cyclomaticComplexity; }
    public boolean isOverridden() { return isOverridden; }
    public boolean isOverloaded() { return isOverloaded; }

    // Method categorization
    public MethodType getMethodType() { return methodType; }

    // === CONVENIENCE METHODS ===

    /**
     * Check if method has specific annotation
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
     * Check if this is a getter method
     */
    public boolean isGetter() {
        return (name.startsWith("get") && name.length() > 3 &&
                Character.isUpperCase(name.charAt(3)) &&
                parameters.isEmpty() && hasReturnValue) ||
                (name.startsWith("is") && name.length() > 2 &&
                        Character.isUpperCase(name.charAt(2)) &&
                        parameters.isEmpty() &&
                        ("boolean".equals(returnType) || "Boolean".equals(returnType)));
    }

    /**
     * Check if this is a setter method
     */
    public boolean isSetter() {
        return name.startsWith("set") && name.length() > 3 &&
                Character.isUpperCase(name.charAt(3)) &&
                parameters.size() == 1 &&
                ("void".equals(returnType) || returnType == null);
    }

    /**
     * Check if this is an accessor method (getter or setter)
     */
    public boolean isAccessor() {
        return isGetter() || isSetter();
    }

    /**
     * Get property name for accessor methods
     */
    public Optional<String> getPropertyName() {
        if (isGetter()) {
            if (name.startsWith("get")) {
                return Optional.of(Character.toLowerCase(name.charAt(3)) + name.substring(4));
            } else if (name.startsWith("is")) {
                return Optional.of(Character.toLowerCase(name.charAt(2)) + name.substring(3));
            }
        } else if (isSetter()) {
            return Optional.of(Character.toLowerCase(name.charAt(3)) + name.substring(4));
        }
        return Optional.empty();
    }

    /**
     * Check if method is a REST endpoint
     */
    public boolean isSpringRestEndpoint() {
        return hasAnnotation("RequestMapping") || hasAnnotation("GetMapping") ||
                hasAnnotation("PostMapping") || hasAnnotation("PutMapping") ||
                hasAnnotation("DeleteMapping") || hasAnnotation("PatchMapping");
    }

    /**
     * Check if method is a test method
     */
    public boolean isTestMethod() {
        return hasAnnotation("Test") || hasAnnotation("ParameterizedTest") ||
                hasAnnotation("RepeatedTest") || name.startsWith("test");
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
     * Get method purpose summary
     */
    public String getPurposeSummary() {
        if (isRestEndpoint() && endpointInfo != null) {
            return String.format("%s endpoint for %s",
                    endpointInfo.getHttpMethod(), endpointInfo.getPath());
        } else if (isGetter()) {
            return "Property getter for " + getPropertyName().orElse("value");
        } else if (isSetter()) {
            return "Property setter for " + getPropertyName().orElse("value");
        } else if (isTestMethod()) {
            return "Test method for " + name.replace("test", "").toLowerCase();
        } else if (name.equals("main") && isStatic && parameters.size() == 1) {
            return "Application entry point";
        } else if (isAbstract) {
            return "Abstract method to be implemented by subclasses";
        } else {
            return "Method with " + parameters.size() + " parameter" +
                    (parameters.size() == 1 ? "" : "s");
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
     * Check if method throws exceptions
     */
    public boolean hasExceptions() {
        return !exceptions.isEmpty();
    }

    /**
     * Get Spring mapping annotation if present
     */
    public Optional<AnnotationInfo> getSpringMapping() {
        return annotations.stream()
                .filter(ann -> ann.getName().endsWith("Mapping"))
                .findFirst();
    }

    /**
     * Check if method has validation annotations
     */
    public boolean hasValidation() {
        return hasAnnotation("Valid") ||
                parameters.stream().anyMatch(p -> p.hasAnnotation("Valid"));
    }

    // === PRIVATE HELPER METHODS ===

    private String generateSignature(String methodName, List<ParameterInfo> params) {
        if (params.isEmpty()) {
            return methodName + "()";
        }

        StringBuilder sb = new StringBuilder(methodName).append("(");
        for (int i = 0; i < params.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(params.get(i).getType());
        }
        sb.append(")");

        return sb.toString();
    }

    private MethodType determineMethodType() {
        if (isGetter()) return MethodType.GETTER;
        if (isSetter()) return MethodType.SETTER;
        if (isRestEndpoint()) return MethodType.REST_ENDPOINT;
        if (isTestMethod()) return MethodType.TEST;
        if (name.equals("main") && isStatic) return MethodType.MAIN;
        if (isAbstract) return MethodType.ABSTRACT;
        if (isOverridden) return MethodType.OVERRIDE;
        return MethodType.BUSINESS_LOGIC;
    }

    // === NESTED CLASSES ===

    /**
     * Method parameter information
     */
    public static class ParameterInfo {
        private final String name;
        private final String type;
        private final List<AnnotationInfo> annotations;

        public ParameterInfo(String name, String type) {
            this(name, type, new ArrayList<>());
        }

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

        public boolean isRequestBody() {
            return hasAnnotation("RequestBody");
        }

        public boolean isPathVariable() {
            return hasAnnotation("PathVariable");
        }

        public boolean isRequestParam() {
            return hasAnnotation("RequestParam");
        }

        public boolean hasValidation() {
            return hasAnnotation("Valid") || hasAnnotation("NotNull") ||
                    hasAnnotation("NotEmpty") || hasAnnotation("Size");
        }

        @Override
        public String toString() {
            return type + " " + name;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            ParameterInfo that = (ParameterInfo) obj;
            return Objects.equals(name, that.name) && Objects.equals(type, that.type);
        }

        @Override
        public int hashCode() {
            return Objects.hash(name, type);
        }
    }

    /**
     * Method type enumeration
     */
    public enum MethodType {
        GETTER("Getter"),
        SETTER("Setter"),
        REST_ENDPOINT("REST Endpoint"),
        TEST("Test Method"),
        MAIN("Main Method"),
        ABSTRACT("Abstract Method"),
        OVERRIDE("Override Method"),
        BUSINESS_LOGIC("Business Logic"),
        CONSTRUCTOR("Constructor"),
        UTILITY("Utility Method");

        private final String displayName;

        MethodType(String displayName) {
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
        private String returnType = "void";

        // Method characteristics
        private boolean isPublic = false;
        private boolean isPrivate = false;
        private boolean isProtected = false;
        private boolean isStatic = false;
        private boolean isFinal = false;
        private boolean isAbstract = false;
        private boolean isSynchronized = false;
        private boolean isNative = false;

        // Collections
        private Set<String> modifiers = new HashSet<>();
        private String javadoc;
        private String description;

        // Parameters and exceptions
        private List<ParameterInfo> parameters = new ArrayList<>();
        private List<String> exceptions = new ArrayList<>();

        // Annotations and endpoints
        private List<AnnotationInfo> annotations = new ArrayList<>();
        private EndpointInfo endpointInfo;

        // Metrics
        private int linesOfCode = 0;
        private int cyclomaticComplexity = 1;
        private boolean isOverridden = false;
        private boolean isOverloaded = false;

        // Basic setters
        public Builder name(String name) { this.name = name; return this; }
        public Builder returnType(String returnType) { this.returnType = returnType; return this; }

        // Characteristics
        public Builder isPublic(boolean isPublic) { this.isPublic = isPublic; return this; }
        public Builder isPrivate(boolean isPrivate) { this.isPrivate = isPrivate; return this; }
        public Builder isProtected(boolean isProtected) { this.isProtected = isProtected; return this; }
        public Builder isStatic(boolean isStatic) { this.isStatic = isStatic; return this; }
        public Builder isFinal(boolean isFinal) { this.isFinal = isFinal; return this; }
        public Builder isAbstract(boolean isAbstract) { this.isAbstract = isAbstract; return this; }
        public Builder isSynchronized(boolean isSynchronized) { this.isSynchronized = isSynchronized; return this; }
        public Builder isNative(boolean isNative) { this.isNative = isNative; return this; }

        // Collections
        public Builder modifiers(Set<String> modifiers) { this.modifiers = new HashSet<>(modifiers); return this; }
        public Builder addModifier(String modifier) { this.modifiers.add(modifier); return this; }
        public Builder javadoc(String javadoc) { this.javadoc = javadoc; return this; }
        public Builder description(String description) { this.description = description; return this; }

        // Parameters and exceptions
        public Builder parameters(List<ParameterInfo> parameters) { this.parameters = new ArrayList<>(parameters); return this; }
        public Builder addParameter(ParameterInfo parameter) { this.parameters.add(parameter); return this; }
        public Builder addParameter(String name, String type) {
            this.parameters.add(new ParameterInfo(name, type));
            return this;
        }
        public Builder addParameter(String name, String type, List<AnnotationInfo> annotations) {
            this.parameters.add(new ParameterInfo(name, type, annotations));
            return this;
        }
        public Builder exceptions(List<String> exceptions) { this.exceptions = new ArrayList<>(exceptions); return this; }
        public Builder addException(String exception) { this.exceptions.add(exception); return this; }

        // Annotations and endpoints
        public Builder annotations(List<AnnotationInfo> annotations) { this.annotations = new ArrayList<>(annotations); return this; }
        public Builder addAnnotation(AnnotationInfo annotation) { this.annotations.add(annotation); return this; }
        public Builder endpointInfo(EndpointInfo endpointInfo) { this.endpointInfo = endpointInfo; return this; }

        // Metrics
        public Builder linesOfCode(int linesOfCode) { this.linesOfCode = linesOfCode; return this; }
        public Builder cyclomaticComplexity(int complexity) { this.cyclomaticComplexity = complexity; return this; }
        public Builder isOverridden(boolean isOverridden) { this.isOverridden = isOverridden; return this; }
        public Builder isOverloaded(boolean isOverloaded) { this.isOverloaded = isOverloaded; return this; }

        public MethodInfo build() {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("Method name cannot be null or empty");
            }

            return new MethodInfo(this);
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();

        if (isPublic()) sb.append("public ");
        if (isPrivate()) sb.append("private ");
        if (isProtected()) sb.append("protected ");
        if (isStatic()) sb.append("static ");
        if (isFinal()) sb.append("final ");
        if (isAbstract()) sb.append("abstract ");
        if (isSynchronized()) sb.append("synchronized ");
        if (isNative()) sb.append("native ");

        sb.append(returnType).append(" ").append(signature);

        if (hasExceptions()) {
            sb.append(" throws ").append(String.join(", ", exceptions));
        }

        return sb.toString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        MethodInfo that = (MethodInfo) obj;
        return Objects.equals(signature, that.signature);
    }

    @Override
    public int hashCode() {
        return Objects.hash(signature);
    }
}
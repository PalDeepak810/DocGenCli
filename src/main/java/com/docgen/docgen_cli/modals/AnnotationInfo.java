package com.docgen.docgen_cli.modals;

import java.util.*;

/**
 * Annotation information model for Java annotations.
 * Contains detailed metadata about annotation structure, parameters, and usage.
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public class AnnotationInfo {

    // Basic annotation information
    private final String name;
    private final String fullName; // Fully qualified name
    private final String simpleName; // Just the class name

    // Annotation parameters/attributes
    private final Map<String, String> parameters;
    private final String singleValue; // For single-value annotations
    private final boolean hasParameters;

    // Annotation categorization
    private final AnnotationType annotationType;
    private final AnnotationScope scope;

    // Framework-specific information
    private final boolean isSpringAnnotation;
    private final boolean isJakartaAnnotation;
    private final boolean isJavaAnnotation;
    private final boolean isCustomAnnotation;

    // Documentation
    private final String description;
    private final String purpose;

    // Private constructor - use Builder
    private AnnotationInfo(Builder builder) {
        this.name = builder.name;
        this.fullName = builder.fullName != null ? builder.fullName : builder.name;
        this.simpleName = extractSimpleName(this.fullName);

        this.parameters = Map.copyOf(builder.parameters);
        this.singleValue = builder.singleValue;
        this.hasParameters = !this.parameters.isEmpty() || this.singleValue != null;

        this.annotationType = determineAnnotationType();
        this.scope = determineScope();

        this.isSpringAnnotation = isSpringFrameworkAnnotation();
        this.isJakartaAnnotation = isJakartaEEAnnotation();
        this.isJavaAnnotation = isJavaStandardAnnotation();
        this.isCustomAnnotation = !isSpringAnnotation && !isJakartaAnnotation && !isJavaAnnotation;

        this.description = builder.description;
        this.purpose = generatePurpose();
    }

    // === GETTERS ===

    // Basic information
    public String getName() { return name; }
    public String getFullName() { return fullName; }
    public String getSimpleName() { return simpleName; }

    // Parameters
    public Map<String, String> getParameters() { return parameters; }
    public String getSingleValue() { return singleValue; }
    public boolean hasParameters() { return hasParameters; }

    // Categorization
    public AnnotationType getAnnotationType() { return annotationType; }
    public AnnotationScope getScope() { return scope; }

    // Framework identification
    public boolean isSpringAnnotation() { return isSpringAnnotation; }
    public boolean isJakartaAnnotation() { return isJakartaAnnotation; }
    public boolean isJavaAnnotation() { return isJavaAnnotation; }
    public boolean isCustomAnnotation() { return isCustomAnnotation; }

    // Documentation
    public String getDescription() { return description; }
    public String getPurpose() { return purpose; }

    // === CONVENIENCE METHODS ===

    /**
     * Get parameter value by name
     */
    public String getParameter(String parameterName) {
        return parameters.get(parameterName);
    }

    /**
     * Check if parameter exists
     */
    public boolean hasParameter(String parameterName) {
        return parameters.containsKey(parameterName);
    }

    /**
     * Get value (single value or "value" parameter)
     */
    public String getValue() {
        if (singleValue != null) return singleValue;
        return parameters.get("value");
    }

    /**
     * Check if annotation has a value
     */
    public boolean hasValue() {
        return singleValue != null || parameters.containsKey("value");
    }

    /**
     * Get parameter count
     */
    public int getParameterCount() {
        return parameters.size() + (singleValue != null ? 1 : 0);
    }

    /**
     * Check if this is a marker annotation (no parameters)
     */
    public boolean isMarkerAnnotation() {
        return !hasParameters;
    }

    /**
     * Check if this is a single-value annotation
     */
    public boolean isSingleValueAnnotation() {
        return singleValue != null || (parameters.size() == 1 && parameters.containsKey("value"));
    }

    /**
     * Check if this is a multi-value annotation
     */
    public boolean isMultiValueAnnotation() {
        return parameters.size() > 1 || (parameters.size() == 1 && !parameters.containsKey("value"));
    }

    /**
     * Get annotation representation as string
     */
    public String getAnnotationString() {
        StringBuilder sb = new StringBuilder("@").append(simpleName);

        if (singleValue != null) {
            sb.append("(").append(singleValue).append(")");
        } else if (!parameters.isEmpty()) {
            sb.append("(");
            boolean first = true;
            for (Map.Entry<String, String> entry : parameters.entrySet()) {
                if (!first) sb.append(", ");
                if (parameters.size() == 1 && "value".equals(entry.getKey())) {
                    sb.append(entry.getValue());
                } else {
                    sb.append(entry.getKey()).append(" = ").append(entry.getValue());
                }
                first = false;
            }
            sb.append(")");
        }

        return sb.toString();
    }

    // === PRIVATE HELPER METHODS ===

    private String extractSimpleName(String fullName) {
        if (fullName == null) return null;
        int lastDot = fullName.lastIndexOf('.');
        return lastDot >= 0 ? fullName.substring(lastDot + 1) : fullName;
    }

    private AnnotationType determineAnnotationType() {
        String simple = simpleName.toLowerCase();

        // Spring Framework annotations
        if (Set.of("controller", "restcontroller", "service", "repository", "component").contains(simple)) {
            return AnnotationType.STEREOTYPE;
        }

        if (Set.of("autowired", "inject", "qualifier", "value").contains(simple)) {
            return AnnotationType.DEPENDENCY_INJECTION;
        }

        if (Set.of("requestmapping", "getmapping", "postmapping", "putmapping", "deletemapping", "patchmapping").contains(simple)) {
            return AnnotationType.WEB_MAPPING;
        }

        if (Set.of("transactional", "enabletransactionmanagement").contains(simple)) {
            return AnnotationType.TRANSACTION;
        }

        if (Set.of("configuration", "bean", "profile", "conditional").contains(simple)) {
            return AnnotationType.CONFIGURATION;
        }

        // JPA/Persistence annotations
        if (Set.of("entity", "table", "column", "id", "generatedvalue").contains(simple)) {
            return AnnotationType.PERSISTENCE;
        }

        if (Set.of("onetoone", "onetomany", "manytoone", "manytomany", "joincolumn").contains(simple)) {
            return AnnotationType.RELATIONSHIP;
        }

        // Validation annotations
        if (Set.of("valid", "notnull", "notblank", "notempty", "size", "min", "max", "pattern", "email").contains(simple)) {
            return AnnotationType.VALIDATION;
        }

        // Testing annotations
        if (Set.of("test", "beforeeach", "aftereach", "beforeall", "afterall", "parameterizedtest").contains(simple)) {
            return AnnotationType.TESTING;
        }

        // Security annotations
        if (Set.of("preauthorize", "postauthorize", "secured", "rolesallowed").contains(simple)) {
            return AnnotationType.SECURITY;
        }

        // Documentation annotations
        if (Set.of("deprecated", "suppresswarnings", "override").contains(simple)) {
            return AnnotationType.DOCUMENTATION;
        }

        return AnnotationType.CUSTOM;
    }

    private AnnotationScope determineScope() {
        return switch (annotationType) {
            case STEREOTYPE, DEPENDENCY_INJECTION, CONFIGURATION -> AnnotationScope.CLASS;
            case WEB_MAPPING -> AnnotationScope.METHOD;
            case PERSISTENCE, RELATIONSHIP -> AnnotationScope.FIELD;
            case VALIDATION -> AnnotationScope.FIELD;
            case TESTING -> AnnotationScope.METHOD;
            case SECURITY -> AnnotationScope.METHOD;
            case DOCUMENTATION -> AnnotationScope.ANY;
            case TRANSACTION -> AnnotationScope.METHOD;
            default -> AnnotationScope.ANY;
        };
    }

    private boolean isSpringFrameworkAnnotation() {
        return fullName.startsWith("org.springframework") ||
                Set.of("Controller", "RestController", "Service", "Repository", "Component",
                        "Autowired", "Value", "Qualifier", "RequestMapping", "GetMapping",
                        "PostMapping", "PutMapping", "DeleteMapping", "PatchMapping",
                        "Transactional", "Configuration", "Bean").contains(simpleName);
    }

    private boolean isJakartaEEAnnotation() {
        return fullName.startsWith("jakarta.") || fullName.startsWith("javax.") ||
                Set.of("Entity", "Table", "Column", "Id", "GeneratedValue", "OneToOne",
                        "OneToMany", "ManyToOne", "ManyToMany", "JoinColumn", "Inject").contains(simpleName);
    }

    private boolean isJavaStandardAnnotation() {
        return fullName.startsWith("java.lang.annotation") ||
                Set.of("Override", "Deprecated", "SuppressWarnings", "FunctionalInterface",
                        "SafeVarargs").contains(simpleName);
    }

    private String generatePurpose() {
        if (description != null && !description.trim().isEmpty()) {
            return description;
        }

        return switch (annotationType) {
            case STEREOTYPE -> "Marks class as a Spring " + simpleName.toLowerCase() + " component";
            case DEPENDENCY_INJECTION -> "Enables dependency injection for this element";
            case WEB_MAPPING -> "Maps HTTP requests to handler methods";
            case PERSISTENCE -> "Defines JPA entity mapping and persistence behavior";
            case RELATIONSHIP -> "Defines entity relationship mapping";
            case VALIDATION -> "Applies validation constraints";
            case TESTING -> "Marks element for testing framework";
            case SECURITY -> "Applies security constraints";
            case CONFIGURATION -> "Provides application configuration";
            case TRANSACTION -> "Defines transaction boundaries";
            case DOCUMENTATION -> "Provides documentation or compilation hints";
            case CUSTOM -> "Custom annotation with specific application logic";
        };
    }

    // === NESTED ENUMS ===

    /**
     * Annotation type enumeration
     */
    public enum AnnotationType {
        STEREOTYPE("Stereotype"),
        DEPENDENCY_INJECTION("Dependency Injection"),
        WEB_MAPPING("Web Mapping"),
        PERSISTENCE("Persistence"),
        RELATIONSHIP("Relationship"),
        VALIDATION("Validation"),
        TESTING("Testing"),
        SECURITY("Security"),
        CONFIGURATION("Configuration"),
        TRANSACTION("Transaction"),
        DOCUMENTATION("Documentation"),
        CUSTOM("Custom");

        private final String displayName;

        AnnotationType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() { return displayName; }
    }

    /**
     * Annotation scope enumeration
     */
    public enum AnnotationScope {
        CLASS("Class Level"),
        METHOD("Method Level"),
        FIELD("Field Level"),
        PARAMETER("Parameter Level"),
        ANY("Any Level");

        private final String displayName;

        AnnotationScope(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() { return displayName; }
    }

    // === BUILDER PATTERN ===

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String name;
        private String fullName;
        private Map<String, String> parameters = new HashMap<>();
        private String singleValue;
        private String description;

        public Builder name(String name) { this.name = name; return this; }
        public Builder fullName(String fullName) { this.fullName = fullName; return this; }
        public Builder parameters(Map<String, String> parameters) { this.parameters = new HashMap<>(parameters); return this; }
        public Builder addParameter(String key, String value) { this.parameters.put(key, value); return this; }
        public Builder singleValue(String singleValue) { this.singleValue = singleValue; return this; }
        public Builder description(String description) { this.description = description; return this; }

        public AnnotationInfo build() {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("Annotation name cannot be null or empty");
            }

            return new AnnotationInfo(this);
        }
    }

    @Override
    public String toString() {
        return getAnnotationString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        AnnotationInfo that = (AnnotationInfo) obj;
        return Objects.equals(fullName, that.fullName) && Objects.equals(parameters, that.parameters);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fullName, parameters);
    }
}
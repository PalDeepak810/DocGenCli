package com.docgen.docgen_cli.modals;

import java.util.*;

/**
 * Field information model for Java class fields.
 * Contains detailed metadata about field structure, annotations, and characteristics.
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public class FieldInfo {

    // Basic field information
    private final String name;
    private final String type;
    private final String genericType; // For generics like List<String>

    // Field characteristics
    private final boolean isPublic;
    private final boolean isPrivate;
    private final boolean isProtected;
    private final boolean isStatic;
    private final boolean isFinal;
    private final boolean isTransient;
    private final boolean isVolatile;

    // Modifiers
    private final Set<String> modifiers;

    // Documentation and description
    private final String javadoc;
    private final String description; // AI-enhanced description

    // Value information
    private final String defaultValue;
    private final boolean hasDefaultValue;

    // Annotations
    private final List<AnnotationInfo> annotations;

    // Spring-specific information
    private final boolean isInjected; // @Autowired, @Inject, etc.
    private final String injectionType; // constructor, setter, field

    // JPA/Database information
    private final boolean isPrimaryKey;
    private final boolean isForeignKey;
    private final String columnName;
    private final String relationshipType; // OneToMany, ManyToOne, etc.

    // Validation annotations
    private final boolean hasValidation;
    private final List<String> validationRules;

    // Private constructor - use Builder
    private FieldInfo(Builder builder) {
        this.name = builder.name;
        this.type = builder.type;
        this.genericType = builder.genericType;

        this.isPublic = builder.isPublic;
        this.isPrivate = builder.isPrivate;
        this.isProtected = builder.isProtected;
        this.isStatic = builder.isStatic;
        this.isFinal = builder.isFinal;
        this.isTransient = builder.isTransient;
        this.isVolatile = builder.isVolatile;

        this.modifiers = Set.copyOf(builder.modifiers);
        this.javadoc = builder.javadoc;
        this.description = builder.description;

        this.defaultValue = builder.defaultValue;
        this.hasDefaultValue = builder.defaultValue != null;

        this.annotations = List.copyOf(builder.annotations);

        this.isInjected = detectInjection(builder.annotations);
        this.injectionType = detectInjectionType(builder.annotations);

        this.isPrimaryKey = hasAnnotation("Id") || hasAnnotation("EmbeddedId");
        this.isForeignKey = hasAnnotation("JoinColumn") || hasAnnotation("ManyToOne") || hasAnnotation("OneToOne");
        this.columnName = extractColumnName(builder.annotations);
        this.relationshipType = detectRelationshipType(builder.annotations);

        this.hasValidation = detectValidation(builder.annotations);
        this.validationRules = extractValidationRules(builder.annotations);
    }

    // === GETTERS ===

    // Basic information
    public String getName() { return name; }
    public String getType() { return type; }
    public String getGenericType() { return genericType; }

    // Field characteristics
    public boolean isPublic() { return isPublic; }
    public boolean isPrivate() { return isPrivate; }
    public boolean isProtected() { return isProtected; }
    public boolean isStatic() { return isStatic; }
    public boolean isFinal() { return isFinal; }
    public boolean isTransient() { return isTransient; }
    public boolean isVolatile() { return isVolatile; }

    public boolean isAccessible() { return isPublic || isProtected; }
    public boolean isConstant() { return isStatic && isFinal; }
    public boolean isMutable() { return !isFinal; }

    // Modifiers and documentation
    public Set<String> getModifiers() { return modifiers; }
    public String getJavadoc() { return javadoc; }
    public String getDescription() { return description; }
    public boolean hasJavadoc() { return javadoc != null && !javadoc.trim().isEmpty(); }

    // Value information
    public String getDefaultValue() { return defaultValue; }
    public boolean hasDefaultValue() { return hasDefaultValue; }

    // Annotations
    public List<AnnotationInfo> getAnnotations() { return annotations; }
    public boolean hasAnnotations() { return !annotations.isEmpty(); }

    // Spring information
    public boolean isInjected() { return isInjected; }
    public String getInjectionType() { return injectionType; }

    // JPA/Database information
    public boolean isPrimaryKey() { return isPrimaryKey; }
    public boolean isForeignKey() { return isForeignKey; }
    public String getColumnName() { return columnName; }
    public String getRelationshipType() { return relationshipType; }
    public boolean hasRelationship() { return relationshipType != null; }

    // Validation
    public boolean hasValidation() { return hasValidation; }
    public List<String> getValidationRules() { return validationRules; }

    // === CONVENIENCE METHODS ===

    /**
     * Check if field has specific annotation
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
     * Check if field is a collection type
     */
    public boolean isCollection() {
        return type.equals("List") || type.equals("Set") || type.equals("Collection") ||
                type.equals("ArrayList") || type.equals("HashSet") || type.equals("LinkedList") ||
                type.startsWith("List<") || type.startsWith("Set<") || type.startsWith("Collection<");
    }

    /**
     * Check if field is a Map type
     */
    public boolean isMap() {
        return type.equals("Map") || type.equals("HashMap") || type.equals("LinkedHashMap") ||
                type.startsWith("Map<") || type.startsWith("HashMap<");
    }

    /**
     * Check if field is primitive type
     */
    public boolean isPrimitive() {
        return Set.of("boolean", "byte", "char", "double", "float", "int", "long", "short")
                .contains(type);
    }

    /**
     * Check if field is wrapper type
     */
    public boolean isWrapper() {
        return Set.of("Boolean", "Byte", "Character", "Double", "Float", "Integer", "Long", "Short", "String")
                .contains(type);
    }

    /**
     * Check if field is enum type
     */
    public boolean isEnum() {
        // This would need to be determined during analysis
        return hasAnnotation("Enumerated") || type.endsWith("Enum");
    }

    /**
     * Get field purpose based on annotations and naming
     */
    public String getFieldPurpose() {
        if (isPrimaryKey()) {
            return "Primary key identifier";
        } else if (isForeignKey()) {
            return "Foreign key reference";
        } else if (hasRelationship()) {
            return relationshipType + " relationship mapping";
        } else if (isInjected()) {
            return "Dependency injection field";
        } else if (hasValidation()) {
            return "Validated field with " + validationRules.size() + " rule" +
                    (validationRules.size() == 1 ? "" : "s");
        } else if (isConstant()) {
            return "Static constant value";
        } else if (isCollection()) {
            return "Collection of " + extractGenericType();
        } else if (isMap()) {
            return "Map data structure";
        } else {
            return "Field of type " + type;
        }
    }

    /**
     * Extract generic type from field type
     */
    public String extractGenericType() {
        if (genericType != null) return genericType;

        if (type.contains("<") && type.contains(">")) {
            int start = type.indexOf("<") + 1;
            int end = type.lastIndexOf(">");
            return type.substring(start, end);
        }

        return type;
    }

    /**
     * Get field visibility level
     */
    public String getVisibilityLevel() {
        if (isPublic()) return "public";
        if (isProtected()) return "protected";
        if (isPrivate()) return "private";
        return "package-private";
    }

    /**
     * Generate getter method name
     */
    public String getGetterName() {
        if (type.equals("boolean") || type.equals("Boolean")) {
            return "is" + Character.toUpperCase(name.charAt(0)) + name.substring(1);
        } else {
            return "get" + Character.toUpperCase(name.charAt(0)) + name.substring(1);
        }
    }

    /**
     * Generate setter method name
     */
    public String getSetterName() {
        return "set" + Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    // === PRIVATE HELPER METHODS ===

    private boolean detectInjection(List<AnnotationInfo> annotations) {
        return annotations.stream()
                .anyMatch(ann -> {
                    String name = ann.getName();
                    return name.equals("Autowired") || name.equals("Inject") ||
                            name.equals("Resource") || name.equals("Value") ||
                            name.endsWith(".Autowired") || name.endsWith(".Inject");
                });
    }

    private String detectInjectionType(List<AnnotationInfo> annotations) {
        if (!detectInjection(annotations)) return null;

        // For field injection, it's always field type
        return "field";
    }

    private String extractColumnName(List<AnnotationInfo> annotations) {
        return annotations.stream()
                .filter(ann -> ann.getName().equals("Column") || ann.getName().endsWith(".Column"))
                .map(ann -> ann.getParameter("name"))
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private String detectRelationshipType(List<AnnotationInfo> annotations) {
        for (AnnotationInfo annotation : annotations) {
            String name = annotation.getName();
            String simpleName = name.contains(".") ? name.substring(name.lastIndexOf(".") + 1) : name;

            switch (simpleName) {
                case "OneToOne": return "OneToOne";
                case "OneToMany": return "OneToMany";
                case "ManyToOne": return "ManyToOne";
                case "ManyToMany": return "ManyToMany";
            }
        }
        return null;
    }

    private boolean detectValidation(List<AnnotationInfo> annotations) {
        return annotations.stream()
                .anyMatch(ann -> {
                    String name = ann.getName();
                    return name.equals("Valid") || name.equals("NotNull") || name.equals("NotEmpty") ||
                            name.equals("NotBlank") || name.equals("Size") || name.equals("Min") ||
                            name.equals("Max") || name.equals("Pattern") || name.equals("Email") ||
                            name.contains("validation") || name.contains("Valid");
                });
    }

    private List<String> extractValidationRules(List<AnnotationInfo> annotations) {
        List<String> rules = new ArrayList<>();

        for (AnnotationInfo annotation : annotations) {
            String name = annotation.getName();
            String simpleName = name.contains(".") ? name.substring(name.lastIndexOf(".") + 1) : name;

            switch (simpleName) {
                case "NotNull" -> rules.add("Cannot be null");
                case "NotEmpty" -> rules.add("Cannot be empty");
                case "NotBlank" -> rules.add("Cannot be blank");
                case "Size" -> {
                    String min = annotation.getParameter("min");
                    String max = annotation.getParameter("max");
                    if (min != null || max != null) {
                        rules.add("Size constraints: min=" + min + ", max=" + max);
                    }
                }
                case "Min" -> {
                    String value = annotation.getParameter("value");
                    if (value != null) rules.add("Minimum value: " + value);
                }
                case "Max" -> {
                    String value = annotation.getParameter("value");
                    if (value != null) rules.add("Maximum value: " + value);
                }
                case "Pattern" -> {
                    String regexp = annotation.getParameter("regexp");
                    if (regexp != null) rules.add("Pattern: " + regexp);
                }
                case "Email" -> rules.add("Must be valid email");
            }
        }

        return rules;
    }

    // === BUILDER PATTERN ===

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        // Basic information
        private String name;
        private String type;
        private String genericType;

        // Field characteristics
        private boolean isPublic = false;
        private boolean isPrivate = false;
        private boolean isProtected = false;
        private boolean isStatic = false;
        private boolean isFinal = false;
        private boolean isTransient = false;
        private boolean isVolatile = false;

        // Collections
        private Set<String> modifiers = new HashSet<>();
        private String javadoc;
        private String description;

        // Value information
        private String defaultValue;

        // Annotations
        private List<AnnotationInfo> annotations = new ArrayList<>();

        // Basic setters
        public Builder name(String name) { this.name = name; return this; }
        public Builder type(String type) { this.type = type; return this; }
        public Builder genericType(String genericType) { this.genericType = genericType; return this; }

        // Characteristics
        public Builder isPublic(boolean isPublic) { this.isPublic = isPublic; return this; }
        public Builder isPrivate(boolean isPrivate) { this.isPrivate = isPrivate; return this; }
        public Builder isProtected(boolean isProtected) { this.isProtected = isProtected; return this; }
        public Builder isStatic(boolean isStatic) { this.isStatic = isStatic; return this; }
        public Builder isFinal(boolean isFinal) { this.isFinal = isFinal; return this; }
        public Builder isTransient(boolean isTransient) { this.isTransient = isTransient; return this; }
        public Builder isVolatile(boolean isVolatile) { this.isVolatile = isVolatile; return this; }

        // Collections
        public Builder modifiers(Set<String> modifiers) { this.modifiers = new HashSet<>(modifiers); return this; }
        public Builder addModifier(String modifier) { this.modifiers.add(modifier); return this; }
        public Builder javadoc(String javadoc) { this.javadoc = javadoc; return this; }
        public Builder description(String description) { this.description = description; return this; }

        // Value
        public Builder defaultValue(String defaultValue) { this.defaultValue = defaultValue; return this; }

        // Annotations
        public Builder annotations(List<AnnotationInfo> annotations) { this.annotations = new ArrayList<>(annotations); return this; }
        public Builder addAnnotation(AnnotationInfo annotation) { this.annotations.add(annotation); return this; }

        public FieldInfo build() {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("Field name cannot be null or empty");
            }

            if (type == null || type.trim().isEmpty()) {
                throw new IllegalArgumentException("Field type cannot be null or empty");
            }

            return new FieldInfo(this);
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
        if (isTransient()) sb.append("transient ");
        if (isVolatile()) sb.append("volatile ");

        sb.append(type).append(" ").append(name);

        if (hasDefaultValue()) {
            sb.append(" = ").append(defaultValue);
        }

        return sb.toString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        FieldInfo fieldInfo = (FieldInfo) obj;
        return Objects.equals(name, fieldInfo.name) && Objects.equals(type, fieldInfo.type);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, type);
    }
}
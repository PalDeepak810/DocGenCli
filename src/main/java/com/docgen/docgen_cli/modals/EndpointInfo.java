package com.docgen.docgen_cli.modals;

import java.util.*;

/**
 * REST endpoint information model for Spring Boot controllers.
 * Contains detailed metadata about HTTP endpoints, parameters, and responses.
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public class EndpointInfo {

    // Basic endpoint information
    private final String path;
    private final String httpMethod;
    private final String methodName;
    private final String controllerName;
    private final String controllerClass;

    // Request information
    private final List<ParameterInfo> parameters;
    private final List<String> consumes; // Content-Type that endpoint accepts
    private final List<String> produces; // Content-Type that endpoint produces

    // Response information
    private final String returnType;
    private final List<String> possibleResponseCodes;
    private final String responseDescription;

    // Documentation
    private final String description;
    private final String summary;
    private final String operationId;

    // Security and validation
    private final boolean requiresAuthentication;
    private final List<String> requiredRoles;
    private final boolean hasValidation;

    // Annotations
    private final List<AnnotationInfo> annotations;

    // OpenAPI/Swagger information
    private final Map<String, String> openApiTags;
    private final String deprecationNote;
    private final boolean isDeprecated;

    // Private constructor - use Builder
    private EndpointInfo(Builder builder) {
        this.path = builder.path;
        this.httpMethod = builder.httpMethod;
        this.methodName = builder.methodName;
        this.controllerName = builder.controllerName;
        this.controllerClass = builder.controllerClass;

        this.parameters = List.copyOf(builder.parameters);
        this.consumes = List.copyOf(builder.consumes);
        this.produces = List.copyOf(builder.produces);

        this.returnType = builder.returnType;
        this.possibleResponseCodes = List.copyOf(builder.possibleResponseCodes);
        this.responseDescription = builder.responseDescription;

        this.description = builder.description;
        this.summary = builder.summary;
        this.operationId = builder.operationId != null ? builder.operationId : generateOperationId();

        this.requiresAuthentication = builder.requiresAuthentication;
        this.requiredRoles = List.copyOf(builder.requiredRoles);
        this.hasValidation = detectValidation(builder.parameters);

        this.annotations = List.copyOf(builder.annotations);

        this.openApiTags = Map.copyOf(builder.openApiTags);
        this.deprecationNote = builder.deprecationNote;
        this.isDeprecated = builder.isDeprecated || (deprecationNote != null);
    }

    // === GETTERS ===

    // Basic information
    public String getPath() { return path; }
    public String getHttpMethod() { return httpMethod; }
    public String getMethodName() { return methodName; }
    public String getControllerName() { return controllerName; }
    public String getControllerClass() { return controllerClass; }

    // Request information
    public List<ParameterInfo> getParameters() { return parameters; }
    public List<String> getConsumes() { return consumes; }
    public List<String> getProduces() { return produces; }

    // Response information
    public String getReturnType() { return returnType; }
    public List<String> getPossibleResponseCodes() { return possibleResponseCodes; }
    public String getResponseDescription() { return responseDescription; }

    // Documentation
    public String getDescription() { return description; }
    public String getSummary() { return summary; }
    public String getOperationId() { return operationId; }

    // Security
    public boolean requiresAuthentication() { return requiresAuthentication; }
    public List<String> getRequiredRoles() { return requiredRoles; }
    public boolean hasValidation() { return hasValidation; }

    // Annotations
    public List<AnnotationInfo> getAnnotations() { return annotations; }

    // OpenAPI
    public Map<String, String> getOpenApiTags() { return openApiTags; }
    public String getDeprecationNote() { return deprecationNote; }
    public boolean isDeprecated() { return isDeprecated; }

    // === CONVENIENCE METHODS ===

    /**
     * Get full endpoint signature
     */
    public String getFullSignature() {
        return httpMethod + " " + path;
    }

    /**
     * Get parameters by type
     */
    public List<ParameterInfo> getParametersByType(ParameterType type) {
        return parameters.stream()
                .filter(param -> param.getParameterType() == type)
                .toList();
    }

    /**
     * Get path parameters
     */
    public List<ParameterInfo> getPathParameters() {
        return getParametersByType(ParameterType.PATH);
    }

    /**
     * Get query parameters
     */
    public List<ParameterInfo> getQueryParameters() {
        return getParametersByType(ParameterType.QUERY);
    }

    /**
     * Get request body parameters
     */
    public List<ParameterInfo> getRequestBodyParameters() {
        return getParametersByType(ParameterType.REQUEST_BODY);
    }

    /**
     * Get header parameters
     */
    public List<ParameterInfo> getHeaderParameters() {
        return getParametersByType(ParameterType.HEADER);
    }

    /**
     * Check if endpoint has specific parameter type
     */
    public boolean hasParameterType(ParameterType type) {
        return parameters.stream().anyMatch(param -> param.getParameterType() == type);
    }

    /**
     * Check if endpoint has request body
     */
    public boolean hasRequestBody() {
        return hasParameterType(ParameterType.REQUEST_BODY);
    }

    /**
     * Get endpoint purpose based on HTTP method and path
     */
    public String getEndpointPurpose() {
        if (description != null && !description.trim().isEmpty()) {
            return description;
        }

        String resource = extractResourceFromPath();

        return switch (httpMethod.toUpperCase()) {
            case "GET" -> path.contains("{") ?
                    "Retrieve a specific " + resource :
                    "Retrieve " + resource + " collection";
            case "POST" -> "Create a new " + resource;
            case "PUT" -> "Update a " + resource;
            case "PATCH" -> "Partially update a " + resource;
            case "DELETE" -> "Delete a " + resource;
            default -> httpMethod + " operation on " + resource;
        };
    }

    /**
     * Get endpoint category based on path and controller
     */
    public String getEndpointCategory() {
        String path = this.path.toLowerCase();

        if (path.contains("/api/v")) return "API";
        if (path.contains("/admin")) return "Admin";
        if (path.contains("/auth")) return "Authentication";
        if (path.contains("/user")) return "User Management";
        if (path.contains("/public")) return "Public";
        if (controllerName.toLowerCase().contains("controller")) {
            return controllerName.replace("Controller", "");
        }

        return "General";
    }

    /**
     * Check if endpoint is CRUD operation
     */
    public boolean isCrudOperation() {
        return Set.of("GET", "POST", "PUT", "PATCH", "DELETE").contains(httpMethod.toUpperCase());
    }

    /**
     * Check if endpoint is safe (GET, HEAD, OPTIONS)
     */
    public boolean isSafeOperation() {
        return Set.of("GET", "HEAD", "OPTIONS").contains(httpMethod.toUpperCase());
    }

    /**
     * Check if endpoint is idempotent
     */
    public boolean isIdempotentOperation() {
        return Set.of("GET", "HEAD", "PUT", "DELETE", "OPTIONS").contains(httpMethod.toUpperCase());
    }

    // === PRIVATE HELPER METHODS ===

    private String generateOperationId() {
        if (methodName != null && controllerName != null) {
            return controllerName.toLowerCase() + "_" + methodName;
        }

        String resource = extractResourceFromPath();
        return httpMethod.toLowerCase() + resource.substring(0, 1).toUpperCase() + resource.substring(1);
    }

    private String extractResourceFromPath() {
        if (path == null || path.isEmpty()) return "resource";

        String[] segments = path.split("/");
        for (String segment : segments) {
            if (!segment.isEmpty() && !segment.startsWith("{") && !segment.equals("api")) {
                return segment;
            }
        }

        return "resource";
    }

    private boolean detectValidation(List<ParameterInfo> parameters) {
        return parameters.stream().anyMatch(param -> param.hasValidation());
    }

    // === NESTED CLASSES ===

    /**
     * Endpoint parameter information
     */
    public static class ParameterInfo {
        private final String name;
        private final String type;
        private final ParameterType parameterType;
        private final boolean required;
        private final String defaultValue;
        private final String description;
        private final List<AnnotationInfo> annotations;

        public ParameterInfo(String name, String type, ParameterType parameterType,
                             boolean required, String defaultValue, String description,
                             List<AnnotationInfo> annotations) {
            this.name = name;
            this.type = type;
            this.parameterType = parameterType;
            this.required = required;
            this.defaultValue = defaultValue;
            this.description = description;
            this.annotations = List.copyOf(annotations);
        }

        public String getName() { return name; }
        public String getType() { return type; }
        public ParameterType getParameterType() { return parameterType; }
        public boolean isRequired() { return required; }
        public String getDefaultValue() { return defaultValue; }
        public String getDescription() { return description; }
        public List<AnnotationInfo> getAnnotations() { return annotations; }

        public boolean hasDefaultValue() { return defaultValue != null; }

        public boolean hasValidation() {
            return annotations.stream()
                    .anyMatch(ann -> ann.getName().contains("Valid") ||
                            ann.getName().contains("NotNull") ||
                            ann.getName().contains("Size"));
        }

        @Override
        public String toString() {
            return String.format("%s %s %s", parameterType.name().toLowerCase(), type, name);
        }
    }

    /**
     * Parameter type enumeration
     */
    public enum ParameterType {
        PATH("Path Parameter"),
        QUERY("Query Parameter"),
        REQUEST_BODY("Request Body"),
        HEADER("Header Parameter"),
        FORM("Form Parameter"),
        COOKIE("Cookie Parameter");

        private final String displayName;

        ParameterType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() { return displayName; }
    }

    // === BUILDER PATTERN ===

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String path;
        private String httpMethod;
        private String methodName;
        private String controllerName;
        private String controllerClass;

        private List<ParameterInfo> parameters = new ArrayList<>();
        private List<String> consumes = new ArrayList<>();
        private List<String> produces = new ArrayList<>();

        private String returnType;
        private List<String> possibleResponseCodes = new ArrayList<>();
        private String responseDescription;

        private String description;
        private String summary;
        private String operationId;

        private boolean requiresAuthentication = false;
        private List<String> requiredRoles = new ArrayList<>();

        private List<AnnotationInfo> annotations = new ArrayList<>();

        private Map<String, String> openApiTags = new HashMap<>();
        private String deprecationNote;
        private boolean isDeprecated = false;

        // Basic setters
        public Builder path(String path) { this.path = path; return this; }
        public Builder httpMethod(String httpMethod) { this.httpMethod = httpMethod; return this; }
        public Builder methodName(String methodName) { this.methodName = methodName; return this; }
        public Builder controllerName(String controllerName) { this.controllerName = controllerName; return this; }
        public Builder controllerClass(String controllerClass) { this.controllerClass = controllerClass; return this; }

        // Request information
        public Builder parameters(List<ParameterInfo> parameters) { this.parameters = new ArrayList<>(parameters); return this; }
        public Builder addParameter(ParameterInfo parameter) { this.parameters.add(parameter); return this; }
        public Builder consumes(List<String> consumes) { this.consumes = new ArrayList<>(consumes); return this; }
        public Builder produces(List<String> produces) { this.produces = new ArrayList<>(produces); return this; }

        // Response information
        public Builder returnType(String returnType) { this.returnType = returnType; return this; }
        public Builder possibleResponseCodes(List<String> codes) { this.possibleResponseCodes = new ArrayList<>(codes); return this; }
        public Builder responseDescription(String description) { this.responseDescription = description; return this; }

        // Documentation
        public Builder description(String description) { this.description = description; return this; }
        public Builder summary(String summary) { this.summary = summary; return this; }
        public Builder operationId(String operationId) { this.operationId = operationId; return this; }

        // Security
        public Builder requiresAuthentication(boolean requiresAuth) { this.requiresAuthentication = requiresAuth; return this; }
        public Builder requiredRoles(List<String> roles) { this.requiredRoles = new ArrayList<>(roles); return this; }

        // Annotations
        public Builder annotations(List<AnnotationInfo> annotations) { this.annotations = new ArrayList<>(annotations); return this; }

        // OpenAPI
        public Builder openApiTags(Map<String, String> tags) { this.openApiTags = new HashMap<>(tags); return this; }
        public Builder deprecationNote(String note) { this.deprecationNote = note; return this; }
        public Builder isDeprecated(boolean deprecated) { this.isDeprecated = deprecated; return this; }

        public EndpointInfo build() {
            if (path == null || path.trim().isEmpty()) {
                throw new IllegalArgumentException("Endpoint path cannot be null or empty");
            }

            if (httpMethod == null || httpMethod.trim().isEmpty()) {
                throw new IllegalArgumentException("HTTP method cannot be null or empty");
            }

            return new EndpointInfo(this);
        }
    }

    @Override
    public String toString() {
        return String.format("EndpointInfo{%s %s, method=%s, controller=%s}",
                httpMethod, path, methodName, controllerName);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        EndpointInfo that = (EndpointInfo) obj;
        return Objects.equals(path, that.path) &&
                Objects.equals(httpMethod, that.httpMethod) &&
                Objects.equals(methodName, that.methodName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(path, httpMethod, methodName);
    }
}
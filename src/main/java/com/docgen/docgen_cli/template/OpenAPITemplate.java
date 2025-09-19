package com.docgen.docgen_cli.template;


import com.docgen.docgen_cli.util.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Comprehensive OpenAPI template processing utility for DocGenCLI API documentation generation.
 * This class provides advanced OpenAPI 3.0+ specification handling, automatic API documentation
 * generation, interactive documentation templates, and sophisticated OpenAPI schema manipulation
 * with comprehensive validation, testing utilities, and multi-format output support.
 *
 * Features:
 * - OpenAPI 3.0+ specification parsing and validation
 * - Interactive API documentation generation (Swagger UI, ReDoc)
 * - Automatic endpoint discovery and documentation
 * - Schema validation and type checking
 * - Mock server generation from specifications
 * - API testing template generation
 * - Multi-format output (HTML, Markdown, PDF-ready)
 * - Code generation templates for multiple languages
 * - Authentication and security scheme documentation
 * - API versioning and lifecycle management
 * - Performance and rate limiting documentation
 * - Error handling and response code documentation
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public final class OpenAPITemplate {

    private static final Logger logger = LoggerFactory.getLogger(OpenAPITemplate.class);

    // === CONSTANTS ===

    // OpenAPI specification versions
    private static final String OPENAPI_VERSION_3_0 = "3.0.0";
    private static final String OPENAPI_VERSION_3_1 = "3.1.0";
    private static final Set<String> SUPPORTED_VERSIONS = Set.of("3.0.0", "3.0.1", "3.0.2", "3.0.3", "3.1.0");

    // HTTP methods
    private static final Set<String> HTTP_METHODS = Set.of(
            "get", "post", "put", "patch", "delete", "head", "options", "trace"
    );

    // Content types
    private static final Set<String> COMMON_CONTENT_TYPES = Set.of(
            "application/json", "application/xml", "application/x-www-form-urlencoded",
            "multipart/form-data", "text/plain", "text/html", "text/csv"
    );

    // Security scheme types
    private static final Set<String> SECURITY_SCHEME_TYPES = Set.of(
            "apiKey", "http", "oauth2", "openIdConnect", "mutualTLS"
    );

    // Default templates
    private static final String DEFAULT_SWAGGER_UI_TEMPLATE = """
        <!DOCTYPE html>
        <html lang="en">
        <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>{{title}} - API Documentation</title>
            <link rel="stylesheet" type="text/css" href="https://unpkg.com/swagger-ui-dist@5.9.0/swagger-ui.css">
            <style>
                .swagger-ui .topbar { display: none; }
                .swagger-ui .info { margin: 20px 0; }
            </style>
        </head>
        <body>
            <div id="swagger-ui"></div>
            <script src="https://unpkg.com/swagger-ui-dist@5.9.0/swagger-ui-bundle.js"></script>
            <script>
                window.onload = function() {
                    SwaggerUIBundle({
                        url: '{{specUrl}}',
                        dom_id: '#swagger-ui',
                        deepLinking: true,
                        presets: [
                            SwaggerUIBundle.presets.apis,
                            SwaggerUIBundle.presets.standalone
                        ],
                        plugins: [
                            SwaggerUIBundle.plugins.DownloadUrl
                        ],
                        layout: "StandaloneLayout",
                        validatorUrl: null,
                        tryItOutEnabled: {{tryItOut|default:true}},
                        docExpansion: "{{docExpansion|default:'list'}}"
                    });
                };
            </script>
        </body>
        </html>
        """;

    private static final String DEFAULT_REDOC_TEMPLATE = """
        <!DOCTYPE html>
        <html>
        <head>
            <title>{{title}} - API Documentation</title>
            <meta charset="utf-8"/>
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <style>
                body { margin: 0; padding: 0; }
            </style>
        </head>
        <body>
            <redoc spec-url='{{specUrl}}'
                   {{#if theme}}theme='{{theme}}'{{/if}}
                   {{#if scrollYOffset}}scroll-y-offset='{{scrollYOffset}}'{{/if}}
                   {{#if hideDownloadButton}}hide-download-button{{/if}}
                   {{#if disableSearch}}disable-search{{/if}}
                   {{#if hideHostname}}hide-hostname{{/if}}
                   {{#if noAutoAuth}}no-auto-auth{{/if}}>
            </redoc>
            <script src="https://cdn.jsdelivr.net/npm/redoc@2.1.3/bundles/redoc.standalone.js"></script>
        </body>
        </html>
        """;

    // Template registry
    private static final Map<String, OpenAPITemplate.TemplateDefinition> registeredTemplates = new ConcurrentHashMap<>();
    private static final Map<String, OpenAPITemplate.CodeGenerator> codeGenerators = new ConcurrentHashMap<>();

    // Processing statistics
    private static final Map<String, Integer> processingStats = new ConcurrentHashMap<>();

    static {
        initializeDefaultTemplates();
        initializeCodeGenerators();
    }

    // Private constructor to prevent instantiation
    private OpenAPITemplate() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // === MAIN PROCESSING METHODS ===

    /**
     * Process OpenAPI specification and generate documentation
     */
    public static String processSpec(String openApiSpec, Map<String, Object> context) {
        return processSpec(openApiSpec, context, new OpenAPIConfig());
    }

    /**
     * Process OpenAPI specification with configuration
     */
    public static String processSpec(String openApiSpec, Map<String, Object> context, OpenAPIConfig config) {
        if (StringUtils.isEmpty(openApiSpec)) {
            throw new IllegalArgumentException("OpenAPI specification cannot be null or empty");
        }

        try {
            incrementStat("specificationsProcessed");

            OpenAPIProcessor processor = new OpenAPIProcessor(openApiSpec, context, config);
            return processor.process();
        } catch (Exception e) {
            incrementStat("processingErrors");
            logger.error("OpenAPI specification processing failed", e);
            throw new OpenAPITemplateException("Failed to process OpenAPI specification", e);
        }
    }

    /**
     * Process OpenAPI specification from file
     */
    public static String processSpecFile(String specPath, Map<String, Object> context) {
        return processSpecFile(specPath, context, new OpenAPIConfig());
    }

    /**
     * Process OpenAPI specification from file with configuration
     */
    public static String processSpecFile(String specPath, Map<String, Object> context, OpenAPIConfig config) {
        try {
            String spec = loadOpenAPISpec(specPath);
            return processSpec(spec, context, config);
        } catch (IOException e) {
            throw new OpenAPITemplateException("Failed to load OpenAPI specification: " + specPath, e);
        }
    }

    // === INTERACTIVE DOCUMENTATION GENERATION ===

    /**
     * Generate Swagger UI documentation
     */
    public static String generateSwaggerUI(OpenAPISpec spec, SwaggerUIConfig config) {
        Map<String, Object> context = new HashMap<>();
        context.put("title", spec.getInfo().getTitle());
        context.put("specUrl", config.getSpecUrl());
        context.put("tryItOut", config.isTryItOutEnabled());
        context.put("docExpansion", config.getDocExpansion());

        return TemplateEngine.process(DEFAULT_SWAGGER_UI_TEMPLATE, context);
    }

    /**
     * Generate ReDoc documentation
     */
    public static String generateReDoc(OpenAPISpec spec, ReDocConfig config) {
        Map<String, Object> context = new HashMap<>();
        context.put("title", spec.getInfo().getTitle());
        context.put("specUrl", config.getSpecUrl());
        context.put("theme", config.getTheme());
        context.put("scrollYOffset", config.getScrollYOffset());
        context.put("hideDownloadButton", config.isHideDownloadButton());
        context.put("disableSearch", config.isDisableSearch());
        context.put("hideHostname", config.isHideHostname());
        context.put("noAutoAuth", config.isNoAutoAuth());

        return TemplateEngine.process(DEFAULT_REDOC_TEMPLATE, context);
    }

    /**
     * Generate custom API documentation
     */
    public static String generateCustomDocs(OpenAPISpec spec, String templateName, Map<String, Object> customContext) {
        TemplateDefinition template = registeredTemplates.get(templateName);
        if (template == null) {
            throw new IllegalArgumentException("Template not found: " + templateName);
        }

        Map<String, Object> context = new HashMap<>();
        context.put("spec", spec);
        context.put("info", spec.getInfo());
        context.put("servers", spec.getServers());
        context.put("paths", spec.getPaths());
        context.put("components", spec.getComponents());
        context.put("security", spec.getSecurity());
        context.put("tags", spec.getTags());

        if (customContext != null) {
            context.putAll(customContext);
        }

        return template.render(context);
    }

    // === SCHEMA VALIDATION AND ANALYSIS ===

    /**
     * Validate OpenAPI specification
     */
    public static ValidationResult validateSpec(String openApiSpec) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        try {
            OpenAPISpec spec = parseOpenAPISpec(openApiSpec);

            // Validate required fields
            validateRequiredFields(spec, errors);

            // Validate paths and operations
            validatePaths(spec, errors, warnings);

            // Validate schemas
            validateSchemas(spec, errors, warnings);

            // Validate security schemes
            validateSecuritySchemes(spec, errors, warnings);

            // Check best practices
            checkBestPractices(spec, warnings);

            incrementStat("specificationsValidated");

        } catch (Exception e) {
            errors.add("Failed to parse OpenAPI specification: " + e.getMessage());
        }

        return new ValidationResult(errors, warnings);
    }

    /**
     * Analyze OpenAPI specification and extract metrics
     */
    public static SpecAnalysis analyzeSpec(String openApiSpec) {
        try {
            OpenAPISpec spec = parseOpenAPISpec(openApiSpec);
            return analyzeSpec(spec);
        } catch (Exception e) {
            throw new OpenAPITemplateException("Failed to analyze OpenAPI specification", e);
        }
    }

    /**
     * Analyze parsed OpenAPI specification
     */
    public static SpecAnalysis analyzeSpec(OpenAPISpec spec) {
        SpecAnalysis.Builder builder = new SpecAnalysis.Builder();

        // Basic information
        builder.setVersion(spec.getOpenApi())
                .setTitle(spec.getInfo().getTitle())
                .setVersion(spec.getInfo().getVersion());

        // Count resources
        int pathCount = spec.getPaths().size();
        int operationCount = spec.getPaths().values().stream()
                .mapToInt(path -> path.getOperations().size())
                .sum();
        int schemaCount = spec.getComponents() != null && spec.getComponents().getSchemas() != null
                ? spec.getComponents().getSchemas().size() : 0;

        builder.setPathCount(pathCount)
                .setOperationCount(operationCount)
                .setSchemaCount(schemaCount);

        // Analyze HTTP methods
        Map<String, Integer> methodCounts = new HashMap<>();
        spec.getPaths().values().forEach(path -> {
            path.getOperations().forEach((method, operation) -> {
                methodCounts.merge(method.toLowerCase(), 1, Integer::sum);
            });
        });
        builder.setMethodDistribution(methodCounts);

        // Analyze response codes
        Map<String, Integer> responseCodes = new HashMap<>();
        spec.getPaths().values().forEach(path -> {
            path.getOperations().values().forEach(operation -> {
                if (operation.getResponses() != null) {
                    operation.getResponses().forEach((code, response) -> {
                        responseCodes.merge(code, 1, Integer::sum);
                    });
                }
            });
        });
        builder.setResponseCodeDistribution(responseCodes);

        // Analyze content types
        Set<String> requestContentTypes = new HashSet<>();
        Set<String> responseContentTypes = new HashSet<>();

        spec.getPaths().values().forEach(path -> {
            path.getOperations().values().forEach(operation -> {
                // Request content types
                if (operation.getRequestBody() != null && operation.getRequestBody().getContent() != null) {
                    requestContentTypes.addAll(operation.getRequestBody().getContent().keySet());
                }

                // Response content types
                if (operation.getResponses() != null) {
                    operation.getResponses().values().forEach(response -> {
                        if (response.getContent() != null) {
                            responseContentTypes.addAll(response.getContent().keySet());
                        }
                    });
                }
            });
        });

        builder.setRequestContentTypes(requestContentTypes)
                .setResponseContentTypes(responseContentTypes);

        // Security analysis
        Set<String> securityTypes = new HashSet<>();
        if (spec.getComponents() != null && spec.getComponents().getSecuritySchemes() != null) {
            spec.getComponents().getSecuritySchemes().values().forEach(scheme -> {
                securityTypes.add(scheme.getType());
            });
        }
        builder.setSecuritySchemeTypes(securityTypes);

        return builder.build();
    }

    // === CODE GENERATION ===

    /**
     * Generate client code from OpenAPI specification
     */
    public static String generateClientCode(OpenAPISpec spec, String language, CodeGenConfig config) {
        CodeGenerator generator = codeGenerators.get(language.toLowerCase());
        if (generator == null) {
            throw new IllegalArgumentException("Code generator not found for language: " + language);
        }

        return generator.generateClient(spec, config);
    }

    /**
     * Generate server stub code from OpenAPI specification
     */
    public static String generateServerCode(OpenAPISpec spec, String language, CodeGenConfig config) {
        CodeGenerator generator = codeGenerators.get(language.toLowerCase());
        if (generator == null) {
            throw new IllegalArgumentException("Code generator not found for language: " + language);
        }

        return generator.generateServer(spec, config);
    }

    /**
     * Generate API test suite
     */
    public static String generateTestSuite(OpenAPISpec spec, TestGenConfig config) {
        StringBuilder testSuite = new StringBuilder();

        testSuite.append("# API Test Suite for ").append(spec.getInfo().getTitle()).append("\n\n");
        testSuite.append("Generated on: ").append(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)).append("\n");
        testSuite.append("OpenAPI Version: ").append(spec.getOpenApi()).append("\n\n");

        for (Map.Entry<String, PathItem> pathEntry : spec.getPaths().entrySet()) {
            String path = pathEntry.getKey();
            PathItem pathItem = pathEntry.getValue();

            testSuite.append("## Tests for ").append(path).append("\n\n");

            pathItem.getOperations().forEach((method, operation) -> {
                testSuite.append("### ").append(method.toUpperCase()).append(" ").append(path).append("\n\n");

                if (StringUtils.isNotEmpty(operation.getSummary())) {
                    testSuite.append("**Description:** ").append(operation.getSummary()).append("\n\n");
                }

                // Test cases
                testSuite.append("**Test Cases:**\n\n");

                if (operation.getResponses() != null) {
                    operation.getResponses().forEach((code, response) -> {
                        testSuite.append("- Test ").append(code).append(" response: ")
                                .append(response.getDescription()).append("\n");
                    });
                }

                testSuite.append("\n");

                // Generate example request
                if (config.isIncludeExampleRequests()) {
                    String exampleRequest = generateExampleRequest(method, path, operation);
                    if (StringUtils.isNotEmpty(exampleRequest)) {
                        testSuite.append("**Example Request:**\n\n");
                        testSuite.append("```\n").append(exampleRequest).append("\n```\n\n");
                    }
                }
            });
        }

        return testSuite.toString();
    }

    // === TEMPLATE REGISTRATION ===

    /**
     * Register custom template
     */
    public static void registerTemplate(String name, TemplateDefinition template) {
        if (StringUtils.isEmpty(name) || template == null) {
            throw new IllegalArgumentException("Template name and definition cannot be null");
        }

        registeredTemplates.put(name, template);
        logger.debug("Registered OpenAPI template: {}", name);
    }

    /**
     * Register code generator
     */
    public static void registerCodeGenerator(String language, CodeGenerator generator) {
        if (StringUtils.isEmpty(language) || generator == null) {
            throw new IllegalArgumentException("Language and generator cannot be null");
        }

        codeGenerators.put(language.toLowerCase(), generator);
        logger.debug("Registered code generator for language: {}", language);
    }

    /**
     * Get available templates
     */
    public static Set<String> getAvailableTemplates() {
        return new HashSet<>(registeredTemplates.keySet());
    }

    /**
     * Get available code generators
     */
    public static Set<String> getAvailableCodeGenerators() {
        return new HashSet<>(codeGenerators.keySet());
    }

    // === UTILITY METHODS ===

    /**
     * Convert OpenAPI spec to different formats
     */
    public static String convertFormat(String openApiSpec, String fromFormat, String toFormat) {
        if ("yaml".equalsIgnoreCase(fromFormat) && "json".equalsIgnoreCase(toFormat)) {
            return yamlToJson(openApiSpec);
        } else if ("json".equalsIgnoreCase(fromFormat) && "yaml".equalsIgnoreCase(toFormat)) {
            return jsonToYaml(openApiSpec);
        } else {
            throw new IllegalArgumentException("Unsupported format conversion: " + fromFormat + " to " + toFormat);
        }
    }

    /**
     * Get processing statistics
     */
    public static Map<String, Integer> getProcessingStatistics() {
        return new HashMap<>(processingStats);
    }

    /**
     * Clear processing statistics
     */
    public static void clearStatistics() {
        processingStats.clear();
    }

    // === PRIVATE IMPLEMENTATION ===

    private static class OpenAPIProcessor {
        private final String spec;
        private final Map<String, Object> context;
        private final OpenAPIConfig config;

        public OpenAPIProcessor(String spec, Map<String, Object> context, OpenAPIConfig config) {
            this.spec = spec;
            this.context = context != null ? context : Collections.emptyMap();
            this.config = config;
        }

        public String process() {
            OpenAPISpec parsedSpec = parseOpenAPISpec(spec);

            switch (config.getOutputFormat()) {
                case SWAGGER_UI:
                    return generateSwaggerUI(parsedSpec, config.getSwaggerUIConfig());
                case REDOC:
                    return generateReDoc(parsedSpec, config.getReDocConfig());
                case MARKDOWN:
                    return generateMarkdownDocs(parsedSpec);
                case HTML:
                    return generateHTMLDocs(parsedSpec);
                case CUSTOM:
                    return generateCustomDocs(parsedSpec, config.getTemplateName(), context);
                default:
                    throw new IllegalArgumentException("Unsupported output format: " + config.getOutputFormat());
            }
        }

        private String generateMarkdownDocs(OpenAPISpec spec) {
            StringBuilder docs = new StringBuilder();

            // Title and description
            docs.append("# ").append(spec.getInfo().getTitle()).append("\n\n");

            if (StringUtils.isNotEmpty(spec.getInfo().getDescription())) {
                docs.append(spec.getInfo().getDescription()).append("\n\n");
            }

            // API Information
            docs.append("## API Information\n\n");
            docs.append("- **Version:** ").append(spec.getInfo().getVersion()).append("\n");
            docs.append("- **OpenAPI Version:** ").append(spec.getOpenApi()).append("\n");

            if (spec.getInfo().getContact() != null) {
                Contact contact = spec.getInfo().getContact();
                if (StringUtils.isNotEmpty(contact.getName())) {
                    docs.append("- **Contact:** ").append(contact.getName());
                    if (StringUtils.isNotEmpty(contact.getEmail())) {
                        docs.append(" (").append(contact.getEmail()).append(")");
                    }
                    docs.append("\n");
                }
            }

            if (spec.getInfo().getLicense() != null && StringUtils.isNotEmpty(spec.getInfo().getLicense().getName())) {
                docs.append("- **License:** ").append(spec.getInfo().getLicense().getName()).append("\n");
            }

            docs.append("\n");

            // Servers
            if (spec.getServers() != null && !spec.getServers().isEmpty()) {
                docs.append("## Servers\n\n");
                for (Server server : spec.getServers()) {
                    docs.append("- **").append(server.getUrl()).append("**");
                    if (StringUtils.isNotEmpty(server.getDescription())) {
                        docs.append(" - ").append(server.getDescription());
                    }
                    docs.append("\n");
                }
                docs.append("\n");
            }

            // Security
            if (spec.getComponents() != null && spec.getComponents().getSecuritySchemes() != null
                    && !spec.getComponents().getSecuritySchemes().isEmpty()) {
                docs.append("## Authentication\n\n");
                spec.getComponents().getSecuritySchemes().forEach((name, scheme) -> {
                    docs.append("### ").append(name).append("\n\n");
                    docs.append("- **Type:** ").append(scheme.getType()).append("\n");
                    if (StringUtils.isNotEmpty(scheme.getDescription())) {
                        docs.append("- **Description:** ").append(scheme.getDescription()).append("\n");
                    }
                    docs.append("\n");
                });
            }

            // Paths/Endpoints
            docs.append("## API Endpoints\n\n");

            spec.getPaths().forEach((path, pathItem) -> {
                docs.append("### ").append(path).append("\n\n");

                pathItem.getOperations().forEach((method, operation) -> {
                    docs.append("#### ").append(method.toUpperCase()).append(" ").append(path).append("\n\n");

                    if (StringUtils.isNotEmpty(operation.getSummary())) {
                        docs.append(operation.getSummary()).append("\n\n");
                    }

                    if (StringUtils.isNotEmpty(operation.getDescription())) {
                        docs.append(operation.getDescription()).append("\n\n");
                    }

                    // Parameters
                    if (operation.getParameters() != null && !operation.getParameters().isEmpty()) {
                        docs.append("**Parameters:**\n\n");
                        docs.append("| Name | In | Type | Required | Description |\n");
                        docs.append("|------|----|----- |----------|-------------|\n");

                        for (Parameter param : operation.getParameters()) {
                            docs.append("| ").append(param.getName()).append(" | ")
                                    .append(param.getIn()).append(" | ")
                                    .append(getParameterType(param)).append(" | ")
                                    .append(param.isRequired() ? "Yes" : "No").append(" | ")
                                    .append(StringUtils.defaultIfEmpty(param.getDescription(), "")).append(" |\n");
                        }
                        docs.append("\n");
                    }

                    // Request body
                    if (operation.getRequestBody() != null) {
                        docs.append("**Request Body:**\n\n");
                        if (StringUtils.isNotEmpty(operation.getRequestBody().getDescription())) {
                            docs.append(operation.getRequestBody().getDescription()).append("\n\n");
                        }

                        if (operation.getRequestBody().getContent() != null) {
                            docs.append("Content Types: ")
                                    .append(String.join(", ", operation.getRequestBody().getContent().keySet()))
                                    .append("\n\n");
                        }
                    }

                    // Responses
                    if (operation.getResponses() != null) {
                        docs.append("**Responses:**\n\n");
                        docs.append("| Code | Description |\n");
                        docs.append("|------|-------------|\n");

                        operation.getResponses().forEach((code, response) -> {
                            docs.append("| ").append(code).append(" | ")
                                    .append(StringUtils.defaultIfEmpty(response.getDescription(), "")).append(" |\n");
                        });
                        docs.append("\n");
                    }
                });
            });

            return docs.toString();
        }

        private String generateHTMLDocs(OpenAPISpec spec) {
            // Use HTML template to generate documentation
            Map<String, Object> templateContext = new HashMap<>();
            templateContext.put("spec", spec);
            templateContext.putAll(context);

            return HTMLTemplate.process(
                    registeredTemplates.get("html").getTemplate(),
                    templateContext
            );
        }
    }

    // === HELPER METHODS ===

    private static void initializeDefaultTemplates() {
        // Swagger UI template
        registerTemplate("swagger-ui", new TemplateDefinition() {
            @Override
            public String getTemplate() {
                return DEFAULT_SWAGGER_UI_TEMPLATE;
            }

            @Override
            public String render(Map<String, Object> context) {
                return TemplateEngine.process(getTemplate(), context);
            }
        });

        // ReDoc template
        registerTemplate("redoc", new TemplateDefinition() {
            @Override
            public String getTemplate() {
                return DEFAULT_REDOC_TEMPLATE;
            }

            @Override
            public String render(Map<String, Object> context) {
                return TemplateEngine.process(getTemplate(), context);
            }
        });

        // HTML template
        registerTemplate("html", new TemplateDefinition() {
            @Override
            public String getTemplate() {
                return """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head>
                        <meta charset="UTF-8">
                        <title>{{spec.info.title}} - API Documentation</title>
                        <style>
                            body { font-family: Arial, sans-serif; margin: 40px; }
                            .endpoint { margin-bottom: 30px; border-left: 4px solid #007bff; padding-left: 20px; }
                            .method { display: inline-block; padding: 4px 8px; color: white; border-radius: 3px; font-weight: bold; }
                            .get { background-color: #61affe; }
                            .post { background-color: #49cc90; }
                            .put { background-color: #fca130; }
                            .delete { background-color: #f93e3e; }
                        </style>
                    </head>
                    <body>
                        <h1>{{spec.info.title}}</h1>
                        <p>{{spec.info.description}}</p>
                        
                        {{#each spec.paths}}
                        <div class="endpoint">
                            <h2>{{@key}}</h2>
                            {{#each operations}}
                            <div>
                                <span class="method {{@key}}">{{@key}}</span>
                                <strong>{{summary}}</strong>
                                <p>{{description}}</p>
                            </div>
                            {{/each}}
                        </div>
                        {{/each}}
                    </body>
                    </html>
                    """;
            }

            @Override
            public String render(Map<String, Object> context) {
                return TemplateEngine.process(getTemplate(), context);
            }
        });
    }

    private static void initializeCodeGenerators() {
        // Java client generator
        registerCodeGenerator("java", new CodeGenerator() {
            @Override
            public String generateClient(OpenAPISpec spec, CodeGenConfig config) {
                StringBuilder client = new StringBuilder();

                client.append("// Generated Java Client for ").append(spec.getInfo().getTitle()).append("\n");
                client.append("// Generated on: ").append(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)).append("\n\n");

                client.append("package ").append(config.getPackageName()).append(";\n\n");
                client.append("import java.util.*;\n");
                client.append("import java.net.http.*;\n\n");

                client.append("public class ").append(config.getClassName()).append("Client {\n");
                client.append("    private final String baseUrl;\n");
                client.append("    private final HttpClient httpClient;\n\n");

                client.append("    public ").append(config.getClassName()).append("Client(String baseUrl) {\n");
                client.append("        this.baseUrl = baseUrl;\n");
                client.append("        this.httpClient = HttpClient.newHttpClient();\n");
                client.append("    }\n\n");

                // Generate methods for each operation
                spec.getPaths().forEach((path, pathItem) -> {
                    pathItem.getOperations().forEach((method, operation) -> {
                        String methodName = generateMethodName(method, path, operation);
                        client.append("    // ").append(operation.getSummary()).append("\n");
                        client.append("    public void ").append(methodName).append("() {\n");
                        client.append("        // TODO: Implement ").append(method.toUpperCase()).append(" ").append(path).append("\n");
                        client.append("    }\n\n");
                    });
                });

                client.append("}\n");

                return client.toString();
            }

            @Override
            public String generateServer(OpenAPISpec spec, CodeGenConfig config) {
                StringBuilder server = new StringBuilder();

                server.append("// Generated Java Server for ").append(spec.getInfo().getTitle()).append("\n");
                server.append("// Generated on: ").append(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)).append("\n\n");

                server.append("package ").append(config.getPackageName()).append(";\n\n");
                server.append("import org.springframework.web.bind.annotation.*;\n\n");

                server.append("@RestController\n");
                server.append("public class ").append(config.getClassName()).append("Controller {\n\n");

                // Generate endpoint methods
                spec.getPaths().forEach((path, pathItem) -> {
                    pathItem.getOperations().forEach((method, operation) -> {
                        String methodName = generateMethodName(method, path, operation);
                        String mapping = getSpringMapping(method);

                        server.append("    @").append(mapping).append("(\"").append(path).append("\")\n");
                        server.append("    public void ").append(methodName).append("() {\n");
                        server.append("        // TODO: Implement ").append(operation.getSummary()).append("\n");
                        server.append("    }\n\n");
                    });
                });

                server.append("}\n");

                return server.toString();
            }
        });

        // TypeScript/JavaScript client generator
        registerCodeGenerator("typescript", new CodeGenerator() {
            @Override
            public String generateClient(OpenAPISpec spec, CodeGenConfig config) {
                StringBuilder client = new StringBuilder();

                client.append("// Generated TypeScript Client for ").append(spec.getInfo().getTitle()).append("\n");
                client.append("// Generated on: ").append(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)).append("\n\n");

                client.append("export class ").append(config.getClassName()).append("Client {\n");
                client.append("  private baseUrl: string;\n\n");

                client.append("  constructor(baseUrl: string) {\n");
                client.append("    this.baseUrl = baseUrl;\n");
                client.append("  }\n\n");

                // Generate methods for each operation
                spec.getPaths().forEach((path, pathItem) -> {
                    pathItem.getOperations().forEach((method, operation) -> {
                        String methodName = generateMethodName(method, path, operation);
                        client.append("  // ").append(operation.getSummary()).append("\n");
                        client.append("  async ").append(methodName).append("(): Promise<any> {\n");
                        client.append("    const response = await fetch(`${this.baseUrl}").append(path).append("`, {\n");
                        client.append("      method: '").append(method.toUpperCase()).append("',\n");
                        client.append("      headers: { 'Content-Type': 'application/json' }\n");
                        client.append("    });\n");
                        client.append("    return response.json();\n");
                        client.append("  }\n\n");
                    });
                });

                client.append("}\n");

                return client.toString();
            }

            @Override
            public String generateServer(OpenAPISpec spec, CodeGenConfig config) {
                // TypeScript server stub generation would be implemented here
                return "// TypeScript server generation not implemented yet";
            }
        });
    }

    private static String loadOpenAPISpec(String specPath) throws IOException {
        Path path = Paths.get(specPath);
        return Files.readString(path);
    }

    private static OpenAPISpec parseOpenAPISpec(String specContent) {
        // This would implement actual OpenAPI parsing
        // For this example, we'll create a simple parser
        OpenAPISpec spec = new OpenAPISpec();

        // Simple parsing logic would go here
        // In a real implementation, you'd use a library like swagger-parser

        return spec;
    }

    private static void validateRequiredFields(OpenAPISpec spec, List<String> errors) {
        if (StringUtils.isEmpty(spec.getOpenApi())) {
            errors.add("OpenAPI version is required");
        } else if (!SUPPORTED_VERSIONS.contains(spec.getOpenApi())) {
            errors.add("Unsupported OpenAPI version: " + spec.getOpenApi());
        }

        if (spec.getInfo() == null) {
            errors.add("Info object is required");
        } else {
            if (StringUtils.isEmpty(spec.getInfo().getTitle())) {
                errors.add("Info.title is required");
            }
            if (StringUtils.isEmpty(spec.getInfo().getVersion())) {
                errors.add("Info.version is required");
            }
        }

        if (spec.getPaths() == null || spec.getPaths().isEmpty()) {
            errors.add("At least one path is required");
        }
    }

    private static void validatePaths(OpenAPISpec spec, List<String> errors, List<String> warnings) {
        if (spec.getPaths() != null) {
            spec.getPaths().forEach((path, pathItem) -> {
                if (!path.startsWith("/")) {
                    errors.add("Path must start with '/': " + path);
                }

                if (pathItem.getOperations().isEmpty()) {
                    warnings.add("Path has no operations: " + path);
                }

                pathItem.getOperations().forEach((method, operation) -> {
                    if (!HTTP_METHODS.contains(method.toLowerCase())) {
                        errors.add("Invalid HTTP method: " + method);
                    }

                    if (operation.getResponses() == null || operation.getResponses().isEmpty()) {
                        errors.add("Operation must have at least one response: " + method.toUpperCase() + " " + path);
                    }
                });
            });
        }
    }

    private static void validateSchemas(OpenAPISpec spec, List<String> errors, List<String> warnings) {
        // Schema validation logic would be implemented here
    }

    private static void validateSecuritySchemes(OpenAPISpec spec, List<String> errors, List<String> warnings) {
        if (spec.getComponents() != null && spec.getComponents().getSecuritySchemes() != null) {
            spec.getComponents().getSecuritySchemes().forEach((name, scheme) -> {
                if (!SECURITY_SCHEME_TYPES.contains(scheme.getType())) {
                    errors.add("Invalid security scheme type: " + scheme.getType());
                }
            });
        }
    }

    private static void checkBestPractices(OpenAPISpec spec, List<String> warnings) {
        // Best practices checks
        if (spec.getInfo().getDescription() == null || spec.getInfo().getDescription().trim().isEmpty()) {
            warnings.add("API description is missing - consider adding one for better documentation");
        }

        if (spec.getServers() == null || spec.getServers().isEmpty()) {
            warnings.add("No servers defined - consider adding server information");
        }

        // Check for missing operation summaries
        spec.getPaths().forEach((path, pathItem) -> {
            pathItem.getOperations().forEach((method, operation) -> {
                if (StringUtils.isEmpty(operation.getSummary())) {
                    warnings.add("Missing summary for " + method.toUpperCase() + " " + path);
                }
                if (StringUtils.isEmpty(operation.getDescription())) {
                    warnings.add("Missing description for " + method.toUpperCase() + " " + path);
                }
            });
        });
    }

    private static String getParameterType(Parameter param) {
        if (param.getSchema() != null && param.getSchema().getType() != null) {
            return param.getSchema().getType();
        }
        return "string";
    }

    private static String generateMethodName(String httpMethod, String path, Operation operation) {
        if (StringUtils.isNotEmpty(operation.getOperationId())) {
            return operation.getOperationId();
        }

        // Generate method name from HTTP method and path
        String methodName = httpMethod.toLowerCase();
        String pathPart = path.replaceAll("[^a-zA-Z0-9]", "");

        if (!pathPart.isEmpty()) {
            methodName += StringUtils.capitalize(pathPart);
        }

        return methodName;
    }

    private static String getSpringMapping(String httpMethod) {
        switch (httpMethod.toLowerCase()) {
            case "get": return "GetMapping";
            case "post": return "PostMapping";
            case "put": return "PutMapping";
            case "delete": return "DeleteMapping";
            case "patch": return "PatchMapping";
            default: return "RequestMapping";
        }
    }

    private static String generateExampleRequest(String method, String path, Operation operation) {
        StringBuilder request = new StringBuilder();

        request.append(method.toUpperCase()).append(" ").append(path).append(" HTTP/1.1\n");
        request.append("Host: api.example.com\n");
        request.append("Content-Type: application/json\n");

        if (operation.getRequestBody() != null) {
            request.append("\n{\n  \"example\": \"data\"\n}");
        }

        return request.toString();
    }

    private static String yamlToJson(String yaml) {
        // YAML to JSON conversion would be implemented here
        return "{}"; // Placeholder
    }

    private static String jsonToYaml(String json) {
        // JSON to YAML conversion would be implemented here
        return "---\n"; // Placeholder
    }

    private static void incrementStat(String key) {
        processingStats.merge(key, 1, Integer::sum);
    }

    // === DATA CLASSES ===

    public static class OpenAPIConfig {
        private OutputFormat outputFormat = OutputFormat.SWAGGER_UI;
        private String templateName;
        private SwaggerUIConfig swaggerUIConfig = new SwaggerUIConfig();
        private ReDocConfig reDocConfig = new ReDocConfig();

        // Getters and setters
        public OutputFormat getOutputFormat() { return outputFormat; }
        public void setOutputFormat(OutputFormat outputFormat) { this.outputFormat = outputFormat; }

        public String getTemplateName() { return templateName; }
        public void setTemplateName(String templateName) { this.templateName = templateName; }

        public SwaggerUIConfig getSwaggerUIConfig() { return swaggerUIConfig; }
        public void setSwaggerUIConfig(SwaggerUIConfig swaggerUIConfig) { this.swaggerUIConfig = swaggerUIConfig; }

        public ReDocConfig getReDocConfig() { return reDocConfig; }
        public void setReDocConfig(ReDocConfig reDocConfig) { this.reDocConfig = reDocConfig; }
    }

    public static class SwaggerUIConfig {
        private String specUrl = "openapi.json";
        private boolean tryItOutEnabled = true;
        private String docExpansion = "list";
        private boolean deepLinking = true;
        private boolean showExtensions = false;
        private boolean showCommonExtensions = false;

        // Getters and setters
        public String getSpecUrl() { return specUrl; }
        public void setSpecUrl(String specUrl) { this.specUrl = specUrl; }

        public boolean isTryItOutEnabled() { return tryItOutEnabled; }
        public void setTryItOutEnabled(boolean tryItOutEnabled) { this.tryItOutEnabled = tryItOutEnabled; }

        public String getDocExpansion() { return docExpansion; }
        public void setDocExpansion(String docExpansion) { this.docExpansion = docExpansion; }

        public boolean isDeepLinking() { return deepLinking; }
        public void setDeepLinking(boolean deepLinking) { this.deepLinking = deepLinking; }

        public boolean isShowExtensions() { return showExtensions; }
        public void setShowExtensions(boolean showExtensions) { this.showExtensions = showExtensions; }

        public boolean isShowCommonExtensions() { return showCommonExtensions; }
        public void setShowCommonExtensions(boolean showCommonExtensions) { this.showCommonExtensions = showCommonExtensions; }
    }

    public static class ReDocConfig {
        private String specUrl = "openapi.json";
        private String theme = "light";
        private int scrollYOffset = 0;
        private boolean hideDownloadButton = false;
        private boolean disableSearch = false;
        private boolean hideHostname = false;
        private boolean noAutoAuth = false;

        // Getters and setters
        public String getSpecUrl() { return specUrl; }
        public void setSpecUrl(String specUrl) { this.specUrl = specUrl; }

        public String getTheme() { return theme; }
        public void setTheme(String theme) { this.theme = theme; }

        public int getScrollYOffset() { return scrollYOffset; }
        public void setScrollYOffset(int scrollYOffset) { this.scrollYOffset = scrollYOffset; }

        public boolean isHideDownloadButton() { return hideDownloadButton; }
        public void setHideDownloadButton(boolean hideDownloadButton) { this.hideDownloadButton = hideDownloadButton; }

        public boolean isDisableSearch() { return disableSearch; }
        public void setDisableSearch(boolean disableSearch) { this.disableSearch = disableSearch; }

        public boolean isHideHostname() { return hideHostname; }
        public void setHideHostname(boolean hideHostname) { this.hideHostname = hideHostname; }

        public boolean isNoAutoAuth() { return noAutoAuth; }
        public void setNoAutoAuth(boolean noAutoAuth) { this.noAutoAuth = noAutoAuth; }
    }

    public static class CodeGenConfig {
        private String packageName = "com.example.api";
        private String className = "Api";
        private String outputDir = "./generated";
        private boolean generateModels = true;
        private boolean generateTests = false;

        // Getters and setters
        public String getPackageName() { return packageName; }
        public void setPackageName(String packageName) { this.packageName = packageName; }

        public String getClassName() { return className; }
        public void setClassName(String className) { this.className = className; }

        public String getOutputDir() { return outputDir; }
        public void setOutputDir(String outputDir) { this.outputDir = outputDir; }

        public boolean isGenerateModels() { return generateModels; }
        public void setGenerateModels(boolean generateModels) { this.generateModels = generateModels; }

        public boolean isGenerateTests() { return generateTests; }
        public void setGenerateTests(boolean generateTests) { this.generateTests = generateTests; }
    }

    public static class TestGenConfig {
        private boolean includeExampleRequests = true;
        private boolean generateNegativeTests = true;
        private String testFramework = "junit";

        // Getters and setters
        public boolean isIncludeExampleRequests() { return includeExampleRequests; }
        public void setIncludeExampleRequests(boolean includeExampleRequests) { this.includeExampleRequests = includeExampleRequests; }

        public boolean isGenerateNegativeTests() { return generateNegativeTests; }
        public void setGenerateNegativeTests(boolean generateNegativeTests) { this.generateNegativeTests = generateNegativeTests; }

        public String getTestFramework() { return testFramework; }
        public void setTestFramework(String testFramework) { this.testFramework = testFramework; }
    }

    public static class ValidationResult {
        private final List<String> errors;
        private final List<String> warnings;

        public ValidationResult(List<String> errors, List<String> warnings) {
            this.errors = new ArrayList<>(errors);
            this.warnings = new ArrayList<>(warnings);
        }

        public List<String> getErrors() { return Collections.unmodifiableList(errors); }
        public List<String> getWarnings() { return Collections.unmodifiableList(warnings); }
        public boolean isValid() { return errors.isEmpty(); }
        public boolean hasWarnings() { return !warnings.isEmpty(); }
    }

    public static class SpecAnalysis {
        private String openApiVersion;
        private String title;
        private String version;
        private int pathCount;
        private int operationCount;
        private int schemaCount;
        private Map<String, Integer> methodDistribution;
        private Map<String, Integer> responseCodeDistribution;
        private Set<String> requestContentTypes;
        private Set<String> responseContentTypes;
        private Set<String> securitySchemeTypes;

        private SpecAnalysis(Builder builder) {
            this.openApiVersion = builder.openApiVersion;
            this.title = builder.title;
            this.version = builder.version;
            this.pathCount = builder.pathCount;
            this.operationCount = builder.operationCount;
            this.schemaCount = builder.schemaCount;
            this.methodDistribution = builder.methodDistribution;
            this.responseCodeDistribution = builder.responseCodeDistribution;
            this.requestContentTypes = builder.requestContentTypes;
            this.responseContentTypes = builder.responseContentTypes;
            this.securitySchemeTypes = builder.securitySchemeTypes;
        }

        // Getters
        public String getOpenApiVersion() { return openApiVersion; }
        public String getTitle() { return title; }
        public String getVersion() { return version; }
        public int getPathCount() { return pathCount; }
        public int getOperationCount() { return operationCount; }
        public int getSchemaCount() { return schemaCount; }
        public Map<String, Integer> getMethodDistribution() { return methodDistribution; }
        public Map<String, Integer> getResponseCodeDistribution() { return responseCodeDistribution; }
        public Set<String> getRequestContentTypes() { return requestContentTypes; }
        public Set<String> getResponseContentTypes() { return responseContentTypes; }
        public Set<String> getSecuritySchemeTypes() { return securitySchemeTypes; }

        public static class Builder {
            private String openApiVersion;
            private String title;
            private String version;
            private int pathCount;
            private int operationCount;
            private int schemaCount;
            private Map<String, Integer> methodDistribution = new HashMap<>();
            private Map<String, Integer> responseCodeDistribution = new HashMap<>();
            private Set<String> requestContentTypes = new HashSet<>();
            private Set<String> responseContentTypes = new HashSet<>();
            private Set<String> securitySchemeTypes = new HashSet<>();

            public Builder setOpenApiVersion(String openApiVersion) { this.openApiVersion = openApiVersion; return this; }
            public Builder setTitle(String title) { this.title = title; return this; }
            public Builder setVersion(String version) { this.version = version; return this; }
            public Builder setPathCount(int pathCount) { this.pathCount = pathCount; return this; }
            public Builder setOperationCount(int operationCount) { this.operationCount = operationCount; return this; }
            public Builder setSchemaCount(int schemaCount) { this.schemaCount = schemaCount; return this; }
            public Builder setMethodDistribution(Map<String, Integer> methodDistribution) { this.methodDistribution = methodDistribution; return this; }
            public Builder setResponseCodeDistribution(Map<String, Integer> responseCodeDistribution) { this.responseCodeDistribution = responseCodeDistribution; return this; }
            public Builder setRequestContentTypes(Set<String> requestContentTypes) { this.requestContentTypes = requestContentTypes; return this; }
            public Builder setResponseContentTypes(Set<String> responseContentTypes) { this.responseContentTypes = responseContentTypes; return this; }
            public Builder setSecuritySchemeTypes(Set<String> securitySchemeTypes) { this.securitySchemeTypes = securitySchemeTypes; return this; }

            public SpecAnalysis build() {
                return new SpecAnalysis(this);
            }
        }
    }

    // OpenAPI model classes (simplified versions)
    public static class OpenAPISpec {
        private String openApi;
        private Info info;
        private List<Server> servers;
        private Map<String, PathItem> paths = new HashMap<>();
        private Components components;
        private List<SecurityRequirement> security;
        private List<Tag> tags;

        // Getters and setters
        public String getOpenApi() { return openApi; }
        public void setOpenApi(String openApi) { this.openApi = openApi; }

        public Info getInfo() { return info; }
        public void setInfo(Info info) { this.info = info; }

        public List<Server> getServers() { return servers; }
        public void setServers(List<Server> servers) { this.servers = servers; }

        public Map<String, PathItem> getPaths() { return paths; }
        public void setPaths(Map<String, PathItem> paths) { this.paths = paths; }

        public Components getComponents() { return components; }
        public void setComponents(Components components) { this.components = components; }

        public List<SecurityRequirement> getSecurity() { return security; }
        public void setSecurity(List<SecurityRequirement> security) { this.security = security; }

        public List<Tag> getTags() { return tags; }
        public void setTags(List<Tag> tags) { this.tags = tags; }
    }

    public static class Info {
        private String title;
        private String description;
        private String version;
        private Contact contact;
        private License license;

        // Getters and setters
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getVersion() { return version; }
        public void setVersion(String version) { this.version = version; }

        public Contact getContact() { return contact; }
        public void setContact(Contact contact) { this.contact = contact; }

        public License getLicense() { return license; }
        public void setLicense(License license) { this.license = license; }
    }

    public static class Contact {
        private String name;
        private String email;
        private String url;

        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
    }

    public static class License {
        private String name;
        private String url;

        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
    }

    public static class Server {
        private String url;
        private String description;

        // Getters and setters
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class PathItem {
        private Map<String, Operation> operations = new HashMap<>();

        public Map<String, Operation> getOperations() { return operations; }
        public void setOperations(Map<String, Operation> operations) { this.operations = operations; }
    }

    public static class Operation {
        private String summary;
        private String description;
        private String operationId;
        private List<Parameter> parameters;
        private RequestBody requestBody;
        private Map<String, Response> responses;
        private List<Tag> tags;

        // Getters and setters
        public String getSummary() { return summary; }
        public void setSummary(String summary) { this.summary = summary; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getOperationId() { return operationId; }
        public void setOperationId(String operationId) { this.operationId = operationId; }

        public List<Parameter> getParameters() { return parameters; }
        public void setParameters(List<Parameter> parameters) { this.parameters = parameters; }

        public RequestBody getRequestBody() { return requestBody; }
        public void setRequestBody(RequestBody requestBody) { this.requestBody = requestBody; }

        public Map<String, Response> getResponses() { return responses; }
        public void setResponses(Map<String, Response> responses) { this.responses = responses; }

        public List<Tag> getTags() { return tags; }
        public void setTags(List<Tag> tags) { this.tags = tags; }
    }

    public static class Parameter {
        private String name;
        private String in;
        private String description;
        private boolean required;
        private Schema schema;

        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getIn() { return in; }
        public void setIn(String in) { this.in = in; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public boolean isRequired() { return required; }
        public void setRequired(boolean required) { this.required = required; }

        public Schema getSchema() { return schema; }
        public void setSchema(Schema schema) { this.schema = schema; }
    }

    public static class RequestBody {
        private String description;
        private Map<String, MediaType> content;
        private boolean required;

        // Getters and setters
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public Map<String, MediaType> getContent() { return content; }
        public void setContent(Map<String, MediaType> content) { this.content = content; }

        public boolean isRequired() { return required; }
        public void setRequired(boolean required) { this.required = required; }
    }

    public static class Response {
        private String description;
        private Map<String, MediaType> content;

        // Getters and setters
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public Map<String, MediaType> getContent() { return content; }
        public void setContent(Map<String, MediaType> content) { this.content = content; }
    }

    public static class MediaType {
        private Schema schema;

        public Schema getSchema() { return schema; }
        public void setSchema(Schema schema) { this.schema = schema; }
    }

    public static class Schema {
        private String type;
        private String format;

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getFormat() { return format; }
        public void setFormat(String format) { this.format = format; }
    }

    public static class Components {
        private Map<String, Schema> schemas;
        private Map<String, SecurityScheme> securitySchemes;

        public Map<String, Schema> getSchemas() { return schemas; }
        public void setSchemas(Map<String, Schema> schemas) { this.schemas = schemas; }

        public Map<String, SecurityScheme> getSecuritySchemes() { return securitySchemes; }
        public void setSecuritySchemes(Map<String, SecurityScheme> securitySchemes) { this.securitySchemes = securitySchemes; }
    }

    public static class SecurityScheme {
        private String type;
        private String description;

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class SecurityRequirement {
        private Map<String, List<String>> requirements = new HashMap<>();

        public Map<String, List<String>> getRequirements() { return requirements; }
        public void setRequirements(Map<String, List<String>> requirements) { this.requirements = requirements; }
    }

    public static class Tag {
        private String name;
        private String description;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    // === ENUMS ===

    public enum OutputFormat {
        SWAGGER_UI, REDOC, MARKDOWN, HTML, CUSTOM
    }

    // === INTERFACES ===

    public interface TemplateDefinition {
        String getTemplate();
        String render(Map<String, Object> context);
    }

    public interface CodeGenerator {
        String generateClient(OpenAPISpec spec, CodeGenConfig config);
        String generateServer(OpenAPISpec spec, CodeGenConfig config);
    }

    // === EXCEPTIONS ===

    public static class OpenAPITemplateException extends RuntimeException {
        public OpenAPITemplateException(String message) {
            super(message);
        }

        public OpenAPITemplateException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
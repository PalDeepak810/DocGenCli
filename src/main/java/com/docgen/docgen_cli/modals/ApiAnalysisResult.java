package com.docgen.docgen_cli.modals;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Comprehensive API analysis result model for DocGenCLI.
 * This class encapsulates detailed analysis results for API documentation,
 * endpoint analysis, security assessment, performance metrics, and quality scores
 * with comprehensive findings, recommendations, and actionable insights.
 *
 * Features:
 * - Detailed endpoint analysis with HTTP methods, parameters, and responses
 * - Security vulnerability assessment and recommendations
 * - Performance metrics and optimization suggestions
 * - API design quality scores and compliance checking
 * - Documentation coverage analysis and gap identification
 * - Version compatibility analysis and breaking change detection
 * - Integration recommendations and best practices
 * - Comprehensive reporting with actionable insights
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiAnalysisResult {

    // === BASIC INFORMATION ===

    @JsonProperty("analysis_id")
    private String analysisId;

    @JsonProperty("api_name")
    private String apiName;

    @JsonProperty("api_version")
    private String apiVersion;

    @JsonProperty("base_url")
    private String baseUrl;

    @JsonProperty("analysis_timestamp")
    private LocalDateTime analysisTimestamp;

    @JsonProperty("analysis_duration_ms")
    private long analysisDurationMs;

    @JsonProperty("analyzer_version")
    private String analyzerVersion = "DocGenCLI v3.0.0";

    // === OVERALL SCORES ===

    @JsonProperty("overall_score")
    private QualityScore overallScore;

    @JsonProperty("security_score")
    private QualityScore securityScore;

    @JsonProperty("performance_score")
    private QualityScore performanceScore;

    @JsonProperty("documentation_score")
    private QualityScore documentationScore;

    @JsonProperty("design_score")
    private QualityScore designScore;

    // === API STRUCTURE ===

    @JsonProperty("endpoint_summary")
    private EndpointSummary endpointSummary;

    @JsonProperty("endpoints")
    private List<EndpointAnalysis> endpoints = new ArrayList<>();

    @JsonProperty("schemas")
    private List<SchemaAnalysis> schemas = new ArrayList<>();

    @JsonProperty("security_schemes")
    private List<SecuritySchemeAnalysis> securitySchemes = new ArrayList<>();

    // === ANALYSIS FINDINGS ===

    @JsonProperty("security_findings")
    private List<SecurityFinding> securityFindings = new ArrayList<>();

    @JsonProperty("performance_findings")
    private List<PerformanceFinding> performanceFindings = new ArrayList<>();

    @JsonProperty("documentation_findings")
    private List<DocumentationFinding> documentationFindings = new ArrayList<>();

    @JsonProperty("design_findings")
    private List<DesignFinding> designFindings = new ArrayList<>();

    @JsonProperty("compliance_findings")
    private List<ComplianceFinding> complianceFindings = new ArrayList<>();

    // === RECOMMENDATIONS ===

    @JsonProperty("recommendations")
    private List<Recommendation> recommendations = new ArrayList<>();

    @JsonProperty("quick_wins")
    private List<QuickWin> quickWins = new ArrayList<>();

    @JsonProperty("best_practices")
    private List<BestPractice> bestPractices = new ArrayList<>();

    // === METRICS ===

    @JsonProperty("metrics")
    private ApiMetrics metrics;

    @JsonProperty("complexity_metrics")
    private ComplexityMetrics complexityMetrics;

    @JsonProperty("coverage_metrics")
    private CoverageMetrics coverageMetrics;

    // === VERSION ANALYSIS ===

    @JsonProperty("version_analysis")
    private VersionAnalysis versionAnalysis;

    @JsonProperty("breaking_changes")
    private List<BreakingChange> breakingChanges = new ArrayList<>();

    // === INTEGRATIONS ===

    @JsonProperty("integration_analysis")
    private IntegrationAnalysis integrationAnalysis;

    @JsonProperty("sdk_recommendations")
    private List<SdkRecommendation> sdkRecommendations = new ArrayList<>();

    // === CONSTRUCTOR ===

    public ApiAnalysisResult() {
        this.analysisId = UUID.randomUUID().toString();
        this.analysisTimestamp = LocalDateTime.now();
        this.overallScore = new QualityScore();
        this.securityScore = new QualityScore();
        this.performanceScore = new QualityScore();
        this.documentationScore = new QualityScore();
        this.designScore = new QualityScore();
        this.endpointSummary = new EndpointSummary();
        this.metrics = new ApiMetrics();
        this.complexityMetrics = new ComplexityMetrics();
        this.coverageMetrics = new CoverageMetrics();
    }

    // === NESTED CLASSES ===

    /**
     * Quality score with rating and detailed breakdown
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class QualityScore {
        @JsonProperty("score")
        private int score = 0; // 0-100

        @JsonProperty("rating")
        private QualityRating rating = QualityRating.UNKNOWN;

        @JsonProperty("description")
        private String description;

        @JsonProperty("factors")
        private Map<String, Integer> factors = new HashMap<>();

        @JsonProperty("improvement_potential")
        private int improvementPotential = 0;

        public void calculateRating() {
            if (score >= 90) rating = QualityRating.EXCELLENT;
            else if (score >= 75) rating = QualityRating.GOOD;
            else if (score >= 60) rating = QualityRating.FAIR;
            else if (score >= 40) rating = QualityRating.POOR;
            else rating = QualityRating.CRITICAL;
        }

        // Getters and setters
        public int getScore() { return score; }
        public void setScore(int score) {
            this.score = score;
            calculateRating();
        }

        public QualityRating getRating() { return rating; }
        public void setRating(QualityRating rating) { this.rating = rating; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public Map<String, Integer> getFactors() { return factors; }
        public void setFactors(Map<String, Integer> factors) { this.factors = factors; }

        public int getImprovementPotential() { return improvementPotential; }
        public void setImprovementPotential(int improvementPotential) { this.improvementPotential = improvementPotential; }
    }

    /**
     * Summary of API endpoints
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class EndpointSummary {
        @JsonProperty("total_endpoints")
        private int totalEndpoints = 0;

        @JsonProperty("by_method")
        private Map<String, Integer> byMethod = new HashMap<>();

        @JsonProperty("by_status")
        private Map<String, Integer> byStatus = new HashMap<>();

        @JsonProperty("authenticated_endpoints")
        private int authenticatedEndpoints = 0;

        @JsonProperty("deprecated_endpoints")
        private int deprecatedEndpoints = 0;

        @JsonProperty("documented_endpoints")
        private int documentedEndpoints = 0;

        @JsonProperty("tested_endpoints")
        private int testedEndpoints = 0;

        // Getters and setters
        public int getTotalEndpoints() { return totalEndpoints; }
        public void setTotalEndpoints(int totalEndpoints) { this.totalEndpoints = totalEndpoints; }

        public Map<String, Integer> getByMethod() { return byMethod; }
        public void setByMethod(Map<String, Integer> byMethod) { this.byMethod = byMethod; }

        public Map<String, Integer> getByStatus() { return byStatus; }
        public void setByStatus(Map<String, Integer> byStatus) { this.byStatus = byStatus; }

        public int getAuthenticatedEndpoints() { return authenticatedEndpoints; }
        public void setAuthenticatedEndpoints(int authenticatedEndpoints) { this.authenticatedEndpoints = authenticatedEndpoints; }

        public int getDeprecatedEndpoints() { return deprecatedEndpoints; }
        public void setDeprecatedEndpoints(int deprecatedEndpoints) { this.deprecatedEndpoints = deprecatedEndpoints; }

        public int getDocumentedEndpoints() { return documentedEndpoints; }
        public void setDocumentedEndpoints(int documentedEndpoints) { this.documentedEndpoints = documentedEndpoints; }

        public int getTestedEndpoints() { return testedEndpoints; }
        public void setTestedEndpoints(int testedEndpoints) { this.testedEndpoints = testedEndpoints; }
    }

    /**
     * Detailed analysis of individual endpoint
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class EndpointAnalysis {
        @JsonProperty("path")
        private String path;

        @JsonProperty("method")
        private String method;

        @JsonProperty("operation_id")
        private String operationId;

        @JsonProperty("summary")
        private String summary;

        @JsonProperty("description")
        private String description;

        @JsonProperty("tags")
        private List<String> tags = new ArrayList<>();

        @JsonProperty("parameters")
        private List<ParameterAnalysis> parameters = new ArrayList<>();

        @JsonProperty("request_body")
        private RequestBodyAnalysis requestBody;

        @JsonProperty("responses")
        private List<ResponseAnalysis> responses = new ArrayList<>();

        @JsonProperty("security_requirements")
        private List<SecurityRequirement> securityRequirements = new ArrayList<>();

        @JsonProperty("deprecated")
        private boolean deprecated = false;

        @JsonProperty("complexity_score")
        private int complexityScore = 0;

        @JsonProperty("documentation_quality")
        private DocumentationQuality documentationQuality;

        @JsonProperty("issues")
        private List<EndpointIssue> issues = new ArrayList<>();

        @JsonProperty("recommendations")
        private List<String> recommendations = new ArrayList<>();

        // Getters and setters
        public String getPath() { return path; }
        public void setPath(String path) { this.path = path; }

        public String getMethod() { return method; }
        public void setMethod(String method) { this.method = method; }

        public String getOperationId() { return operationId; }
        public void setOperationId(String operationId) { this.operationId = operationId; }

        public String getSummary() { return summary; }
        public void setSummary(String summary) { this.summary = summary; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public List<String> getTags() { return tags; }
        public void setTags(List<String> tags) { this.tags = tags; }

        public List<ParameterAnalysis> getParameters() { return parameters; }
        public void setParameters(List<ParameterAnalysis> parameters) { this.parameters = parameters; }

        public RequestBodyAnalysis getRequestBody() { return requestBody; }
        public void setRequestBody(RequestBodyAnalysis requestBody) { this.requestBody = requestBody; }

        public List<ResponseAnalysis> getResponses() { return responses; }
        public void setResponses(List<ResponseAnalysis> responses) { this.responses = responses; }

        public List<SecurityRequirement> getSecurityRequirements() { return securityRequirements; }
        public void setSecurityRequirements(List<SecurityRequirement> securityRequirements) { this.securityRequirements = securityRequirements; }

        public boolean isDeprecated() { return deprecated; }
        public void setDeprecated(boolean deprecated) { this.deprecated = deprecated; }

        public int getComplexityScore() { return complexityScore; }
        public void setComplexityScore(int complexityScore) { this.complexityScore = complexityScore; }

        public DocumentationQuality getDocumentationQuality() { return documentationQuality; }
        public void setDocumentationQuality(DocumentationQuality documentationQuality) { this.documentationQuality = documentationQuality; }

        public List<EndpointIssue> getIssues() { return issues; }
        public void setIssues(List<EndpointIssue> issues) { this.issues = issues; }

        public List<String> getRecommendations() { return recommendations; }
        public void setRecommendations(List<String> recommendations) { this.recommendations = recommendations; }
    }

    /**
     * Parameter analysis details
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ParameterAnalysis {
        @JsonProperty("name")
        private String name;

        @JsonProperty("in")
        private String in; // query, path, header, cookie

        @JsonProperty("required")
        private boolean required = false;

        @JsonProperty("type")
        private String type;

        @JsonProperty("format")
        private String format;

        @JsonProperty("description")
        private String description;

        @JsonProperty("example")
        private Object example;

        @JsonProperty("validation_rules")
        private List<ValidationRule> validationRules = new ArrayList<>();

        @JsonProperty("security_implications")
        private List<String> securityImplications = new ArrayList<>();

        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getIn() { return in; }
        public void setIn(String in) { this.in = in; }

        public boolean isRequired() { return required; }
        public void setRequired(boolean required) { this.required = required; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getFormat() { return format; }
        public void setFormat(String format) { this.format = format; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public Object getExample() { return example; }
        public void setExample(Object example) { this.example = example; }

        public List<ValidationRule> getValidationRules() { return validationRules; }
        public void setValidationRules(List<ValidationRule> validationRules) { this.validationRules = validationRules; }

        public List<String> getSecurityImplications() { return securityImplications; }
        public void setSecurityImplications(List<String> securityImplications) { this.securityImplications = securityImplications; }
    }

    /**
     * Request body analysis
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class RequestBodyAnalysis {
        @JsonProperty("required")
        private boolean required = false;

        @JsonProperty("content_types")
        private List<String> contentTypes = new ArrayList<>();

        @JsonProperty("schema_ref")
        private String schemaRef;

        @JsonProperty("description")
        private String description;

        @JsonProperty("examples")
        private Map<String, Object> examples = new HashMap<>();

        @JsonProperty("validation_issues")
        private List<String> validationIssues = new ArrayList<>();

        // Getters and setters
        public boolean isRequired() { return required; }
        public void setRequired(boolean required) { this.required = required; }

        public List<String> getContentTypes() { return contentTypes; }
        public void setContentTypes(List<String> contentTypes) { this.contentTypes = contentTypes; }

        public String getSchemaRef() { return schemaRef; }
        public void setSchemaRef(String schemaRef) { this.schemaRef = schemaRef; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public Map<String, Object> getExamples() { return examples; }
        public void setExamples(Map<String, Object> examples) { this.examples = examples; }

        public List<String> getValidationIssues() { return validationIssues; }
        public void setValidationIssues(List<String> validationIssues) { this.validationIssues = validationIssues; }
    }

    /**
     * Response analysis
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ResponseAnalysis {
        @JsonProperty("status_code")
        private String statusCode;

        @JsonProperty("description")
        private String description;

        @JsonProperty("content_types")
        private List<String> contentTypes = new ArrayList<>();

        @JsonProperty("schema_ref")
        private String schemaRef;

        @JsonProperty("headers")
        private Map<String, HeaderAnalysis> headers = new HashMap<>();

        @JsonProperty("examples")
        private Map<String, Object> examples = new HashMap<>();

        @JsonProperty("error_handling")
        private ErrorHandlingAnalysis errorHandling;

        // Getters and setters
        public String getStatusCode() { return statusCode; }
        public void setStatusCode(String statusCode) { this.statusCode = statusCode; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public List<String> getContentTypes() { return contentTypes; }
        public void setContentTypes(List<String> contentTypes) { this.contentTypes = contentTypes; }

        public String getSchemaRef() { return schemaRef; }
        public void setSchemaRef(String schemaRef) { this.schemaRef = schemaRef; }

        public Map<String, HeaderAnalysis> getHeaders() { return headers; }
        public void setHeaders(Map<String, HeaderAnalysis> headers) { this.headers = headers; }

        public Map<String, Object> getExamples() { return examples; }
        public void setExamples(Map<String, Object> examples) { this.examples = examples; }

        public ErrorHandlingAnalysis getErrorHandling() { return errorHandling; }
        public void setErrorHandling(ErrorHandlingAnalysis errorHandling) { this.errorHandling = errorHandling; }
    }

    /**
     * Schema analysis details
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SchemaAnalysis {
        @JsonProperty("name")
        private String name;

        @JsonProperty("type")
        private String type;

        @JsonProperty("description")
        private String description;

        @JsonProperty("properties")
        private Map<String, PropertyAnalysis> properties = new HashMap<>();

        @JsonProperty("required_properties")
        private List<String> requiredProperties = new ArrayList<>();

        @JsonProperty("complexity_score")
        private int complexityScore = 0;

        @JsonProperty("validation_rules")
        private List<ValidationRule> validationRules = new ArrayList<>();

        @JsonProperty("usage_count")
        private int usageCount = 0;

        @JsonProperty("issues")
        private List<String> issues = new ArrayList<>();

        // Getters and setters
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public Map<String, PropertyAnalysis> getProperties() { return properties; }
        public void setProperties(Map<String, PropertyAnalysis> properties) { this.properties = properties; }

        public List<String> getRequiredProperties() { return requiredProperties; }
        public void setRequiredProperties(List<String> requiredProperties) { this.requiredProperties = requiredProperties; }

        public int getComplexityScore() { return complexityScore; }
        public void setComplexityScore(int complexityScore) { this.complexityScore = complexityScore; }

        public List<ValidationRule> getValidationRules() { return validationRules; }
        public void setValidationRules(List<ValidationRule> validationRules) { this.validationRules = validationRules; }

        public int getUsageCount() { return usageCount; }
        public void setUsageCount(int usageCount) { this.usageCount = usageCount; }

        public List<String> getIssues() { return issues; }
        public void setIssues(List<String> issues) { this.issues = issues; }
    }

    /**
     * Security finding with severity and recommendations
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SecurityFinding {
        @JsonProperty("id")
        private String id;

        @JsonProperty("title")
        private String title;

        @JsonProperty("description")
        private String description;

        @JsonProperty("severity")
        private SecuritySeverity severity;

        @JsonProperty("category")
        private SecurityCategory category;

        @JsonProperty("affected_endpoints")
        private List<String> affectedEndpoints = new ArrayList<>();

        @JsonProperty("cwe_id")
        private String cweId; // Common Weakness Enumeration ID

        @JsonProperty("owasp_category")
        private String owaspCategory;

        @JsonProperty("remediation")
        private String remediation;

        @JsonProperty("references")
        private List<String> references = new ArrayList<>();

        @JsonProperty("risk_score")
        private double riskScore = 0.0;

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public SecuritySeverity getSeverity() { return severity; }
        public void setSeverity(SecuritySeverity severity) { this.severity = severity; }

        public SecurityCategory getCategory() { return category; }
        public void setCategory(SecurityCategory category) { this.category = category; }

        public List<String> getAffectedEndpoints() { return affectedEndpoints; }
        public void setAffectedEndpoints(List<String> affectedEndpoints) { this.affectedEndpoints = affectedEndpoints; }

        public String getCweId() { return cweId; }
        public void setCweId(String cweId) { this.cweId = cweId; }

        public String getOwaspCategory() { return owaspCategory; }
        public void setOwaspCategory(String owaspCategory) { this.owaspCategory = owaspCategory; }

        public String getRemediation() { return remediation; }
        public void setRemediation(String remediation) { this.remediation = remediation; }

        public List<String> getReferences() { return references; }
        public void setReferences(List<String> references) { this.references = references; }

        public double getRiskScore() { return riskScore; }
        public void setRiskScore(double riskScore) { this.riskScore = riskScore; }
    }

    /**
     * Performance finding with metrics and optimization suggestions
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class PerformanceFinding {
        @JsonProperty("id")
        private String id;

        @JsonProperty("title")
        private String title;

        @JsonProperty("description")
        private String description;

        @JsonProperty("impact")
        private PerformanceImpact impact;

        @JsonProperty("affected_endpoints")
        private List<String> affectedEndpoints = new ArrayList<>();

        @JsonProperty("metrics")
        private Map<String, Object> metrics = new HashMap<>();

        @JsonProperty("optimization_suggestions")
        private List<String> optimizationSuggestions = new ArrayList<>();

        @JsonProperty("estimated_improvement")
        private String estimatedImprovement;

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public PerformanceImpact getImpact() { return impact; }
        public void setImpact(PerformanceImpact impact) { this.impact = impact; }

        public List<String> getAffectedEndpoints() { return affectedEndpoints; }
        public void setAffectedEndpoints(List<String> affectedEndpoints) { this.affectedEndpoints = affectedEndpoints; }

        public Map<String, Object> getMetrics() { return metrics; }
        public void setMetrics(Map<String, Object> metrics) { this.metrics = metrics; }

        public List<String> getOptimizationSuggestions() { return optimizationSuggestions; }
        public void setOptimizationSuggestions(List<String> optimizationSuggestions) { this.optimizationSuggestions = optimizationSuggestions; }

        public String getEstimatedImprovement() { return estimatedImprovement; }
        public void setEstimatedImprovement(String estimatedImprovement) { this.estimatedImprovement = estimatedImprovement; }
    }

    /**
     * API metrics and statistics
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ApiMetrics {
        @JsonProperty("total_endpoints")
        private int totalEndpoints = 0;

        @JsonProperty("total_schemas")
        private int totalSchemas = 0;

        @JsonProperty("total_parameters")
        private int totalParameters = 0;

        @JsonProperty("avg_parameters_per_endpoint")
        private double avgParametersPerEndpoint = 0.0;

        @JsonProperty("max_parameters_per_endpoint")
        private int maxParametersPerEndpoint = 0;

        @JsonProperty("response_codes_coverage")
        private Map<String, Integer> responseCodesCoverage = new HashMap<>();

        @JsonProperty("authentication_coverage")
        private double authenticationCoverage = 0.0;

        @JsonProperty("documentation_coverage")
        private double documentationCoverage = 0.0;

        @JsonProperty("example_coverage")
        private double exampleCoverage = 0.0;

        // Getters and setters
        public int getTotalEndpoints() { return totalEndpoints; }
        public void setTotalEndpoints(int totalEndpoints) { this.totalEndpoints = totalEndpoints; }

        public int getTotalSchemas() { return totalSchemas; }
        public void setTotalSchemas(int totalSchemas) { this.totalSchemas = totalSchemas; }

        public int getTotalParameters() { return totalParameters; }
        public void setTotalParameters(int totalParameters) { this.totalParameters = totalParameters; }

        public double getAvgParametersPerEndpoint() { return avgParametersPerEndpoint; }
        public void setAvgParametersPerEndpoint(double avgParametersPerEndpoint) { this.avgParametersPerEndpoint = avgParametersPerEndpoint; }

        public int getMaxParametersPerEndpoint() { return maxParametersPerEndpoint; }
        public void setMaxParametersPerEndpoint(int maxParametersPerEndpoint) { this.maxParametersPerEndpoint = maxParametersPerEndpoint; }

        public Map<String, Integer> getResponseCodesCoverage() { return responseCodesCoverage; }
        public void setResponseCodesCoverage(Map<String, Integer> responseCodesCoverage) { this.responseCodesCoverage = responseCodesCoverage; }

        public double getAuthenticationCoverage() { return authenticationCoverage; }
        public void setAuthenticationCoverage(double authenticationCoverage) { this.authenticationCoverage = authenticationCoverage; }

        public double getDocumentationCoverage() { return documentationCoverage; }
        public void setDocumentationCoverage(double documentationCoverage) { this.documentationCoverage = documentationCoverage; }

        public double getExampleCoverage() { return exampleCoverage; }
        public void setExampleCoverage(double exampleCoverage) { this.exampleCoverage = exampleCoverage; }
    }

    /**
     * Comprehensive recommendation with priority and implementation guide
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Recommendation {
        @JsonProperty("id")
        private String id;

        @JsonProperty("title")
        private String title;

        @JsonProperty("description")
        private String description;

        @JsonProperty("category")
        private RecommendationCategory category;

        @JsonProperty("priority")
        private Priority priority;

        @JsonProperty("effort")
        private Effort effort;

        @JsonProperty("impact")
        private Impact impact;

        @JsonProperty("implementation_steps")
        private List<String> implementationSteps = new ArrayList<>();

        @JsonProperty("code_examples")
        private List<CodeExample> codeExamples = new ArrayList<>();

        @JsonProperty("related_findings")
        private List<String> relatedFindings = new ArrayList<>();

        @JsonProperty("estimated_time")
        private String estimatedTime;

        @JsonProperty("success_metrics")
        private List<String> successMetrics = new ArrayList<>();

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public RecommendationCategory getCategory() { return category; }
        public void setCategory(RecommendationCategory category) { this.category = category; }

        public Priority getPriority() { return priority; }
        public void setPriority(Priority priority) { this.priority = priority; }

        public Effort getEffort() { return effort; }
        public void setEffort(Effort effort) { this.effort = effort; }

        public Impact getImpact() { return impact; }
        public void setImpact(Impact impact) { this.impact = impact; }

        public List<String> getImplementationSteps() { return implementationSteps; }
        public void setImplementationSteps(List<String> implementationSteps) { this.implementationSteps = implementationSteps; }

        public List<CodeExample> getCodeExamples() { return codeExamples; }
        public void setCodeExamples(List<CodeExample> codeExamples) { this.codeExamples = codeExamples; }

        public List<String> getRelatedFindings() { return relatedFindings; }
        public void setRelatedFindings(List<String> relatedFindings) { this.relatedFindings = relatedFindings; }

        public String getEstimatedTime() { return estimatedTime; }
        public void setEstimatedTime(String estimatedTime) { this.estimatedTime = estimatedTime; }

        public List<String> getSuccessMetrics() { return successMetrics; }
        public void setSuccessMetrics(List<String> successMetrics) { this.successMetrics = successMetrics; }
    }

    // === UTILITY METHODS ===

    /**
     * Calculate overall analysis score based on individual scores
     */
    @JsonIgnore
    public void calculateOverallScore() {
        int total = securityScore.getScore() + performanceScore.getScore() +
                documentationScore.getScore() + designScore.getScore();
        overallScore.setScore(total / 4);
        overallScore.calculateRating();

        // Set description based on rating
        switch (overallScore.getRating()) {
            case EXCELLENT:
                overallScore.setDescription("Excellent API quality with minimal issues");
                break;
            case GOOD:
                overallScore.setDescription("Good API quality with minor improvements needed");
                break;
            case FAIR:
                overallScore.setDescription("Fair API quality with several areas for improvement");
                break;
            case POOR:
                overallScore.setDescription("Poor API quality requiring significant improvements");
                break;
            case CRITICAL:
                overallScore.setDescription("Critical issues requiring immediate attention");
                break;
            default:
                overallScore.setDescription("API quality assessment in progress");
        }
    }

    /**
     * Get high-priority recommendations
     */
    @JsonIgnore
    public List<Recommendation> getHighPriorityRecommendations() {
        return recommendations.stream()
                .filter(r -> r.getPriority() == Priority.HIGH || r.getPriority() == Priority.CRITICAL)
                .collect(Collectors.toList());
    }

    /**
     * Get critical security findings
     */
    @JsonIgnore
    public List<SecurityFinding> getCriticalSecurityFindings() {
        return securityFindings.stream()
                .filter(f -> f.getSeverity() == SecuritySeverity.CRITICAL || f.getSeverity() == SecuritySeverity.HIGH)
                .collect(Collectors.toList());
    }

    /**
     * Check if API has critical issues
     */
    @JsonIgnore
    public boolean hasCriticalIssues() {
        return !getCriticalSecurityFindings().isEmpty() ||
                overallScore.getScore() < 40 ||
                securityScore.getScore() < 40;
    }

    /**
     * Get summary statistics
     */
    @JsonIgnore
    public Map<String, Object> getSummaryStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalEndpoints", metrics.getTotalEndpoints());
        stats.put("totalSchemas", metrics.getTotalSchemas());
        stats.put("overallScore", overallScore.getScore());
        stats.put("securityScore", securityScore.getScore());
        stats.put("performanceScore", performanceScore.getScore());
        stats.put("documentationScore", documentationScore.getScore());
        stats.put("designScore", designScore.getScore());
        stats.put("totalRecommendations", recommendations.size());
        stats.put("highPriorityRecommendations", getHighPriorityRecommendations().size());
        stats.put("criticalSecurityFindings", getCriticalSecurityFindings().size());
        stats.put("quickWins", quickWins.size());
        return stats;
    }

    // === GETTERS AND SETTERS ===

    public String getAnalysisId() { return analysisId; }
    public void setAnalysisId(String analysisId) { this.analysisId = analysisId; }

    public String getApiName() { return apiName; }
    public void setApiName(String apiName) { this.apiName = apiName; }

    public String getApiVersion() { return apiVersion; }
    public void setApiVersion(String apiVersion) { this.apiVersion = apiVersion; }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public LocalDateTime getAnalysisTimestamp() { return analysisTimestamp; }
    public void setAnalysisTimestamp(LocalDateTime analysisTimestamp) { this.analysisTimestamp = analysisTimestamp; }

    public long getAnalysisDurationMs() { return analysisDurationMs; }
    public void setAnalysisDurationMs(long analysisDurationMs) { this.analysisDurationMs = analysisDurationMs; }

    public String getAnalyzerVersion() { return analyzerVersion; }
    public void setAnalyzerVersion(String analyzerVersion) { this.analyzerVersion = analyzerVersion; }

    public QualityScore getOverallScore() { return overallScore; }
    public void setOverallScore(QualityScore overallScore) { this.overallScore = overallScore; }

    public QualityScore getSecurityScore() { return securityScore; }
    public void setSecurityScore(QualityScore securityScore) { this.securityScore = securityScore; }

    public QualityScore getPerformanceScore() { return performanceScore; }
    public void setPerformanceScore(QualityScore performanceScore) { this.performanceScore = performanceScore; }

    public QualityScore getDocumentationScore() { return documentationScore; }
    public void setDocumentationScore(QualityScore documentationScore) { this.documentationScore = documentationScore; }

    public QualityScore getDesignScore() { return designScore; }
    public void setDesignScore(QualityScore designScore) { this.designScore = designScore; }

    public EndpointSummary getEndpointSummary() { return endpointSummary; }
    public void setEndpointSummary(EndpointSummary endpointSummary) { this.endpointSummary = endpointSummary; }

    public List<EndpointAnalysis> getEndpoints() { return endpoints; }
    public void setEndpoints(List<EndpointAnalysis> endpoints) { this.endpoints = endpoints; }

    public List<SchemaAnalysis> getSchemas() { return schemas; }
    public void setSchemas(List<SchemaAnalysis> schemas) { this.schemas = schemas; }

    public List<SecuritySchemeAnalysis> getSecuritySchemes() { return securitySchemes; }
    public void setSecuritySchemes(List<SecuritySchemeAnalysis> securitySchemes) { this.securitySchemes = securitySchemes; }

    public List<SecurityFinding> getSecurityFindings() { return securityFindings; }
    public void setSecurityFindings(List<SecurityFinding> securityFindings) { this.securityFindings = securityFindings; }

    public List<PerformanceFinding> getPerformanceFindings() { return performanceFindings; }
    public void setPerformanceFindings(List<PerformanceFinding> performanceFindings) { this.performanceFindings = performanceFindings; }

    public List<DocumentationFinding> getDocumentationFindings() { return documentationFindings; }
    public void setDocumentationFindings(List<DocumentationFinding> documentationFindings) { this.documentationFindings = documentationFindings; }

    public List<DesignFinding> getDesignFindings() { return designFindings; }
    public void setDesignFindings(List<DesignFinding> designFindings) { this.designFindings = designFindings; }

    public List<ComplianceFinding> getComplianceFindings() { return complianceFindings; }
    public void setComplianceFindings(List<ComplianceFinding> complianceFindings) { this.complianceFindings = complianceFindings; }

    public List<Recommendation> getRecommendations() { return recommendations; }
    public void setRecommendations(List<Recommendation> recommendations) { this.recommendations = recommendations; }

    public List<QuickWin> getQuickWins() { return quickWins; }
    public void setQuickWins(List<QuickWin> quickWins) { this.quickWins = quickWins; }

    public List<BestPractice> getBestPractices() { return bestPractices; }
    public void setBestPractices(List<BestPractice> bestPractices) { this.bestPractices = bestPractices; }

    public ApiMetrics getMetrics() { return metrics; }
    public void setMetrics(ApiMetrics metrics) { this.metrics = metrics; }

    public ComplexityMetrics getComplexityMetrics() { return complexityMetrics; }
    public void setComplexityMetrics(ComplexityMetrics complexityMetrics) { this.complexityMetrics = complexityMetrics; }

    public CoverageMetrics getCoverageMetrics() { return coverageMetrics; }
    public void setCoverageMetrics(CoverageMetrics coverageMetrics) { this.coverageMetrics = coverageMetrics; }

    public VersionAnalysis getVersionAnalysis() { return versionAnalysis; }
    public void setVersionAnalysis(VersionAnalysis versionAnalysis) { this.versionAnalysis = versionAnalysis; }

    public List<BreakingChange> getBreakingChanges() { return breakingChanges; }
    public void setBreakingChanges(List<BreakingChange> breakingChanges) { this.breakingChanges = breakingChanges; }

    public IntegrationAnalysis getIntegrationAnalysis() { return integrationAnalysis; }
    public void setIntegrationAnalysis(IntegrationAnalysis integrationAnalysis) { this.integrationAnalysis = integrationAnalysis; }

    public List<SdkRecommendation> getSdkRecommendations() { return sdkRecommendations; }
    public void setSdkRecommendations(List<SdkRecommendation> sdkRecommendations) { this.sdkRecommendations = sdkRecommendations; }

    // === ENUMS ===

    public enum QualityRating {
        UNKNOWN, CRITICAL, POOR, FAIR, GOOD, EXCELLENT
    }

    public enum SecuritySeverity {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    public enum SecurityCategory {
        AUTHENTICATION, AUTHORIZATION, INPUT_VALIDATION, OUTPUT_ENCODING,
        SESSION_MANAGEMENT, CRYPTO, ERROR_HANDLING, LOGGING, CONFIGURATION
    }

    public enum PerformanceImpact {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    public enum RecommendationCategory {
        SECURITY, PERFORMANCE, DOCUMENTATION, DESIGN, TESTING, MAINTENANCE
    }

    public enum Priority {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    public enum Effort {
        LOW, MEDIUM, HIGH
    }

    public enum Impact {
        LOW, MEDIUM, HIGH
    }

    // === PLACEHOLDER CLASSES ===
    // (These would be fully implemented in the actual system)

    public static class SecuritySchemeAnalysis {
        private String type, description;
        // Implementation details...
    }

    public static class DocumentationFinding {
        private String id, title, description;
        // Implementation details...
    }

    public static class DesignFinding {
        private String id, title, description;
        // Implementation details...
    }

    public static class ComplianceFinding {
        private String id, standard, requirement;
        // Implementation details...
    }

    public static class QuickWin {
        private String title, description, implementation;
        // Implementation details...
    }

    public static class BestPractice {
        private String title, description, example;
        // Implementation details...
    }

    public static class ComplexityMetrics {
        private int cyclomaticComplexity, cognitiveComplexity;
        // Implementation details...
    }

    public static class CoverageMetrics {
        private double testCoverage, documentationCoverage;
        // Implementation details...
    }

    public static class VersionAnalysis {
        private String currentVersion, recommendedVersion;
        // Implementation details...
    }

    public static class BreakingChange {
        private String type, description, migration;
        // Implementation details...
    }

    public static class IntegrationAnalysis {
        private List<String> supportedLanguages, frameworks;
        // Implementation details...
    }

    public static class SdkRecommendation {
        private String language, framework, library;
        // Implementation details...
    }

    public static class ValidationRule {
        private String type, constraint, message;
        // Implementation details...
    }

    public static class SecurityRequirement {
        private String name, type, description;
        // Implementation details...
    }

    public static class DocumentationQuality {
        private int completeness, clarity, examples;
        // Implementation details...
    }

    public static class EndpointIssue {
        private String type, severity, description;
        // Implementation details...
    }

    public static class PropertyAnalysis {
        private String type, description, format;
        // Implementation details...
    }

    public static class HeaderAnalysis {
        private String type, description, required;
        // Implementation details...
    }

    public static class ErrorHandlingAnalysis {
        private boolean consistent, informative, secure;
        // Implementation details...
    }

    public static class CodeExample {
        private String language, title, code, description;
        // Implementation details...
    }
}
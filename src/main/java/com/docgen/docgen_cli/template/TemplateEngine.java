package com.docgen.docgen_cli.template;




import com.docgen.docgen_cli.util.SecurityUtils;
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
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Comprehensive template engine for DocGenCLI documentation generation.
 * This class provides advanced template processing capabilities with support for
 * multiple template syntaxes, conditional logic, loops, filters, custom functions,
 * template inheritance, and comprehensive variable resolution and manipulation.
 *
 * Features:
 * - Multiple template syntax support (Mustache, Handlebars, Velocity-style)
 * - Variable substitution with type-safe handling
 * - Conditional logic and control structures (if/else, loops)
 * - Template inheritance and composition
 * - Built-in filters and custom filter support
 * - Function calls and expression evaluation
 * - Template caching and performance optimization
 * - Security-aware template processing
 * - Internationalization and localization support
 * - Dynamic template compilation and execution
 * - Context-aware variable resolution
 * - Template debugging and error handling
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public final class TemplateEngine {

    private static final Logger logger = LoggerFactory.getLogger(TemplateEngine.class);

    // === CONSTANTS ===

    // Template syntax patterns
    private static final Pattern MUSTACHE_PATTERN = Pattern.compile("\\{\\{([^}]+)\\}\\}");
    private static final Pattern VELOCITY_PATTERN = Pattern.compile("\\$\\{([^}]+)\\}");
    private static final Pattern EXPRESSION_PATTERN = Pattern.compile("\\{%([^%]+)%\\}");
    private static final Pattern COMMENT_PATTERN = Pattern.compile("\\{#([^#]*)#\\}");

    // Control structure patterns
    private static final Pattern IF_PATTERN = Pattern.compile("\\{%\\s*if\\s+([^%]+)\\s*%\\}");
    private static final Pattern ELSE_IF_PATTERN = Pattern.compile("\\{%\\s*elsif?\\s+([^%]+)\\s*%\\}");
    private static final Pattern ELSE_PATTERN = Pattern.compile("\\{%\\s*else\\s*%\\}");
    private static final Pattern END_IF_PATTERN = Pattern.compile("\\{%\\s*endif\\s*%\\}");

    private static final Pattern FOR_PATTERN = Pattern.compile("\\{%\\s*for\\s+(\\w+)\\s+in\\s+([^%]+)\\s*%\\}");
    private static final Pattern END_FOR_PATTERN = Pattern.compile("\\{%\\s*endfor\\s*%\\}");

    private static final Pattern INCLUDE_PATTERN = Pattern.compile("\\{%\\s*include\\s+['\"]([^'\"]+)['\"]\\s*%\\}");
    private static final Pattern EXTENDS_PATTERN = Pattern.compile("\\{%\\s*extends\\s+['\"]([^'\"]+)['\"]\\s*%\\}");
    private static final Pattern BLOCK_PATTERN = Pattern.compile("\\{%\\s*block\\s+(\\w+)\\s*%\\}([\\s\\S]*?)\\{%\\s*endblock\\s*%\\}");

    // Variable and filter patterns
    private static final Pattern VARIABLE_FILTER_PATTERN = Pattern.compile("([^|]+)\\|\\s*([^|\\s}]+)(?:\\s*:\\s*([^|}]+))?");
    private static final Pattern FUNCTION_CALL_PATTERN = Pattern.compile("(\\w+)\\s*\\(([^)]*)\\)");

    // Configuration
    private static final String DEFAULT_TEMPLATE_EXTENSION = ".html";
    private static final String DEFAULT_CHARSET = "UTF-8";
    private static final int MAX_TEMPLATE_SIZE = 1024 * 1024; // 1MB
    private static final int MAX_RECURSION_DEPTH = 10;

    // Template caching
    private static final Map<String, CompiledTemplate> templateCache = new ConcurrentHashMap<>();
    private static final Map<String, TemplateMetadata> metadataCache = new ConcurrentHashMap<>();

    // Built-in filters
    private static final Map<String, TemplateFilter> builtInFilters = new ConcurrentHashMap<>();
    private static final Map<String, TemplateFunction> builtInFunctions = new ConcurrentHashMap<>();

    // Configuration settings
    private static volatile boolean enableCaching = true;
    private static volatile boolean strictMode = true;
    private static volatile String defaultTemplateDir = "./templates";
    private static volatile TemplateSyntax defaultSyntax = TemplateSyntax.MIXED;

    // Template directories and search paths
    private static final List<String> templateSearchPaths = new ArrayList<>();

    static {
        initializeBuiltInFilters();
        initializeBuiltInFunctions();
        templateSearchPaths.add(defaultTemplateDir);
    }

    // Private constructor to prevent instantiation
    private TemplateEngine() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // === TEMPLATE PROCESSING ===

    /**
     * Process template with context variables
     */
    public static String process(String template, Map<String, Object> context) {
        return process(template, context, defaultSyntax);
    }

    /**
     * Process template with context and specific syntax
     */
    public static String process(String template, Map<String, Object> context, TemplateSyntax syntax) {
        if (StringUtils.isEmpty(template)) {
            return StringUtils.EMPTY;
        }

        if (context == null) {
            context = Collections.emptyMap();
        }

        try {
            TemplateContext templateContext = new TemplateContext(context);
            CompiledTemplate compiled = compileTemplate(template, syntax);
            return executeTemplate(compiled, templateContext);
        } catch (Exception e) {
            logger.error("Template processing failed", e);
            if (strictMode) {
                throw new TemplateException("Template processing failed: " + e.getMessage(), e);
            } else {
                return template; // Return original template on error in non-strict mode
            }
        }
    }

    /**
     * Process template from file
     */
    public static String processFile(String templatePath, Map<String, Object> context) {
        return processFile(templatePath, context, defaultSyntax);
    }

    /**
     * Process template from file with specific syntax
     */
    public static String processFile(String templatePath, Map<String, Object> context, TemplateSyntax syntax) {
        String template = loadTemplate(templatePath);
        return process(template, context, syntax);
    }

    /**
     * Process template with inheritance support
     */
    public static String processWithInheritance(String templatePath, Map<String, Object> context) {
        String template = loadTemplate(templatePath);
        TemplateContext templateContext = new TemplateContext(context);
        templateContext.setTemplatePath(templatePath);

        // Check for extends directive
        Matcher extendsMatcher = EXTENDS_PATTERN.matcher(template);
        if (extendsMatcher.find()) {
            String parentPath = extendsMatcher.group(1);
            return processInheritedTemplate(templatePath, parentPath, templateContext);
        }

        return process(template, context);
    }

    // === TEMPLATE COMPILATION ===

    /**
     * Compile template for reuse
     */
    public static CompiledTemplate compile(String template) {
        return compile(template, defaultSyntax);
    }

    /**
     * Compile template with specific syntax
     */
    public static CompiledTemplate compile(String template, TemplateSyntax syntax) {
        if (StringUtils.isEmpty(template)) {
            return new CompiledTemplate(StringUtils.EMPTY, Collections.emptyList(), syntax);
        }

        String cacheKey = generateCacheKey(template, syntax);

        if (enableCaching) {
            CompiledTemplate cached = templateCache.get(cacheKey);
            if (cached != null) {
                return cached;
            }
        }

        CompiledTemplate compiled = compileTemplate(template, syntax);

        if (enableCaching) {
            templateCache.put(cacheKey, compiled);
        }

        return compiled;
    }

    /**
     * Execute compiled template
     */
    public static String execute(CompiledTemplate template, Map<String, Object> context) {
        if (template == null) {
            return StringUtils.EMPTY;
        }

        TemplateContext templateContext = new TemplateContext(context != null ? context : Collections.emptyMap());
        return executeTemplate(template, templateContext);
    }

    // === TEMPLATE LOADING ===

    /**
     * Load template from file
     */
    public static String loadTemplate(String templatePath) {
        Path resolvedPath = resolveTemplatePath(templatePath);

        if (!Files.exists(resolvedPath)) {
            throw new TemplateException("Template file not found: " + templatePath);
        }

        try {
            byte[] content = Files.readAllBytes(resolvedPath);
            if (content.length > MAX_TEMPLATE_SIZE) {
                throw new TemplateException("Template file too large: " + templatePath);
            }

            String template = new String(content, DEFAULT_CHARSET);

            // Store metadata
            TemplateMetadata metadata = new TemplateMetadata(
                    templatePath,
                    resolvedPath,
                    Files.getLastModifiedTime(resolvedPath).toMillis(),
                    template.length()
            );
            metadataCache.put(templatePath, metadata);

            return template;
        } catch (IOException e) {
            throw new TemplateException("Failed to load template: " + templatePath, e);
        }
    }

    /**
     * Check if template exists
     */
    public static boolean templateExists(String templatePath) {
        Path resolvedPath = resolveTemplatePath(templatePath);
        return Files.exists(resolvedPath);
    }

    /**
     * Get template metadata
     */
    public static TemplateMetadata getTemplateMetadata(String templatePath) {
        TemplateMetadata cached = metadataCache.get(templatePath);
        if (cached != null) {
            return cached;
        }

        // Load template to populate metadata
        loadTemplate(templatePath);
        return metadataCache.get(templatePath);
    }

    // === FILTERS ===

    /**
     * Register custom filter
     */
    public static void registerFilter(String name, TemplateFilter filter) {
        if (StringUtils.isEmpty(name) || filter == null) {
            throw new IllegalArgumentException("Filter name and implementation cannot be null");
        }

        builtInFilters.put(name, filter);
        logger.debug("Registered template filter: {}", name);
    }

    /**
     * Register custom function
     */
    public static void registerFunction(String name, TemplateFunction function) {
        if (StringUtils.isEmpty(name) || function == null) {
            throw new IllegalArgumentException("Function name and implementation cannot be null");
        }

        builtInFunctions.put(name, function);
        logger.debug("Registered template function: {}", name);
    }

    /**
     * Get available filters
     */
    public static Set<String> getAvailableFilters() {
        return new HashSet<>(builtInFilters.keySet());
    }

    /**
     * Get available functions
     */
    public static Set<String> getAvailableFunctions() {
        return new HashSet<>(builtInFunctions.keySet());
    }

    // === CONFIGURATION ===

    /**
     * Configure template engine settings
     */
    public static void configure(TemplateEngineConfig config) {
        if (config == null) {
            return;
        }

        enableCaching = config.isCachingEnabled();
        strictMode = config.isStrictMode();
        defaultTemplateDir = config.getDefaultTemplateDir();
        defaultSyntax = config.getDefaultSyntax();

        if (config.getTemplateSearchPaths() != null) {
            templateSearchPaths.clear();
            templateSearchPaths.addAll(config.getTemplateSearchPaths());
        }

        logger.info("Template engine configured: caching={}, strict={}, defaultDir={}, syntax={}",
                enableCaching, strictMode, defaultTemplateDir, defaultSyntax);
    }

    /**
     * Add template search path
     */
    public static void addTemplateSearchPath(String path) {
        if (StringUtils.isNotEmpty(path)) {
            templateSearchPaths.add(path);
            logger.debug("Added template search path: {}", path);
        }
    }

    /**
     * Clear template cache
     */
    public static void clearCache() {
        templateCache.clear();
        metadataCache.clear();
        logger.debug("Template cache cleared");
    }

    /**
     * Get cache statistics
     */
    public static Map<String, Integer> getCacheStatistics() {
        Map<String, Integer> stats = new HashMap<>();
        stats.put("templateCacheSize", templateCache.size());
        stats.put("metadataCacheSize", metadataCache.size());
        stats.put("filterCount", builtInFilters.size());
        stats.put("functionCount", builtInFunctions.size());
        return stats;
    }

    // === TEMPLATE PROCESSING IMPLEMENTATION ===

    private static CompiledTemplate compileTemplate(String template, TemplateSyntax syntax) {
        List<TemplateNode> nodes = new ArrayList<>();

        // Remove comments first
        template = COMMENT_PATTERN.matcher(template).replaceAll("");

        switch (syntax) {
            case MUSTACHE:
                nodes.addAll(parseMustacheTemplate(template));
                break;
            case VELOCITY:
                nodes.addAll(parseVelocityTemplate(template));
                break;
            case EXPRESSION:
                nodes.addAll(parseExpressionTemplate(template));
                break;
            case MIXED:
            default:
                nodes.addAll(parseMixedTemplate(template));
                break;
        }

        return new CompiledTemplate(template, nodes, syntax);
    }

    private static List<TemplateNode> parseMustacheTemplate(String template) {
        return parseTemplateWithPattern(template, MUSTACHE_PATTERN);
    }

    private static List<TemplateNode> parseVelocityTemplate(String template) {
        return parseTemplateWithPattern(template, VELOCITY_PATTERN);
    }

    private static List<TemplateNode> parseExpressionTemplate(String template) {
        List<TemplateNode> nodes = new ArrayList<>();
        nodes.addAll(parseControlStructures(template));
        nodes.addAll(parseTemplateWithPattern(template, EXPRESSION_PATTERN));
        return nodes;
    }

    private static List<TemplateNode> parseMixedTemplate(String template) {
        List<TemplateNode> nodes = new ArrayList<>();

        // Parse control structures first
        nodes.addAll(parseControlStructures(template));

        // Parse all variable patterns
        nodes.addAll(parseTemplateWithPattern(template, MUSTACHE_PATTERN));
        nodes.addAll(parseTemplateWithPattern(template, VELOCITY_PATTERN));
        nodes.addAll(parseTemplateWithPattern(template, EXPRESSION_PATTERN));

        return nodes;
    }

    private static List<TemplateNode> parseTemplateWithPattern(String template, Pattern pattern) {
        List<TemplateNode> nodes = new ArrayList<>();
        Matcher matcher = pattern.matcher(template);

        while (matcher.find()) {
            String expression = matcher.group(1).trim();
            int start = matcher.start();
            int end = matcher.end();

            TemplateNode node = parseExpression(expression, start, end);
            nodes.add(node);
        }

        return nodes;
    }

    private static List<TemplateNode> parseControlStructures(String template) {
        List<TemplateNode> nodes = new ArrayList<>();

        // Parse if statements
        nodes.addAll(parseIfStatements(template));

        // Parse for loops
        nodes.addAll(parseForLoops(template));

        // Parse includes
        nodes.addAll(parseIncludes(template));

        // Parse blocks
        nodes.addAll(parseBlocks(template));

        return nodes;
    }

    private static List<TemplateNode> parseIfStatements(String template) {
        List<TemplateNode> nodes = new ArrayList<>();
        Matcher matcher = IF_PATTERN.matcher(template);

        while (matcher.find()) {
            String condition = matcher.group(1);
            int start = matcher.start();

            // Find corresponding endif
            int endifPos = findMatchingEndif(template, start);
            if (endifPos > 0) {
                String ifContent = template.substring(matcher.end(), endifPos);
                nodes.add(new IfNode(condition, ifContent, start, endifPos));
            }
        }

        return nodes;
    }

    private static List<TemplateNode> parseForLoops(String template) {
        List<TemplateNode> nodes = new ArrayList<>();
        Matcher matcher = FOR_PATTERN.matcher(template);

        while (matcher.find()) {
            String variable = matcher.group(1);
            String iterable = matcher.group(2);
            int start = matcher.start();

            // Find corresponding endfor
            int endforPos = findMatchingEndfor(template, start);
            if (endforPos > 0) {
                String loopContent = template.substring(matcher.end(), endforPos);
                nodes.add(new ForNode(variable, iterable, loopContent, start, endforPos));
            }
        }

        return nodes;
    }

    private static List<TemplateNode> parseIncludes(String template) {
        List<TemplateNode> nodes = new ArrayList<>();
        Matcher matcher = INCLUDE_PATTERN.matcher(template);

        while (matcher.find()) {
            String includePath = matcher.group(1);
            int start = matcher.start();
            int end = matcher.end();
            nodes.add(new IncludeNode(includePath, start, end));
        }

        return nodes;
    }

    private static List<TemplateNode> parseBlocks(String template) {
        List<TemplateNode> nodes = new ArrayList<>();
        Matcher matcher = BLOCK_PATTERN.matcher(template);

        while (matcher.find()) {
            String blockName = matcher.group(1);
            String blockContent = matcher.group(2);
            int start = matcher.start();
            int end = matcher.end();
            nodes.add(new BlockNode(blockName, blockContent, start, end));
        }

        return nodes;
    }

    private static TemplateNode parseExpression(String expression, int start, int end) {
        // Check for filters
        Matcher filterMatcher = VARIABLE_FILTER_PATTERN.matcher(expression);
        if (filterMatcher.find()) {
            String variable = filterMatcher.group(1).trim();
            String filterName = filterMatcher.group(2).trim();
            String filterArgs = filterMatcher.group(3);
            return new FilterNode(variable, filterName, filterArgs, start, end);
        }

        // Check for function calls
        Matcher functionMatcher = FUNCTION_CALL_PATTERN.matcher(expression);
        if (functionMatcher.find()) {
            String functionName = functionMatcher.group(1);
            String arguments = functionMatcher.group(2);
            return new FunctionNode(functionName, arguments, start, end);
        }

        // Simple variable
        return new VariableNode(expression, start, end);
    }

    private static String executeTemplate(CompiledTemplate template, TemplateContext context) {
        String result = template.getOriginalTemplate();

        // Sort nodes by position (descending) to avoid position shifts during replacement
        List<TemplateNode> sortedNodes = template.getNodes().stream()
                .sorted((a, b) -> Integer.compare(b.getStart(), a.getStart()))
                .collect(Collectors.toList());

        for (TemplateNode node : sortedNodes) {
            try {
                String replacement = executeNode(node, context);
                result = result.substring(0, node.getStart()) + replacement + result.substring(node.getEnd());
            } catch (Exception e) {
                logger.error("Failed to execute template node: {}", node, e);
                if (strictMode) {
                    throw new TemplateException("Node execution failed: " + e.getMessage(), e);
                }
                // In non-strict mode, leave the original expression
            }
        }

        return result;
    }

    private static String executeNode(TemplateNode node, TemplateContext context) {
        switch (node.getType()) {
            case VARIABLE:
                return executeVariableNode((VariableNode) node, context);
            case FILTER:
                return executeFilterNode((FilterNode) node, context);
            case FUNCTION:
                return executeFunctionNode((FunctionNode) node, context);
            case IF:
                return executeIfNode((IfNode) node, context);
            case FOR:
                return executeForNode((ForNode) node, context);
            case INCLUDE:
                return executeIncludeNode((IncludeNode) node, context);
            case BLOCK:
                return executeBlockNode((BlockNode) node, context);
            default:
                return "";
        }
    }

    private static String executeVariableNode(VariableNode node, TemplateContext context) {
        Object value = context.getValue(node.getVariable());
        return value != null ? value.toString() : "";
    }

    private static String executeFilterNode(FilterNode node, TemplateContext context) {
        Object value = context.getValue(node.getVariable());
        TemplateFilter filter = builtInFilters.get(node.getFilterName());

        if (filter == null) {
            logger.warn("Unknown filter: {}", node.getFilterName());
            return value != null ? value.toString() : "";
        }

        try {
            return filter.apply(value, node.getFilterArgs());
        } catch (Exception e) {
            logger.error("Filter execution failed: {}", node.getFilterName(), e);
            return value != null ? value.toString() : "";
        }
    }

    private static String executeFunctionNode(FunctionNode node, TemplateContext context) {
        TemplateFunction function = builtInFunctions.get(node.getFunctionName());

        if (function == null) {
            logger.warn("Unknown function: {}", node.getFunctionName());
            return "";
        }

        try {
            List<Object> args = parseArguments(node.getArguments(), context);
            return function.call(args, context);
        } catch (Exception e) {
            logger.error("Function execution failed: {}", node.getFunctionName(), e);
            return "";
        }
    }

    private static String executeIfNode(IfNode node, TemplateContext context) {
        boolean conditionResult = evaluateCondition(node.getCondition(), context);

        if (conditionResult) {
            return process(node.getContent(), context.getVariables());
        }

        return "";
    }

    private static String executeForNode(ForNode node, TemplateContext context) {
        Object iterableValue = context.getValue(node.getIterable());

        if (iterableValue == null) {
            return "";
        }

        StringBuilder result = new StringBuilder();

        if (iterableValue instanceof Iterable) {
            int index = 0;
            for (Object item : (Iterable<?>) iterableValue) {
                TemplateContext loopContext = context.createChild();
                loopContext.setValue(node.getVariable(), item);
                loopContext.setValue("loop", createLoopContext(index, iterableValue));

                String loopResult = process(node.getContent(), loopContext.getVariables());
                result.append(loopResult);
                index++;
            }
        } else if (iterableValue instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) iterableValue;
            int index = 0;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                TemplateContext loopContext = context.createChild();
                loopContext.setValue(node.getVariable(), entry);
                loopContext.setValue("loop", createLoopContext(index, map));

                String loopResult = process(node.getContent(), loopContext.getVariables());
                result.append(loopResult);
                index++;
            }
        }

        return result.toString();
    }

    private static String executeIncludeNode(IncludeNode node, TemplateContext context) {
        try {
            String includedTemplate = loadTemplate(node.getIncludePath());
            return process(includedTemplate, context.getVariables());
        } catch (Exception e) {
            logger.error("Failed to include template: {}", node.getIncludePath(), e);
            return "";
        }
    }

    private static String executeBlockNode(BlockNode node, TemplateContext context) {
        // Store block content for inheritance
        context.setBlock(node.getBlockName(), node.getContent());
        return process(node.getContent(), context.getVariables());
    }

    // === HELPER METHODS ===

    private static String processInheritedTemplate(String childPath, String parentPath, TemplateContext context) {
        // Load child template and extract blocks
        String childTemplate = loadTemplate(childPath);
        parseBlocks(childTemplate).forEach(blockNode ->
                context.setBlock(((BlockNode) blockNode).getBlockName(), ((BlockNode) blockNode).getContent())
        );

        // Load and process parent template
        String parentTemplate = loadTemplate(parentPath);
        return process(parentTemplate, context.getVariables());
    }

    private static boolean evaluateCondition(String condition, TemplateContext context) {
        condition = condition.trim();

        // Simple boolean evaluation
        if ("true".equalsIgnoreCase(condition)) {
            return true;
        }
        if ("false".equalsIgnoreCase(condition)) {
            return false;
        }

        // Variable evaluation
        Object value = context.getValue(condition);
        return isTruthy(value);
    }

    private static boolean isTruthy(Object value) {
        if (value == null) {
            return false;
        }
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value instanceof Number) {
            return ((Number) value).doubleValue() != 0;
        }
        if (value instanceof String) {
            return !((String) value).isEmpty();
        }
        if (value instanceof Collection) {
            return !((Collection<?>) value).isEmpty();
        }
        if (value instanceof Map) {
            return !((Map<?, ?>) value).isEmpty();
        }
        return true;
    }

    private static List<Object> parseArguments(String arguments, TemplateContext context) {
        if (StringUtils.isEmpty(arguments)) {
            return Collections.emptyList();
        }

        List<Object> args = new ArrayList<>();
        String[] parts = arguments.split(",");

        for (String part : parts) {
            part = part.trim();

            // String literal
            if ((part.startsWith("\"") && part.endsWith("\"")) ||
                    (part.startsWith("'") && part.endsWith("'"))) {
                args.add(part.substring(1, part.length() - 1));
            }
            // Number literal
            else if (part.matches("-?\\d+(\\.\\d+)?")) {
                if (part.contains(".")) {
                    args.add(Double.parseDouble(part));
                } else {
                    args.add(Long.parseLong(part));
                }
            }
            // Boolean literal
            else if ("true".equalsIgnoreCase(part) || "false".equalsIgnoreCase(part)) {
                args.add(Boolean.parseBoolean(part));
            }
            // Variable reference
            else {
                args.add(context.getValue(part));
            }
        }

        return args;
    }

    private static Map<String, Object> createLoopContext(int index, Object iterable) {
        Map<String, Object> loopContext = new HashMap<>();
        loopContext.put("index", index);
        loopContext.put("index0", index);
        loopContext.put("index1", index + 1);
        loopContext.put("first", index == 0);

        if (iterable instanceof Collection) {
            int size = ((Collection<?>) iterable).size();
            loopContext.put("length", size);
            loopContext.put("last", index == size - 1);
        } else if (iterable instanceof Map) {
            int size = ((Map<?, ?>) iterable).size();
            loopContext.put("length", size);
            loopContext.put("last", index == size - 1);
        }

        return loopContext;
    }

    private static int findMatchingEndif(String template, int startPos) {
        return findMatchingEnd(template, startPos, IF_PATTERN, END_IF_PATTERN);
    }

    private static int findMatchingEndfor(String template, int startPos) {
        return findMatchingEnd(template, startPos, FOR_PATTERN, END_FOR_PATTERN);
    }

    private static int findMatchingEnd(String template, int startPos, Pattern startPattern, Pattern endPattern) {
        int depth = 1;
        int pos = startPos;

        while (depth > 0 && pos < template.length()) {
            Matcher startMatcher = startPattern.matcher(template);
            Matcher endMatcher = endPattern.matcher(template);

            int nextStart = -1;
            int nextEnd = -1;

            if (startMatcher.find(pos + 1)) {
                nextStart = startMatcher.start();
            }

            if (endMatcher.find(pos + 1)) {
                nextEnd = endMatcher.start();
            }

            if (nextEnd == -1) {
                break; // No matching end found
            }

            if (nextStart != -1 && nextStart < nextEnd) {
                depth++;
                pos = nextStart;
            } else {
                depth--;
                pos = nextEnd;
                if (depth == 0) {
                    return nextEnd;
                }
            }
        }

        return -1; // No matching end found
    }

    private static Path resolveTemplatePath(String templatePath) {
        // Try absolute path first
        Path path = Paths.get(templatePath);
        if (Files.exists(path)) {
            return path;
        }

        // Try search paths
        for (String searchPath : templateSearchPaths) {
            Path resolved = Paths.get(searchPath, templatePath);
            if (Files.exists(resolved)) {
                return resolved;
            }

            // Try with default extension
            if (!templatePath.contains(".")) {
                Path withExtension = Paths.get(searchPath, templatePath + DEFAULT_TEMPLATE_EXTENSION);
                if (Files.exists(withExtension)) {
                    return withExtension;
                }
            }
        }

        // Return original path (will cause file not found error)
        return Paths.get(templatePath);
    }

    private static String generateCacheKey(String template, TemplateSyntax syntax) {
        return StringUtils.hash(template + syntax.name());
    }

    // === BUILT-IN FILTERS INITIALIZATION ===

    private static void initializeBuiltInFilters() {
        // String filters
        registerFilter("upper", (value, args) ->
                value != null ? value.toString().toUpperCase() : "");

        registerFilter("lower", (value, args) ->
                value != null ? value.toString().toLowerCase() : "");

        registerFilter("capitalize", (value, args) ->
                value != null ? StringUtils.capitalize(value.toString()) : "");

        registerFilter("trim", (value, args) ->
                value != null ? value.toString().trim() : "");

        registerFilter("length", (value, args) -> {
            if (value == null) return "0";
            if (value instanceof Collection) return String.valueOf(((Collection<?>) value).size());
            if (value instanceof Map) return String.valueOf(((Map<?, ?>) value).size());
            return String.valueOf(value.toString().length());
        });

        registerFilter("default", (value, args) ->
                value != null && !value.toString().isEmpty() ? value.toString() :
                        (StringUtils.isNotEmpty(args) ? args : ""));

        registerFilter("escape", (value, args) ->
                value != null ? SecurityUtils.htmlEncode(value.toString()) : "");

        registerFilter("truncate", (value, args) -> {
            if (value == null) return "";
            String str = value.toString();
            if (StringUtils.isNotEmpty(args)) {
                try {
                    int length = Integer.parseInt(args.trim());
                    return StringUtils.truncate(str, length, "...");
                } catch (NumberFormatException e) {
                    logger.warn("Invalid truncate length: {}", args);
                }
            }
            return str;
        });

        // Date/time filters
        registerFilter("date", (value, args) -> {
            if (value instanceof LocalDateTime) {
                String format = StringUtils.isNotEmpty(args) ? args : "yyyy-MM-dd HH:mm:ss";
                return ((LocalDateTime) value).format(DateTimeFormatter.ofPattern(format));
            }
            return value != null ? value.toString() : "";
        });

        // Collection filters
        registerFilter("join", (value, args) -> {
            if (value instanceof Collection) {
                String separator = StringUtils.isNotEmpty(args) ? args : ", ";
                return ((Collection<?>) value).stream()
                        .map(Object::toString)
                        .collect(Collectors.joining(separator));
            }
            return value != null ? value.toString() : "";
        });

        registerFilter("first", (value, args) -> {
            if (value instanceof Collection) {
                Collection<?> collection = (Collection<?>) value;
                return collection.isEmpty() ? "" : collection.iterator().next().toString();
            }
            return value != null ? value.toString() : "";
        });

        registerFilter("last", (value, args) -> {
            if (value instanceof Collection) {
                Collection<?> collection = (Collection<?>) value;
                if (collection.isEmpty()) return "";
                Object[] array = collection.toArray();
                return array[array.length - 1].toString();
            }
            return value != null ? value.toString() : "";
        });
    }

    // === BUILT-IN FUNCTIONS INITIALIZATION ===

    private static void initializeBuiltInFunctions() {
        // Utility functions
        registerFunction("now", (args, context) ->
                LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        registerFunction("random", (args, context) -> {
            if (!args.isEmpty() && args.get(0) instanceof Number) {
                int max = ((Number) args.get(0)).intValue();
                return String.valueOf(new Random().nextInt(max));
            }
            return String.valueOf(Math.random());
        });

        registerFunction("range", (args, context) -> {
            if (args.size() >= 2) {
                int start = ((Number) args.get(0)).intValue();
                int end = ((Number) args.get(1)).intValue();
                List<Integer> range = new ArrayList<>();
                for (int i = start; i <= end; i++) {
                    range.add(i);
                }
                return range.toString();
            }
            return "";
        });

        registerFunction("include", (args, context) -> {
            if (!args.isEmpty()) {
                String templatePath = args.get(0).toString();
                try {
                    String template = loadTemplate(templatePath);
                    return process(template, context.getVariables());
                } catch (Exception e) {
                    logger.error("Failed to include template in function: {}", templatePath, e);
                    return "";
                }
            }
            return "";
        });
    }

    // === SUPPORTING CLASSES ===

    /**
     * Template compilation result
     */
    public static class CompiledTemplate {
        private final String originalTemplate;
        private final List<TemplateNode> nodes;
        private final TemplateSyntax syntax;

        public CompiledTemplate(String originalTemplate, List<TemplateNode> nodes, TemplateSyntax syntax) {
            this.originalTemplate = originalTemplate;
            this.nodes = Collections.unmodifiableList(new ArrayList<>(nodes));
            this.syntax = syntax;
        }

        public String getOriginalTemplate() { return originalTemplate; }
        public List<TemplateNode> getNodes() { return nodes; }
        public TemplateSyntax getSyntax() { return syntax; }
    }

    /**
     * Template processing context
     */
    public static class TemplateContext {
        private final Map<String, Object> variables;
        private final Map<String, String> blocks;
        private String templatePath;
        private TemplateContext parent;

        public TemplateContext(Map<String, Object> variables) {
            this.variables = new HashMap<>(variables);
            this.blocks = new HashMap<>();
        }

        private TemplateContext(TemplateContext parent) {
            this.variables = new HashMap<>(parent.variables);
            this.blocks = new HashMap<>(parent.blocks);
            this.parent = parent;
        }

        public Object getValue(String key) {
            if (variables.containsKey(key)) {
                return variables.get(key);
            }

            // Support dot notation
            if (key.contains(".")) {
                String[] parts = key.split("\\.");
                Object current = variables.get(parts[0]);

                for (int i = 1; i < parts.length && current != null; i++) {
                    if (current instanceof Map) {
                        current = ((Map<?, ?>) current).get(parts[i]);
                    } else {
                        // Try reflection for object properties
                        current = getObjectProperty(current, parts[i]);
                    }
                }

                return current;
            }

            return null;
        }

        public void setValue(String key, Object value) {
            variables.put(key, value);
        }

        public Map<String, Object> getVariables() {
            return new HashMap<>(variables);
        }

        public void setBlock(String name, String content) {
            blocks.put(name, content);
        }

        public String getBlock(String name) {
            return blocks.get(name);
        }

        public TemplateContext createChild() {
            return new TemplateContext(this);
        }

        public String getTemplatePath() { return templatePath; }
        public void setTemplatePath(String templatePath) { this.templatePath = templatePath; }

        private Object getObjectProperty(Object obj, String property) {
            try {
                String getterName = "get" + StringUtils.capitalize(property);
                return obj.getClass().getMethod(getterName).invoke(obj);
            } catch (Exception e) {
                return null;
            }
        }
    }

    /**
     * Template metadata
     */
    public static class TemplateMetadata {
        private final String templatePath;
        private final Path resolvedPath;
        private final long lastModified;
        private final long size;

        public TemplateMetadata(String templatePath, Path resolvedPath, long lastModified, long size) {
            this.templatePath = templatePath;
            this.resolvedPath = resolvedPath;
            this.lastModified = lastModified;
            this.size = size;
        }

        public String getTemplatePath() { return templatePath; }
        public Path getResolvedPath() { return resolvedPath; }
        public long getLastModified() { return lastModified; }
        public long getSize() { return size; }
    }

    /**
     * Template engine configuration
     */
    public static class TemplateEngineConfig {
        private boolean cachingEnabled = true;
        private boolean strictMode = true;
        private String defaultTemplateDir = "./templates";
        private TemplateSyntax defaultSyntax = TemplateSyntax.MIXED;
        private List<String> templateSearchPaths = new ArrayList<>();

        // Getters and setters
        public boolean isCachingEnabled() { return cachingEnabled; }
        public void setCachingEnabled(boolean cachingEnabled) { this.cachingEnabled = cachingEnabled; }

        public boolean isStrictMode() { return strictMode; }
        public void setStrictMode(boolean strictMode) { this.strictMode = strictMode; }

        public String getDefaultTemplateDir() { return defaultTemplateDir; }
        public void setDefaultTemplateDir(String defaultTemplateDir) { this.defaultTemplateDir = defaultTemplateDir; }

        public TemplateSyntax getDefaultSyntax() { return defaultSyntax; }
        public void setDefaultSyntax(TemplateSyntax defaultSyntax) { this.defaultSyntax = defaultSyntax; }

        public List<String> getTemplateSearchPaths() { return templateSearchPaths; }
        public void setTemplateSearchPaths(List<String> templateSearchPaths) { this.templateSearchPaths = templateSearchPaths; }
    }

    // === TEMPLATE NODES ===

    public abstract static class TemplateNode {
        private final int start;
        private final int end;

        protected TemplateNode(int start, int end) {
            this.start = start;
            this.end = end;
        }

        public abstract NodeType getType();
        public int getStart() { return start; }
        public int getEnd() { return end; }
    }

    public static class VariableNode extends TemplateNode {
        private final String variable;

        public VariableNode(String variable, int start, int end) {
            super(start, end);
            this.variable = variable;
        }

        @Override
        public NodeType getType() { return NodeType.VARIABLE; }
        public String getVariable() { return variable; }
    }

    public static class FilterNode extends TemplateNode {
        private final String variable;
        private final String filterName;
        private final String filterArgs;

        public FilterNode(String variable, String filterName, String filterArgs, int start, int end) {
            super(start, end);
            this.variable = variable;
            this.filterName = filterName;
            this.filterArgs = filterArgs;
        }

        @Override
        public NodeType getType() { return NodeType.FILTER; }
        public String getVariable() { return variable; }
        public String getFilterName() { return filterName; }
        public String getFilterArgs() { return filterArgs; }
    }

    public static class FunctionNode extends TemplateNode {
        private final String functionName;
        private final String arguments;

        public FunctionNode(String functionName, String arguments, int start, int end) {
            super(start, end);
            this.functionName = functionName;
            this.arguments = arguments;
        }

        @Override
        public NodeType getType() { return NodeType.FUNCTION; }
        public String getFunctionName() { return functionName; }
        public String getArguments() { return arguments; }
    }

    public static class IfNode extends TemplateNode {
        private final String condition;
        private final String content;

        public IfNode(String condition, String content, int start, int end) {
            super(start, end);
            this.condition = condition;
            this.content = content;
        }

        @Override
        public NodeType getType() { return NodeType.IF; }
        public String getCondition() { return condition; }
        public String getContent() { return content; }
    }

    public static class ForNode extends TemplateNode {
        private final String variable;
        private final String iterable;
        private final String content;

        public ForNode(String variable, String iterable, String content, int start, int end) {
            super(start, end);
            this.variable = variable;
            this.iterable = iterable;
            this.content = content;
        }

        @Override
        public NodeType getType() { return NodeType.FOR; }
        public String getVariable() { return variable; }
        public String getIterable() { return iterable; }
        public String getContent() { return content; }
    }

    public static class IncludeNode extends TemplateNode {
        private final String includePath;

        public IncludeNode(String includePath, int start, int end) {
            super(start, end);
            this.includePath = includePath;
        }

        @Override
        public NodeType getType() { return NodeType.INCLUDE; }
        public String getIncludePath() { return includePath; }
    }

    public static class BlockNode extends TemplateNode {
        private final String blockName;
        private final String content;

        public BlockNode(String blockName, String content, int start, int end) {
            super(start, end);
            this.blockName = blockName;
            this.content = content;
        }

        @Override
        public NodeType getType() { return NodeType.BLOCK; }
        public String getBlockName() { return blockName; }
        public String getContent() { return content; }
    }

    // === ENUMS AND INTERFACES ===

    public enum TemplateSyntax {
        MUSTACHE, VELOCITY, EXPRESSION, MIXED
    }

    public enum NodeType {
        VARIABLE, FILTER, FUNCTION, IF, FOR, INCLUDE, BLOCK
    }

    @FunctionalInterface
    public interface TemplateFilter {
        String apply(Object value, String args) throws Exception;
    }

    @FunctionalInterface
    public interface TemplateFunction {
        String call(List<Object> args, TemplateContext context) throws Exception;
    }

    // === EXCEPTIONS ===

    public static class TemplateException extends RuntimeException {
        public TemplateException(String message) {
            super(message);
        }

        public TemplateException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
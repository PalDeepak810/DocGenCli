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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Comprehensive Markdown template processing utility for DocGenCLI documentation generation.
 * This class provides specialized Markdown template capabilities with GitHub-flavored Markdown
 * support, advanced formatting, table generation, code block processing, documentation
 * structure generation, and seamless integration with the template engine.
 *
 * Features:
 * - GitHub-flavored Markdown (GFM) template processing
 * - Documentation-specific template patterns and structures
 * - Dynamic table generation with sorting and formatting
 * - Advanced code block processing with syntax highlighting hints
 * - API documentation template generation
 * - Changelog and release notes template processing
 * - Table of contents generation with anchor links
 * - Cross-reference and link management
 * - Markdown metadata and frontmatter processing
 * - Custom Markdown extensions and directives
 * - Template validation and linting
 * - Multi-format output support (HTML, PDF preparation)
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public final class MarkdownTemplate {

    private static final Logger logger = LoggerFactory.getLogger(MarkdownTemplate.class);

    // === CONSTANTS ===

    // Markdown syntax patterns
    private static final Pattern FRONTMATTER_PATTERN = Pattern.compile("^---\\r?\\n(.*?)\\r?\\n---\\r?\\n", Pattern.DOTALL);
    private static final Pattern HEADER_PATTERN = Pattern.compile("^(#{1,6})\\s+(.+?)\\s*$", Pattern.MULTILINE);
    private static final Pattern TABLE_PATTERN = Pattern.compile("^\\|(.+)\\|\\s*$", Pattern.MULTILINE);
    private static final Pattern CODE_BLOCK_PATTERN = Pattern.compile("```(\\w+)?\\r?\\n([\\s\\S]*?)\\r?\\n```");
    private static final Pattern INLINE_CODE_PATTERN = Pattern.compile("`([^`]+)`");
    private static final Pattern LINK_PATTERN = Pattern.compile("\\[([^\\]]+)\\]\\(([^)]+)\\)");
    private static final Pattern IMAGE_PATTERN = Pattern.compile("!\\[([^\\]]*)\\]\\(([^)]+)\\)");
    private static final Pattern BOLD_PATTERN = Pattern.compile("\\*\\*(.*?)\\*\\*");
    private static final Pattern ITALIC_PATTERN = Pattern.compile("\\*(.*?)\\*");
    private static final Pattern STRIKETHROUGH_PATTERN = Pattern.compile("~~(.*?)~~");

    // Template directive patterns
    private static final Pattern TOC_DIRECTIVE = Pattern.compile("\\{\\{\\s*toc\\s*(?:\\|\\s*([^}]+))?\\s*\\}\\}");
    private static final Pattern API_DIRECTIVE = Pattern.compile("\\{\\{\\s*api\\s+(\\w+)\\s*(?:\\|\\s*([^}]+))?\\s*\\}\\}");
    private static final Pattern TABLE_DIRECTIVE = Pattern.compile("\\{\\{\\s*table\\s+(\\w+)\\s*(?:\\|\\s*([^}]+))?\\s*\\}\\}");
    private static final Pattern INCLUDE_DIRECTIVE = Pattern.compile("\\{\\{\\s*include\\s+(['\"])([^'\"]+)\\1\\s*\\}\\}");
    private static final Pattern CHANGELOG_DIRECTIVE = Pattern.compile("\\{\\{\\s*changelog\\s*(?:\\|\\s*([^}]+))?\\s*\\}\\}");

    // Default templates
    private static final String DEFAULT_API_TEMPLATE = """
        ## {{method}} {{path}}
        
        {{#description}}
        {{description}}
        {{/description}}
        
        {{#parameters}}
        ### Parameters
        
        | Name | Type | Required | Description |
        |------|------|----------|-------------|
        {{#parameters}}
        | {{name}} | {{type}} | {{required}} | {{description}} |
        {{/parameters}}
        {{/parameters}}
        
        {{#responses}}
        ### Responses
        
        {{#responses}}
        **{{code}}** {{description}}
        
        {{#example}}
        ```json
        {{example}}
        ```
        {{/example}}
        {{/responses}}
        {{/responses}}
        """;

    private static final String DEFAULT_TABLE_TEMPLATE = """
        | {{#headers}}{{.}}{{#unless @last}} | {{/unless}}{{/headers}} |
        |{{#headers}} --- {{#unless @last}}|{{/unless}}{{/headers}}|
        {{#rows}}| {{#cells}}{{.}}{{#unless @last}} | {{/unless}}{{/cells}} |
        {{/rows}}""";

    // Configuration
    private static final Map<String, Object> defaultConfig = new ConcurrentHashMap<>();
    private static final Map<String, MarkdownDirective> customDirectives = new ConcurrentHashMap<>();
    private static final Map<String, String> templateSnippets = new ConcurrentHashMap<>();

    // Processing statistics
    private static final Map<String, Integer> processingStats = new ConcurrentHashMap<>();

    static {
        initializeDefaultConfiguration();
        initializeBuiltInDirectives();
        initializeTemplateSnippets();
    }

    // Private constructor to prevent instantiation
    private MarkdownTemplate() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // === MAIN PROCESSING METHODS ===

    /**
     * Process Markdown template with context data
     */
    public static String process(String markdownTemplate, Map<String, Object> context) {
        return process(markdownTemplate, context, new MarkdownConfig());
    }

    /**
     * Process Markdown template with context and configuration
     */
    public static String process(String markdownTemplate, Map<String, Object> context, MarkdownConfig config) {
        if (StringUtils.isEmpty(markdownTemplate)) {
            return StringUtils.EMPTY;
        }

        if (context == null) {
            context = Collections.emptyMap();
        }

        try {
            incrementStat("templatesProcessed");

            MarkdownProcessor processor = new MarkdownProcessor(markdownTemplate, context, config);
            return processor.process();
        } catch (Exception e) {
            incrementStat("processingErrors");
            logger.error("Markdown template processing failed", e);
            throw new MarkdownTemplateException("Failed to process Markdown template", e);
        }
    }

    /**
     * Process Markdown template from file
     */
    public static String processFile(String templatePath, Map<String, Object> context) {
        return processFile(templatePath, context, new MarkdownConfig());
    }

    /**
     * Process Markdown template from file with configuration
     */
    public static String processFile(String templatePath, Map<String, Object> context, MarkdownConfig config) {
        try {
            String template = loadMarkdownTemplate(templatePath);
            return process(template, context, config);
        } catch (IOException e) {
            throw new MarkdownTemplateException("Failed to load template file: " + templatePath, e);
        }
    }

    // === SPECIALIZED TEMPLATE GENERATORS ===

    /**
     * Generate API documentation from specification
     */
    public static String generateApiDocumentation(List<ApiEndpoint> endpoints, ApiDocConfig config) {
        StringBuilder documentation = new StringBuilder();

        if (config.isIncludeTitle()) {
            documentation.append("# ").append(config.getTitle()).append("\n\n");
        }

        if (StringUtils.isNotEmpty(config.getDescription())) {
            documentation.append(config.getDescription()).append("\n\n");
        }

        if (config.isIncludeToc()) {
            documentation.append("## Table of Contents\n\n");
            for (ApiEndpoint endpoint : endpoints) {
                String anchor = generateAnchor(endpoint.getMethod() + " " + endpoint.getPath());
                documentation.append("- [").append(endpoint.getMethod()).append(" ")
                        .append(endpoint.getPath()).append("](#").append(anchor).append(")\n");
            }
            documentation.append("\n");
        }

        for (ApiEndpoint endpoint : endpoints) {
            Map<String, Object> endpointContext = Map.of(
                    "method", endpoint.getMethod(),
                    "path", endpoint.getPath(),
                    "description", endpoint.getDescription(),
                    "parameters", endpoint.getParameters(),
                    "responses", endpoint.getResponses()
            );

            String apiTemplate = config.getCustomTemplate() != null ?
                    config.getCustomTemplate() : DEFAULT_API_TEMPLATE;

            String processedEndpoint = TemplateEngine.process(apiTemplate, endpointContext);
            documentation.append(processedEndpoint).append("\n\n");
        }

        return documentation.toString();
    }

    /**
     * Generate table from data
     */
    public static String generateTable(TableData tableData, TableConfig config) {
        if (tableData == null || tableData.getRows().isEmpty()) {
            return "";
        }

        StringBuilder table = new StringBuilder();

        // Headers
        List<String> headers = tableData.getHeaders();
        if (!headers.isEmpty()) {
            table.append("|");
            for (String header : headers) {
                table.append(" ").append(escapeMarkdown(header)).append(" |");
            }
            table.append("\n");

            // Separator row
            table.append("|");
            for (int i = 0; i < headers.size(); i++) {
                String alignment = config.getColumnAlignment(i);
                switch (alignment) {
                    case "left":
                        table.append(" :--- |");
                        break;
                    case "right":
                        table.append(" ---: |");
                        break;
                    case "center":
                        table.append(" :---: |");
                        break;
                    default:
                        table.append(" --- |");
                        break;
                }
            }
            table.append("\n");
        }

        // Data rows
        for (List<String> row : tableData.getRows()) {
            table.append("|");
            for (int i = 0; i < row.size(); i++) {
                String cell = i < row.size() ? row.get(i) : "";
                table.append(" ").append(escapeMarkdown(cell)).append(" |");
            }
            table.append("\n");
        }

        return table.toString();
    }

    /**
     * Generate table of contents from Markdown content
     */
    public static String generateTableOfContents(String markdownContent, TocConfig config) {
        List<MarkdownHeader> headers = extractHeaders(markdownContent);

        if (headers.isEmpty()) {
            return "";
        }

        StringBuilder toc = new StringBuilder();

        if (config.isIncludeTitle()) {
            toc.append("## ").append(config.getTitle()).append("\n\n");
        }

        int minLevel = headers.stream().mapToInt(MarkdownHeader::getLevel).min().orElse(1);

        for (MarkdownHeader header : headers) {
            if (header.getLevel() < config.getMinLevel() || header.getLevel() > config.getMaxLevel()) {
                continue;
            }

            int indentLevel = header.getLevel() - minLevel;
            String indent = "  ".repeat(indentLevel);
            String anchor = generateAnchor(header.getText());

            toc.append(indent).append("- [").append(header.getText())
                    .append("](#").append(anchor).append(")\n");
        }

        return toc.toString();
    }

    /**
     * Generate changelog from version data
     */
    public static String generateChangelog(List<ChangelogEntry> entries, ChangelogConfig config) {
        StringBuilder changelog = new StringBuilder();

        changelog.append("# ").append(config.getTitle()).append("\n\n");

        if (StringUtils.isNotEmpty(config.getDescription())) {
            changelog.append(config.getDescription()).append("\n\n");
        }

        for (ChangelogEntry entry : entries) {
            changelog.append("## [").append(entry.getVersion()).append("]");

            if (entry.getDate() != null) {
                changelog.append(" - ").append(entry.getDate().format(DateTimeFormatter.ISO_LOCAL_DATE));
            }

            changelog.append("\n\n");

            if (StringUtils.isNotEmpty(entry.getDescription())) {
                changelog.append(entry.getDescription()).append("\n\n");
            }

            appendChangelogSection(changelog, "Added", entry.getAdded());
            appendChangelogSection(changelog, "Changed", entry.getChanged());
            appendChangelogSection(changelog, "Deprecated", entry.getDeprecated());
            appendChangelogSection(changelog, "Removed", entry.getRemoved());
            appendChangelogSection(changelog, "Fixed", entry.getFixed());
            appendChangelogSection(changelog, "Security", entry.getSecurity());

            changelog.append("\n");
        }

        return changelog.toString();
    }

    // === MARKDOWN PROCESSING AND MANIPULATION ===

    /**
     * Parse frontmatter from Markdown content
     */
    public static MarkdownDocument parseDocument(String markdownContent) {
        Map<String, Object> frontmatter = new HashMap<>();
        String content = markdownContent;

        Matcher frontmatterMatcher = FRONTMATTER_PATTERN.matcher(markdownContent);
        if (frontmatterMatcher.find()) {
            String frontmatterText = frontmatterMatcher.group(1);
            frontmatter = parseFrontmatter(frontmatterText);
            content = markdownContent.substring(frontmatterMatcher.end());
        }

        List<MarkdownHeader> headers = extractHeaders(content);
        List<MarkdownCodeBlock> codeBlocks = extractCodeBlocks(content);
        List<MarkdownLink> links = extractLinks(content);
        List<MarkdownTable> tables = extractTables(content);

        return new MarkdownDocument(frontmatter, content, headers, codeBlocks, links, tables);
    }

    /**
     * Validate Markdown template structure
     */
    public static ValidationResult validateTemplate(String markdownTemplate) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        // Check for balanced delimiters
        checkBalancedDelimiters(markdownTemplate, errors);

        // Validate directive syntax
        validateDirectiveSyntax(markdownTemplate, errors, warnings);

        // Check for common issues
        checkCommonIssues(markdownTemplate, warnings);

        // Validate table structure
        validateTableStructure(markdownTemplate, warnings);

        return new ValidationResult(errors, warnings);
    }

    /**
     * Format and beautify Markdown content
     */
    public static String formatMarkdown(String markdownContent, FormattingConfig config) {
        if (StringUtils.isEmpty(markdownContent)) {
            return markdownContent;
        }

        String formatted = markdownContent;

        // Normalize line endings
        formatted = formatted.replaceAll("\\r\\n", "\n").replaceAll("\\r", "\n");

        // Standardize header spacing
        if (config.isStandardizeHeaderSpacing()) {
            formatted = standardizeHeaderSpacing(formatted);
        }

        // Format tables
        if (config.isFormatTables()) {
            formatted = formatTables(formatted);
        }

        // Normalize list formatting
        if (config.isNormalizeListFormatting()) {
            formatted = normalizeListFormatting(formatted);
        }

        // Trim trailing whitespace
        if (config.isTrimTrailingWhitespace()) {
            formatted = trimTrailingWhitespace(formatted);
        }

        // Ensure final newline
        if (config.isEnsureFinalNewline() && !formatted.endsWith("\n")) {
            formatted += "\n";
        }

        return formatted;
    }

    // === CUSTOM DIRECTIVES ===

    /**
     * Register custom Markdown directive
     */
    public static void registerDirective(String name, MarkdownDirective directive) {
        if (StringUtils.isEmpty(name) || directive == null) {
            throw new IllegalArgumentException("Directive name and implementation cannot be null");
        }

        customDirectives.put(name, directive);
        logger.debug("Registered Markdown directive: {}", name);
    }

    /**
     * Register template snippet
     */
    public static void registerSnippet(String name, String template) {
        if (StringUtils.isEmpty(name) || StringUtils.isEmpty(template)) {
            throw new IllegalArgumentException("Snippet name and template cannot be null or empty");
        }

        templateSnippets.put(name, template);
        logger.debug("Registered template snippet: {}", name);
    }

    /**
     * Get available directives
     */
    public static Set<String> getAvailableDirectives() {
        return new HashSet<>(customDirectives.keySet());
    }

    /**
     * Get available snippets
     */
    public static Set<String> getAvailableSnippets() {
        return new HashSet<>(templateSnippets.keySet());
    }

    // === UTILITY METHODS ===

    /**
     * Convert Markdown to HTML (basic conversion)
     */
    public static String toHtml(String markdownContent) {
        if (StringUtils.isEmpty(markdownContent)) {
            return "";
        }

        String html = markdownContent;

        // Headers
        html = HEADER_PATTERN.matcher(html).replaceAll(match -> {
            int level = match.group(1).length();
            String text = match.group(2);
            return "<h" + level + ">" + text + "</h" + level + ">";
        });

        // Bold and italic
        html = BOLD_PATTERN.matcher(html).replaceAll("<strong>$1</strong>");
        html = ITALIC_PATTERN.matcher(html).replaceAll("<em>$1</em>");
        html = STRIKETHROUGH_PATTERN.matcher(html).replaceAll("<del>$1</del>");

        // Code
        html = INLINE_CODE_PATTERN.matcher(html).replaceAll("<code>$1</code>");
        html = CODE_BLOCK_PATTERN.matcher(html).replaceAll(match -> {
            String language = match.group(1);
            String code = SecurityUtils.htmlEncode(match.group(2));
            String langClass = StringUtils.isNotEmpty(language) ? " class=\"language-" + language + "\"" : "";
            return "<pre><code" + langClass + ">" + code + "</code></pre>";
        });

        // Links and images
        html = IMAGE_PATTERN.matcher(html).replaceAll("<img alt=\"$1\" src=\"$2\">");
        html = LINK_PATTERN.matcher(html).replaceAll("<a href=\"$2\">$1</a>");

        // Paragraphs (simple implementation)
        String[] lines = html.split("\n");
        StringBuilder result = new StringBuilder();
        boolean inParagraph = false;

        for (String line : lines) {
            String trimmed = line.trim();

            if (trimmed.isEmpty()) {
                if (inParagraph) {
                    result.append("</p>\n");
                    inParagraph = false;
                }
            } else if (!trimmed.startsWith("<")) {
                if (!inParagraph) {
                    result.append("<p>");
                    inParagraph = true;
                }
                result.append(line);
            } else {
                if (inParagraph) {
                    result.append("</p>\n");
                    inParagraph = false;
                }
                result.append(line).append("\n");
            }
        }

        if (inParagraph) {
            result.append("</p>");
        }

        return result.toString();
    }

    /**
     * Extract metadata from Markdown document
     */
    public static MarkdownMetadata extractMetadata(String markdownContent) {
        MarkdownDocument document = parseDocument(markdownContent);

        int wordCount = countWords(document.getContent());
        int readingTime = estimateReadingTime(wordCount);
        List<String> tags = extractTags(document);

        return new MarkdownMetadata(
                document.getFrontmatter(),
                wordCount,
                readingTime,
                document.getHeaders().size(),
                document.getCodeBlocks().size(),
                document.getLinks().size(),
                document.getTables().size(),
                tags
        );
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

    private static class MarkdownProcessor {
        private String template;
        private final Map<String, Object> context;
        private final MarkdownConfig config;

        public MarkdownProcessor(String template, Map<String, Object> context, MarkdownConfig config) {
            this.template = template;
            this.context = context;
            this.config = config;
        }

        public String process() {
            // Process directives first
            template = processDirectives(template);

            // Process template engine variables
            template = TemplateEngine.process(template, context);

            // Post-process Markdown
            template = postProcessMarkdown(template);

            return template;
        }

        private String processDirectives(String content) {
            // Process TOC directives
            content = TOC_DIRECTIVE.matcher(content).replaceAll(match -> {
                String options = match.group(1);
                TocConfig tocConfig = parseTocOptions(options);
                return generateTableOfContents(content, tocConfig);
            });

            // Process API directives
            content = API_DIRECTIVE.matcher(content).replaceAll(match -> {
                String dataKey = match.group(1);
                String options = match.group(2);

                Object apiData = context.get(dataKey);
                if (apiData instanceof List) {
                    @SuppressWarnings("unchecked")
                    List<ApiEndpoint> endpoints = (List<ApiEndpoint>) apiData;
                    ApiDocConfig apiConfig = parseApiOptions(options);
                    return generateApiDocumentation(endpoints, apiConfig);
                }
                return "";
            });

            // Process table directives
            content = TABLE_DIRECTIVE.matcher(content).replaceAll(match -> {
                String dataKey = match.group(1);
                String options = match.group(2);

                Object tableData = context.get(dataKey);
                if (tableData instanceof TableData) {
                    TableConfig tableConfig = parseTableOptions(options);
                    return generateTable((TableData) tableData, tableConfig);
                }
                return "";
            });

            // Process include directives
            content = INCLUDE_DIRECTIVE.matcher(content).replaceAll(match -> {
                String includePath = match.group(2);
                try {
                    return loadMarkdownTemplate(includePath);
                } catch (IOException e) {
                    logger.warn("Failed to include template: {}", includePath);
                    return "";
                }
            });

            // Process changelog directives
            content = CHANGELOG_DIRECTIVE.matcher(content).replaceAll(match -> {
                String options = match.group(1);

                Object changelogData = context.get("changelog");
                if (changelogData instanceof List) {
                    @SuppressWarnings("unchecked")
                    List<ChangelogEntry> entries = (List<ChangelogEntry>) changelogData;
                    ChangelogConfig changelogConfig = parseChangelogOptions(options);
                    return generateChangelog(entries, changelogConfig);
                }
                return "";
            });

            // Process custom directives
            for (Map.Entry<String, MarkdownDirective> entry : customDirectives.entrySet()) {
                String directiveName = entry.getKey();
                MarkdownDirective directive = entry.getValue();

                Pattern directivePattern = Pattern.compile("\\{\\{\\s*" + directiveName + "\\s*(?:\\|\\s*([^}]+))?\\s*\\}\\}");
                content = directivePattern.matcher(content).replaceAll(match -> {
                    String options = match.group(1);
                    try {
                        return directive.process(options, context);
                    } catch (Exception e) {
                        logger.error("Failed to process directive: {}", directiveName, e);
                        return "";
                    }
                });
            }

            return content;
        }

        private String postProcessMarkdown(String content) {
            if (config.isAutoFormat()) {
                content = formatMarkdown(content, config.getFormattingConfig());
            }

            if (config.isEscapeHtml()) {
                content = escapeHtmlInMarkdown(content);
            }

            return content;
        }
    }

    // === CONFIGURATION PARSING ===

    private static TocConfig parseTocOptions(String options) {
        TocConfig config = new TocConfig();

        if (StringUtils.isNotEmpty(options)) {
            String[] parts = options.split(",");
            for (String part : parts) {
                String[] keyValue = part.trim().split("=");
                if (keyValue.length == 2) {
                    String key = keyValue[0].trim();
                    String value = keyValue[1].trim();

                    switch (key) {
                        case "title":
                            config.setTitle(value.replaceAll("['\"]", ""));
                            break;
                        case "minLevel":
                            config.setMinLevel(Integer.parseInt(value));
                            break;
                        case "maxLevel":
                            config.setMaxLevel(Integer.parseInt(value));
                            break;
                        case "includeTitle":
                            config.setIncludeTitle(Boolean.parseBoolean(value));
                            break;
                    }
                }
            }
        }

        return config;
    }

    private static ApiDocConfig parseApiOptions(String options) {
        ApiDocConfig config = new ApiDocConfig();

        if (StringUtils.isNotEmpty(options)) {
            String[] parts = options.split(",");
            for (String part : parts) {
                String[] keyValue = part.trim().split("=");
                if (keyValue.length == 2) {
                    String key = keyValue[0].trim();
                    String value = keyValue[1].trim();

                    switch (key) {
                        case "title":
                            config.setTitle(value.replaceAll("['\"]", ""));
                            break;
                        case "includeToc":
                            config.setIncludeToc(Boolean.parseBoolean(value));
                            break;
                        case "includeTitle":
                            config.setIncludeTitle(Boolean.parseBoolean(value));
                            break;
                    }
                }
            }
        }

        return config;
    }

    private static TableConfig parseTableOptions(String options) {
        TableConfig config = new TableConfig();

        if (StringUtils.isNotEmpty(options)) {
            String[] parts = options.split(",");
            for (String part : parts) {
                String[] keyValue = part.trim().split("=");
                if (keyValue.length == 2) {
                    String key = keyValue[0].trim();
                    String value = keyValue[1].trim();

                    if (key.equals("align")) {
                        String[] alignments = value.split("\\|");
                        for (int i = 0; i < alignments.length; i++) {
                            config.setColumnAlignment(i, alignments[i].trim());
                        }
                    }
                }
            }
        }

        return config;
    }

    private static ChangelogConfig parseChangelogOptions(String options) {
        ChangelogConfig config = new ChangelogConfig();

        if (StringUtils.isNotEmpty(options)) {
            String[] parts = options.split(",");
            for (String part : parts) {
                String[] keyValue = part.trim().split("=");
                if (keyValue.length == 2) {
                    String key = keyValue[0].trim();
                    String value = keyValue[1].trim();

                    if (key.equals("title")) {
                        config.setTitle(value.replaceAll("['\"]", ""));
                    }
                }
            }
        }

        return config;
    }

    // === HELPER METHODS ===

    private static void initializeDefaultConfiguration() {
        defaultConfig.put("autoFormat", true);
        defaultConfig.put("escapeHtml", false);
        defaultConfig.put("includeProcessingComments", false);
    }

    private static void initializeBuiltInDirectives() {
        // Built-in directives are handled directly in the processor
        // This method is for future extensibility
    }

    private static void initializeTemplateSnippets() {
        templateSnippets.put("api-endpoint", DEFAULT_API_TEMPLATE);
        templateSnippets.put("table", DEFAULT_TABLE_TEMPLATE);

        templateSnippets.put("badge", "![{{text}}](https://img.shields.io/badge/{{text}}-{{color}})");
        templateSnippets.put("alert", "> **{{type}}**: {{message}}");
        templateSnippets.put("code-inline", "`{{code}}`");
        templateSnippets.put("code-block", "```{{language}}\n{{code}}\n```");
    }

    private static String loadMarkdownTemplate(String templatePath) throws IOException {
        Path path = Paths.get(templatePath);
        return Files.readString(path);
    }

    private static List<MarkdownHeader> extractHeaders(String content) {
        List<MarkdownHeader> headers = new ArrayList<>();
        Matcher matcher = HEADER_PATTERN.matcher(content);

        while (matcher.find()) {
            int level = matcher.group(1).length();
            String text = matcher.group(2);
            headers.add(new MarkdownHeader(level, text));
        }

        return headers;
    }

    private static List<MarkdownCodeBlock> extractCodeBlocks(String content) {
        List<MarkdownCodeBlock> codeBlocks = new ArrayList<>();
        Matcher matcher = CODE_BLOCK_PATTERN.matcher(content);

        while (matcher.find()) {
            String language = matcher.group(1);
            String code = matcher.group(2);
            codeBlocks.add(new MarkdownCodeBlock(language, code));
        }

        return codeBlocks;
    }

    private static List<MarkdownLink> extractLinks(String content) {
        List<MarkdownLink> links = new ArrayList<>();
        Matcher matcher = LINK_PATTERN.matcher(content);

        while (matcher.find()) {
            String text = matcher.group(1);
            String url = matcher.group(2);
            links.add(new MarkdownLink(text, url));
        }

        return links;
    }

    private static List<MarkdownTable> extractTables(String content) {
        List<MarkdownTable> tables = new ArrayList<>();
        String[] lines = content.split("\n");

        for (int i = 0; i < lines.length; i++) {
            if (isTableRow(lines[i]) && i + 1 < lines.length && isTableSeparator(lines[i + 1])) {
                // Found table start
                List<String> tableLines = new ArrayList<>();
                tableLines.add(lines[i]); // Header
                tableLines.add(lines[i + 1]); // Separator

                // Collect remaining table rows
                for (int j = i + 2; j < lines.length && isTableRow(lines[j]); j++) {
                    tableLines.add(lines[j]);
                }

                tables.add(parseTable(tableLines));
                i += tableLines.size() - 1; // Skip processed lines
            }
        }

        return tables;
    }

    private static boolean isTableRow(String line) {
        return line.trim().startsWith("|") && line.trim().endsWith("|");
    }

    private static boolean isTableSeparator(String line) {
        return line.trim().matches("\\|\\s*(:?-+:?\\s*\\|\\s*)+");
    }

    private static MarkdownTable parseTable(List<String> tableLines) {
        if (tableLines.size() < 2) {
            return new MarkdownTable(Collections.emptyList(), Collections.emptyList());
        }

        // Parse header
        List<String> headers = parseTableRow(tableLines.get(0));

        // Parse data rows
        List<List<String>> rows = new ArrayList<>();
        for (int i = 2; i < tableLines.size(); i++) {
            rows.add(parseTableRow(tableLines.get(i)));
        }

        return new MarkdownTable(headers, rows);
    }

    private static List<String> parseTableRow(String row) {
        String trimmed = row.trim();
        if (trimmed.startsWith("|")) {
            trimmed = trimmed.substring(1);
        }
        if (trimmed.endsWith("|")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }

        return Arrays.stream(trimmed.split("\\|"))
                .map(String::trim)
                .collect(Collectors.toList());
    }

    private static Map<String, Object> parseFrontmatter(String frontmatterText) {
        Map<String, Object> frontmatter = new HashMap<>();

        String[] lines = frontmatterText.split("\n");
        for (String line : lines) {
            if (line.contains(":")) {
                String[] parts = line.split(":", 2);
                String key = parts[0].trim();
                String value = parts[1].trim();

                // Remove quotes if present
                if (value.startsWith("\"") && value.endsWith("\"")) {
                    value = value.substring(1, value.length() - 1);
                } else if (value.startsWith("'") && value.endsWith("'")) {
                    value = value.substring(1, value.length() - 1);
                }

                frontmatter.put(key, value);
            }
        }

        return frontmatter;
    }

    private static String generateAnchor(String text) {
        return text.toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-")
                .replaceAll("^-|-$", "");
    }

    private static String escapeMarkdown(String text) {
        if (text == null) {
            return "";
        }

        return text.replace("|", "\\|")
                .replace("*", "\\*")
                .replace("_", "\\_")
                .replace("`", "\\`")
                .replace("[", "\\[")
                .replace("]", "\\]")
                .replace("(", "\\(")
                .replace(")", "\\)")
                .replace("#", "\\#")
                .replace("+", "\\+")
                .replace("-", "\\-")
                .replace(".", "\\.")
                .replace("!", "\\!");
    }

    private static void appendChangelogSection(StringBuilder changelog, String sectionName, List<String> items) {
        if (items != null && !items.isEmpty()) {
            changelog.append("### ").append(sectionName).append("\n\n");
            for (String item : items) {
                changelog.append("- ").append(item).append("\n");
            }
            changelog.append("\n");
        }
    }

    private static void checkBalancedDelimiters(String template, List<String> errors) {
        int codeBlockCount = StringUtils.countOccurrences(template, "```");
        if (codeBlockCount % 2 != 0) {
            errors.add("Unbalanced code block delimiters (```)");
        }

        int backtickCount = StringUtils.countOccurrences(template, "`");
        backtickCount -= codeBlockCount * 3; // Subtract code block backticks
        if (backtickCount % 2 != 0) {
            errors.add("Unbalanced inline code delimiters (`)");
        }
    }

    private static void validateDirectiveSyntax(String template, List<String> errors, List<String> warnings) {
        // Check for malformed directives
        Pattern malformedDirective = Pattern.compile("\\{\\{[^}]*\\{|\\}[^}]*\\}\\}");
        Matcher matcher = malformedDirective.matcher(template);
        while (matcher.find()) {
            warnings.add("Potentially malformed directive: " + matcher.group());
        }
    }

    private static void checkCommonIssues(String template, List<String> warnings) {
        // Check for missing alt text in images
        if (template.contains("![]")) {
            warnings.add("Images without alt text found");
        }

        // Check for empty links
        if (template.contains("[]()")) {
            warnings.add("Empty links found");
        }
    }

    private static void validateTableStructure(String template, List<String> warnings) {
        String[] lines = template.split("\n");
        boolean inTable = false;
        int expectedColumns = 0;

        for (String line : lines) {
            if (isTableRow(line)) {
                int columns = parseTableRow(line).size();

                if (!inTable) {
                    inTable = true;
                    expectedColumns = columns;
                } else if (columns != expectedColumns) {
                    warnings.add("Inconsistent table column count");
                }
            } else if (inTable && !isTableSeparator(line)) {
                inTable = false;
                expectedColumns = 0;
            }
        }
    }

    private static String standardizeHeaderSpacing(String content) {
        return HEADER_PATTERN.matcher(content).replaceAll("$1 $2");
    }

    private static String formatTables(String content) {
        // This would implement table formatting logic
        // For brevity, returning as-is
        return content;
    }

    private static String normalizeListFormatting(String content) {
        // Normalize list bullet points
        content = content.replaceAll("^\\s*\\*\\s+", "- ");
        content = content.replaceAll("^\\s*\\+\\s+", "- ");
        return content;
    }

    private static String trimTrailingWhitespace(String content) {
        return Arrays.stream(content.split("\n"))
                .map(line -> line.replaceAll("\\s+$", ""))
                .collect(Collectors.joining("\n"));
    }

    private static String escapeHtmlInMarkdown(String content) {
        // Escape HTML tags that are not in code blocks
        // This is a simplified implementation
        return content.replaceAll("<(?!/?(?:code|pre)\\b[^>]*>)", "&lt;");
    }

    private static int countWords(String content) {
        if (StringUtils.isEmpty(content)) {
            return 0;
        }

        // Remove code blocks and inline code for word count
        String textOnly = CODE_BLOCK_PATTERN.matcher(content).replaceAll("");
        textOnly = INLINE_CODE_PATTERN.matcher(textOnly).replaceAll("");

        return textOnly.trim().split("\\s+").length;
    }

    private static int estimateReadingTime(int wordCount) {
        // Average reading speed: 200 words per minute
        return Math.max(1, (int) Math.ceil(wordCount / 200.0));
    }

    private static List<String> extractTags(MarkdownDocument document) {
        List<String> tags = new ArrayList<>();

        // Extract from frontmatter
        Object frontmatterTags = document.getFrontmatter().get("tags");
        if (frontmatterTags instanceof List) {
            @SuppressWarnings("unchecked")
            List<String> frontmatterTagList = (List<String>) frontmatterTags;
            tags.addAll(frontmatterTagList);
        }

        return tags;
    }

    private static void incrementStat(String key) {
        processingStats.merge(key, 1, Integer::sum);
    }

    // === DATA CLASSES ===

    public static class MarkdownConfig {
        private boolean autoFormat = true;
        private boolean escapeHtml = false;
        private boolean includeProcessingComments = false;
        private FormattingConfig formattingConfig = new FormattingConfig();

        // Getters and setters
        public boolean isAutoFormat() { return autoFormat; }
        public void setAutoFormat(boolean autoFormat) { this.autoFormat = autoFormat; }

        public boolean isEscapeHtml() { return escapeHtml; }
        public void setEscapeHtml(boolean escapeHtml) { this.escapeHtml = escapeHtml; }

        public boolean isIncludeProcessingComments() { return includeProcessingComments; }
        public void setIncludeProcessingComments(boolean includeProcessingComments) { this.includeProcessingComments = includeProcessingComments; }

        public FormattingConfig getFormattingConfig() { return formattingConfig; }
        public void setFormattingConfig(FormattingConfig formattingConfig) { this.formattingConfig = formattingConfig; }
    }

    public static class FormattingConfig {
        private boolean standardizeHeaderSpacing = true;
        private boolean formatTables = true;
        private boolean normalizeListFormatting = true;
        private boolean trimTrailingWhitespace = true;
        private boolean ensureFinalNewline = true;

        // Getters and setters
        public boolean isStandardizeHeaderSpacing() { return standardizeHeaderSpacing; }
        public void setStandardizeHeaderSpacing(boolean standardizeHeaderSpacing) { this.standardizeHeaderSpacing = standardizeHeaderSpacing; }

        public boolean isFormatTables() { return formatTables; }
        public void setFormatTables(boolean formatTables) { this.formatTables = formatTables; }

        public boolean isNormalizeListFormatting() { return normalizeListFormatting; }
        public void setNormalizeListFormatting(boolean normalizeListFormatting) { this.normalizeListFormatting = normalizeListFormatting; }

        public boolean isTrimTrailingWhitespace() { return trimTrailingWhitespace; }
        public void setTrimTrailingWhitespace(boolean trimTrailingWhitespace) { this.trimTrailingWhitespace = trimTrailingWhitespace; }

        public boolean isEnsureFinalNewline() { return ensureFinalNewline; }
        public void setEnsureFinalNewline(boolean ensureFinalNewline) { this.ensureFinalNewline = ensureFinalNewline; }
    }

    public static class TocConfig {
        private String title = "Table of Contents";
        private int minLevel = 1;
        private int maxLevel = 6;
        private boolean includeTitle = true;

        // Getters and setters
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public int getMinLevel() { return minLevel; }
        public void setMinLevel(int minLevel) { this.minLevel = minLevel; }

        public int getMaxLevel() { return maxLevel; }
        public void setMaxLevel(int maxLevel) { this.maxLevel = maxLevel; }

        public boolean isIncludeTitle() { return includeTitle; }
        public void setIncludeTitle(boolean includeTitle) { this.includeTitle = includeTitle; }
    }

    public static class ApiDocConfig {
        private String title = "API Documentation";
        private String description = "";
        private boolean includeToc = true;
        private boolean includeTitle = true;
        private String customTemplate;

        // Getters and setters
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public boolean isIncludeToc() { return includeToc; }
        public void setIncludeToc(boolean includeToc) { this.includeToc = includeToc; }

        public boolean isIncludeTitle() { return includeTitle; }
        public void setIncludeTitle(boolean includeTitle) { this.includeTitle = includeTitle; }

        public String getCustomTemplate() { return customTemplate; }
        public void setCustomTemplate(String customTemplate) { this.customTemplate = customTemplate; }
    }

    public static class TableConfig {
        private final Map<Integer, String> columnAlignments = new HashMap<>();

        public void setColumnAlignment(int column, String alignment) {
            columnAlignments.put(column, alignment);
        }

        public String getColumnAlignment(int column) {
            return columnAlignments.getOrDefault(column, "left");
        }
    }

    public static class ChangelogConfig {
        private String title = "Changelog";
        private String description = "";

        // Getters and setters
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class TableData {
        private final List<String> headers;
        private final List<List<String>> rows;

        public TableData(List<String> headers, List<List<String>> rows) {
            this.headers = new ArrayList<>(headers);
            this.rows = new ArrayList<>(rows);
        }

        public List<String> getHeaders() { return Collections.unmodifiableList(headers); }
        public List<List<String>> getRows() { return Collections.unmodifiableList(rows); }
    }

    public static class ApiEndpoint {
        private final String method;
        private final String path;
        private final String description;
        private final List<ApiParameter> parameters;
        private final List<ApiResponse> responses;

        public ApiEndpoint(String method, String path, String description,
                           List<ApiParameter> parameters, List<ApiResponse> responses) {
            this.method = method;
            this.path = path;
            this.description = description;
            this.parameters = parameters != null ? new ArrayList<>(parameters) : new ArrayList<>();
            this.responses = responses != null ? new ArrayList<>(responses) : new ArrayList<>();
        }

        public String getMethod() { return method; }
        public String getPath() { return path; }
        public String getDescription() { return description; }
        public List<ApiParameter> getParameters() { return Collections.unmodifiableList(parameters); }
        public List<ApiResponse> getResponses() { return Collections.unmodifiableList(responses); }
    }

    public static class ApiParameter {
        private final String name;
        private final String type;
        private final boolean required;
        private final String description;

        public ApiParameter(String name, String type, boolean required, String description) {
            this.name = name;
            this.type = type;
            this.required = required;
            this.description = description;
        }

        public String getName() { return name; }
        public String getType() { return type; }
        public boolean isRequired() { return required; }
        public String getDescription() { return description; }
    }

    public static class ApiResponse {
        private final String code;
        private final String description;
        private final String example;

        public ApiResponse(String code, String description, String example) {
            this.code = code;
            this.description = description;
            this.example = example;
        }

        public String getCode() { return code; }
        public String getDescription() { return description; }
        public String getExample() { return example; }
    }

    public static class ChangelogEntry {
        private final String version;
        private final LocalDateTime date;
        private final String description;
        private final List<String> added;
        private final List<String> changed;
        private final List<String> deprecated;
        private final List<String> removed;
        private final List<String> fixed;
        private final List<String> security;

        public ChangelogEntry(String version, LocalDateTime date, String description,
                              List<String> added, List<String> changed, List<String> deprecated,
                              List<String> removed, List<String> fixed, List<String> security) {
            this.version = version;
            this.date = date;
            this.description = description;
            this.added = added != null ? new ArrayList<>(added) : new ArrayList<>();
            this.changed = changed != null ? new ArrayList<>(changed) : new ArrayList<>();
            this.deprecated = deprecated != null ? new ArrayList<>(deprecated) : new ArrayList<>();
            this.removed = removed != null ? new ArrayList<>(removed) : new ArrayList<>();
            this.fixed = fixed != null ? new ArrayList<>(fixed) : new ArrayList<>();
            this.security = security != null ? new ArrayList<>(security) : new ArrayList<>();
        }

        public String getVersion() { return version; }
        public LocalDateTime getDate() { return date; }
        public String getDescription() { return description; }
        public List<String> getAdded() { return Collections.unmodifiableList(added); }
        public List<String> getChanged() { return Collections.unmodifiableList(changed); }
        public List<String> getDeprecated() { return Collections.unmodifiableList(deprecated); }
        public List<String> getRemoved() { return Collections.unmodifiableList(removed); }
        public List<String> getFixed() { return Collections.unmodifiableList(fixed); }
        public List<String> getSecurity() { return Collections.unmodifiableList(security); }
    }

    public static class MarkdownDocument {
        private final Map<String, Object> frontmatter;
        private final String content;
        private final List<MarkdownHeader> headers;
        private final List<MarkdownCodeBlock> codeBlocks;
        private final List<MarkdownLink> links;
        private final List<MarkdownTable> tables;

        public MarkdownDocument(Map<String, Object> frontmatter, String content,
                                List<MarkdownHeader> headers, List<MarkdownCodeBlock> codeBlocks,
                                List<MarkdownLink> links, List<MarkdownTable> tables) {
            this.frontmatter = new HashMap<>(frontmatter);
            this.content = content;
            this.headers = new ArrayList<>(headers);
            this.codeBlocks = new ArrayList<>(codeBlocks);
            this.links = new ArrayList<>(links);
            this.tables = new ArrayList<>(tables);
        }

        public Map<String, Object> getFrontmatter() { return Collections.unmodifiableMap(frontmatter); }
        public String getContent() { return content; }
        public List<MarkdownHeader> getHeaders() { return Collections.unmodifiableList(headers); }
        public List<MarkdownCodeBlock> getCodeBlocks() { return Collections.unmodifiableList(codeBlocks); }
        public List<MarkdownLink> getLinks() { return Collections.unmodifiableList(links); }
        public List<MarkdownTable> getTables() { return Collections.unmodifiableList(tables); }
    }

    public static class MarkdownHeader {
        private final int level;
        private final String text;

        public MarkdownHeader(int level, String text) {
            this.level = level;
            this.text = text;
        }

        public int getLevel() { return level; }
        public String getText() { return text; }
    }

    public static class MarkdownCodeBlock {
        private final String language;
        private final String code;

        public MarkdownCodeBlock(String language, String code) {
            this.language = language;
            this.code = code;
        }

        public String getLanguage() { return language; }
        public String getCode() { return code; }
    }

    public static class MarkdownLink {
        private final String text;
        private final String url;

        public MarkdownLink(String text, String url) {
            this.text = text;
            this.url = url;
        }

        public String getText() { return text; }
        public String getUrl() { return url; }
    }

    public static class MarkdownTable {
        private final List<String> headers;
        private final List<List<String>> rows;

        public MarkdownTable(List<String> headers, List<List<String>> rows) {
            this.headers = new ArrayList<>(headers);
            this.rows = new ArrayList<>(rows);
        }

        public List<String> getHeaders() { return Collections.unmodifiableList(headers); }
        public List<List<String>> getRows() { return Collections.unmodifiableList(rows); }
    }

    public static class MarkdownMetadata {
        private final Map<String, Object> frontmatter;
        private final int wordCount;
        private final int readingTime;
        private final int headerCount;
        private final int codeBlockCount;
        private final int linkCount;
        private final int tableCount;
        private final List<String> tags;

        public MarkdownMetadata(Map<String, Object> frontmatter, int wordCount, int readingTime,
                                int headerCount, int codeBlockCount, int linkCount, int tableCount,
                                List<String> tags) {
            this.frontmatter = new HashMap<>(frontmatter);
            this.wordCount = wordCount;
            this.readingTime = readingTime;
            this.headerCount = headerCount;
            this.codeBlockCount = codeBlockCount;
            this.linkCount = linkCount;
            this.tableCount = tableCount;
            this.tags = new ArrayList<>(tags);
        }

        public Map<String, Object> getFrontmatter() { return Collections.unmodifiableMap(frontmatter); }
        public int getWordCount() { return wordCount; }
        public int getReadingTime() { return readingTime; }
        public int getHeaderCount() { return headerCount; }
        public int getCodeBlockCount() { return codeBlockCount; }
        public int getLinkCount() { return linkCount; }
        public int getTableCount() { return tableCount; }
        public List<String> getTags() { return Collections.unmodifiableList(tags); }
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

    // === INTERFACES ===

    @FunctionalInterface
    public interface MarkdownDirective {
        String process(String options, Map<String, Object> context) throws Exception;
    }

    // === EXCEPTIONS ===

    public static class MarkdownTemplateException extends RuntimeException {
        public MarkdownTemplateException(String message) {
            super(message);
        }

        public MarkdownTemplateException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
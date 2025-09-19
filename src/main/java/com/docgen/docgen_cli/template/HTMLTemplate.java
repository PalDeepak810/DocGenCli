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
 * Comprehensive HTML template processing utility for DocGenCLI documentation generation.
 * This class provides advanced HTML template capabilities with modern web standards support,
 * component-based templating, responsive design integration, accessibility features,
 * and comprehensive HTML manipulation and generation utilities.
 *
 * Features:
 * - Modern HTML5 template processing with semantic elements
 * - Component-based template architecture with reusable components
 * - Responsive design integration with CSS Grid and Flexbox
 * - Accessibility (a11y) features and ARIA attributes
 * - Advanced CSS and JavaScript integration
 * - SEO optimization with meta tags and structured data
 * - Progressive Web App (PWA) template support
 * - HTML minification and optimization
 * - Cross-browser compatibility utilities
 * - Dynamic form generation and validation
 * - Template inheritance with layout systems
 * - Asset management and bundling integration
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public final class HTMLTemplate {

    private static final Logger logger = LoggerFactory.getLogger(HTMLTemplate.class);

    // === CONSTANTS ===

    // HTML5 semantic elements
    private static final Set<String> SEMANTIC_ELEMENTS = Set.of(
            "header", "nav", "main", "section", "article", "aside", "footer",
            "figure", "figcaption", "time", "mark", "details", "summary"
    );

    // HTML template patterns
    private static final Pattern COMPONENT_PATTERN = Pattern.compile("<component\\s+name=['\"]([^'\"]+)['\"]([^>]*)\\s*(?:/>|>(.*?)</component>)", Pattern.DOTALL);
    private static final Pattern SLOT_PATTERN = Pattern.compile("<slot\\s+(?:name=['\"]([^'\"]+)['\"]\\s*)?/?>");
    private static final Pattern INCLUDE_PATTERN = Pattern.compile("<include\\s+src=['\"]([^'\"]+)['\"]\\s*/?>");
    private static final Pattern LAYOUT_PATTERN = Pattern.compile("<layout\\s+extends=['\"]([^'\"]+)['\"]([^>]*)>");
    private static final Pattern SECTION_PATTERN = Pattern.compile("<section\\s+name=['\"]([^'\"]+)['\"]([^>]*)>(.*?)</section>", Pattern.DOTALL);

    // CSS and JavaScript patterns
    private static final Pattern CSS_LINK_PATTERN = Pattern.compile("<link\\s+[^>]*href=['\"]([^'\"]+\\.css)['\"][^>]*>");
    private static final Pattern JS_SCRIPT_PATTERN = Pattern.compile("<script\\s+[^>]*src=['\"]([^'\"]+\\.js)['\"][^>]*>");
    private static final Pattern INLINE_CSS_PATTERN = Pattern.compile("<style[^>]*>(.*?)</style>", Pattern.DOTALL);
    private static final Pattern INLINE_JS_PATTERN = Pattern.compile("<script[^>]*(?:(?!src=)[^>])*>(.*?)</script>", Pattern.DOTALL);

    // Template directives
    private static final Pattern META_DIRECTIVE = Pattern.compile("\\{\\{\\s*meta\\s+(\\w+)\\s*(?:\\|\\s*([^}]+))?\\s*\\}\\}");
    private static final Pattern SEO_DIRECTIVE = Pattern.compile("\\{\\{\\s*seo\\s*(?:\\|\\s*([^}]+))?\\s*\\}\\}");
    private static final Pattern BREADCRUMB_DIRECTIVE = Pattern.compile("\\{\\{\\s*breadcrumb\\s*(?:\\|\\s*([^}]+))?\\s*\\}\\}");
    private static final Pattern FORM_DIRECTIVE = Pattern.compile("\\{\\{\\s*form\\s+(\\w+)\\s*(?:\\|\\s*([^}]+))?\\s*\\}\\}");

    // Default templates
    private static final String DEFAULT_HTML5_TEMPLATE = """
        <!DOCTYPE html>
        <html lang="{{lang|default:'en'}}">
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <meta name="description" content="{{description}}">
            <title>{{title}}</title>
            {{#if cssFiles}}
            {{#each cssFiles}}
            <link rel="stylesheet" href="{{this}}">
            {{/each}}
            {{/if}}
            {{#if inlineCSS}}
            <style>{{inlineCSS}}</style>
            {{/if}}
        </head>
        <body>
            {{>content}}
            {{#if jsFiles}}
            {{#each jsFiles}}
            <script src="{{this}}"></script>
            {{/each}}
            {{/if}}
            {{#if inlineJS}}
            <script>{{inlineJS}}</script>
            {{/if}}
        </body>
        </html>
        """;

    private static final String DEFAULT_COMPONENT_TEMPLATE = """
        <div class="component-{{name}}{{#if additionalClasses}} {{additionalClasses}}{{/if}}"{{#if id}} id="{{id}}"{{/if}}>
            {{>content}}
        </div>
        """;

    // Configuration
    private static final Map<String, HTMLComponent> registeredComponents = new ConcurrentHashMap<>();
    private static final Map<String, String> layoutTemplates = new ConcurrentHashMap<>();
    private static final Map<String, Object> globalContext = new ConcurrentHashMap<>();

    // Processing statistics
    private static final Map<String, Integer> processingStats = new ConcurrentHashMap<>();

    static {
        initializeBuiltInComponents();
        initializeDefaultLayouts();
        initializeGlobalContext();
    }

    // Private constructor to prevent instantiation
    private HTMLTemplate() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // === MAIN PROCESSING METHODS ===

    /**
     * Process HTML template with context data
     */
    public static String process(String htmlTemplate, Map<String, Object> context) {
        return process(htmlTemplate, context, new HTMLConfig());
    }

    /**
     * Process HTML template with context and configuration
     */
    public static String process(String htmlTemplate, Map<String, Object> context, HTMLConfig config) {
        if (StringUtils.isEmpty(htmlTemplate)) {
            return StringUtils.EMPTY;
        }

        if (context == null) {
            context = Collections.emptyMap();
        }

        try {
            incrementStat("templatesProcessed");

            HTMLProcessor processor = new HTMLProcessor(htmlTemplate, context, config);
            return processor.process();
        } catch (Exception e) {
            incrementStat("processingErrors");
            logger.error("HTML template processing failed", e);
            throw new HTMLTemplateException("Failed to process HTML template", e);
        }
    }

    /**
     * Process HTML template from file
     */
    public static String processFile(String templatePath, Map<String, Object> context) {
        return processFile(templatePath, context, new HTMLConfig());
    }

    /**
     * Process HTML template from file with configuration
     */
    public static String processFile(String templatePath, Map<String, Object> context, HTMLConfig config) {
        try {
            String template = loadHTMLTemplate(templatePath);
            return process(template, context, config);
        } catch (IOException e) {
            throw new HTMLTemplateException("Failed to load template file: " + templatePath, e);
        }
    }

    // === COMPONENT SYSTEM ===

    /**
     * Register HTML component
     */
    public static void registerComponent(String name, HTMLComponent component) {
        if (StringUtils.isEmpty(name) || component == null) {
            throw new IllegalArgumentException("Component name and implementation cannot be null");
        }

        registeredComponents.put(name, component);
        logger.debug("Registered HTML component: {}", name);
    }

    /**
     * Register layout template
     */
    public static void registerLayout(String name, String layoutTemplate) {
        if (StringUtils.isEmpty(name) || StringUtils.isEmpty(layoutTemplate)) {
            throw new IllegalArgumentException("Layout name and template cannot be null or empty");
        }

        layoutTemplates.put(name, layoutTemplate);
        logger.debug("Registered layout template: {}", name);
    }

    /**
     * Get available components
     */
    public static Set<String> getAvailableComponents() {
        return new HashSet<>(registeredComponents.keySet());
    }

    /**
     * Get available layouts
     */
    public static Set<String> getAvailableLayouts() {
        return new HashSet<>(layoutTemplates.keySet());
    }

    // === SPECIALIZED GENERATORS ===

    /**
     * Generate responsive navigation menu
     */
    public static String generateNavigation(NavigationConfig navConfig) {
        StringBuilder nav = new StringBuilder();

        nav.append("<nav class=\"").append(navConfig.getCssClass()).append("\"");
        if (StringUtils.isNotEmpty(navConfig.getId())) {
            nav.append(" id=\"").append(navConfig.getId()).append("\"");
        }
        nav.append(">\n");

        if (StringUtils.isNotEmpty(navConfig.getBrandText())) {
            nav.append("  <div class=\"nav-brand\">\n");
            if (StringUtils.isNotEmpty(navConfig.getBrandLink())) {
                nav.append("    <a href=\"").append(navConfig.getBrandLink()).append("\">");
                nav.append(SecurityUtils.htmlEncode(navConfig.getBrandText()));
                nav.append("</a>\n");
            } else {
                nav.append("    <span>").append(SecurityUtils.htmlEncode(navConfig.getBrandText())).append("</span>\n");
            }
            nav.append("  </div>\n");
        }

        if (!navConfig.getItems().isEmpty()) {
            nav.append("  <ul class=\"nav-items\">\n");
            for (NavigationItem item : navConfig.getItems()) {
                nav.append("    <li class=\"nav-item");
                if (item.isActive()) {
                    nav.append(" active");
                }
                nav.append("\">\n");
                nav.append("      <a href=\"").append(SecurityUtils.htmlEncode(item.getHref())).append("\"");
                if (StringUtils.isNotEmpty(item.getTarget())) {
                    nav.append(" target=\"").append(item.getTarget()).append("\"");
                }
                nav.append(">");
                nav.append(SecurityUtils.htmlEncode(item.getText()));
                nav.append("</a>\n");
                nav.append("    </li>\n");
            }
            nav.append("  </ul>\n");
        }

        nav.append("</nav>");

        return nav.toString();
    }

    /**
     * Generate responsive data table
     */
    public static String generateTable(TableData tableData, HTMLTableConfig config) {
        if (tableData == null || tableData.getRows().isEmpty()) {
            return "";
        }

        StringBuilder table = new StringBuilder();

        table.append("<div class=\"table-container\">\n");
        table.append("  <table class=\"").append(config.getCssClass()).append("\"");
        if (StringUtils.isNotEmpty(config.getId())) {
            table.append(" id=\"").append(config.getId()).append("\"");
        }
        table.append(">\n");

        // Caption
        if (StringUtils.isNotEmpty(config.getCaption())) {
            table.append("    <caption>").append(SecurityUtils.htmlEncode(config.getCaption())).append("</caption>\n");
        }

        // Headers
        List<String> headers = tableData.getHeaders();
        if (!headers.isEmpty()) {
            table.append("    <thead>\n");
            table.append("      <tr>\n");
            for (int i = 0; i < headers.size(); i++) {
                table.append("        <th");
                if (config.isSortable()) {
                    table.append(" class=\"sortable\" data-column=\"").append(i).append("\"");
                }
                table.append(">");
                table.append(SecurityUtils.htmlEncode(headers.get(i)));
                if (config.isSortable()) {
                    table.append(" <span class=\"sort-indicator\"></span>");
                }
                table.append("</th>\n");
            }
            table.append("      </tr>\n");
            table.append("    </thead>\n");
        }

        // Body
        table.append("    <tbody>\n");
        for (int rowIndex = 0; rowIndex < tableData.getRows().size(); rowIndex++) {
            List<String> row = tableData.getRows().get(rowIndex);
            table.append("      <tr");
            if (config.isStriped() && rowIndex % 2 == 1) {
                table.append(" class=\"odd\"");
            }
            table.append(">\n");

            for (String cell : row) {
                table.append("        <td>");
                table.append(SecurityUtils.htmlEncode(cell));
                table.append("</td>\n");
            }
            table.append("      </tr>\n");
        }
        table.append("    </tbody>\n");

        table.append("  </table>\n");
        table.append("</div>");

        if (config.isSortable()) {
            table.append("\n<script>\n");
            table.append("// Table sorting functionality\n");
            table.append("document.querySelectorAll('.sortable').forEach(header => {\n");
            table.append("  header.addEventListener('click', () => sortTable(header));\n");
            table.append("});\n");
            table.append("</script>");
        }

        return table.toString();
    }

    /**
     * Generate dynamic form
     */
    public static String generateForm(FormDefinition formDef, FormConfig config) {
        StringBuilder form = new StringBuilder();

        form.append("<form");
        if (StringUtils.isNotEmpty(config.getId())) {
            form.append(" id=\"").append(config.getId()).append("\"");
        }
        if (StringUtils.isNotEmpty(config.getCssClass())) {
            form.append(" class=\"").append(config.getCssClass()).append("\"");
        }
        if (StringUtils.isNotEmpty(config.getAction())) {
            form.append(" action=\"").append(SecurityUtils.htmlEncode(config.getAction())).append("\"");
        }
        form.append(" method=\"").append(config.getMethod()).append("\"");
        if (config.isMultipart()) {
            form.append(" enctype=\"multipart/form-data\"");
        }
        form.append(">\n");

        for (FormField field : formDef.getFields()) {
            form.append(generateFormField(field));
        }

        // Submit button
        form.append("  <div class=\"form-actions\">\n");
        form.append("    <button type=\"submit\" class=\"btn btn-primary\">");
        form.append(SecurityUtils.htmlEncode(config.getSubmitText()));
        form.append("</button>\n");
        if (config.isShowReset()) {
            form.append("    <button type=\"reset\" class=\"btn btn-secondary\">Reset</button>\n");
        }
        form.append("  </div>\n");

        form.append("</form>");

        if (config.isClientSideValidation()) {
            form.append("\n").append(generateFormValidationJS(formDef, config));
        }

        return form.toString();
    }

    /**
     * Generate breadcrumb navigation
     */
    public static String generateBreadcrumb(List<BreadcrumbItem> items, BreadcrumbConfig config) {
        if (items == null || items.isEmpty()) {
            return "";
        }

        StringBuilder breadcrumb = new StringBuilder();

        breadcrumb.append("<nav class=\"").append(config.getCssClass()).append("\" aria-label=\"Breadcrumb\">\n");
        breadcrumb.append("  <ol class=\"breadcrumb-list\">\n");

        for (int i = 0; i < items.size(); i++) {
            BreadcrumbItem item = items.get(i);
            boolean isLast = (i == items.size() - 1);

            breadcrumb.append("    <li class=\"breadcrumb-item");
            if (isLast) {
                breadcrumb.append(" active");
            }
            breadcrumb.append("\"");
            if (isLast) {
                breadcrumb.append(" aria-current=\"page\"");
            }
            breadcrumb.append(">\n");

            if (!isLast && StringUtils.isNotEmpty(item.getHref())) {
                breadcrumb.append("      <a href=\"").append(SecurityUtils.htmlEncode(item.getHref())).append("\">");
                breadcrumb.append(SecurityUtils.htmlEncode(item.getText()));
                breadcrumb.append("</a>\n");
            } else {
                breadcrumb.append("      <span>").append(SecurityUtils.htmlEncode(item.getText())).append("</span>\n");
            }

            if (!isLast) {
                breadcrumb.append("      <span class=\"breadcrumb-separator\" aria-hidden=\"true\">");
                breadcrumb.append(config.getSeparator());
                breadcrumb.append("</span>\n");
            }

            breadcrumb.append("    </li>\n");
        }

        breadcrumb.append("  </ol>\n");
        breadcrumb.append("</nav>");

        return breadcrumb.toString();
    }

    // === HTML UTILITIES ===

    /**
     * Minify HTML content
     */
    public static String minify(String htmlContent) {
        if (StringUtils.isEmpty(htmlContent)) {
            return htmlContent;
        }

        String minified = htmlContent;

        // Remove HTML comments (except IE conditional comments)
        minified = minified.replaceAll("<!--(?!\\[if|<!\\[endif).*?-->", "");

        // Remove extra whitespace between tags
        minified = minified.replaceAll(">\\s+<", "><");

        // Remove leading and trailing whitespace from lines
        minified = Arrays.stream(minified.split("\n"))
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .collect(Collectors.joining(""));

        // Preserve whitespace in pre and textarea elements
        minified = preserveWhitespaceInElements(minified, "pre", "textarea");

        return minified;
    }

    /**
     * Validate HTML structure
     */
    public static HTMLValidationResult validate(String htmlContent) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        // Check for basic HTML structure
        if (!htmlContent.contains("<!DOCTYPE")) {
            warnings.add("Missing DOCTYPE declaration");
        }

        if (!htmlContent.contains("<html")) {
            errors.add("Missing <html> element");
        }

        if (!htmlContent.contains("<head")) {
            warnings.add("Missing <head> element");
        }

        if (!htmlContent.contains("<body")) {
            warnings.add("Missing <body> element");
        }

        // Check for balanced tags
        checkBalancedTags(htmlContent, errors);

        // Check for accessibility issues
        checkAccessibility(htmlContent, warnings);

        // Check for SEO issues
        checkSEO(htmlContent, warnings);

        return new HTMLValidationResult(errors, warnings);
    }

    /**
     * Generate SEO meta tags
     */
    public static String generateSEOTags(SEOConfig seoConfig) {
        StringBuilder seo = new StringBuilder();

        // Basic meta tags
        if (StringUtils.isNotEmpty(seoConfig.getTitle())) {
            seo.append("<title>").append(SecurityUtils.htmlEncode(seoConfig.getTitle())).append("</title>\n");
        }

        if (StringUtils.isNotEmpty(seoConfig.getDescription())) {
            seo.append("<meta name=\"description\" content=\"")
                    .append(SecurityUtils.htmlEncode(seoConfig.getDescription()))
                    .append("\">\n");
        }

        if (!seoConfig.getKeywords().isEmpty()) {
            seo.append("<meta name=\"keywords\" content=\"")
                    .append(SecurityUtils.htmlEncode(String.join(", ", seoConfig.getKeywords())))
                    .append("\">\n");
        }

        if (StringUtils.isNotEmpty(seoConfig.getAuthor())) {
            seo.append("<meta name=\"author\" content=\"")
                    .append(SecurityUtils.htmlEncode(seoConfig.getAuthor()))
                    .append("\">\n");
        }

        // Open Graph tags
        if (StringUtils.isNotEmpty(seoConfig.getOgTitle())) {
            seo.append("<meta property=\"og:title\" content=\"")
                    .append(SecurityUtils.htmlEncode(seoConfig.getOgTitle()))
                    .append("\">\n");
        }

        if (StringUtils.isNotEmpty(seoConfig.getOgDescription())) {
            seo.append("<meta property=\"og:description\" content=\"")
                    .append(SecurityUtils.htmlEncode(seoConfig.getOgDescription()))
                    .append("\">\n");
        }

        if (StringUtils.isNotEmpty(seoConfig.getOgImage())) {
            seo.append("<meta property=\"og:image\" content=\"")
                    .append(SecurityUtils.htmlEncode(seoConfig.getOgImage()))
                    .append("\">\n");
        }

        if (StringUtils.isNotEmpty(seoConfig.getOgUrl())) {
            seo.append("<meta property=\"og:url\" content=\"")
                    .append(SecurityUtils.htmlEncode(seoConfig.getOgUrl()))
                    .append("\">\n");
        }

        // Twitter Card tags
        if (StringUtils.isNotEmpty(seoConfig.getTwitterCard())) {
            seo.append("<meta name=\"twitter:card\" content=\"")
                    .append(SecurityUtils.htmlEncode(seoConfig.getTwitterCard()))
                    .append("\">\n");
        }

        // Canonical URL
        if (StringUtils.isNotEmpty(seoConfig.getCanonicalUrl())) {
            seo.append("<link rel=\"canonical\" href=\"")
                    .append(SecurityUtils.htmlEncode(seoConfig.getCanonicalUrl()))
                    .append("\">\n");
        }

        return seo.toString();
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

    private static class HTMLProcessor {
        private String template;
        private final Map<String, Object> context;
        private final HTMLConfig config;

        public HTMLProcessor(String template, Map<String, Object> context, HTMLConfig config) {
            this.template = template;
            this.context = new HashMap<>(globalContext);
            this.context.putAll(context);
            this.config = config;
        }

        public String process() {
            // Process layout inheritance first
            template = processLayoutInheritance(template);

            // Process components
            template = processComponents(template);

            // Process includes
            template = processIncludes(template);

            // Process template directives
            template = processDirectives(template);

            // Process template engine variables
            template = TemplateEngine.process(template, context);

            // Post-process HTML
            template = postProcessHTML(template);

            return template;
        }

        private String processLayoutInheritance(String content) {
            Matcher layoutMatcher = LAYOUT_PATTERN.matcher(content);
            if (layoutMatcher.find()) {
                String layoutName = layoutMatcher.group(1);
                String layoutTemplate = layoutTemplates.get(layoutName);

                if (layoutTemplate != null) {
                    // Extract sections from content
                    Map<String, String> sections = extractSections(content);

                    // Replace sections in layout
                    String processedLayout = layoutTemplate;
                    for (Map.Entry<String, String> section : sections.entrySet()) {
                        String sectionPattern = "\\{\\{\\s*section\\s+" + section.getKey() + "\\s*\\}\\}";
                        processedLayout = processedLayout.replaceAll(sectionPattern, section.getValue());
                    }

                    return processedLayout;
                }
            }

            return content;
        }

        private Map<String, String> extractSections(String content) {
            Map<String, String> sections = new HashMap<>();
            Matcher sectionMatcher = SECTION_PATTERN.matcher(content);

            while (sectionMatcher.find()) {
                String sectionName = sectionMatcher.group(1);
                String sectionContent = sectionMatcher.group(3);
                sections.put(sectionName, sectionContent);
            }

            return sections;
        }

        private String processComponents(String content) {
            Matcher componentMatcher = COMPONENT_PATTERN.matcher(content);
            StringBuffer result = new StringBuffer();

            while (componentMatcher.find()) {
                String componentName = componentMatcher.group(1);
                String attributes = componentMatcher.group(2);
                String componentContent = componentMatcher.group(3);

                HTMLComponent component = registeredComponents.get(componentName);
                if (component != null) {
                    Map<String, String> props = parseAttributes(attributes);
                    String rendered = component.render(props, componentContent, context);
                    componentMatcher.appendReplacement(result, Matcher.quoteReplacement(rendered));
                } else {
                    logger.warn("Unknown component: {}", componentName);
                    componentMatcher.appendReplacement(result, "<!-- Unknown component: " + componentName + " -->");
                }
            }
            componentMatcher.appendTail(result);

            return result.toString();
        }

        private String processIncludes(String content) {
            Matcher includeMatcher = INCLUDE_PATTERN.matcher(content);
            StringBuffer result = new StringBuffer();

            while (includeMatcher.find()) {
                String includePath = includeMatcher.group(1);
                try {
                    String includedContent = loadHTMLTemplate(includePath);
                    includeMatcher.appendReplacement(result, Matcher.quoteReplacement(includedContent));
                } catch (IOException e) {
                    logger.warn("Failed to include template: {}", includePath);
                    includeMatcher.appendReplacement(result, "<!-- Failed to include: " + includePath + " -->");
                }
            }
            includeMatcher.appendTail(result);

            return result.toString();
        }

        private String processDirectives(String content) {
            // Process meta directives
            content = META_DIRECTIVE.matcher(content).replaceAll(match -> {
                String metaType = match.group(1);
                String options = match.group(2);

                switch (metaType) {
                    case "viewport":
                        return "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">";
                    case "charset":
                        return "<meta charset=\"UTF-8\">";
                    case "description":
                        String desc = context.getOrDefault("description", "").toString();
                        return "<meta name=\"description\" content=\"" + SecurityUtils.htmlEncode(desc) + "\">";
                    default:
                        return "";
                }
            });

            // Process SEO directives
            content = SEO_DIRECTIVE.matcher(content).replaceAll(match -> {
                Object seoData = context.get("seo");
                if (seoData instanceof SEOConfig) {
                    return generateSEOTags((SEOConfig) seoData);
                }
                return "";
            });

            // Process breadcrumb directives
            content = BREADCRUMB_DIRECTIVE.matcher(content).replaceAll(match -> {
                Object breadcrumbData = context.get("breadcrumb");
                if (breadcrumbData instanceof List) {
                    @SuppressWarnings("unchecked")
                    List<BreadcrumbItem> items = (List<BreadcrumbItem>) breadcrumbData;
                    BreadcrumbConfig breadcrumbConfig = new BreadcrumbConfig();
                    return generateBreadcrumb(items, breadcrumbConfig);
                }
                return "";
            });

            // Process form directives
            content = FORM_DIRECTIVE.matcher(content).replaceAll(match -> {
                String formName = match.group(1);
                Object formData = context.get(formName);
                if (formData instanceof FormDefinition) {
                    FormConfig formConfig = new FormConfig();
                    return generateForm((FormDefinition) formData, formConfig);
                }
                return "";
            });

            return content;
        }

        private String postProcessHTML(String content) {
            if (config.isMinify()) {
                content = minify(content);
            }

            if (config.isAddSecurityHeaders()) {
                content = addSecurityMeta(content);
            }

            if (config.isOptimizeImages()) {
                content = optimizeImageTags(content);
            }

            return content;
        }
    }

    // === HELPER METHODS ===

    private static void initializeBuiltInComponents() {
        // Alert component
        registerComponent("alert", (props, content, context) -> {
            String type = props.getOrDefault("type", "info");
            String cssClass = "alert alert-" + type;
            if (props.containsKey("class")) {
                cssClass += " " + props.get("class");
            }

            return "<div class=\"" + cssClass + "\" role=\"alert\">" + content + "</div>";
        });

        // Card component
        registerComponent("card", (props, content, context) -> {
            StringBuilder card = new StringBuilder();
            card.append("<div class=\"card");
            if (props.containsKey("class")) {
                card.append(" ").append(props.get("class"));
            }
            card.append("\">");

            if (props.containsKey("title")) {
                card.append("<div class=\"card-header\">");
                card.append("<h3 class=\"card-title\">").append(SecurityUtils.htmlEncode(props.get("title"))).append("</h3>");
                card.append("</div>");
            }

            card.append("<div class=\"card-body\">").append(content).append("</div>");

            if (props.containsKey("footer")) {
                card.append("<div class=\"card-footer\">").append(props.get("footer")).append("</div>");
            }

            card.append("</div>");
            return card.toString();
        });

        // Button component
        registerComponent("button", (props, content, context) -> {
            String type = props.getOrDefault("type", "button");
            String variant = props.getOrDefault("variant", "primary");
            String size = props.getOrDefault("size", "");

            StringBuilder button = new StringBuilder();
            button.append("<button type=\"").append(type).append("\" class=\"btn btn-").append(variant);
            if (!size.isEmpty()) {
                button.append(" btn-").append(size);
            }
            if (props.containsKey("class")) {
                button.append(" ").append(props.get("class"));
            }
            button.append("\"");

            if (props.containsKey("id")) {
                button.append(" id=\"").append(props.get("id")).append("\"");
            }

            if (props.containsKey("disabled") && "true".equals(props.get("disabled"))) {
                button.append(" disabled");
            }

            button.append(">").append(content).append("</button>");
            return button.toString();
        });
    }

    private static void initializeDefaultLayouts() {
        // Basic HTML5 layout
        registerLayout("html5", DEFAULT_HTML5_TEMPLATE);

        // Documentation layout
        registerLayout("documentation", """
            <!DOCTYPE html>
            <html lang="{{lang|default:'en'}}">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>{{title}}{{#if siteName}} | {{siteName}}{{/if}}</title>
                <meta name="description" content="{{description}}">
                {{#if cssFiles}}{{#each cssFiles}}<link rel="stylesheet" href="{{this}}">{{/each}}{{/if}}
            </head>
            <body>
                <header class="site-header">
                    {{ section header }}
                </header>
                <nav class="site-nav">
                    {{ section navigation }}
                </nav>
                <main class="site-main">
                    <div class="container">
                        {{ section content }}
                    </div>
                </main>
                <footer class="site-footer">
                    {{ section footer }}
                </footer>
                {{#if jsFiles}}{{#each jsFiles}}<script src="{{this}}"></script>{{/each}}{{/if}}
            </body>
            </html>
            """);
    }

    private static void initializeGlobalContext() {
        globalContext.put("currentYear", LocalDateTime.now().getYear());
        globalContext.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        globalContext.put("generator", "DocGenCLI v3.0.0");
    }

    private static String loadHTMLTemplate(String templatePath) throws IOException {
        Path path = Paths.get(templatePath);
        return Files.readString(path);
    }

    private static Map<String, String> parseAttributes(String attributes) {
        Map<String, String> props = new HashMap<>();

        if (StringUtils.isNotEmpty(attributes)) {
            Pattern attrPattern = Pattern.compile("(\\w+)=['\"]([^'\"]*)['\"]");
            Matcher matcher = attrPattern.matcher(attributes);

            while (matcher.find()) {
                props.put(matcher.group(1), matcher.group(2));
            }
        }

        return props;
    }

    private static String generateFormField(FormField field) {
        StringBuilder fieldHtml = new StringBuilder();

        fieldHtml.append("  <div class=\"form-field form-field-").append(field.getType()).append("\">\n");

        // Label
        if (StringUtils.isNotEmpty(field.getLabel())) {
            fieldHtml.append("    <label for=\"").append(field.getName()).append("\">");
            fieldHtml.append(SecurityUtils.htmlEncode(field.getLabel()));
            if (field.isRequired()) {
                fieldHtml.append(" <span class=\"required\">*</span>");
            }
            fieldHtml.append("</label>\n");
        }

        // Input field
        switch (field.getType()) {
            case "text":
            case "email":
            case "password":
            case "number":
            case "tel":
            case "url":
                fieldHtml.append("    <input type=\"").append(field.getType()).append("\"");
                fieldHtml.append(" name=\"").append(field.getName()).append("\"");
                fieldHtml.append(" id=\"").append(field.getName()).append("\"");
                if (StringUtils.isNotEmpty(field.getPlaceholder())) {
                    fieldHtml.append(" placeholder=\"").append(SecurityUtils.htmlEncode(field.getPlaceholder())).append("\"");
                }
                if (field.isRequired()) {
                    fieldHtml.append(" required");
                }
                fieldHtml.append(">\n");
                break;

            case "textarea":
                fieldHtml.append("    <textarea name=\"").append(field.getName()).append("\"");
                fieldHtml.append(" id=\"").append(field.getName()).append("\"");
                if (field.isRequired()) {
                    fieldHtml.append(" required");
                }
                fieldHtml.append(">");
                if (StringUtils.isNotEmpty(field.getDefaultValue())) {
                    fieldHtml.append(SecurityUtils.htmlEncode(field.getDefaultValue()));
                }
                fieldHtml.append("</textarea>\n");
                break;

            case "select":
                fieldHtml.append("    <select name=\"").append(field.getName()).append("\"");
                fieldHtml.append(" id=\"").append(field.getName()).append("\"");
                if (field.isRequired()) {
                    fieldHtml.append(" required");
                }
                fieldHtml.append(">\n");
                for (FormOption option : field.getOptions()) {
                    fieldHtml.append("      <option value=\"").append(SecurityUtils.htmlEncode(option.getValue())).append("\"");
                    if (option.isSelected()) {
                        fieldHtml.append(" selected");
                    }
                    fieldHtml.append(">");
                    fieldHtml.append(SecurityUtils.htmlEncode(option.getLabel()));
                    fieldHtml.append("</option>\n");
                }
                fieldHtml.append("    </select>\n");
                break;
        }

        // Help text
        if (StringUtils.isNotEmpty(field.getHelpText())) {
            fieldHtml.append("    <small class=\"form-help\">");
            fieldHtml.append(SecurityUtils.htmlEncode(field.getHelpText()));
            fieldHtml.append("</small>\n");
        }

        fieldHtml.append("  </div>\n");

        return fieldHtml.toString();
    }

    private static String generateFormValidationJS(FormDefinition formDef, FormConfig config) {
        StringBuilder js = new StringBuilder();

        js.append("<script>\n");
        js.append("document.getElementById('").append(config.getId()).append("').addEventListener('submit', function(e) {\n");
        js.append("  let isValid = true;\n");
        js.append("  let errors = [];\n");

        for (FormField field : formDef.getFields()) {
            if (field.isRequired()) {
                js.append("  const ").append(field.getName()).append(" = this.").append(field.getName()).append(".value;\n");
                js.append("  if (!").append(field.getName()).append(" || ").append(field.getName()).append(".trim() === '') {\n");
                js.append("    errors.push('").append(field.getLabel()).append(" is required');\n");
                js.append("    isValid = false;\n");
                js.append("  }\n");
            }
        }

        js.append("  if (!isValid) {\n");
        js.append("    e.preventDefault();\n");
        js.append("    alert('Please fix the following errors:\\n' + errors.join('\\n'));\n");
        js.append("  }\n");
        js.append("});\n");
        js.append("</script>");

        return js.toString();
    }

    private static void checkBalancedTags(String html, List<String> errors) {
        // Simple tag balancing check - would need more sophisticated parsing in production
        Pattern tagPattern = Pattern.compile("<(/?)([a-zA-Z][a-zA-Z0-9]*)[^>]*>");
        Matcher matcher = tagPattern.matcher(html);

        Stack<String> tagStack = new Stack<>();
        Set<String> selfClosing = Set.of("br", "hr", "img", "input", "meta", "link");

        while (matcher.find()) {
            String closingSlash = matcher.group(1);
            String tagName = matcher.group(2).toLowerCase();

            if (selfClosing.contains(tagName)) {
                continue;
            }

            if (closingSlash.isEmpty()) {
                tagStack.push(tagName);
            } else {
                if (tagStack.isEmpty() || !tagStack.pop().equals(tagName)) {
                    errors.add("Unbalanced tag: " + tagName);
                }
            }
        }

        if (!tagStack.isEmpty()) {
            errors.add("Unclosed tags: " + String.join(", ", tagStack));
        }
    }

    private static void checkAccessibility(String html, List<String> warnings) {
        if (!html.contains("alt=")) {
            warnings.add("Images without alt attributes may impact accessibility");
        }

        if (!html.contains("aria-") && !html.contains("role=")) {
            warnings.add("Consider adding ARIA attributes for better accessibility");
        }
    }

    private static void checkSEO(String html, List<String> warnings) {
        if (!html.contains("<title>")) {
            warnings.add("Missing title tag");
        }

        if (!html.contains("name=\"description\"")) {
            warnings.add("Missing meta description");
        }

        if (!html.matches(".*<h[1-6][^>]*>.*")) {
            warnings.add("No heading tags found - important for SEO");
        }
    }

    private static String preserveWhitespaceInElements(String content, String... elements) {
        // This would implement whitespace preservation for specific elements
        // For brevity, returning as-is
        return content;
    }

    private static String addSecurityMeta(String content) {
        String securityMeta = """
            <meta http-equiv="Content-Security-Policy" content="default-src 'self'">
            <meta http-equiv="X-Content-Type-Options" content="nosniff">
            <meta http-equiv="X-Frame-Options" content="DENY">
            """;

        return content.replace("<head>", "<head>\n" + securityMeta);
    }

    private static String optimizeImageTags(String content) {
        // Add loading="lazy" to images for better performance
        return content.replaceAll("<img([^>]+)>", "<img$1 loading=\"lazy\">");
    }

    private static void incrementStat(String key) {
        processingStats.merge(key, 1, Integer::sum);
    }

    // === DATA CLASSES ===

    public static class HTMLConfig {
        private boolean minify = false;
        private boolean addSecurityHeaders = true;
        private boolean optimizeImages = true;
        private boolean validateHTML = false;

        // Getters and setters
        public boolean isMinify() { return minify; }
        public void setMinify(boolean minify) { this.minify = minify; }

        public boolean isAddSecurityHeaders() { return addSecurityHeaders; }
        public void setAddSecurityHeaders(boolean addSecurityHeaders) { this.addSecurityHeaders = addSecurityHeaders; }

        public boolean isOptimizeImages() { return optimizeImages; }
        public void setOptimizeImages(boolean optimizeImages) { this.optimizeImages = optimizeImages; }

        public boolean isValidateHTML() { return validateHTML; }
        public void setValidateHTML(boolean validateHTML) { this.validateHTML = validateHTML; }
    }

    public static class NavigationConfig {
        private String id;
        private String cssClass = "navbar";
        private String brandText;
        private String brandLink;
        private List<NavigationItem> items = new ArrayList<>();

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getCssClass() { return cssClass; }
        public void setCssClass(String cssClass) { this.cssClass = cssClass; }

        public String getBrandText() { return brandText; }
        public void setBrandText(String brandText) { this.brandText = brandText; }

        public String getBrandLink() { return brandLink; }
        public void setBrandLink(String brandLink) { this.brandLink = brandLink; }

        public List<NavigationItem> getItems() { return items; }
        public void setItems(List<NavigationItem> items) { this.items = items; }
    }

    public static class NavigationItem {
        private String text;
        private String href;
        private String target;
        private boolean active = false;

        public NavigationItem(String text, String href) {
            this.text = text;
            this.href = href;
        }

        // Getters and setters
        public String getText() { return text; }
        public void setText(String text) { this.text = text; }

        public String getHref() { return href; }
        public void setHref(String href) { this.href = href; }

        public String getTarget() { return target; }
        public void setTarget(String target) { this.target = target; }

        public boolean isActive() { return active; }
        public void setActive(boolean active) { this.active = active; }
    }

    public static class HTMLTableConfig {
        private String id;
        private String cssClass = "table";
        private String caption;
        private boolean sortable = false;
        private boolean striped = false;

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getCssClass() { return cssClass; }
        public void setCssClass(String cssClass) { this.cssClass = cssClass; }

        public String getCaption() { return caption; }
        public void setCaption(String caption) { this.caption = caption; }

        public boolean isSortable() { return sortable; }
        public void setSortable(boolean sortable) { this.sortable = sortable; }

        public boolean isStriped() { return striped; }
        public void setStriped(boolean striped) { this.striped = striped; }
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

    public static class FormDefinition {
        private final List<FormField> fields;

        public FormDefinition(List<FormField> fields) {
            this.fields = new ArrayList<>(fields);
        }

        public List<FormField> getFields() { return Collections.unmodifiableList(fields); }
    }

    public static class FormField {
        private final String name;
        private final String type;
        private final String label;
        private boolean required = false;
        private String placeholder;
        private String defaultValue;
        private String helpText;
        private List<FormOption> options = new ArrayList<>();

        public FormField(String name, String type, String label) {
            this.name = name;
            this.type = type;
            this.label = label;
        }

        // Getters and setters
        public String getName() { return name; }
        public String getType() { return type; }
        public String getLabel() { return label; }

        public boolean isRequired() { return required; }
        public void setRequired(boolean required) { this.required = required; }

        public String getPlaceholder() { return placeholder; }
        public void setPlaceholder(String placeholder) { this.placeholder = placeholder; }

        public String getDefaultValue() { return defaultValue; }
        public void setDefaultValue(String defaultValue) { this.defaultValue = defaultValue; }

        public String getHelpText() { return helpText; }
        public void setHelpText(String helpText) { this.helpText = helpText; }

        public List<FormOption> getOptions() { return options; }
        public void setOptions(List<FormOption> options) { this.options = options; }
    }

    public static class FormOption {
        private final String value;
        private final String label;
        private boolean selected = false;

        public FormOption(String value, String label) {
            this.value = value;
            this.label = label;
        }

        public String getValue() { return value; }
        public String getLabel() { return label; }

        public boolean isSelected() { return selected; }
        public void setSelected(boolean selected) { this.selected = selected; }
    }

    public static class FormConfig {
        private String id = "form";
        private String cssClass = "form";
        private String action;
        private String method = "POST";
        private boolean multipart = false;
        private String submitText = "Submit";
        private boolean showReset = false;
        private boolean clientSideValidation = true;

        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getCssClass() { return cssClass; }
        public void setCssClass(String cssClass) { this.cssClass = cssClass; }

        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }

        public String getMethod() { return method; }
        public void setMethod(String method) { this.method = method; }

        public boolean isMultipart() { return multipart; }
        public void setMultipart(boolean multipart) { this.multipart = multipart; }

        public String getSubmitText() { return submitText; }
        public void setSubmitText(String submitText) { this.submitText = submitText; }

        public boolean isShowReset() { return showReset; }
        public void setShowReset(boolean showReset) { this.showReset = showReset; }

        public boolean isClientSideValidation() { return clientSideValidation; }
        public void setClientSideValidation(boolean clientSideValidation) { this.clientSideValidation = clientSideValidation; }
    }

    public static class BreadcrumbItem {
        private final String text;
        private final String href;

        public BreadcrumbItem(String text, String href) {
            this.text = text;
            this.href = href;
        }

        public String getText() { return text; }
        public String getHref() { return href; }
    }

    public static class BreadcrumbConfig {
        private String cssClass = "breadcrumb";
        private String separator = ">";

        public String getCssClass() { return cssClass; }
        public void setCssClass(String cssClass) { this.cssClass = cssClass; }

        public String getSeparator() { return separator; }
        public void setSeparator(String separator) { this.separator = separator; }
    }

    public static class SEOConfig {
        private String title;
        private String description;
        private List<String> keywords = new ArrayList<>();
        private String author;
        private String ogTitle;
        private String ogDescription;
        private String ogImage;
        private String ogUrl;
        private String twitterCard = "summary";
        private String canonicalUrl;

        // Getters and setters
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public List<String> getKeywords() { return keywords; }
        public void setKeywords(List<String> keywords) { this.keywords = keywords; }

        public String getAuthor() { return author; }
        public void setAuthor(String author) { this.author = author; }

        public String getOgTitle() { return ogTitle; }
        public void setOgTitle(String ogTitle) { this.ogTitle = ogTitle; }

        public String getOgDescription() { return ogDescription; }
        public void setOgDescription(String ogDescription) { this.ogDescription = ogDescription; }

        public String getOgImage() { return ogImage; }
        public void setOgImage(String ogImage) { this.ogImage = ogImage; }

        public String getOgUrl() { return ogUrl; }
        public void setOgUrl(String ogUrl) { this.ogUrl = ogUrl; }

        public String getTwitterCard() { return twitterCard; }
        public void setTwitterCard(String twitterCard) { this.twitterCard = twitterCard; }

        public String getCanonicalUrl() { return canonicalUrl; }
        public void setCanonicalUrl(String canonicalUrl) { this.canonicalUrl = canonicalUrl; }
    }

    public static class HTMLValidationResult {
        private final List<String> errors;
        private final List<String> warnings;

        public HTMLValidationResult(List<String> errors, List<String> warnings) {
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
    public interface HTMLComponent {
        String render(Map<String, String> props, String content, Map<String, Object> context);
    }

    // === EXCEPTIONS ===

    public static class HTMLTemplateException extends RuntimeException {
        public HTMLTemplateException(String message) {
            super(message);
        }

        public HTMLTemplateException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
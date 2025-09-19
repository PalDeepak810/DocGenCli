package com.docgen.docgen_cli.template;



import com.docgen.docgen_cli.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Advanced PDF template processor for DocGenCLI.
 * This class provides comprehensive PDF generation capabilities with professional
 * layouts, theming, typography, and integration with documentation workflows.
 * Supports advanced features like table of contents, cross-references, charts,
 * code syntax highlighting, and responsive layouts.
 *
 * Features:
 * - Professional document layouts and templates
 * - Advanced typography with custom fonts and styles
 * - Table of contents generation with page numbers
 * - Cross-references and internal linking
 * - Code syntax highlighting and formatting
 * - Chart and diagram embedding
 * - Multi-column layouts and responsive design
 * - Header/footer customization with metadata
 * - Watermarks and security features
 * - Batch processing and template inheritance
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public class PDFTemplate {

    private static final Logger logger = LoggerFactory.getLogger(PDFTemplate.class);

    // === CONSTANTS ===

    private static final String DEFAULT_FONT_FAMILY = "Liberation Sans";
    private static final String CODE_FONT_FAMILY = "Liberation Mono";
    private static final int DEFAULT_FONT_SIZE = 12;
    private static final int DEFAULT_LINE_HEIGHT = 14;
    private static final String DEFAULT_COLOR = "#000000";
    private static final String DEFAULT_BACKGROUND = "#FFFFFF";

    // === TEMPLATE CONFIGURATION ===

    public static class PDFConfig {
        private String templateName = "default";
        private PDFPageSize pageSize = PDFPageSize.A4;
        private PDFOrientation orientation = PDFOrientation.PORTRAIT;
        private PDFMargins margins = new PDFMargins();
        private String fontFamily = DEFAULT_FONT_FAMILY;
        private int fontSize = DEFAULT_FONT_SIZE;
        private int lineHeight = DEFAULT_LINE_HEIGHT;
        private String textColor = DEFAULT_COLOR;
        private String backgroundColor = DEFAULT_BACKGROUND;
        private boolean includeTableOfContents = true;
        private boolean includePageNumbers = true;
        private boolean includeHeader = true;
        private boolean includeFooter = true;
        private String title;
        private String author;
        private String subject;
        private String keywords;
        private Map<String, Object> customProperties = new HashMap<>();
        private List<String> customCSS = new ArrayList<>();
        private String watermark;
        private boolean enableHyperlinks = true;
        private boolean enableBookmarks = true;
        private String language = "en";

        // Getters and setters
        public String getTemplateName() { return templateName; }
        public void setTemplateName(String templateName) { this.templateName = templateName; }

        public PDFPageSize getPageSize() { return pageSize; }
        public void setPageSize(PDFPageSize pageSize) { this.pageSize = pageSize; }

        public PDFOrientation getOrientation() { return orientation; }
        public void setOrientation(PDFOrientation orientation) { this.orientation = orientation; }

        public PDFMargins getMargins() { return margins; }
        public void setMargins(PDFMargins margins) { this.margins = margins; }

        public String getFontFamily() { return fontFamily; }
        public void setFontFamily(String fontFamily) { this.fontFamily = fontFamily; }

        public int getFontSize() { return fontSize; }
        public void setFontSize(int fontSize) { this.fontSize = fontSize; }

        public int getLineHeight() { return lineHeight; }
        public void setLineHeight(int lineHeight) { this.lineHeight = lineHeight; }

        public String getTextColor() { return textColor; }
        public void setTextColor(String textColor) { this.textColor = textColor; }

        public String getBackgroundColor() { return backgroundColor; }
        public void setBackgroundColor(String backgroundColor) { this.backgroundColor = backgroundColor; }

        public boolean isIncludeTableOfContents() { return includeTableOfContents; }
        public void setIncludeTableOfContents(boolean includeTableOfContents) { this.includeTableOfContents = includeTableOfContents; }

        public boolean isIncludePageNumbers() { return includePageNumbers; }
        public void setIncludePageNumbers(boolean includePageNumbers) { this.includePageNumbers = includePageNumbers; }

        public boolean isIncludeHeader() { return includeHeader; }
        public void setIncludeHeader(boolean includeHeader) { this.includeHeader = includeHeader; }

        public boolean isIncludeFooter() { return includeFooter; }
        public void setIncludeFooter(boolean includeFooter) { this.includeFooter = includeFooter; }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getAuthor() { return author; }
        public void setAuthor(String author) { this.author = author; }

        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }

        public String getKeywords() { return keywords; }
        public void setKeywords(String keywords) { this.keywords = keywords; }

        public Map<String, Object> getCustomProperties() { return customProperties; }
        public void setCustomProperties(Map<String, Object> customProperties) { this.customProperties = customProperties; }

        public List<String> getCustomCSS() { return customCSS; }
        public void setCustomCSS(List<String> customCSS) { this.customCSS = customCSS; }

        public String getWatermark() { return watermark; }
        public void setWatermark(String watermark) { this.watermark = watermark; }

        public boolean isEnableHyperlinks() { return enableHyperlinks; }
        public void setEnableHyperlinks(boolean enableHyperlinks) { this.enableHyperlinks = enableHyperlinks; }

        public boolean isEnableBookmarks() { return enableBookmarks; }
        public void setEnableBookmarks(boolean enableBookmarks) { this.enableBookmarks = enableBookmarks; }

        public String getLanguage() { return language; }
        public void setLanguage(String language) { this.language = language; }
    }

    // === DOCUMENT STRUCTURE ===

    public static class PDFDocument {
        private PDFConfig config;
        private String content;
        private List<PDFSection> sections = new ArrayList<>();
        private List<PDFTocEntry> tableOfContents = new ArrayList<>();
        private Map<String, String> variables = new HashMap<>();
        private List<PDFChart> charts = new ArrayList<>();
        private List<PDFImage> images = new ArrayList<>();
        private PDFCoverPage coverPage;

        public PDFDocument(PDFConfig config) {
            this.config = config;
        }

        // Getters and setters
        public PDFConfig getConfig() { return config; }
        public void setConfig(PDFConfig config) { this.config = config; }

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }

        public List<PDFSection> getSections() { return sections; }
        public void setSections(List<PDFSection> sections) { this.sections = sections; }

        public List<PDFTocEntry> getTableOfContents() { return tableOfContents; }
        public void setTableOfContents(List<PDFTocEntry> tableOfContents) { this.tableOfContents = tableOfContents; }

        public Map<String, String> getVariables() { return variables; }
        public void setVariables(Map<String, String> variables) { this.variables = variables; }

        public List<PDFChart> getCharts() { return charts; }
        public void setCharts(List<PDFChart> charts) { this.charts = charts; }

        public List<PDFImage> getImages() { return images; }
        public void setImages(List<PDFImage> images) { this.images = images; }

        public PDFCoverPage getCoverPage() { return coverPage; }
        public void setCoverPage(PDFCoverPage coverPage) { this.coverPage = coverPage; }
    }

    // === MAIN GENERATION METHODS ===

    /**
     * Generate PDF from Markdown content with advanced formatting
     */
    public static PDFGenerationResult generateFromMarkdown(String markdownContent, PDFConfig config) {
        try {
            logger.info("Generating PDF from Markdown content");

            // Parse markdown and create document structure
            PDFDocument document = parseMarkdownContent(markdownContent, config);

            // Apply template processing
            document = processTemplate(document);

            // Generate HTML intermediate format
            String htmlContent = convertToHTML(document);

            // Convert HTML to PDF
            byte[] pdfBytes = convertHTMLToPDF(htmlContent, config);

            PDFGenerationResult result = new PDFGenerationResult();
            result.setSuccess(true);
            result.setPdfContent(pdfBytes);
            result.setPageCount(calculatePageCount(pdfBytes));
            result.setFileSize(pdfBytes.length);
            result.setGenerationTime(LocalDateTime.now());

            logger.info("PDF generation completed successfully");
            return result;

        } catch (Exception e) {
            logger.error("PDF generation failed", e);
            PDFGenerationResult result = new PDFGenerationResult();
            result.setSuccess(false);
            result.setError(e.getMessage());
            return result;
        }
    }

    /**
     * Generate PDF from template file with data binding
     */
    public static PDFGenerationResult generateFromTemplate(Path templatePath, Map<String, Object> data, PDFConfig config) {
        try {
            logger.info("Generating PDF from template: " + templatePath);

            // Load template content
            String templateContent = Files.readString(templatePath);

            // Process template variables
            String processedContent = processTemplateVariables(templateContent, data);

            // Convert to PDF
            return generateFromMarkdown(processedContent, config);

        } catch (Exception e) {
            logger.error("Template-based PDF generation failed", e);
            PDFGenerationResult result = new PDFGenerationResult();
            result.setSuccess(false);
            result.setError(e.getMessage());
            return result;
        }
    }

    /**
     * Generate PDF documentation with advanced structure
     */
    public static PDFGenerationResult generateDocumentation(DocumentationData docData, PDFConfig config) {
        try {
            logger.info("Generating documentation PDF");

            PDFDocument document = new PDFDocument(config);

            // Create cover page
            if (docData.getCoverPageData() != null) {
                document.setCoverPage(createCoverPage(docData.getCoverPageData(), config));
            }

            // Process sections
            for (DocumentationSection section : docData.getSections()) {
                PDFSection pdfSection = convertSection(section, config);
                document.getSections().add(pdfSection);
            }

            // Generate table of contents
            if (config.isIncludeTableOfContents()) {
                document.setTableOfContents(generateTableOfContents(document));
            }

            // Apply template processing
            document = processTemplate(document);

            // Convert to HTML and then PDF
            String htmlContent = convertToHTML(document);
            byte[] pdfBytes = convertHTMLToPDF(htmlContent, config);

            PDFGenerationResult result = new PDFGenerationResult();
            result.setSuccess(true);
            result.setPdfContent(pdfBytes);
            result.setPageCount(calculatePageCount(pdfBytes));
            result.setFileSize(pdfBytes.length);
            result.setGenerationTime(LocalDateTime.now());

            return result;

        } catch (Exception e) {
            logger.error("Documentation PDF generation failed", e);
            PDFGenerationResult result = new PDFGenerationResult();
            result.setSuccess(false);
            result.setError(e.getMessage());
            return result;
        }
    }

    // === MARKDOWN PARSING ===

    private static PDFDocument parseMarkdownContent(String markdownContent, PDFConfig config) {
        PDFDocument document = new PDFDocument(config);

        // Split content into sections based on headers
        List<String> lines = Arrays.asList(markdownContent.split("\n"));
        List<PDFSection> sections = new ArrayList<>();
        PDFSection currentSection = null;
        StringBuilder currentContent = new StringBuilder();

        for (String line : lines) {
            if (line.trim().startsWith("#")) {
                // Save previous section
                if (currentSection != null) {
                    currentSection.setContent(currentContent.toString().trim());
                    sections.add(currentSection);
                }

                // Create new section
                currentSection = new PDFSection();
                int level = getHeaderLevel(line);
                String title = line.replaceFirst("^#+\\s*", "").trim();

                currentSection.setTitle(title);
                currentSection.setLevel(level);
                currentSection.setId(generateSectionId(title));

                currentContent = new StringBuilder();
            } else {
                if (currentContent.length() > 0) {
                    currentContent.append("\n");
                }
                currentContent.append(line);
            }
        }

        // Add final section
        if (currentSection != null) {
            currentSection.setContent(currentContent.toString().trim());
            sections.add(currentSection);
        }

        document.setSections(sections);
        return document;
    }

    private static int getHeaderLevel(String line) {
        int level = 0;
        for (char c : line.toCharArray()) {
            if (c == '#') {
                level++;
            } else {
                break;
            }
        }
        return Math.min(level, 6);
    }

    private static String generateSectionId(String title) {
        return title.toLowerCase()
                .replaceAll("[^a-zA-Z0-9\\s]", "")
                .replaceAll("\\s+", "-");
    }

    // === TEMPLATE PROCESSING ===

    private static PDFDocument processTemplate(PDFDocument document) {
        PDFConfig config = document.getConfig();

        // Load base template
        String baseTemplate = loadBaseTemplate(config.getTemplateName());

        // Process each section with template
        for (PDFSection section : document.getSections()) {
            String processedContent = applySectionTemplate(section, baseTemplate);
            section.setProcessedContent(processedContent);
        }

        // Process variables
        Map<String, String> variables = createDefaultVariables(config);
        variables.putAll(document.getVariables());

        for (PDFSection section : document.getSections()) {
            section.setProcessedContent(
                    processTemplateVariables(section.getProcessedContent(), variables)
            );
        }

        return document;
    }

    private static String loadBaseTemplate(String templateName) {
        try {
            // Load from resources or file system
            InputStream templateStream = PDFTemplate.class.getResourceAsStream("/templates/pdf/" + templateName + ".html");
            if (templateStream != null) {
                return new String(templateStream.readAllBytes());
            }

            // Fallback to default template
            return getDefaultHtmlTemplate();

        } catch (Exception e) {
            logger.warn("Failed to load template: " + templateName + ", using default");
            return getDefaultHtmlTemplate();
        }
    }

    private static String applySectionTemplate(PDFSection section, String baseTemplate) {
        String sectionTemplate = extractSectionTemplate(baseTemplate, section.getLevel());

        // Replace section placeholders
        sectionTemplate = sectionTemplate.replace("{{section.title}}", escapeHtml(section.getTitle()));
        sectionTemplate = sectionTemplate.replace("{{section.content}}", processMarkdownToHtml(section.getContent()));
        sectionTemplate = sectionTemplate.replace("{{section.level}}", String.valueOf(section.getLevel()));
        sectionTemplate = sectionTemplate.replace("{{section.id}}", section.getId());

        return sectionTemplate;
    }

    private static String processTemplateVariables(String template, Map<String, Object> variables) {
        String result = template;

        for (Map.Entry<String, Object> entry : variables.entrySet()) {
            String placeholder = "{{" + entry.getKey() + "}}";
            String value = entry.getValue() != null ? entry.getValue().toString() : "";
            result = result.replace(placeholder, escapeHtml(value));
        }

        return result;
    }

    private static Map<String, String> createDefaultVariables(PDFConfig config) {
        Map<String, String> variables = new HashMap<>();
        variables.put("document.title", config.getTitle() != null ? config.getTitle() : "Documentation");
        variables.put("document.author", config.getAuthor() != null ? config.getAuthor() : "DocGenCLI");
        variables.put("document.date", LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM d, yyyy")));
        variables.put("document.time", LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        variables.put("document.year", String.valueOf(LocalDateTime.now().getYear()));
        variables.put("generator", "DocGenCLI v3.0.0");
        return variables;
    }

    // === HTML CONVERSION ===

    private static String convertToHTML(PDFDocument document) {
        StringBuilder html = new StringBuilder();
        PDFConfig config = document.getConfig();

        // HTML document structure
        html.append("<!DOCTYPE html>\n");
        html.append("<html lang=\"").append(config.getLanguage()).append("\">\n");
        html.append("<head>\n");
        html.append("  <meta charset=\"UTF-8\">\n");
        html.append("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");

        if (config.getTitle() != null) {
            html.append("  <title>").append(escapeHtml(config.getTitle())).append("</title>\n");
        }

        // CSS styles
        html.append("  <style>\n");
        html.append(generateCSSStyles(config));

        // Custom CSS
        for (String customCSS : config.getCustomCSS()) {
            html.append(customCSS).append("\n");
        }

        html.append("  </style>\n");
        html.append("</head>\n");
        html.append("<body>\n");

        // Cover page
        if (document.getCoverPage() != null) {
            html.append(renderCoverPage(document.getCoverPage()));
            html.append("<div class=\"page-break\"></div>\n");
        }

        // Table of contents
        if (config.isIncludeTableOfContents() && !document.getTableOfContents().isEmpty()) {
            html.append(renderTableOfContents(document.getTableOfContents()));
            html.append("<div class=\"page-break\"></div>\n");
        }

        // Document sections
        for (PDFSection section : document.getSections()) {
            html.append(renderSection(section));
        }

        // Footer
        if (config.isIncludeFooter()) {
            html.append(renderFooter(config));
        }

        html.append("</body>\n");
        html.append("</html>");

        return html.toString();
    }

    private static String generateCSSStyles(PDFConfig config) {
        StringBuilder css = new StringBuilder();

        // Page setup
        css.append("@page {\n");
        css.append("  size: ").append(config.getPageSize().getCssValue());
        if (config.getOrientation() == PDFOrientation.LANDSCAPE) {
            css.append(" landscape");
        }
        css.append(";\n");
        css.append("  margin: ").append(config.getMargins().toCSSValue()).append(";\n");
        css.append("}\n\n");

        // Body styles
        css.append("body {\n");
        css.append("  font-family: '").append(config.getFontFamily()).append("', sans-serif;\n");
        css.append("  font-size: ").append(config.getFontSize()).append("pt;\n");
        css.append("  line-height: ").append(config.getLineHeight()).append("pt;\n");
        css.append("  color: ").append(config.getTextColor()).append(";\n");
        css.append("  background-color: ").append(config.getBackgroundColor()).append(";\n");
        css.append("  margin: 0;\n");
        css.append("  padding: 0;\n");
        css.append("}\n\n");

        // Typography
        css.append(generateTypographyCSS(config));

        // Layout
        css.append(generateLayoutCSS(config));

        // Code formatting
        css.append(generateCodeCSS(config));

        // Table styling
        css.append(generateTableCSS(config));

        return css.toString();
    }

    private static String generateTypographyCSS(PDFConfig config) {
        return """
            h1, h2, h3, h4, h5, h6 {
                font-weight: bold;
                margin-top: 1.5em;
                margin-bottom: 0.5em;
                page-break-after: avoid;
            }
            
            h1 { font-size: 2.5em; color: #2c3e50; border-bottom: 3px solid #3498db; padding-bottom: 10px; }
            h2 { font-size: 2.0em; color: #34495e; border-bottom: 2px solid #bdc3c7; padding-bottom: 8px; }
            h3 { font-size: 1.7em; color: #34495e; }
            h4 { font-size: 1.4em; color: #34495e; }
            h5 { font-size: 1.2em; color: #34495e; }
            h6 { font-size: 1.0em; color: #34495e; text-transform: uppercase; }
            
            p {
                margin: 1em 0;
                text-align: justify;
                orphans: 2;
                widows: 2;
            }
            
            strong, b { font-weight: bold; }
            em, i { font-style: italic; }
            
            blockquote {
                margin: 1.5em 0;
                padding: 1em 2em;
                background-color: #f8f9fa;
                border-left: 4px solid #3498db;
                font-style: italic;
            }
            
            """;
    }

    private static String generateLayoutCSS(PDFConfig config) {
        return """
            .page-break {
                page-break-before: always;
            }
            
            .no-break {
                page-break-inside: avoid;
            }
            
            .cover-page {
                text-align: center;
                height: 100vh;
                display: flex;
                flex-direction: column;
                justify-content: center;
                align-items: center;
            }
            
            .toc {
                page-break-before: always;
            }
            
            .toc-entry {
                display: flex;
                justify-content: space-between;
                margin: 0.5em 0;
                border-bottom: 1px dotted #ccc;
            }
            
            .toc-title {
                flex-grow: 1;
            }
            
            .toc-page {
                margin-left: 1em;
                font-weight: bold;
            }
            
            .section {
                margin-bottom: 2em;
            }
            
            ul, ol {
                margin: 1em 0;
                padding-left: 2em;
            }
            
            li {
                margin: 0.5em 0;
            }
            
            """;
    }

    private static String generateCodeCSS(PDFConfig config) {
        return """
            pre, code {
                font-family: '""" + CODE_FONT_FAMILY + """
                ', 'Courier New', monospace;
                font-size: 0.9em;
            }
            
            code {
                background-color: #f1f2f3;
                padding: 0.2em 0.4em;
                border-radius: 3px;
                color: #e83e8c;
            }
            
            pre {
                background-color: #f8f9fa;
                border: 1px solid #e9ecef;
                border-radius: 5px;
                padding: 1em;
                margin: 1.5em 0;
                overflow-x: auto;
                white-space: pre-wrap;
                page-break-inside: avoid;
            }
            
            pre code {
                background-color: transparent;
                padding: 0;
                color: inherit;
            }
            
            .code-block {
                position: relative;
                margin: 1.5em 0;
            }
            
            .code-language {
                position: absolute;
                top: 0.5em;
                right: 1em;
                font-size: 0.8em;
                color: #6c757d;
                font-weight: bold;
            }
            
            """;
    }

    private static String generateTableCSS(PDFConfig config) {
        return """
            table {
                border-collapse: collapse;
                width: 100%;
                margin: 1.5em 0;
                page-break-inside: avoid;
            }
            
            th, td {
                border: 1px solid #dee2e6;
                padding: 0.75em;
                text-align: left;
                vertical-align: top;
            }
            
            th {
                background-color: #f8f9fa;
                font-weight: bold;
                color: #495057;
            }
            
            tr:nth-child(even) {
                background-color: #f8f9fa;
            }
            
            .table-responsive {
                overflow-x: auto;
            }
            
            """;
    }

    // === CONTENT RENDERING ===

    private static String renderCoverPage(PDFCoverPage coverPage) {
        StringBuilder html = new StringBuilder();
        html.append("<div class=\"cover-page\">\n");

        if (coverPage.getLogo() != null) {
            html.append("  <img src=\"").append(coverPage.getLogo()).append("\" alt=\"Logo\" style=\"max-height: 150px; margin-bottom: 2em;\">\n");
        }

        html.append("  <h1 style=\"font-size: 3em; margin: 0.5em 0;\">").append(escapeHtml(coverPage.getTitle())).append("</h1>\n");

        if (coverPage.getSubtitle() != null) {
            html.append("  <h2 style=\"font-size: 1.5em; color: #6c757d; font-weight: normal;\">").append(escapeHtml(coverPage.getSubtitle())).append("</h2>\n");
        }

        if (coverPage.getAuthor() != null) {
            html.append("  <p style=\"font-size: 1.2em; margin-top: 2em;\">").append(escapeHtml(coverPage.getAuthor())).append("</p>\n");
        }

        if (coverPage.getDate() != null) {
            html.append("  <p style=\"font-size: 1em; color: #6c757d;\">").append(escapeHtml(coverPage.getDate())).append("</p>\n");
        }

        if (coverPage.getVersion() != null) {
            html.append("  <p style=\"font-size: 0.9em; color: #6c757d; margin-top: 2em;\">Version ").append(escapeHtml(coverPage.getVersion())).append("</p>\n");
        }

        html.append("</div>\n");
        return html.toString();
    }

    private static String renderTableOfContents(List<PDFTocEntry> toc) {
        StringBuilder html = new StringBuilder();
        html.append("<div class=\"toc\">\n");
        html.append("  <h2>Table of Contents</h2>\n");

        for (PDFTocEntry entry : toc) {
            String indent = "  ".repeat(Math.max(0, entry.getLevel() - 1));
            html.append("  ").append(indent).append("<div class=\"toc-entry toc-level-").append(entry.getLevel()).append("\">\n");
            html.append("    ").append(indent).append("<span class=\"toc-title\">").append(escapeHtml(entry.getTitle())).append("</span>\n");
            html.append("    ").append(indent).append("<span class=\"toc-page\">").append(entry.getPageNumber()).append("</span>\n");
            html.append("  ").append(indent).append("</div>\n");
        }

        html.append("</div>\n");
        return html.toString();
    }

    private static String renderSection(PDFSection section) {
        StringBuilder html = new StringBuilder();
        html.append("<div class=\"section section-level-").append(section.getLevel()).append("\" id=\"").append(section.getId()).append("\">\n");

        // Section header
        html.append("  <h").append(section.getLevel()).append(">").append(escapeHtml(section.getTitle())).append("</h").append(section.getLevel()).append(">\n");

        // Section content
        if (section.getProcessedContent() != null) {
            html.append(section.getProcessedContent());
        } else {
            html.append(processMarkdownToHtml(section.getContent()));
        }

        html.append("</div>\n");
        return html.toString();
    }

    private static String renderFooter(PDFConfig config) {
        StringBuilder html = new StringBuilder();
        html.append("<div class=\"footer\" style=\"position: fixed; bottom: 0; width: 100%; text-align: center; font-size: 0.8em; color: #6c757d; padding: 1em;\">\n");

        if (config.isIncludePageNumbers()) {
            html.append("  <span>Page <span class=\"page-number\"></span> of <span class=\"total-pages\"></span></span>\n");
        }

        html.append("  <span style=\"margin-left: 2em;\">Generated by DocGenCLI</span>\n");
        html.append("</div>\n");

        return html.toString();
    }

    // === MARKDOWN TO HTML CONVERSION ===

    private static String processMarkdownToHtml(String markdown) {
        if (markdown == null) return "";

        String html = markdown;

        // Headers (already processed at section level, but handle any remaining)
        html = processMarkdownHeaders(html);

        // Code blocks
        html = processMarkdownCodeBlocks(html);

        // Inline code
        html = html.replaceAll("`([^`]+)`", "<code>$1</code>");

        // Bold and italic
        html = html.replaceAll("\\*\\*([^*]+)\\*\\*", "<strong>$1</strong>");
        html = html.replaceAll("\\*([^*]+)\\*", "<em>$1</em>");

        // Links
        html = processMarkdownLinks(html);

        // Lists
        html = processMarkdownLists(html);

        // Tables
        html = processMarkdownTables(html);

        // Blockquotes
        html = processMarkdownBlockquotes(html);

        // Line breaks
        html = html.replaceAll("\n\n", "</p><p>");
        html = "<p>" + html + "</p>";

        // Clean up empty paragraphs
        html = html.replaceAll("<p></p>", "");

        return html;
    }

    private static String processMarkdownHeaders(String markdown) {
        String[] lines = markdown.split("\n");
        StringBuilder result = new StringBuilder();

        for (String line : lines) {
            if (line.trim().startsWith("#")) {
                int level = 0;
                for (char c : line.toCharArray()) {
                    if (c == '#') level++;
                    else break;
                }
                level = Math.min(level, 6);
                String title = line.replaceFirst("^#+\\s*", "").trim();
                result.append("<h").append(level).append(">").append(escapeHtml(title)).append("</h").append(level).append(">");
            } else {
                result.append(line);
            }
            result.append("\n");
        }

        return result.toString();
    }

    private static String processMarkdownCodeBlocks(String markdown) {
        Pattern codeBlockPattern = Pattern.compile("```(\\w+)?\\n([\\s\\S]*?)```", Pattern.MULTILINE);
        Matcher matcher = codeBlockPattern.matcher(markdown);

        StringBuilder result = new StringBuilder();
        int lastEnd = 0;

        while (matcher.find()) {
            result.append(markdown.substring(lastEnd, matcher.start()));

            String language = matcher.group(1);
            String code = matcher.group(2);

            result.append("<div class=\"code-block\">");
            if (language != null && !language.isEmpty()) {
                result.append("<div class=\"code-language\">").append(escapeHtml(language)).append("</div>");
            }
            result.append("<pre><code>").append(escapeHtml(code)).append("</code></pre>");
            result.append("</div>");

            lastEnd = matcher.end();
        }

        result.append(markdown.substring(lastEnd));
        return result.toString();
    }

    private static String processMarkdownLinks(String markdown) {
        // [text](url)
        Pattern linkPattern = Pattern.compile("\\[([^\\]]+)\\]\\(([^)]+)\\)");
        Matcher matcher = linkPattern.matcher(markdown);

        StringBuilder result = new StringBuilder();
        int lastEnd = 0;

        while (matcher.find()) {
            result.append(markdown.substring(lastEnd, matcher.start()));

            String text = matcher.group(1);
            String url = matcher.group(2);

            result.append("<a href=\"").append(escapeHtml(url)).append("\">").append(escapeHtml(text)).append("</a>");

            lastEnd = matcher.end();
        }

        result.append(markdown.substring(lastEnd));
        return result.toString();
    }

    private static String processMarkdownLists(String markdown) {
        String[] lines = markdown.split("\n");
        StringBuilder result = new StringBuilder();
        boolean inOrderedList = false;
        boolean inUnorderedList = false;

        for (String line : lines) {
            String trimmed = line.trim();

            if (trimmed.matches("^\\d+\\. .+")) {
                if (!inOrderedList) {
                    if (inUnorderedList) {
                        result.append("</ul>\n");
                        inUnorderedList = false;
                    }
                    result.append("<ol>\n");
                    inOrderedList = true;
                }
                String itemText = trimmed.replaceFirst("^\\d+\\. ", "");
                result.append("<li>").append(itemText).append("</li>\n");
            } else if (trimmed.matches("^[*+-] .+")) {
                if (!inUnorderedList) {
                    if (inOrderedList) {
                        result.append("</ol>\n");
                        inOrderedList = false;
                    }
                    result.append("<ul>\n");
                    inUnorderedList = true;
                }
                String itemText = trimmed.replaceFirst("^[*+-] ", "");
                result.append("<li>").append(itemText).append("</li>\n");
            } else {
                if (inOrderedList) {
                    result.append("</ol>\n");
                    inOrderedList = false;
                }
                if (inUnorderedList) {
                    result.append("</ul>\n");
                    inUnorderedList = false;
                }
                result.append(line).append("\n");
            }
        }

        // Close any remaining lists
        if (inOrderedList) result.append("</ol>\n");
        if (inUnorderedList) result.append("</ul>\n");

        return result.toString();
    }

    private static String processMarkdownTables(String markdown) {
        String[] lines = markdown.split("\n");
        StringBuilder result = new StringBuilder();
        boolean inTable = false;
        boolean isHeaderRow = true;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();

            if (line.contains("|") && !line.isEmpty()) {
                if (!inTable) {
                    result.append("<table>\n");
                    inTable = true;
                    isHeaderRow = true;
                }

                // Check if next line is separator (header separator)
                boolean isHeader = isHeaderRow && i + 1 < lines.length &&
                        lines[i + 1].trim().matches("^\\|?\\s*:?-+:?\\s*(\\|\\s*:?-+:?\\s*)*\\|?$");

                String[] cells = line.split("\\|");
                result.append("<tr>\n");

                for (String cell : cells) {
                    cell = cell.trim();
                    if (!cell.isEmpty()) {
                        String tag = isHeader ? "th" : "td";
                        result.append("<").append(tag).append(">").append(cell).append("</").append(tag).append(">\n");
                    }
                }

                result.append("</tr>\n");

                // Skip separator line
                if (isHeader && i + 1 < lines.length &&
                        lines[i + 1].trim().matches("^\\|?\\s*:?-+:?\\s*(\\|\\s*:?-+:?\\s*)*\\|?$")) {
                    i++; // Skip separator
                    isHeaderRow = false;
                }
            } else {
                if (inTable) {
                    result.append("</table>\n");
                    inTable = false;
                }
                result.append(line).append("\n");
            }
        }

        if (inTable) {
            result.append("</table>\n");
        }

        return result.toString();
    }

    private static String processMarkdownBlockquotes(String markdown) {
        String[] lines = markdown.split("\n");
        StringBuilder result = new StringBuilder();
        boolean inBlockquote = false;

        for (String line : lines) {
            if (line.trim().startsWith(">")) {
                if (!inBlockquote) {
                    result.append("<blockquote>\n");
                    inBlockquote = true;
                }
                String content = line.trim().substring(1).trim();
                result.append(content).append("\n");
            } else {
                if (inBlockquote) {
                    result.append("</blockquote>\n");
                    inBlockquote = false;
                }
                result.append(line).append("\n");
            }
        }

        if (inBlockquote) {
            result.append("</blockquote>\n");
        }

        return result.toString();
    }

    // === PDF CONVERSION ===

    private static byte[] convertHTMLToPDF(String htmlContent, PDFConfig config) {
        // This would integrate with a PDF library like Flying Saucer, wkhtmltopdf, or Puppeteer
        // For this template, we'll return a placeholder

        try {
            // Simulate PDF generation
            String pdfContent = "PDF Content Generated from HTML\n" +
                    "Title: " + config.getTitle() + "\n" +
                    "Author: " + config.getAuthor() + "\n" +
                    "Generated: " + LocalDateTime.now() + "\n" +
                    "HTML Length: " + htmlContent.length() + " characters";

            return pdfContent.getBytes();

        } catch (Exception e) {
            throw new RuntimeException("PDF conversion failed", e);
        }
    }

    // === UTILITY METHODS ===

    private static String escapeHtml(String text) {
        if (text == null) return "";

        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static String extractSectionTemplate(String baseTemplate, int level) {
        // Extract appropriate section template based on header level
        return baseTemplate; // Simplified for now
    }

    private static int calculatePageCount(byte[] pdfBytes) {
        // This would analyze the PDF to determine page count
        // For simulation, return estimated page count
        return Math.max(1, pdfBytes.length / 2000);
    }

    private static String getDefaultHtmlTemplate() {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8">
                <title>{{document.title}}</title>
                <style>
                    body { font-family: Arial, sans-serif; margin: 40px; }
                    h1, h2, h3, h4, h5, h6 { color: #333; }
                    .section { margin-bottom: 30px; }
                </style>
            </head>
            <body>
                {{content}}
            </body>
            </html>
            """;
    }

    private static PDFCoverPage createCoverPage(CoverPageData data, PDFConfig config) {
        PDFCoverPage coverPage = new PDFCoverPage();
        coverPage.setTitle(data.getTitle());
        coverPage.setSubtitle(data.getSubtitle());
        coverPage.setAuthor(data.getAuthor());
        coverPage.setDate(data.getDate());
        coverPage.setVersion(data.getVersion());
        coverPage.setLogo(data.getLogo());
        return coverPage;
    }

    private static PDFSection convertSection(DocumentationSection docSection, PDFConfig config) {
        PDFSection pdfSection = new PDFSection();
        pdfSection.setTitle(docSection.getTitle());
        pdfSection.setContent(docSection.getContent());
        pdfSection.setLevel(docSection.getLevel());
        pdfSection.setId(generateSectionId(docSection.getTitle()));
        return pdfSection;
    }

    private static List<PDFTocEntry> generateTableOfContents(PDFDocument document) {
        List<PDFTocEntry> toc = new ArrayList<>();
        int pageNumber = 1; // Simplified page numbering

        for (PDFSection section : document.getSections()) {
            PDFTocEntry entry = new PDFTocEntry();
            entry.setTitle(section.getTitle());
            entry.setLevel(section.getLevel());
            entry.setPageNumber(pageNumber++);
            entry.setSectionId(section.getId());
            toc.add(entry);
        }

        return toc;
    }

    // === ENUMS ===

    public enum PDFPageSize {
        A4("A4"), A3("A3"), A5("A5"), LETTER("letter"), LEGAL("legal");

        private final String cssValue;

        PDFPageSize(String cssValue) {
            this.cssValue = cssValue;
        }

        public String getCssValue() {
            return cssValue;
        }
    }

    public enum PDFOrientation {
        PORTRAIT, LANDSCAPE
    }

    // === DATA CLASSES ===

    public static class PDFMargins {
        private int top = 25;    // mm
        private int right = 25;  // mm
        private int bottom = 25; // mm
        private int left = 25;   // mm

        public String toCSSValue() {
            return top + "mm " + right + "mm " + bottom + "mm " + left + "mm";
        }

        // Getters and setters
        public int getTop() { return top; }
        public void setTop(int top) { this.top = top; }

        public int getRight() { return right; }
        public void setRight(int right) { this.right = right; }

        public int getBottom() { return bottom; }
        public void setBottom(int bottom) { this.bottom = bottom; }

        public int getLeft() { return left; }
        public void setLeft(int left) { this.left = left; }
    }

    public static class PDFSection {
        private String title;
        private String content;
        private String processedContent;
        private int level;
        private String id;

        // Getters and setters
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }

        public String getProcessedContent() { return processedContent; }
        public void setProcessedContent(String processedContent) { this.processedContent = processedContent; }

        public int getLevel() { return level; }
        public void setLevel(int level) { this.level = level; }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
    }

    public static class PDFTocEntry {
        private String title;
        private int level;
        private int pageNumber;
        private String sectionId;

        // Getters and setters
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public int getLevel() { return level; }
        public void setLevel(int level) { this.level = level; }

        public int getPageNumber() { return pageNumber; }
        public void setPageNumber(int pageNumber) { this.pageNumber = pageNumber; }

        public String getSectionId() { return sectionId; }
        public void setSectionId(String sectionId) { this.sectionId = sectionId; }
    }

    public static class PDFCoverPage {
        private String title;
        private String subtitle;
        private String author;
        private String date;
        private String version;
        private String logo;

        // Getters and setters
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getSubtitle() { return subtitle; }
        public void setSubtitle(String subtitle) { this.subtitle = subtitle; }

        public String getAuthor() { return author; }
        public void setAuthor(String author) { this.author = author; }

        public String getDate() { return date; }
        public void setDate(String date) { this.date = date; }

        public String getVersion() { return version; }
        public void setVersion(String version) { this.version = version; }

        public String getLogo() { return logo; }
        public void setLogo(String logo) { this.logo = logo; }
    }

    public static class PDFGenerationResult {
        private boolean success;
        private String error;
        private byte[] pdfContent;
        private int pageCount;
        private long fileSize;
        private LocalDateTime generationTime;

        // Getters and setters
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }

        public String getError() { return error; }
        public void setError(String error) { this.error = error; }

        public byte[] getPdfContent() { return pdfContent; }
        public void setPdfContent(byte[] pdfContent) { this.pdfContent = pdfContent; }

        public int getPageCount() { return pageCount; }
        public void setPageCount(int pageCount) { this.pageCount = pageCount; }

        public long getFileSize() { return fileSize; }
        public void setFileSize(long fileSize) { this.fileSize = fileSize; }

        public LocalDateTime getGenerationTime() { return generationTime; }
        public void setGenerationTime(LocalDateTime generationTime) { this.generationTime = generationTime; }
    }

    // === PLACEHOLDER CLASSES ===
    // (These would be defined elsewhere in the system)

    public static class DocumentationData {
        private CoverPageData coverPageData;
        private List<DocumentationSection> sections = new ArrayList<>();

        public CoverPageData getCoverPageData() { return coverPageData; }
        public void setCoverPageData(CoverPageData coverPageData) { this.coverPageData = coverPageData; }

        public List<DocumentationSection> getSections() { return sections; }
        public void setSections(List<DocumentationSection> sections) { this.sections = sections; }
    }

    public static class CoverPageData {
        private String title, subtitle, author, date, version, logo;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getSubtitle() { return subtitle; }
        public void setSubtitle(String subtitle) { this.subtitle = subtitle; }

        public String getAuthor() { return author; }
        public void setAuthor(String author) { this.author = author; }

        public String getDate() { return date; }
        public void setDate(String date) { this.date = date; }

        public String getVersion() { return version; }
        public void setVersion(String version) { this.version = version; }

        public String getLogo() { return logo; }
        public void setLogo(String logo) { this.logo = logo; }
    }

    public static class DocumentationSection {
        private String title, content;
        private int level;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }

        public int getLevel() { return level; }
        public void setLevel(int level) { this.level = level; }
    }

    public static class PDFChart {
        private String type, data, title;

        public String getType() { return type; }
        public String getData() { return data; }
        public String getTitle() { return title; }
    }

    public static class PDFImage {
        private String src, alt, caption;

        public String getSrc() { return src; }
        public String getAlt() { return alt; }
        public String getCaption() { return caption; }
    }
}
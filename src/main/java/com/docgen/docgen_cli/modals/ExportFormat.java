package com.docgen.docgen_cli.modals;

import javax.swing.text.html.CSS;
import java.util.*;

/**
 * Export format enumeration for documentation generation.
 * Defines all supported output formats with their characteristics and capabilities.
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public enum ExportFormat {

    MARKDOWN("markdown", "Markdown", "md", "text/markdown",
            "GitHub-flavored Markdown format", true, true, true, false),

    HTML("html", "HTML", "html", "text/html",
            "Interactive HTML with navigation and search", true, true, true, true),

    PDF("pdf", "PDF", "pdf", "application/pdf",
            "Printable PDF document", false, false, true, true),

    OPENAPI("openapi", "OpenAPI", "json", "application/json",
            "OpenAPI 3.0 specification", true, false, false, false),

    JSON("json", "JSON", "json", "application/json",
            "Structured JSON data", true, false, false, false),

    ASCIIDOC("asciidoc", "AsciiDoc", "adoc", "text/asciidoc",
            "AsciiDoc markup format", true, true, true, false),

    CONFLUENCE("confluence", "Confluence", "txt", "text/plain",
            "Confluence wiki markup", true, true, false, false),

    WORD("word", "Microsoft Word", "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "Microsoft Word document", false, false, true, true),

    LATEX("latex", "LaTeX", "tex", "text/x-tex",
            "LaTeX document format", true, true, true, true);



    private final String name;
    private final String displayName;
    private final String fileExtension;
    private final String mimeType;
    private final String description;
    private final boolean supportsNavigation;
    private final boolean supportsInteractivity;
    private final boolean supportsDiagrams;
    private final boolean supportsThemes;

    ExportFormat(String name, String displayName, String fileExtension,
                 String mimeType, String description,
                 boolean supportsNavigation, boolean supportsInteractivity,
                 boolean supportsDiagrams, boolean supportsThemes) {
        this.name = name;
        this.displayName = displayName;
        this.fileExtension = fileExtension;
        this.mimeType = mimeType;
        this.description = description;
        this.supportsNavigation = supportsNavigation;
        this.supportsInteractivity = supportsInteractivity;
        this.supportsDiagrams = supportsDiagrams;
        this.supportsThemes = supportsThemes;
    }

    // === GETTERS ===

    public String getName() { return name; }
    public String getDisplayName() { return displayName; }
    public String getFileExtension() { return fileExtension; }
    public String getMimeType() { return mimeType; }
    public String getDescription() { return description; }
    public boolean supportsNavigation() { return supportsNavigation; }
    public boolean supportsInteractivity() { return supportsInteractivity; }
    public boolean supportsDiagrams() { return supportsDiagrams; }
    public boolean supportsThemes() { return supportsThemes; }

    // === CONVENIENCE METHODS ===

    /**
     * Get format by name (case-insensitive)
     */
    public static ExportFormat fromName(String name) {
        if (name == null) return null;

        for (ExportFormat format : values()) {
            if (format.name.equalsIgnoreCase(name) ||
                    format.displayName.equalsIgnoreCase(name)) {
                return format;
            }
        }

        throw new IllegalArgumentException("Unknown export format: " + name);
    }

    /**
     * Get format by file extension
     */
    public static Optional<ExportFormat> fromExtension(String extension) {
        if (extension == null) return Optional.empty();

        String cleanExt = extension.toLowerCase().replaceFirst("^\\.", "");

        for (ExportFormat format : values()) {
            if (format.fileExtension.equalsIgnoreCase(cleanExt)) {
                return Optional.of(format);
            }
        }

        return Optional.empty();
    }

    /**
     * Get all format names
     */
    public static String[] getNames() {
        return Arrays.stream(values())
                .map(ExportFormat::getName)
                .toArray(String[]::new);
    }

    /**
     * Get all display names
     */
    public static String[] getDisplayNames() {
        return Arrays.stream(values())
                .map(ExportFormat::getDisplayName)
                .toArray(String[]::new);
    }

    /**
     * Get formats that support specific capability
     */
    public static List<ExportFormat> getFormatsWithCapability(FormatCapability capability) {
        return Arrays.stream(values())
                .filter(format -> format.hasCapability(capability))
                .toList();
    }

    /**
     * Check if format has specific capability
     */
    public boolean hasCapability(FormatCapability capability) {
        return switch (capability) {
            case NAVIGATION -> supportsNavigation;
            case INTERACTIVITY -> supportsInteractivity;
            case DIAGRAMS -> supportsDiagrams;
            case THEMES -> supportsThemes;
            case TEXT_BASED -> isTextBased();
            case BINARY -> !isTextBased();
            case WEB_FRIENDLY -> isWebFriendly();
            case PRINT_FRIENDLY -> isPrintFriendly();
        };
    }

    /**
     * Check if format is text-based
     */
    public boolean isTextBased() {
        return this != PDF && this != WORD;
    }

    /**
     * Check if format is web-friendly
     */
    public boolean isWebFriendly() {
        return this == HTML || this == MARKDOWN || this == JSON || this == OPENAPI;
    }

    /**
     * Check if format is print-friendly
     */
    public boolean isPrintFriendly() {
        return this == PDF || this == WORD || this == LATEX;
    }

    /**
     * Check if format supports syntax highlighting
     */
    public boolean supportsSyntaxHighlighting() {
        return this == MARKDOWN || this == HTML || this == ASCIIDOC || this == LATEX;
    }

    /**
     * Check if format supports table of contents
     */
    public boolean supportsTableOfContents() {
        return this == MARKDOWN || this == HTML || this == PDF ||
                this == ASCIIDOC || this == WORD || this == LATEX;
    }

    /**
     * Check if format supports cross-references
     */
    public boolean supportsCrossReferences() {
        return this == HTML || this == PDF || this == ASCIIDOC ||
                this == WORD || this == LATEX;
    }

    /**
     * Check if format supports embedded images
     */
    public boolean supportsEmbeddedImages() {
        return this == MARKDOWN || this == HTML || this == PDF ||
                this == ASCIIDOC || this == WORD || this == LATEX;
    }

    /**
     * Check if format is API-specific
     */
    public boolean isApiSpecific() {
        return this == OPENAPI || this == JSON;
    }

    /**
     * Get recommended file name
     */
    public String getRecommendedFileName(String baseName) {
        return switch (this) {
            case MARKDOWN -> baseName + ".md";
            case HTML -> "index.html";
            case PDF -> baseName + ".pdf";
            case OPENAPI -> "openapi.json";
            case JSON -> baseName + ".json";
            case ASCIIDOC -> baseName + ".adoc";
            case CONFLUENCE -> baseName + "_confluence.txt";
            case WORD -> baseName + ".docx";
            case LATEX -> baseName + ".tex";
        };
    }

    /**
     * Get typical use cases
     */
    public List<String> getUseCases() {
        return switch (this) {
            case MARKDOWN -> List.of("README files", "GitHub documentation", "Wiki pages", "Blog posts");
            case HTML -> List.of("Interactive documentation", "Web publishing", "Searchable docs", "Team portals");
            case PDF -> List.of("Printable reports", "Professional documentation", "Presentations", "Archived docs");
            case OPENAPI -> List.of("REST API documentation", "API specifications", "Developer portals", "API testing");
            case JSON -> List.of("Data exchange", "API responses", "Configuration files", "Programmatic access");
            case ASCIIDOC -> List.of("Technical documentation", "Books", "Manuals", "Complex documents");
            case CONFLUENCE -> List.of("Atlassian Confluence", "Wiki pages", "Team collaboration", "Knowledge base");
            case WORD -> List.of("Corporate documentation", "Reports", "Proposals", "Office environments");
            case LATEX -> List.of("Academic papers", "Technical reports", "Books", "Scientific documentation");
        };
    }

    /**
     * Get format pros and cons
     */
    public FormatAssessment getAssessment() {
        return switch (this) {
            case MARKDOWN -> new FormatAssessment(
                    List.of("Universal compatibility", "Version control friendly", "Simple syntax", "GitHub integration"),
                    List.of("Limited formatting", "No native themes", "Basic interactivity")
            );
            case HTML -> new FormatAssessment(
                    List.of("Rich interactivity", "Search functionality", "Responsive design", "Theme support"),
                    List.of("Requires web server", "Multiple files", "Browser dependency")
            );
            case PDF -> new FormatAssessment(
                    List.of("Professional appearance", "Print-ready", "Consistent formatting", "Portable"),
                    List.of("Not web-friendly", "Large file sizes", "Not searchable", "Update difficulties")
            );
            case OPENAPI -> new FormatAssessment(
                    List.of("API standard", "Tool integration", "Interactive testing", "Code generation"),
                    List.of("API-specific only", "Limited to REST", "Complex for non-APIs")
            );
            case JSON -> new FormatAssessment(
                    List.of("Structured data", "Programmatic access", "Language agnostic", "Compact"),
                    List.of("Not human-readable", "No formatting", "Technical audience only")
            );
            case ASCIIDOC -> new FormatAssessment(
                    List.of("Rich markup", "Book publishing", "Advanced features", "Multiple outputs"),
                    List.of("Learning curve", "Tool dependency", "Less common")
            );
            case CONFLUENCE -> new FormatAssessment(
                    List.of("Team collaboration", "Wiki integration", "Version history", "Comments"),
                    List.of("Platform-specific", "Limited formatting", "Requires Confluence")
            );
            case WORD -> new FormatAssessment(
                    List.of("Corporate standard", "Rich formatting", "Collaboration features", "Template support"),
                    List.of("Proprietary format", "Version control issues", "Platform dependency")
            );
            case LATEX -> new FormatAssessment(
                    List.of("Professional typography", "Mathematical formulas", "Academic standard", "Precise control"),
                    List.of("Steep learning curve", "Compile process", "Technical complexity")
            );
        };
    }

    /**
     * Get estimated generation complexity (1-5 scale)
     */
    public int getGenerationComplexity() {
        return switch (this) {
            case MARKDOWN -> 1;  // Simple text output
            case JSON -> 1;      // Structured data
            case HTML -> 2;      // Templates + styling
            case ASCIIDOC -> 2;  // Similar to Markdown
            case CONFLUENCE -> 2; // Wiki markup
            case OPENAPI -> 3;   // API specification generation
            case PDF -> 4;       // Layout + styling + rendering
            case WORD -> 4;      // Document generation + formatting
            case LATEX -> 5;     // Complex typesetting
        };
    }

    /**
     * Get typical file size relative to content (1-5 scale)
     */
    public int getTypicalFileSize() {
        return switch (this) {
            case JSON -> 1;        // Compact structured data
            case MARKDOWN -> 1;    // Plain text
            case ASCIIDOC -> 1;    // Plain text
            case CONFLUENCE -> 1;  // Plain text
            case HTML -> 2;        // Text + markup + CSS
            case LATEX -> 2;       // Text + markup
            case OPENAPI -> 3;     // Detailed specification
            case PDF -> 4;         // Rendered content + fonts
            case WORD -> 4;        // Binary format with formatting
        };
    }

    // === NESTED CLASSES ===

    /**
     * Format capability enumeration
     */
    public enum FormatCapability {
        NAVIGATION("Navigation support"),
        INTERACTIVITY("Interactive features"),
        DIAGRAMS("Diagram embedding"),
        THEMES("Theme support"),
        TEXT_BASED("Text-based format"),
        BINARY("Binary format"),
        WEB_FRIENDLY("Web-friendly"),
        PRINT_FRIENDLY("Print-friendly");

        private final String description;

        FormatCapability(String description) {
            this.description = description;
        }

        public String getDescription() { return description; }
    }

    /**
     * Format assessment with pros and cons
     */
    public static class FormatAssessment {
        private final List<String> pros;
        private final List<String> cons;

        public FormatAssessment(List<String> pros, List<String> cons) {
            this.pros = List.copyOf(pros);
            this.cons = List.copyOf(cons);
        }

        public List<String> getPros() { return pros; }
        public List<String> getCons() { return cons; }

        public String getSummary() {
            return String.format("Pros: %s | Cons: %s",
                    String.join(", ", pros), String.join(", ", cons));
        }
    }

    // === UTILITY METHODS ===

    /**
     * Get formats suitable for specific use case
     */
    public static List<ExportFormat> getFormatsForUseCase(String useCase) {
        String lowerCase = useCase.toLowerCase();

        if (lowerCase.contains("api") || lowerCase.contains("rest")) {
            return List.of(OPENAPI, JSON, MARKDOWN, HTML);
        } else if (lowerCase.contains("web") || lowerCase.contains("online")) {
            return List.of(HTML, MARKDOWN, JSON);
        } else if (lowerCase.contains("print") || lowerCase.contains("report")) {
            return List.of(PDF, WORD, LATEX);
        } else if (lowerCase.contains("wiki") || lowerCase.contains("collaboration")) {
            return List.of(CONFLUENCE, MARKDOWN, HTML);
        } else if (lowerCase.contains("academic") || lowerCase.contains("paper")) {
            return List.of(LATEX, PDF, WORD);
        } else if (lowerCase.contains("github") || lowerCase.contains("readme")) {
            return List.of(MARKDOWN, ASCIIDOC);
        } else {
            // Default recommendation
            return List.of(MARKDOWN, HTML, PDF);
        }
    }

    /**
     * Get format recommendation based on project characteristics
     */
    public static List<ExportFormat> getRecommendedFormats(ProjectInfo projectInfo) {
        List<ExportFormat> recommended = new ArrayList<>();

        // Always recommend Markdown as baseline
        recommended.add(MARKDOWN);

        // Web-friendly formats for projects with REST APIs
        if (projectInfo.hasRestEndpoints()) {
            recommended.add(HTML);
            recommended.add(OPENAPI);
        } else {
            recommended.add(HTML);
        }

        // PDF for formal documentation
        if (projectInfo.getTotalClassCount() > 10) {
            recommended.add(PDF);
        }

        // JSON for large projects (programmatic access)
        if (projectInfo.getTotalClassCount() > 50) {
            recommended.add(JSON);
        }

        return recommended;
    }

    /**
     * Validate format combination
     */
    public static boolean isValidCombination(Set<ExportFormat> formats) {
        // Basic validation rules
        if (formats.isEmpty()) return false;

        // Check for conflicting formats (currently none defined)
        // Could add rules like "don't generate both OPENAPI and non-API formats"

        return true;
    }

    /**
     * Get processing order (some formats depend on others)
     */
    public static List<ExportFormat> getProcessingOrder(Set<ExportFormat> formats) {
        List<ExportFormat> ordered = new ArrayList<>();

        // Process in order of dependency and complexity
        ExportFormat[] preferredOrder = {
                JSON,        // Data first
                MARKDOWN,    // Base format
                ASCIIDOC,    // Similar to Markdown
                CONFLUENCE,  // Wiki markup
                HTML,        // Web format
                OPENAPI,     // API specification
                LATEX,       // Typesetting
                PDF,         // Rendered format
                WORD         // Document format
        };

        for (ExportFormat format : preferredOrder) {
            if (formats.contains(format)) {
                ordered.add(format);
            }
        }

        return ordered;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
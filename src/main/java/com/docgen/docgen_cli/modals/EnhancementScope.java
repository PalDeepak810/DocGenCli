package com.docgen.docgen_cli.modals;



/**
 * Enhancement scope enumeration for AI enhancement services.
 * Defines the different areas that can be enhanced with AI-generated content.
 */
public enum EnhancementScope {
    /**
     * Enhance method descriptions, parameters, and return values
     */
    METHODS,

    /**
     * Enhance class descriptions and architectural context
     */
    CLASSES,

    /**
     * Generate architecture insights and recommendations
     */
    ARCHITECTURE,

    /**
     * Enhance API endpoint documentation
     */
    ENDPOINTS,

    /**
     * Generate code examples and usage patterns
     */
    EXAMPLES,

    /**
     * Enhance field and property documentation
     */
    FIELDS,

    /**
     * Generate performance recommendations
     */
    PERFORMANCE,

    /**
     * Generate security analysis and recommendations
     */
    SECURITY
}

package com.docgen.docgen_cli.util;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.StringWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Comprehensive string manipulation utilities for DocGenCLI documentation generation.
 * This class provides advanced string operations with performance optimization,
 * security validation, internationalization support, and specialized methods
 * for documentation processing and template generation.
 *
 * Features:
 * - Advanced string validation and sanitization
 * - Text formatting and transformation utilities
 * - HTML/XML escaping and encoding operations
 * - Markdown and documentation-specific processing
 * - Performance-optimized string operations
 * - Internationalization and character encoding support
 * - Template string processing and variable substitution
 * - Text analysis and content extraction
 * - Security-focused string operations
 * - Cross-platform line ending handling
 * - Advanced pattern matching and replacement
 * - Content truncation and summarization
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public final class StringUtils {

    private static final Logger logger = LoggerFactory.getLogger(StringUtils.class);

    // === CONSTANTS ===

    public static final String EMPTY = "";
    public static final String SPACE = " ";
    public static final String TAB = "\t";
    public static final String LF = "\n";
    public static final String CR = "\r";
    public static final String CRLF = "\r\n";

    // Common string constants
    public static final String NULL_STRING = "null";
    public static final String TRUE_STRING = "true";
    public static final String FALSE_STRING = "false";

    // Line separators
    public static final String LINE_SEPARATOR = System.lineSeparator();
    public static final String UNIX_LINE_SEPARATOR = LF;
    public static final String WINDOWS_LINE_SEPARATOR = CRLF;
    public static final String MAC_LINE_SEPARATOR = CR;

    // Common patterns
    private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");
    private static final Pattern LINE_BREAK_PATTERN = Pattern.compile("\\r?\\n|\\r");
    private static final Pattern HTML_TAG_PATTERN = Pattern.compile("<[^>]+>");
    private static final Pattern MARKDOWN_LINK_PATTERN = Pattern.compile("\\[([^\\]]+)\\]\\(([^)]+)\\)");
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$"
    );
    private static final Pattern URL_PATTERN = Pattern.compile(
            "^https?://[a-zA-Z0-9.-]+(?:\\.[a-zA-Z]{2,})?(?:/[^\\s]*)?$"
    );

    // Security patterns
    private static final Pattern SCRIPT_PATTERN = Pattern.compile(
            "<script[^>]*>.*?</script>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );
    private static final Pattern XSS_PATTERN = Pattern.compile(
            "(javascript:|data:|vbscript:|onload=|onerror=|onclick=)",
            Pattern.CASE_INSENSITIVE
    );

    // Template patterns
    private static final Pattern TEMPLATE_VAR_PATTERN = Pattern.compile("\\$\\{([^}]+)\\}");
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{([^}]+)\\}\\}");

    // Character encoding maps
    private static final Map<String, String> HTML_ESCAPE_MAP = new HashMap<>();
    private static final Map<String, String> XML_ESCAPE_MAP = new HashMap<>();
    private static final Map<String, String> URL_ESCAPE_MAP = new HashMap<>();

    // Performance caching
    private static final Map<String, String> slugCache = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> validationCache = new ConcurrentHashMap<>();

    static {
        // Initialize HTML escape map
        HTML_ESCAPE_MAP.put("&", "&amp;");
        HTML_ESCAPE_MAP.put("<", "&lt;");
        HTML_ESCAPE_MAP.put(">", "&gt;");
        HTML_ESCAPE_MAP.put("\"", "&quot;");
        HTML_ESCAPE_MAP.put("'", "&#x27;");
        HTML_ESCAPE_MAP.put("/", "&#x2F;");

        // Initialize XML escape map
        XML_ESCAPE_MAP.put("&", "&amp;");
        XML_ESCAPE_MAP.put("<", "&lt;");
        XML_ESCAPE_MAP.put(">", "&gt;");
        XML_ESCAPE_MAP.put("\"", "&quot;");
        XML_ESCAPE_MAP.put("'", "&apos;");

        // Initialize URL escape patterns
        URL_ESCAPE_MAP.put(" ", "%20");
        URL_ESCAPE_MAP.put("!", "%21");
        URL_ESCAPE_MAP.put("\"", "%22");
        URL_ESCAPE_MAP.put("#", "%23");
        URL_ESCAPE_MAP.put("$", "%24");
        URL_ESCAPE_MAP.put("%", "%25");
        URL_ESCAPE_MAP.put("&", "%26");
        URL_ESCAPE_MAP.put("'", "%27");
        URL_ESCAPE_MAP.put("(", "%28");
        URL_ESCAPE_MAP.put(")", "%29");
        URL_ESCAPE_MAP.put("*", "%2A");
        URL_ESCAPE_MAP.put("+", "%2B");
        URL_ESCAPE_MAP.put(",", "%2C");
        URL_ESCAPE_MAP.put("/", "%2F");
        URL_ESCAPE_MAP.put(":", "%3A");
        URL_ESCAPE_MAP.put(";", "%3B");
        URL_ESCAPE_MAP.put("=", "%3D");
        URL_ESCAPE_MAP.put("?", "%3F");
        URL_ESCAPE_MAP.put("@", "%40");
        URL_ESCAPE_MAP.put("[", "%5B");
        URL_ESCAPE_MAP.put("\\", "%5C");
        URL_ESCAPE_MAP.put("]", "%5D");
        URL_ESCAPE_MAP.put("^", "%5E");
        URL_ESCAPE_MAP.put("`", "%60");
        URL_ESCAPE_MAP.put("{", "%7B");
        URL_ESCAPE_MAP.put("|", "%7C");
        URL_ESCAPE_MAP.put("}", "%7D");
        URL_ESCAPE_MAP.put("~", "%7E");
    }

    // Private constructor to prevent instantiation
    private StringUtils() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // === BASIC STRING OPERATIONS ===

    /**
     * Check if string is null or empty
     */
    public static boolean isEmpty(String str) {
        return str == null || str.isEmpty();
    }

    /**
     * Check if string is not null and not empty
     */
    public static boolean isNotEmpty(String str) {
        return !isEmpty(str);
    }

    /**
     * Check if string is null, empty, or contains only whitespace
     */
    public static boolean isBlank(String str) {
        return str == null || str.trim().isEmpty();
    }

    /**
     * Check if string is not null, not empty, and contains non-whitespace characters
     */
    public static boolean isNotBlank(String str) {
        return !isBlank(str);
    }

    /**
     * Return default value if string is null or empty
     */
    public static String defaultIfEmpty(String str, String defaultValue) {
        return isEmpty(str) ? defaultValue : str;
    }

    /**
     * Return default value if string is null, empty, or blank
     */
    public static String defaultIfBlank(String str, String defaultValue) {
        return isBlank(str) ? defaultValue : str;
    }

    /**
     * Safe string length (returns 0 for null)
     */
    public static int length(String str) {
        return str == null ? 0 : str.length();
    }

    /**
     * Safe equals comparison (null-safe)
     */
    public static boolean equals(String str1, String str2) {
        return Objects.equals(str1, str2);
    }

    /**
     * Safe equals comparison ignoring case (null-safe)
     */
    public static boolean equalsIgnoreCase(String str1, String str2) {
        if (str1 == str2) return true;
        if (str1 == null || str2 == null) return false;
        return str1.equalsIgnoreCase(str2);
    }

    // === STRING TRANSFORMATION ===

    /**
     * Capitalize first letter of string
     */
    public static String capitalize(String str) {
        if (isEmpty(str)) {
            return str;
        }

        if (str.length() == 1) {
            return str.toUpperCase();
        }

        return Character.toUpperCase(str.charAt(0)) + str.substring(1);
    }

    /**
     * Uncapitalize first letter of string
     */
    public static String uncapitalize(String str) {
        if (isEmpty(str)) {
            return str;
        }

        if (str.length() == 1) {
            return str.toLowerCase();
        }

        return Character.toLowerCase(str.charAt(0)) + str.substring(1);
    }

    /**
     * Convert string to camelCase
     */
    public static String toCamelCase(String str) {
        if (isEmpty(str)) {
            return str;
        }

        // Split by non-alphanumeric characters and spaces
        String[] words = str.split("[^a-zA-Z0-9]+");
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < words.length; i++) {
            String word = words[i];
            if (isNotEmpty(word)) {
                if (i == 0) {
                    result.append(word.toLowerCase());
                } else {
                    result.append(capitalize(word.toLowerCase()));
                }
            }
        }

        return result.toString();
    }

    /**
     * Convert string to PascalCase
     */
    public static String toPascalCase(String str) {
        String camelCase = toCamelCase(str);
        return capitalize(camelCase);
    }

    /**
     * Convert string to snake_case
     */
    public static String toSnakeCase(String str) {
        if (isEmpty(str)) {
            return str;
        }

        // Insert underscores before capital letters and replace spaces/special chars
        String result = str.replaceAll("([a-z])([A-Z])", "$1_$2");
        result = result.replaceAll("[^a-zA-Z0-9]", "_");
        result = result.replaceAll("_+", "_");
        result = result.replaceAll("^_|_$", "");

        return result.toLowerCase();
    }

    /**
     * Convert string to kebab-case
     */
    public static String toKebabCase(String str) {
        return toSnakeCase(str).replace('_', '-');
    }

    /**
     * Convert string to Title Case
     */
    public static String toTitleCase(String str) {
        if (isEmpty(str)) {
            return str;
        }

        String[] words = str.toLowerCase().split("\\s+");
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < words.length; i++) {
            if (i > 0) {
                result.append(" ");
            }

            String word = words[i];
            if (isNotEmpty(word)) {
                // Don't capitalize common prepositions and articles (unless first/last word)
                if (i > 0 && i < words.length - 1 &&
                        isCommonPrepositionOrArticle(word)) {
                    result.append(word);
                } else {
                    result.append(capitalize(word));
                }
            }
        }

        return result.toString();
    }

    /**
     * Create URL-friendly slug from string
     */
    public static String toSlug(String str) {
        if (isEmpty(str)) {
            return str;
        }

        // Check cache first
        String cached = slugCache.get(str);
        if (cached != null) {
            return cached;
        }

        String slug = str.toLowerCase()
                .trim()
                // Normalize Unicode characters
                .replaceAll("[àáäâ]", "a")
                .replaceAll("[èéëê]", "e")
                .replaceAll("[ìíïî]", "i")
                .replaceAll("[òóöô]", "o")
                .replaceAll("[ùúüû]", "u")
                .replaceAll("[ñ]", "n")
                .replaceAll("[ç]", "c")
                // Remove special characters and replace with hyphens
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-")
                .replaceAll("^-|-$", "");

        // Cache the result
        slugCache.put(str, slug);

        return slug;
    }

    // === STRING PADDING AND ALIGNMENT ===

    /**
     * Left pad string with spaces
     */
    public static String leftPad(String str, int size) {
        return leftPad(str, size, ' ');
    }

    /**
     * Left pad string with specified character
     */
    public static String leftPad(String str, int size, char padChar) {
        if (str == null) {
            str = EMPTY;
        }

        int padLength = size - str.length();
        if (padLength <= 0) {
            return str;
        }

        return repeat(String.valueOf(padChar), padLength) + str;
    }

    /**
     * Right pad string with spaces
     */
    public static String rightPad(String str, int size) {
        return rightPad(str, size, ' ');
    }

    /**
     * Right pad string with specified character
     */
    public static String rightPad(String str, int size, char padChar) {
        if (str == null) {
            str = EMPTY;
        }

        int padLength = size - str.length();
        if (padLength <= 0) {
            return str;
        }

        return str + repeat(String.valueOf(padChar), padLength);
    }

    /**
     * Center string within specified width
     */
    public static String center(String str, int size) {
        return center(str, size, ' ');
    }

    /**
     * Center string within specified width using pad character
     */
    public static String center(String str, int size, char padChar) {
        if (str == null) {
            str = EMPTY;
        }

        int strLength = str.length();
        if (strLength >= size) {
            return str;
        }

        int padding = size - strLength;
        int leftPad = padding / 2;
        int rightPad = padding - leftPad;

        return repeat(String.valueOf(padChar), leftPad) + str +
                repeat(String.valueOf(padChar), rightPad);
    }

    /**
     * Repeat string n times
     */
    public static String repeat(String str, int count) {
        if (str == null || count <= 0) {
            return EMPTY;
        }

        if (count == 1) {
            return str;
        }

        StringBuilder result = new StringBuilder(str.length() * count);
        for (int i = 0; i < count; i++) {
            result.append(str);
        }

        return result.toString();
    }

    // === STRING TRUNCATION AND ABBREVIATION ===

    /**
     * Truncate string to specified length
     */
    public static String truncate(String str, int maxLength) {
        return truncate(str, maxLength, "...");
    }

    /**
     * Truncate string to specified length with custom suffix
     */
    public static String truncate(String str, int maxLength, String suffix) {
        if (isEmpty(str) || str.length() <= maxLength) {
            return str;
        }

        if (suffix == null) {
            suffix = EMPTY;
        }

        int truncateLength = Math.max(0, maxLength - suffix.length());
        return str.substring(0, truncateLength) + suffix;
    }

    /**
     * Truncate string at word boundary
     */
    public static String truncateAtWord(String str, int maxLength) {
        return truncateAtWord(str, maxLength, "...");
    }

    /**
     * Truncate string at word boundary with custom suffix
     */
    public static String truncateAtWord(String str, int maxLength, String suffix) {
        if (isEmpty(str) || str.length() <= maxLength) {
            return str;
        }

        if (suffix == null) {
            suffix = EMPTY;
        }

        int truncateLength = Math.max(0, maxLength - suffix.length());
        String truncated = str.substring(0, truncateLength);

        // Find last space to avoid cutting words
        int lastSpace = truncated.lastIndexOf(' ');
        if (lastSpace > 0 && lastSpace > truncateLength * 0.75) {
            truncated = truncated.substring(0, lastSpace);
        }

        return truncated + suffix;
    }

    /**
     * Abbreviate middle of string
     */
    public static String abbreviateMiddle(String str, int maxLength) {
        return abbreviateMiddle(str, maxLength, "...");
    }

    /**
     * Abbreviate middle of string with custom marker
     */
    public static String abbreviateMiddle(String str, int maxLength, String marker) {
        if (isEmpty(str) || str.length() <= maxLength) {
            return str;
        }

        if (marker == null) {
            marker = "...";
        }

        int availableLength = maxLength - marker.length();
        if (availableLength < 2) {
            return truncate(str, maxLength, EMPTY);
        }

        int leftLength = (availableLength + 1) / 2;
        int rightLength = availableLength / 2;

        return str.substring(0, leftLength) + marker +
                str.substring(str.length() - rightLength);
    }

    // === HTML/XML ESCAPING ===

    /**
     * Escape HTML special characters
     */
    public static String escapeHtml(String str) {
        if (isEmpty(str)) {
            return str;
        }

        StringBuilder result = new StringBuilder(str.length() + str.length() / 3);

        for (char c : str.toCharArray()) {
            String escaped = HTML_ESCAPE_MAP.get(String.valueOf(c));
            if (escaped != null) {
                result.append(escaped);
            } else {
                result.append(c);
            }
        }

        return result.toString();
    }

    /**
     * Unescape HTML entities
     */
    public static String unescapeHtml(String str) {
        if (isEmpty(str)) {
            return str;
        }

        String result = str;
        for (Map.Entry<String, String> entry : HTML_ESCAPE_MAP.entrySet()) {
            result = result.replace(entry.getValue(), entry.getKey());
        }

        // Handle numeric entities
        result = result.replaceAll("&#(\\d+);",
                matchResult -> String.valueOf((char) Integer.parseInt(matchResult.group(1))));

        result = result.replaceAll("&#x([0-9a-fA-F]+);",
                matchResult -> String.valueOf((char) Integer.parseInt(matchResult.group(1), 16)));

        return result;
    }

    /**
     * Escape XML special characters
     */
    public static String escapeXml(String str) {
        if (isEmpty(str)) {
            return str;
        }

        StringBuilder result = new StringBuilder(str.length() + str.length() / 3);

        for (char c : str.toCharArray()) {
            String escaped = XML_ESCAPE_MAP.get(String.valueOf(c));
            if (escaped != null) {
                result.append(escaped);
            } else {
                result.append(c);
            }
        }

        return result.toString();
    }

    /**
     * Strip HTML tags from string
     */
    public static String stripHtmlTags(String str) {
        if (isEmpty(str)) {
            return str;
        }

        return HTML_TAG_PATTERN.matcher(str).replaceAll(EMPTY);
    }

    // === URL ENCODING ===

    /**
     * URL encode string
     */
    public static String urlEncode(String str) {
        if (isEmpty(str)) {
            return str;
        }

        StringBuilder result = new StringBuilder(str.length() + str.length() / 3);

        for (char c : str.toCharArray()) {
            String encoded = URL_ESCAPE_MAP.get(String.valueOf(c));
            if (encoded != null) {
                result.append(encoded);
            } else if (c > 127) {
                // Encode non-ASCII characters
                byte[] bytes = String.valueOf(c).getBytes(StandardCharsets.UTF_8);
                for (byte b : bytes) {
                    result.append(String.format("%%%02X", b & 0xFF));
                }
            } else {
                result.append(c);
            }
        }

        return result.toString();
    }

    /**
     * URL decode string
     */
    public static String urlDecode(String str) {
        if (isEmpty(str)) {
            return str;
        }

        try {
            return java.net.URLDecoder.decode(str, StandardCharsets.UTF_8);
        } catch (Exception e) {
            logger.warn("Failed to URL decode string: {}", str, e);
            return str;
        }
    }

    // === VALIDATION UTILITIES ===

    /**
     * Check if string is a valid email address
     */
    public static boolean isValidEmail(String str) {
        if (isEmpty(str)) {
            return false;
        }

        String cacheKey = "email:" + str;
        Boolean cached = validationCache.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        boolean valid = EMAIL_PATTERN.matcher(str).matches();
        validationCache.put(cacheKey, valid);

        return valid;
    }

    /**
     * Check if string is a valid URL
     */
    public static boolean isValidUrl(String str) {
        if (isEmpty(str)) {
            return false;
        }

        String cacheKey = "url:" + str;
        Boolean cached = validationCache.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        boolean valid = URL_PATTERN.matcher(str).matches();
        validationCache.put(cacheKey, valid);

        return valid;
    }

    /**
     * Check if string contains only alphabetic characters
     */
    public static boolean isAlpha(String str) {
        if (isEmpty(str)) {
            return false;
        }

        return str.chars().allMatch(Character::isLetter);
    }

    /**
     * Check if string contains only numeric characters
     */
    public static boolean isNumeric(String str) {
        if (isEmpty(str)) {
            return false;
        }

        return str.chars().allMatch(Character::isDigit);
    }

    /**
     * Check if string contains only alphanumeric characters
     */
    public static boolean isAlphanumeric(String str) {
        if (isEmpty(str)) {
            return false;
        }

        return str.chars().allMatch(Character::isLetterOrDigit);
    }

    /**
     * Check if string is a valid integer
     */
    public static boolean isInteger(String str) {
        if (isEmpty(str)) {
            return false;
        }

        try {
            Integer.parseInt(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Check if string is a valid decimal number
     */
    public static boolean isDecimal(String str) {
        if (isEmpty(str)) {
            return false;
        }

        try {
            Double.parseDouble(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    // === SECURITY UTILITIES ===

    /**
     * Sanitize string for XSS prevention
     */
    public static String sanitizeForXss(String str) {
        if (isEmpty(str)) {
            return str;
        }

        // Remove script tags
        String sanitized = SCRIPT_PATTERN.matcher(str).replaceAll(EMPTY);

        // Remove potentially dangerous patterns
        sanitized = XSS_PATTERN.matcher(sanitized).replaceAll(EMPTY);

        // Escape HTML
        sanitized = escapeHtml(sanitized);

        return sanitized;
    }

    /**
     * Generate secure random string
     */
    public static String generateRandomString(int length) {
        return generateRandomString(length, true, true, false);
    }

    /**
     * Generate random string with options
     */
    public static String generateRandomString(int length, boolean includeLetters,
                                              boolean includeNumbers, boolean includeSpecial) {
        if (length <= 0) {
            return EMPTY;
        }

        StringBuilder chars = new StringBuilder();
        if (includeLetters) {
            chars.append("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz");
        }
        if (includeNumbers) {
            chars.append("0123456789");
        }
        if (includeSpecial) {
            chars.append("!@#$%^&*()_+-=[]{}|;:,.<>?");
        }

        if (chars.length() == 0) {
            throw new IllegalArgumentException("At least one character type must be included");
        }

        Random random = new Random();
        StringBuilder result = new StringBuilder(length);

        for (int i = 0; i < length; i++) {
            result.append(chars.charAt(random.nextInt(chars.length())));
        }

        return result.toString();
    }

    /**
     * Calculate string hash (MD5)
     */
    public static String calculateHash(String str) {
        return calculateHash(str, "MD5");
    }

    /**
     * Calculate string hash with specified algorithm
     */
    public static String calculateHash(String str, String algorithm) {
        if (isEmpty(str)) {
            return EMPTY;
        }

        try {
            MessageDigest digest = MessageDigest.getInstance(algorithm);
            byte[] hashBytes = digest.digest(str.getBytes(StandardCharsets.UTF_8));

            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }

            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            logger.error("Hash algorithm not supported: {}", algorithm, e);
            return str;
        }
    }

    // === TEMPLATE PROCESSING ===

    /**
     * Replace template variables in string (${variable} format)
     */
    public static String replaceTemplateVariables(String template, Map<String, Object> variables) {
        if (isEmpty(template) || variables == null || variables.isEmpty()) {
            return template;
        }

        Matcher matcher = TEMPLATE_VAR_PATTERN.matcher(template);
        StringBuffer result = new StringBuffer();

        while (matcher.find()) {
            String varName = matcher.group(1);
            Object value = variables.get(varName);
            String replacement = value != null ? value.toString() : matcher.group(0);
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);

        return result.toString();
    }

    /**
     * Replace placeholders in string ({{placeholder}} format)
     */
    public static String replacePlaceholders(String template, Map<String, Object> placeholders) {
        if (isEmpty(template) || placeholders == null || placeholders.isEmpty()) {
            return template;
        }

        Matcher matcher = PLACEHOLDER_PATTERN.matcher(template);
        StringBuffer result = new StringBuffer();

        while (matcher.find()) {
            String placeholder = matcher.group(1);
            Object value = placeholders.get(placeholder);
            String replacement = value != null ? value.toString() : matcher.group(0);
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);

        return result.toString();
    }

    /**
     * Extract template variables from string
     */
    public static Set<String> extractTemplateVariables(String template) {
        if (isEmpty(template)) {
            return Collections.emptySet();
        }

        Set<String> variables = new HashSet<>();
        Matcher matcher = TEMPLATE_VAR_PATTERN.matcher(template);

        while (matcher.find()) {
            variables.add(matcher.group(1));
        }

        return variables;
    }

    // === MARKDOWN UTILITIES ===

    /**
     * Extract links from Markdown text
     */
    public static List<String> extractMarkdownLinks(String markdown) {
        if (isEmpty(markdown)) {
            return Collections.emptyList();
        }

        List<String> links = new ArrayList<>();
        Matcher matcher = MARKDOWN_LINK_PATTERN.matcher(markdown);

        while (matcher.find()) {
            links.add(matcher.group(2)); // URL part
        }

        return links;
    }

    /**
     * Convert Markdown links to HTML links
     */
    public static String convertMarkdownLinksToHtml(String markdown) {
        if (isEmpty(markdown)) {
            return markdown;
        }

        return MARKDOWN_LINK_PATTERN.matcher(markdown)
                .replaceAll("<a href=\"$2\">$1</a>");
    }

    /**
     * Strip Markdown formatting
     */
    public static String stripMarkdown(String markdown) {
        if (isEmpty(markdown)) {
            return markdown;
        }

        String result = markdown
                // Remove headers
                .replaceAll("^#{1,6}\\s+", "")
                // Remove bold and italic
                .replaceAll("\\*\\*([^*]+)\\*\\*", "$1")
                .replaceAll("\\*([^*]+)\\*", "$1")
                .replaceAll("__([^_]+)__", "$1")
                .replaceAll("_([^_]+)_", "$1")
                // Remove links
                .replaceAll("\\[([^\\]]+)\\]\\([^)]+\\)", "$1")
                // Remove code
                .replaceAll("`([^`]+)`", "$1")
                .replaceAll("```[\\s\\S]*?```", "")
                // Remove images
                .replaceAll("!\\[([^\\]]*)\\]\\([^)]+\\)", "$1");

        return result;
    }

    // === LINE PROCESSING ===

    /**
     * Normalize line endings to system default
     */
    public static String normalizeLineEndings(String str) {
        return normalizeLineEndings(str, LINE_SEPARATOR);
    }

    /**
     * Normalize line endings to specified separator
     */
    public static String normalizeLineEndings(String str, String lineSeparator) {
        if (isEmpty(str)) {
            return str;
        }

        return LINE_BREAK_PATTERN.matcher(str).replaceAll(lineSeparator);
    }

    /**
     * Count lines in string
     */
    public static int countLines(String str) {
        if (isEmpty(str)) {
            return 0;
        }

        return (int) LINE_BREAK_PATTERN.matcher(str).results().count() + 1;
    }

    /**
     * Get lines as list
     */
    public static List<String> getLines(String str) {
        if (isEmpty(str)) {
            return Collections.emptyList();
        }

        return Arrays.asList(LINE_BREAK_PATTERN.split(str));
    }

    /**
     * Join lines with system line separator
     */
    public static String joinLines(List<String> lines) {
        return joinLines(lines, LINE_SEPARATOR);
    }

    /**
     * Join lines with specified separator
     */
    public static String joinLines(List<String> lines, String separator) {
        if (lines == null || lines.isEmpty()) {
            return EMPTY;
        }

        return String.join(separator, lines);
    }

    // === TEXT ANALYSIS ===

    /**
     * Count words in string
     */
    public static int countWords(String str) {
        if (isEmpty(str)) {
            return 0;
        }

        String[] words = WHITESPACE_PATTERN.split(str.trim());
        return words.length == 1 && words[0].isEmpty() ? 0 : words.length;
    }

    /**
     * Count characters (excluding whitespace)
     */
    public static int countCharacters(String str) {
        if (isEmpty(str)) {
            return 0;
        }

        return (int) str.chars().filter(c -> !Character.isWhitespace(c)).count();
    }

    /**
     * Calculate reading time in minutes (based on average 200 words per minute)
     */
    public static int estimateReadingTime(String str) {
        return estimateReadingTime(str, 200);
    }

    /**
     * Calculate reading time with custom words per minute
     */
    public static int estimateReadingTime(String str, int wordsPerMinute) {
        if (isEmpty(str) || wordsPerMinute <= 0) {
            return 0;
        }

        int wordCount = countWords(str);
        return Math.max(1, Math.round((float) wordCount / wordsPerMinute));
    }

    /**
     * Get most common words
     */
    public static Map<String, Integer> getMostCommonWords(String str, int limit) {
        if (isEmpty(str)) {
            return Collections.emptyMap();
        }

        String[] words = WHITESPACE_PATTERN.split(str.toLowerCase().trim());
        Map<String, Integer> wordCount = new HashMap<>();

        for (String word : words) {
            // Clean word of punctuation
            word = word.replaceAll("[^a-zA-Z0-9]", "");
            if (isNotEmpty(word) && word.length() > 2) {
                wordCount.merge(word, 1, Integer::sum);
            }
        }

        return wordCount.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(limit)
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));
    }

    // === UTILITY METHODS ===

    /**
     * Convert exception to string
     */
    public static String exceptionToString(Throwable throwable) {
        if (throwable == null) {
            return EMPTY;
        }

        StringWriter stringWriter = new StringWriter();
        PrintWriter printWriter = new PrintWriter(stringWriter);
        throwable.printStackTrace(printWriter);

        return stringWriter.toString();
    }

    /**
     * Format string with arguments
     */
    public static String format(String template, Object... args) {
        if (isEmpty(template)) {
            return template;
        }

        try {
            return String.format(template, args);
        } catch (IllegalFormatException e) {
            logger.warn("Failed to format string template: {}", template, e);
            return template;
        }
    }

    /**
     * Generate table of contents from headers
     */
    public static String generateTableOfContents(String content) {
        if (isEmpty(content)) {
            return EMPTY;
        }

        List<String> lines = getLines(content);
        StringBuilder toc = new StringBuilder();
        toc.append("# Table of Contents\n\n");

        for (String line : lines) {
            line = line.trim();
            if (line.startsWith("#")) {
                int level = 0;
                while (level < line.length() && line.charAt(level) == '#') {
                    level++;
                }

                if (level <= 6) {
                    String title = line.substring(level).trim();
                    String anchor = toSlug(title);
                    String indent = repeat("  ", level - 1);

                    toc.append(indent).append("- [").append(title).append("](#")
                            .append(anchor).append(")\n");
                }
            }
        }

        return toc.toString();
    }

    /**
     * Clear caches
     */
    public static void clearCaches() {
        slugCache.clear();
        validationCache.clear();
        logger.debug("Cleared string utility caches");
    }

    /**
     * Get cache statistics
     */
    public static Map<String, Integer> getCacheStatistics() {
        Map<String, Integer> stats = new HashMap<>();
        stats.put("slugCacheSize", slugCache.size());
        stats.put("validationCacheSize", validationCache.size());
        return stats;
    }

    // === PRIVATE HELPER METHODS ===

    /**
     * Check if word is common preposition or article
     */
    private static boolean isCommonPrepositionOrArticle(String word) {
        Set<String> commonWords = Set.of(
                "a", "an", "and", "as", "at", "but", "by", "for", "if", "in", "is",
                "it", "of", "on", "or", "the", "to", "up", "via", "with"
        );
        return commonWords.contains(word.toLowerCase());
    }

    /**
     * Replace all with matcher function
     */
    private static String replaceAll(Pattern pattern, String input, Function<PatternMatcher.MatchResult, String> replacer) {
        Matcher matcher = pattern.matcher(input);
        StringBuffer result = new StringBuffer();

        while (matcher.find()) {
            String replacement = replacer.apply((PatternMatcher.MatchResult) matcher.toMatchResult());
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);

        return result.toString();
    }
}
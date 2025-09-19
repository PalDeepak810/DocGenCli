package com.docgen.docgen_cli.util;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Comprehensive pattern matching utilities for DocGenCLI documentation generation.
 * This class provides advanced pattern recognition capabilities with regular expression
 * optimization, code analysis patterns, documentation extraction patterns, and
 * specialized matching algorithms for source code processing.
 *
 * Features:
 * - Advanced regular expression utilities and optimization
 * - Code pattern recognition and analysis
 * - Documentation comment extraction and parsing
 * - API endpoint pattern matching and validation
 * - File path and naming pattern recognition
 * - Template pattern matching and substitution
 * - Performance-optimized pattern caching
 * - Multi-language syntax pattern support
 * - Custom pattern compilation and validation
 * - Pattern-based content extraction and transformation
 * - Advanced search and replace operations
 * - Pattern matching statistics and analysis
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public final class PatternMatcher {

    private static final Logger logger = LoggerFactory.getLogger(PatternMatcher.class);

    // === CONSTANTS ===

    // Common pattern flags
    public static final int DEFAULT_FLAGS = Pattern.MULTILINE | Pattern.DOTALL;
    public static final int CASE_INSENSITIVE_FLAGS = DEFAULT_FLAGS | Pattern.CASE_INSENSITIVE;
    public static final int UNICODE_FLAGS = DEFAULT_FLAGS | Pattern.UNICODE_CASE;

    // Performance caching
    private static final Map<String, Pattern> patternCache = new ConcurrentHashMap<>();
    private static final Map<String, MatchStatistics> matchStatistics = new ConcurrentHashMap<>();

    // Configuration
    private static volatile int maxCacheSize = 1000;
    private static volatile boolean enableCaching = true;
    private static volatile boolean enableStatistics = false;

    // === PRE-COMPILED COMMON PATTERNS ===

    // Java patterns
    public static final Pattern JAVA_CLASS_PATTERN = compilePattern(
            "(?:public|private|protected)?\\s*(?:static|final|abstract)*\\s*class\\s+([A-Za-z_][A-Za-z0-9_]*)",
            DEFAULT_FLAGS
    );

    public static final Pattern JAVA_METHOD_PATTERN = compilePattern(
            "(?:public|private|protected)?\\s*(?:static|final|abstract)*\\s*(?:[A-Za-z_][A-Za-z0-9_<>\\[\\]\\.,\\s]*\\s+)?([A-Za-z_][A-Za-z0-9_]*)\\s*\\([^)]*\\)\\s*(?:throws\\s+[A-Za-z0-9_.,\\s]+)?\\s*\\{",
            DEFAULT_FLAGS
    );

    public static final Pattern JAVA_FIELD_PATTERN = compilePattern(
            "(?:public|private|protected)?\\s*(?:static|final)*\\s*([A-Za-z_][A-Za-z0-9_<>\\[\\]]*?)\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*[=;]",
            DEFAULT_FLAGS
    );

    public static final Pattern JAVA_PACKAGE_PATTERN = compilePattern(
            "package\\s+([a-zA-Z_][a-zA-Z0-9_.]*);",
            DEFAULT_FLAGS
    );

    public static final Pattern JAVA_IMPORT_PATTERN = compilePattern(
            "import\\s+(?:static\\s+)?([a-zA-Z_][a-zA-Z0-9_.*]*);",
            DEFAULT_FLAGS
    );

    // Documentation patterns
    public static final Pattern JAVADOC_PATTERN = compilePattern(
            "/\\*\\*([^*]|\\*(?!/))*\\*/",
            DEFAULT_FLAGS
    );

    public static final Pattern JAVADOC_TAG_PATTERN = compilePattern(
            "@(\\w+)(?:\\s+(.+?))?(?=\\s*@\\w+|\\s*\\*/|$)",
            DEFAULT_FLAGS
    );

    public static final Pattern SINGLE_LINE_COMMENT_PATTERN = compilePattern(
            "//(.*)$",
            Pattern.MULTILINE
    );

    public static final Pattern MULTI_LINE_COMMENT_PATTERN = compilePattern(
            "/\\*([^*]|\\*(?!/))*\\*/",
            DEFAULT_FLAGS
    );

    // Markdown patterns
    public static final Pattern MARKDOWN_HEADER_PATTERN = compilePattern(
            "^(#{1,6})\\s+(.+?)\\s*$",
            Pattern.MULTILINE
    );

    public static final Pattern MARKDOWN_LINK_PATTERN = compilePattern(
            "\\[([^\\]]+)\\]\\(([^)]+)\\)",
            DEFAULT_FLAGS
    );

    public static final Pattern MARKDOWN_IMAGE_PATTERN = compilePattern(
            "!\\[([^\\]]*)\\]\\(([^)]+)\\)",
            DEFAULT_FLAGS
    );

    public static final Pattern MARKDOWN_CODE_BLOCK_PATTERN = compilePattern(
            "```(?:(\\w+)\\n)?([\\s\\S]*?)```",
            DEFAULT_FLAGS
    );

    public static final Pattern MARKDOWN_INLINE_CODE_PATTERN = compilePattern(
            "`([^`]+)`",
            DEFAULT_FLAGS
    );

    // URL and email patterns
    public static final Pattern URL_PATTERN = compilePattern(
            "https?://[a-zA-Z0-9.-]+(?:\\.[a-zA-Z]{2,})?(?:/[^\\s]*)?",
            CASE_INSENSITIVE_FLAGS
    );

    public static final Pattern EMAIL_PATTERN = compilePattern(
            "\\b[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}\\b",
            CASE_INSENSITIVE_FLAGS
    );

    // File and path patterns
    public static final Pattern FILE_EXTENSION_PATTERN = compilePattern(
            "\\.([a-zA-Z0-9]+)$",
            CASE_INSENSITIVE_FLAGS
    );

    public static final Pattern JAVA_FILE_PATTERN = compilePattern(
            ".*\\.java$",
            CASE_INSENSITIVE_FLAGS
    );

    public static final Pattern PROPERTIES_FILE_PATTERN = compilePattern(
            ".*\\.properties$",
            CASE_INSENSITIVE_FLAGS
    );

    // Template patterns
    public static final Pattern TEMPLATE_VARIABLE_PATTERN = compilePattern(
            "\\$\\{([^}]+)\\}",
            DEFAULT_FLAGS
    );

    public static final Pattern MUSTACHE_PATTERN = compilePattern(
            "\\{\\{([^}]+)\\}\\}",
            DEFAULT_FLAGS
    );

    public static final Pattern PLACEHOLDER_PATTERN = compilePattern(
            "\\{([^}]+)\\}",
            DEFAULT_FLAGS
    );

    // API patterns
    public static final Pattern REST_ENDPOINT_PATTERN = compilePattern(
            "(?:GET|POST|PUT|DELETE|PATCH)\\s+(/[^\\s]*)",
            CASE_INSENSITIVE_FLAGS
    );

    public static final Pattern HTTP_STATUS_PATTERN = compilePattern(
            "\\b([1-5]\\d{2})\\b",
            DEFAULT_FLAGS
    );

    // Version patterns
    public static final Pattern SEMANTIC_VERSION_PATTERN = compilePattern(
            "\\b(\\d+)\\.(\\d+)\\.(\\d+)(?:-(\\w+(?:\\.\\w+)*))?(?:\\+(\\w+(?:\\.\\w+)*))?\\b",
            DEFAULT_FLAGS
    );

    public static final Pattern VERSION_PATTERN = compilePattern(
            "\\b(?:version|ver|v)\\s*[:]?\\s*(\\d+(?:\\.\\d+)*(?:-\\w+)?)\\b",
            CASE_INSENSITIVE_FLAGS
    );

    // Private constructor to prevent instantiation
    private PatternMatcher() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // === PATTERN COMPILATION AND CACHING ===

    /**
     * Compile pattern with default flags and caching
     */
    public static Pattern compile(String regex) {
        return compile(regex, DEFAULT_FLAGS);
    }

    /**
     * Compile pattern with specified flags and caching
     */
    public static Pattern compile(String regex, int flags) {
        if (StringUtils.isEmpty(regex)) {
            throw new IllegalArgumentException("Pattern cannot be null or empty");
        }

        String cacheKey = regex + ":" + flags;

        if (enableCaching) {
            Pattern cached = patternCache.get(cacheKey);
            if (cached != null) {
                return cached;
            }
        }

        try {
            Pattern pattern = Pattern.compile(regex, flags);

            if (enableCaching && patternCache.size() < maxCacheSize) {
                patternCache.put(cacheKey, pattern);
            }

            return pattern;
        } catch (Exception e) {
            logger.error("Failed to compile pattern: {}", regex, e);
            throw new IllegalArgumentException("Invalid regular expression: " + regex, e);
        }
    }

    /**
     * Pre-compile pattern with error handling
     */
    private static Pattern compilePattern(String regex, int flags) {
        try {
            return Pattern.compile(regex, flags);
        } catch (Exception e) {
            logger.error("Failed to compile built-in pattern: {}", regex, e);
            // Return a pattern that never matches to prevent crashes
            return Pattern.compile("(?!.*)", flags);
        }
    }

    // === BASIC MATCHING OPERATIONS ===

    /**
     * Check if text matches pattern
     */
    public static boolean matches(String text, String regex) {
        return matches(text, compile(regex));
    }

    /**
     * Check if text matches pattern with flags
     */
    public static boolean matches(String text, String regex, int flags) {
        return matches(text, compile(regex, flags));
    }

    /**
     * Check if text matches compiled pattern
     */
    public static boolean matches(String text, Pattern pattern) {
        if (text == null || pattern == null) {
            return false;
        }

        recordMatchAttempt(pattern.pattern());
        boolean matches = pattern.matcher(text).matches();
        recordMatchResult(pattern.pattern(), matches);

        return matches;
    }

    /**
     * Check if text contains pattern
     */
    public static boolean contains(String text, String regex) {
        return contains(text, compile(regex));
    }

    /**
     * Check if text contains pattern with flags
     */
    public static boolean contains(String text, String regex, int flags) {
        return contains(text, compile(regex, flags));
    }

    /**
     * Check if text contains compiled pattern
     */
    public static boolean contains(String text, Pattern pattern) {
        if (text == null || pattern == null) {
            return false;
        }

        recordMatchAttempt(pattern.pattern());
        boolean contains = pattern.matcher(text).find();
        recordMatchResult(pattern.pattern(), contains);

        return contains;
    }

    // === ADVANCED MATCHING OPERATIONS ===

    /**
     * Find first match in text
     */
    public static MatchResult findFirst(String text, String regex) {
        return findFirst(text, compile(regex));
    }

    /**
     * Find first match in text with compiled pattern
     */
    public static MatchResult findFirst(String text, Pattern pattern) {
        if (text == null || pattern == null) {
            return null;
        }

        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return new MatchResult(matcher);
        }

        return null;
    }

    /**
     * Find all matches in text
     */
    public static List<MatchResult> findAll(String text, String regex) {
        return findAll(text, compile(regex));
    }

    /**
     * Find all matches in text with compiled pattern
     */
    public static List<MatchResult> findAll(String text, Pattern pattern) {
        if (text == null || pattern == null) {
            return Collections.emptyList();
        }

        List<MatchResult> matches = new ArrayList<>();
        Matcher matcher = pattern.matcher(text);

        while (matcher.find()) {
            matches.add(new MatchResult(matcher));
        }

        return matches;
    }

    /**
     * Extract all matching groups
     */
    public static List<String> extractGroups(String text, String regex) {
        return extractGroups(text, compile(regex));
    }

    /**
     * Extract all matching groups with compiled pattern
     */
    public static List<String> extractGroups(String text, Pattern pattern) {
        List<MatchResult> matches = findAll(text, pattern);
        return matches.stream()
                .flatMap(match -> match.getGroups().stream())
                .collect(Collectors.toList());
    }

    /**
     * Extract specific group from all matches
     */
    public static List<String> extractGroup(String text, String regex, int groupIndex) {
        return extractGroup(text, compile(regex), groupIndex);
    }

    /**
     * Extract specific group from all matches with compiled pattern
     */
    public static List<String> extractGroup(String text, Pattern pattern, int groupIndex) {
        List<MatchResult> matches = findAll(text, pattern);
        return matches.stream()
                .map(match -> match.getGroup(groupIndex))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    // === REPLACEMENT OPERATIONS ===

    /**
     * Replace first occurrence of pattern
     */
    public static String replaceFirst(String text, String regex, String replacement) {
        return replaceFirst(text, compile(regex), replacement);
    }

    /**
     * Replace first occurrence with compiled pattern
     */
    public static String replaceFirst(String text, Pattern pattern, String replacement) {
        if (text == null || pattern == null || replacement == null) {
            return text;
        }

        return pattern.matcher(text).replaceFirst(replacement);
    }

    /**
     * Replace all occurrences of pattern
     */
    public static String replaceAll(String text, String regex, String replacement) {
        return replaceAll(text, compile(regex), replacement);
    }

    /**
     * Replace all occurrences with compiled pattern
     */
    public static String replaceAll(String text, Pattern pattern, String replacement) {
        if (text == null || pattern == null || replacement == null) {
            return text;
        }

        return pattern.matcher(text).replaceAll(replacement);
    }

    /**
     * Replace all matches using function
     */
    public static String replaceAll(String text, String regex, Function<MatchResult, String> replacer) {
        return replaceAll(text, compile(regex), replacer);
    }

    /**
     * Replace all matches using function with compiled pattern
     */
    public static String replaceAll(String text, Pattern pattern, Function<MatchResult, String> replacer) {
        if (text == null || pattern == null || replacer == null) {
            return text;
        }

        StringBuilder result = new StringBuilder();
        Matcher matcher = pattern.matcher(text);
        int lastEnd = 0;

        while (matcher.find()) {
            result.append(text, lastEnd, matcher.start());

            MatchResult matchResult = new MatchResult(matcher);
            String replacement = replacer.apply(matchResult);
            if (replacement != null) {
                result.append(replacement);
            }

            lastEnd = matcher.end();
        }

        result.append(text.substring(lastEnd));
        return result.toString();
    }

    // === CODE ANALYSIS PATTERNS ===

    /**
     * Extract Java class names from source code
     */
    public static List<String> extractJavaClassNames(String sourceCode) {
        return extractGroup(sourceCode, JAVA_CLASS_PATTERN, 1);
    }

    /**
     * Extract Java method names from source code
     */
    public static List<String> extractJavaMethodNames(String sourceCode) {
        return extractGroup(sourceCode, JAVA_METHOD_PATTERN, 1);
    }

    /**
     * Extract Java field names from source code
     */
    public static List<String> extractJavaFieldNames(String sourceCode) {
        return extractGroup(sourceCode, JAVA_FIELD_PATTERN, 2);
    }

    /**
     * Extract package declaration from Java source
     */
    public static String extractPackageDeclaration(String sourceCode) {
        MatchResult match = findFirst(sourceCode, JAVA_PACKAGE_PATTERN);
        return match != null ? match.getGroup(1) : null;
    }

    /**
     * Extract import statements from Java source
     */
    public static List<String> extractImportStatements(String sourceCode) {
        return extractGroup(sourceCode, JAVA_IMPORT_PATTERN, 1);
    }

    /**
     * Extract Javadoc comments
     */
    public static List<JavadocComment> extractJavadocComments(String sourceCode) {
        List<JavadocComment> comments = new ArrayList<>();
        List<MatchResult> matches = findAll(sourceCode, JAVADOC_PATTERN);

        for (MatchResult match : matches) {
            String content = match.getFullMatch();
            comments.add(parseJavadocComment(content));
        }

        return comments;
    }

    /**
     * Parse Javadoc comment into structured format
     */
    private static JavadocComment parseJavadocComment(String javadocContent) {
        String cleanContent = javadocContent.replaceAll("^/\\*\\*|\\*/$", "")
                .replaceAll("^\\s*\\*", "")
                .trim();

        Map<String, List<String>> tags = new HashMap<>();
        String description = "";

        String[] lines = cleanContent.split("\n");
        StringBuilder descBuilder = new StringBuilder();
        boolean inDescription = true;

        for (String line : lines) {
            line = line.trim();

            if (line.startsWith("@")) {
                inDescription = false;
                Matcher tagMatcher = JAVADOC_TAG_PATTERN.matcher(line);
                if (tagMatcher.find()) {
                    String tagName = tagMatcher.group(1);
                    String tagValue = tagMatcher.group(2);
                    tags.computeIfAbsent(tagName, k -> new ArrayList<>()).add(tagValue != null ? tagValue : "");
                }
            } else if (inDescription && StringUtils.isNotEmpty(line)) {
                descBuilder.append(line).append(" ");
            }
        }

        description = descBuilder.toString().trim();
        return new JavadocComment(description, tags);
    }

    // === DOCUMENTATION PATTERNS ===

    /**
     * Extract Markdown headers with levels
     */
    public static List<MarkdownHeader> extractMarkdownHeaders(String markdown) {
        List<MarkdownHeader> headers = new ArrayList<>();
        List<MatchResult> matches = findAll(markdown, MARKDOWN_HEADER_PATTERN);

        for (MatchResult match : matches) {
            int level = match.getGroup(1).length();
            String text = match.getGroup(2);
            headers.add(new MarkdownHeader(level, text));
        }

        return headers;
    }

    /**
     * Extract Markdown links
     */
    public static List<MarkdownLink> extractMarkdownLinks(String markdown) {
        List<MarkdownLink> links = new ArrayList<>();
        List<MatchResult> matches = findAll(markdown, MARKDOWN_LINK_PATTERN);

        for (MatchResult match : matches) {
            String text = match.getGroup(1);
            String url = match.getGroup(2);
            links.add(new MarkdownLink(text, url));
        }

        return links;
    }

    /**
     * Extract code blocks from Markdown
     */
    public static List<CodeBlock> extractCodeBlocks(String markdown) {
        List<CodeBlock> blocks = new ArrayList<>();
        List<MatchResult> matches = findAll(markdown, MARKDOWN_CODE_BLOCK_PATTERN);

        for (MatchResult match : matches) {
            String language = match.getGroup(1);
            String code = match.getGroup(2);
            blocks.add(new CodeBlock(language, code));
        }

        return blocks;
    }

    // === URL AND EMAIL EXTRACTION ===

    /**
     * Extract URLs from text
     */
    public static List<String> extractUrls(String text) {
        return extractGroup(text, URL_PATTERN, 0);
    }

    /**
     * Extract email addresses from text
     */
    public static List<String> extractEmails(String text) {
        return extractGroup(text, EMAIL_PATTERN, 0);
    }

    /**
     * Validate email format
     */
    public static boolean isValidEmail(String email) {
        return matches(email, EMAIL_PATTERN);
    }

    /**
     * Validate URL format
     */
    public static boolean isValidUrl(String url) {
        return matches(url, URL_PATTERN);
    }

    // === FILE PATTERN OPERATIONS ===

    /**
     * Check if filename matches Java file pattern
     */
    public static boolean isJavaFile(String filename) {
        return matches(filename, JAVA_FILE_PATTERN);
    }

    /**
     * Extract file extension
     */
    public static String extractFileExtension(String filename) {
        MatchResult match = findFirst(filename, FILE_EXTENSION_PATTERN);
        return match != null ? match.getGroup(1) : null;
    }

    /**
     * Check file extension
     */
    public static boolean hasFileExtension(String filename, String extension) {
        String actualExtension = extractFileExtension(filename);
        return actualExtension != null && actualExtension.equalsIgnoreCase(extension);
    }

    // === TEMPLATE PATTERN OPERATIONS ===

    /**
     * Extract template variables
     */
    public static List<String> extractTemplateVariables(String template) {
        return extractGroup(template, TEMPLATE_VARIABLE_PATTERN, 1);
    }

    /**
     * Extract Mustache variables
     */
    public static List<String> extractMustacheVariables(String template) {
        return extractGroup(template, MUSTACHE_PATTERN, 1);
    }

    /**
     * Replace template variables
     */
    public static String replaceTemplateVariables(String template, Map<String, String> variables) {
        return replaceAll(template, TEMPLATE_VARIABLE_PATTERN, match -> {
            String variableName = match.getGroup(1);
            return variables.getOrDefault(variableName, match.getFullMatch());
        });
    }

    // === VERSION PATTERN OPERATIONS ===

    /**
     * Extract semantic version components
     */
    public static SemanticVersion extractSemanticVersion(String text) {
        MatchResult match = findFirst(text, SEMANTIC_VERSION_PATTERN);
        if (match == null) {
            return null;
        }

        int major = Integer.parseInt(match.getGroup(1));
        int minor = Integer.parseInt(match.getGroup(2));
        int patch = Integer.parseInt(match.getGroup(3));
        String prerelease = match.getGroup(4);
        String build = match.getGroup(5);

        return new SemanticVersion(major, minor, patch, prerelease, build);
    }

    /**
     * Extract version strings
     */
    public static List<String> extractVersions(String text) {
        return extractGroup(text, VERSION_PATTERN, 1);
    }

    // === PATTERN VALIDATION ===

    /**
     * Validate regex pattern syntax
     */
    public static boolean isValidRegex(String regex) {
        try {
            Pattern.compile(regex);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Get regex validation error message
     */
    public static String getRegexValidationError(String regex) {
        try {
            Pattern.compile(regex);
            return null;
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    // === STATISTICS AND MONITORING ===

    /**
     * Get pattern matching statistics
     */
    public static Map<String, MatchStatistics> getMatchStatistics() {
        return new HashMap<>(matchStatistics);
    }

    /**
     * Get statistics for specific pattern
     */
    public static MatchStatistics getStatistics(String pattern) {
        return matchStatistics.get(pattern);
    }

    /**
     * Clear pattern cache
     */
    public static void clearCache() {
        patternCache.clear();
        logger.debug("Pattern cache cleared");
    }

    /**
     * Clear statistics
     */
    public static void clearStatistics() {
        matchStatistics.clear();
        logger.debug("Pattern statistics cleared");
    }

    /**
     * Get cache size
     */
    public static int getCacheSize() {
        return patternCache.size();
    }

    /**
     * Configure cache settings
     */
    public static void configureCaching(boolean enabled, int maxSize) {
        enableCaching = enabled;
        maxCacheSize = maxSize;

        if (!enabled) {
            clearCache();
        }

        logger.info("Pattern caching {}, max size: {}", enabled ? "enabled" : "disabled", maxSize);
    }

    /**
     * Configure statistics collection
     */
    public static void configureStatistics(boolean enabled) {
        enableStatistics = enabled;

        if (!enabled) {
            clearStatistics();
        }

        logger.info("Pattern statistics {}", enabled ? "enabled" : "disabled");
    }

    // === SUPPORTING CLASSES ===

    /**
     * Match result wrapper
     */
    public static class MatchResult {
        private final String fullMatch;
        private final int start;
        private final int end;
        private final List<String> groups;

        public MatchResult(Matcher matcher) {
            this.fullMatch = matcher.group();
            this.start = matcher.start();
            this.end = matcher.end();
            this.groups = new ArrayList<>();

            for (int i = 0; i <= matcher.groupCount(); i++) {
                groups.add(matcher.group(i));
            }
        }

        public String getFullMatch() { return fullMatch; }
        public int getStart() { return start; }
        public int getEnd() { return end; }
        public int getLength() { return end - start; }
        public List<String> getGroups() { return Collections.unmodifiableList(groups); }

        public String getGroup(int index) {
            return index >= 0 && index < groups.size() ? groups.get(index) : null;
        }

        public int getGroupCount() {
            return groups.size() - 1; // Exclude group 0 (full match)
        }

        @Override
        public String toString() {
            return String.format("Match[%d-%d]: %s", start, end, fullMatch);
        }
    }

    /**
     * Javadoc comment structure
     */
    public static class JavadocComment {
        private final String description;
        private final Map<String, List<String>> tags;

        public JavadocComment(String description, Map<String, List<String>> tags) {
            this.description = description;
            this.tags = new HashMap<>(tags);
        }

        public String getDescription() { return description; }
        public Map<String, List<String>> getTags() { return Collections.unmodifiableMap(tags); }

        public List<String> getTag(String tagName) {
            return tags.getOrDefault(tagName, Collections.emptyList());
        }

        public String getFirstTag(String tagName) {
            List<String> values = getTag(tagName);
            return values.isEmpty() ? null : values.get(0);
        }

        public boolean hasTag(String tagName) {
            return tags.containsKey(tagName);
        }
    }

    /**
     * Markdown header structure
     */
    public static class MarkdownHeader {
        private final int level;
        private final String text;

        public MarkdownHeader(int level, String text) {
            this.level = level;
            this.text = text;
        }

        public int getLevel() { return level; }
        public String getText() { return text; }

        @Override
        public String toString() {
            return String.format("H%d: %s", level, text);
        }
    }

    /**
     * Markdown link structure
     */
    public static class MarkdownLink {
        private final String text;
        private final String url;

        public MarkdownLink(String text, String url) {
            this.text = text;
            this.url = url;
        }

        public String getText() { return text; }
        public String getUrl() { return url; }

        @Override
        public String toString() {
            return String.format("[%s](%s)", text, url);
        }
    }

    /**
     * Code block structure
     */
    public static class CodeBlock {
        private final String language;
        private final String code;

        public CodeBlock(String language, String code) {
            this.language = language;
            this.code = code;
        }

        public String getLanguage() { return language; }
        public String getCode() { return code; }

        public boolean hasLanguage() {
            return StringUtils.isNotEmpty(language);
        }

        @Override
        public String toString() {
            return String.format("CodeBlock[%s]: %d chars",
                    language != null ? language : "text",
                    code != null ? code.length() : 0);
        }
    }

    /**
     * Semantic version structure
     */
    public static class SemanticVersion implements Comparable<SemanticVersion> {
        private final int major;
        private final int minor;
        private final int patch;
        private final String prerelease;
        private final String build;

        public SemanticVersion(int major, int minor, int patch, String prerelease, String build) {
            this.major = major;
            this.minor = minor;
            this.patch = patch;
            this.prerelease = prerelease;
            this.build = build;
        }

        public int getMajor() { return major; }
        public int getMinor() { return minor; }
        public int getPatch() { return patch; }
        public String getPrerelease() { return prerelease; }
        public String getBuild() { return build; }

        public boolean isPrerelease() {
            return StringUtils.isNotEmpty(prerelease);
        }

        public boolean hasBuild() {
            return StringUtils.isNotEmpty(build);
        }

        @Override
        public int compareTo(SemanticVersion other) {
            int result = Integer.compare(this.major, other.major);
            if (result != 0) return result;

            result = Integer.compare(this.minor, other.minor);
            if (result != 0) return result;

            result = Integer.compare(this.patch, other.patch);
            if (result != 0) return result;

            // Pre-release versions are less than normal versions
            if (this.isPrerelease() && !other.isPrerelease()) return -1;
            if (!this.isPrerelease() && other.isPrerelease()) return 1;

            if (this.isPrerelease() && other.isPrerelease()) {
                return this.prerelease.compareTo(other.prerelease);
            }

            return 0;
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append(major).append('.').append(minor).append('.').append(patch);

            if (isPrerelease()) {
                sb.append('-').append(prerelease);
            }

            if (hasBuild()) {
                sb.append('+').append(build);
            }

            return sb.toString();
        }
    }

    /**
     * Pattern matching statistics
     */
    public static class MatchStatistics {
        private int totalAttempts = 0;
        private int successfulMatches = 0;
        private long totalTime = 0;

        public synchronized void recordAttempt() {
            totalAttempts++;
        }

        public synchronized void recordMatch() {
            successfulMatches++;
        }

        public synchronized void recordTime(long nanoseconds) {
            totalTime += nanoseconds;
        }

        public int getTotalAttempts() { return totalAttempts; }
        public int getSuccessfulMatches() { return successfulMatches; }
        public int getFailedMatches() { return totalAttempts - successfulMatches; }
        public long getTotalTime() { return totalTime; }

        public double getSuccessRate() {
            return totalAttempts > 0 ? (double) successfulMatches / totalAttempts * 100.0 : 0.0;
        }

        public double getAverageTime() {
            return totalAttempts > 0 ? (double) totalTime / totalAttempts / 1_000_000.0 : 0.0; // ms
        }

        @Override
        public String toString() {
            return String.format("Stats[attempts=%d, success=%d (%.1f%%), avgTime=%.2fms]",
                    totalAttempts, successfulMatches, getSuccessRate(), getAverageTime());
        }
    }

    // === PRIVATE HELPER METHODS ===

    private static void recordMatchAttempt(String pattern) {
        if (enableStatistics) {
            matchStatistics.computeIfAbsent(pattern, k -> new MatchStatistics()).recordAttempt();
        }
    }

    private static void recordMatchResult(String pattern, boolean success) {
        if (enableStatistics && success) {
            matchStatistics.computeIfAbsent(pattern, k -> new MatchStatistics()).recordMatch();
        }
    }

    /**
     * Escape special regex characters
     */
    public static String escapeRegex(String text) {
        if (text == null) {
            return null;
        }

        return text.replaceAll("([\\\\\\[\\]{}()*+?.|^$])", "\\\\$1");
    }

    /**
     * Create pattern for exact string match
     */
    public static Pattern exactMatch(String text) {
        return compile("^" + escapeRegex(text) + "$");
    }

    /**
     * Create pattern for word boundary match
     */
    public static Pattern wordMatch(String word) {
        return compile("\\b" + escapeRegex(word) + "\\b");
    }

    /**
     * Create case-insensitive pattern
     */
    public static Pattern caseInsensitive(String regex) {
        return compile(regex, CASE_INSENSITIVE_FLAGS);
    }

    /**
     * Split text by pattern
     */
    public static String[] split(String text, String regex) {
        return split(text, compile(regex));
    }

    /**
     * Split text by compiled pattern
     */
    public static String[] split(String text, Pattern pattern) {
        if (text == null || pattern == null) {
            return new String[]{text};
        }

        return pattern.split(text);
    }

    /**
     * Count matches in text
     */
    public static int countMatches(String text, String regex) {
        return countMatches(text, compile(regex));
    }

    /**
     * Count matches with compiled pattern
     */
    public static int countMatches(String text, Pattern pattern) {
        if (text == null || pattern == null) {
            return 0;
        }

        int count = 0;
        Matcher matcher = pattern.matcher(text);

        while (matcher.find()) {
            count++;
        }

        return count;
    }
}

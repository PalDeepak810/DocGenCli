package com.docgen.docgen_cli.util;



import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Comprehensive security utilities for DocGenCLI documentation generation.
 * This class provides advanced security operations including input validation,
 * cryptographic functions, secure random generation, XSS prevention,
 * path traversal protection, and comprehensive security hardening utilities.
 *
 * Features:
 * - Input validation and sanitization
 * - Cryptographic operations (hashing, encryption, HMAC)
 * - Secure random generation and token creation
 * - XSS and injection attack prevention
 * - Path traversal and directory traversal protection
 * - Password strength validation and secure hashing
 * - Content Security Policy (CSP) utilities
 * - Security header generation and validation
 * - Safe file handling and validation
 * - Audit logging and security monitoring
 * - Configuration security validation
 * - Secure communication utilities
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public final class SecurityUtils {

    private static final Logger logger = LoggerFactory.getLogger(SecurityUtils.class);

    // === CONSTANTS ===

    // Cryptographic constants
    private static final String DEFAULT_HASH_ALGORITHM = "SHA-256";
    private static final String SECURE_HASH_ALGORITHM = "SHA-512";
    private static final String DEFAULT_HMAC_ALGORITHM = "HmacSHA256";
    private static final String ENCRYPTION_ALGORITHM = "AES";
    private static final String ENCRYPTION_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256";

    // Security configuration
    private static final int DEFAULT_SALT_LENGTH = 32;
    private static final int DEFAULT_IV_LENGTH = 12; // GCM recommended IV length
    private static final int GCM_TAG_LENGTH = 128; // GCM authentication tag length in bits
    private static final int PBKDF2_ITERATIONS = 100000; // OWASP recommended minimum
    private static final int DEFAULT_KEY_LENGTH = 256; // AES-256
    private static final int TOKEN_LENGTH = 32;
    private static final int SESSION_ID_LENGTH = 40;

    // Password policy constants
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int RECOMMENDED_PASSWORD_LENGTH = 12;
    private static final int STRONG_PASSWORD_LENGTH = 16;

    // Input validation limits
    private static final int MAX_INPUT_LENGTH = 10000;
    private static final int MAX_PATH_LENGTH = 4096;
    private static final int MAX_FILENAME_LENGTH = 255;

    // Security patterns
    private static final Pattern XSS_SCRIPT_PATTERN = Pattern.compile(
            "(?i)<script[^>]*>.*?</script>", Pattern.DOTALL
    );
    private static final Pattern XSS_JAVASCRIPT_PATTERN = Pattern.compile(
            "(?i)javascript:|data:|vbscript:", Pattern.CASE_INSENSITIVE
    );
    private static final Pattern XSS_EVENT_PATTERN = Pattern.compile(
            "(?i)on(load|error|click|mouseover|focus|blur|change|submit)\\s*=", Pattern.CASE_INSENSITIVE
    );
    private static final Pattern SQL_INJECTION_PATTERN = Pattern.compile(
            "(?i)(union|select|insert|update|delete|drop|create|alter|exec|execute)\\s",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern PATH_TRAVERSAL_PATTERN = Pattern.compile(
            "(\\.\\./|\\.\\\\|%2e%2e%2f|%2e%2e%5c|\\.\\.%2f|\\.\\.%5c)",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern COMMAND_INJECTION_PATTERN = Pattern.compile(
            "[;&|`$(){}\\[\\]<>]"
    );

    // File validation patterns
    private static final Pattern SAFE_FILENAME_PATTERN = Pattern.compile(
            "^[a-zA-Z0-9._-]+$"
    );
    private static final Set<String> DANGEROUS_EXTENSIONS = Set.of(
            ".exe", ".bat", ".cmd", ".com", ".pif", ".scr", ".vbs", ".js", ".jar", ".war",
            ".ear", ".class", ".jsp", ".asp", ".aspx", ".php", ".pl", ".py", ".rb", ".sh"
    );

    // Safe content types for file uploads
    private static final Set<String> SAFE_CONTENT_TYPES = Set.of(
            "text/plain", "text/css", "text/javascript", "text/html", "text/xml",
            "application/json", "application/xml", "application/pdf",
            "image/jpeg", "image/png", "image/gif", "image/svg+xml",
            "application/zip", "application/gzip", "text/markdown"
    );

    // HTML encoding maps
    private static final Map<String, String> HTML_ENTITIES = Map.of(
            "&", "&amp;",
            "<", "&lt;",
            ">", "&gt;",
            "\"", "&quot;",
            "'", "&#x27;",
            "/", "&#x2F;",
            "`", "&#x60;",
            "=", "&#x3D;"
    );

    // Security headers
    private static final Map<String, String> SECURITY_HEADERS = Map.of(
            "X-Content-Type-Options", "nosniff",
            "X-Frame-Options", "DENY",
            "X-XSS-Protection", "1; mode=block",
            "Strict-Transport-Security", "max-age=31536000; includeSubDomains",
            "Referrer-Policy", "strict-origin-when-cross-origin",
            "Permissions-Policy", "geolocation=(), microphone=(), camera=()"
    );

    // Thread-safe secure random instance
    private static final SecureRandom secureRandom = new SecureRandom();

    // Security configuration cache
    private static final Map<String, Object> securityConfig = new ConcurrentHashMap<>();

    // Private constructor to prevent instantiation
    private SecurityUtils() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // === INPUT VALIDATION ===

    /**
     * Validate and sanitize user input
     */
    public static String validateAndSanitizeInput(String input) {
        return validateAndSanitizeInput(input, MAX_INPUT_LENGTH, true);
    }

    /**
     * Validate and sanitize user input with custom parameters
     */
    public static String validateAndSanitizeInput(String input, int maxLength, boolean allowHtml) {
        if (input == null) {
            return null;
        }

        // Length validation
        if (input.length() > maxLength) {
            logger.warn("Input exceeds maximum length: {} > {}", input.length(), maxLength);
            throw new SecurityException("Input exceeds maximum allowed length");
        }

        // XSS prevention
        String sanitized = preventXSS(input, allowHtml);

        // SQL injection prevention
        if (containsSQLInjection(sanitized)) {
            logger.warn("Potential SQL injection detected in input: {}",
                    input.substring(0, Math.min(50, input.length())));
            throw new SecurityException("Potentially malicious input detected");
        }

        // Command injection prevention
        if (containsCommandInjection(sanitized)) {
            logger.warn("Potential command injection detected in input");
            throw new SecurityException("Potentially dangerous characters detected");
        }

        return sanitized.trim();
    }

    /**
     * Prevent XSS attacks by sanitizing HTML
     */
    public static String preventXSS(String input) {
        return preventXSS(input, false);
    }

    /**
     * Prevent XSS attacks with HTML allowance option
     */
    public static String preventXSS(String input, boolean allowBasicHtml) {
        if (StringUtils.isEmpty(input)) {
            return input;
        }

        String sanitized = input;

        // Remove script tags
        sanitized = XSS_SCRIPT_PATTERN.matcher(sanitized).replaceAll("");

        // Remove javascript: and data: URLs
        sanitized = XSS_JAVASCRIPT_PATTERN.matcher(sanitized).replaceAll("");

        // Remove event handlers
        sanitized = XSS_EVENT_PATTERN.matcher(sanitized).replaceAll("");

        // HTML encode if not allowing HTML
        if (!allowBasicHtml) {
            sanitized = htmlEncode(sanitized);
        } else {
            // Only encode dangerous characters
            sanitized = htmlEncodeDangerous(sanitized);
        }

        return sanitized;
    }

    /**
     * HTML encode all special characters
     */
    public static String htmlEncode(String input) {
        if (StringUtils.isEmpty(input)) {
            return input;
        }

        StringBuilder encoded = new StringBuilder();
        for (char c : input.toCharArray()) {
            String entity = HTML_ENTITIES.get(String.valueOf(c));
            if (entity != null) {
                encoded.append(entity);
            } else if (c > 127) {
                // Encode non-ASCII characters
                encoded.append("&#").append((int) c).append(";");
            } else {
                encoded.append(c);
            }
        }

        return encoded.toString();
    }

    /**
     * HTML encode only dangerous characters
     */
    private static String htmlEncodeDangerous(String input) {
        String encoded = input;
        for (Map.Entry<String, String> entry : HTML_ENTITIES.entrySet()) {
            encoded = encoded.replace(entry.getKey(), entry.getValue());
        }
        return encoded;
    }

    /**
     * URL encode string safely
     */
    public static String urlEncode(String input) {
        if (StringUtils.isEmpty(input)) {
            return input;
        }

        try {
            return URLEncoder.encode(input, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            logger.error("Failed to URL encode string", e);
            return input;
        }
    }

    /**
     * URL decode string safely
     */
    public static String urlDecode(String input) {
        if (StringUtils.isEmpty(input)) {
            return input;
        }

        try {
            return URLDecoder.decode(input, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            logger.error("Failed to URL decode string", e);
            return input;
        }
    }

    // === PATH VALIDATION ===

    /**
     * Validate file path for security issues
     */
    public static String validateFilePath(String filePath) {
        if (StringUtils.isEmpty(filePath)) {
            throw new SecurityException("File path cannot be null or empty");
        }

        if (filePath.length() > MAX_PATH_LENGTH) {
            throw new SecurityException("File path exceeds maximum length");
        }

        // Check for path traversal
        if (containsPathTraversal(filePath)) {
            logger.warn("Path traversal attempt detected: {}", filePath);
            throw new SecurityException("Path traversal attempt detected");
        }

        // Normalize path
        String normalized = filePath.replace("\\", "/");
        normalized = normalized.replaceAll("/+", "/");

        // Remove leading path separators for relative paths
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }

        return normalized;
    }

    /**
     * Validate filename for security
     */
    public static String validateFileName(String fileName) {
        if (StringUtils.isEmpty(fileName)) {
            throw new SecurityException("Filename cannot be null or empty");
        }

        if (fileName.length() > MAX_FILENAME_LENGTH) {
            throw new SecurityException("Filename exceeds maximum length");
        }

        // Check for dangerous patterns
        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            throw new SecurityException("Invalid characters in filename");
        }

        // Check for dangerous extensions
        String lowerFileName = fileName.toLowerCase();
        for (String dangerousExt : DANGEROUS_EXTENSIONS) {
            if (lowerFileName.endsWith(dangerousExt)) {
                logger.warn("Dangerous file extension detected: {}", fileName);
                throw new SecurityException("File type not allowed");
            }
        }

        // Validate against safe filename pattern
        if (!SAFE_FILENAME_PATTERN.matcher(fileName).matches()) {
            throw new SecurityException("Filename contains invalid characters");
        }

        return fileName;
    }

    /**
     * Validate content type for file uploads
     */
    public static boolean isValidContentType(String contentType) {
        if (StringUtils.isEmpty(contentType)) {
            return false;
        }

        String baseType = contentType.toLowerCase().split(";")[0].trim();
        return SAFE_CONTENT_TYPES.contains(baseType);
    }

    // === CRYPTOGRAPHIC OPERATIONS ===

    /**
     * Generate secure hash using SHA-256
     */
    public static String hash(String input) {
        return hash(input, DEFAULT_HASH_ALGORITHM);
    }

    /**
     * Generate secure hash using specified algorithm
     */
    public static String hash(String input, String algorithm) {
        if (StringUtils.isEmpty(input)) {
            throw new IllegalArgumentException("Input cannot be null or empty");
        }

        try {
            MessageDigest digest = MessageDigest.getInstance(algorithm);
            byte[] hashBytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            logger.error("Hash algorithm not available: {}", algorithm, e);
            throw new SecurityException("Hash algorithm not available", e);
        }
    }

    /**
     * Generate secure hash with salt
     */
    public static HashedPassword hashWithSalt(String password) {
        return hashWithSalt(password, generateSalt(), PBKDF2_ITERATIONS);
    }

    /**
     * Generate secure hash with custom salt and iterations
     */
    public static HashedPassword hashWithSalt(String password, byte[] salt, int iterations) {
        if (StringUtils.isEmpty(password)) {
            throw new IllegalArgumentException("Password cannot be null or empty");
        }

        try {
            KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, DEFAULT_KEY_LENGTH);
            javax.crypto.SecretKeyFactory factory = javax.crypto.SecretKeyFactory.getInstance(PBKDF2_ALGORITHM);
            byte[] hash = factory.generateSecret(spec).getEncoded();

            return new HashedPassword(bytesToHex(hash), bytesToHex(salt), iterations, PBKDF2_ALGORITHM);
        } catch (Exception e) {
            logger.error("Failed to hash password", e);
            throw new SecurityException("Password hashing failed", e);
        }
    }

    /**
     * Verify password against hash
     */
    public static boolean verifyPassword(String password, HashedPassword hashedPassword) {
        if (StringUtils.isEmpty(password) || hashedPassword == null) {
            return false;
        }

        try {
            byte[] salt = hexToBytes(hashedPassword.getSalt());
            HashedPassword testHash = hashWithSalt(password, salt, hashedPassword.getIterations());

            // Use constant-time comparison to prevent timing attacks
            return constantTimeEquals(hashedPassword.getHash(), testHash.getHash());
        } catch (Exception e) {
            logger.error("Password verification failed", e);
            return false;
        }
    }

    /**
     * Generate HMAC signature
     */
    public static String generateHMAC(String message, String secretKey) {
        return generateHMAC(message, secretKey, DEFAULT_HMAC_ALGORITHM);
    }

    /**
     * Generate HMAC with specified algorithm
     */
    public static String generateHMAC(String message, String secretKey, String algorithm) {
        if (StringUtils.isEmpty(message) || StringUtils.isEmpty(secretKey)) {
            throw new IllegalArgumentException("Message and secret key cannot be null or empty");
        }

        try {
            SecretKeySpec secretKeySpec = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), algorithm);
            Mac mac = Mac.getInstance(algorithm);
            mac.init(secretKeySpec);
            byte[] hmacBytes = mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hmacBytes);
        } catch (Exception e) {
            logger.error("HMAC generation failed", e);
            throw new SecurityException("HMAC generation failed", e);
        }
    }

    /**
     * Verify HMAC signature
     */
    public static boolean verifyHMAC(String message, String secretKey, String signature) {
        if (StringUtils.isEmpty(signature)) {
            return false;
        }

        try {
            String expectedSignature = generateHMAC(message, secretKey);
            return constantTimeEquals(signature, expectedSignature);
        } catch (Exception e) {
            logger.error("HMAC verification failed", e);
            return false;
        }
    }

    /**
     * Encrypt data using AES-GCM
     */
    public static EncryptionResult encrypt(String plaintext, String password) {
        if (StringUtils.isEmpty(plaintext) || StringUtils.isEmpty(password)) {
            throw new IllegalArgumentException("Plaintext and password cannot be null or empty");
        }

        try {
            // Generate salt and derive key
            byte[] salt = generateSalt();
            SecretKey key = deriveKeyFromPassword(password, salt);

            // Generate IV
            byte[] iv = new byte[DEFAULT_IV_LENGTH];
            secureRandom.nextBytes(iv);

            // Encrypt
            Cipher cipher = Cipher.getInstance(ENCRYPTION_TRANSFORMATION);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.ENCRYPT_MODE, key, parameterSpec);

            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            return new EncryptionResult(
                    bytesToHex(ciphertext),
                    bytesToHex(salt),
                    bytesToHex(iv),
                    ENCRYPTION_TRANSFORMATION
            );
        } catch (Exception e) {
            logger.error("Encryption failed", e);
            throw new SecurityException("Encryption failed", e);
        }
    }

    /**
     * Decrypt data using AES-GCM
     */
    public static String decrypt(EncryptionResult encryptionResult, String password) {
        if (encryptionResult == null || StringUtils.isEmpty(password)) {
            throw new IllegalArgumentException("Encryption result and password cannot be null or empty");
        }

        try {
            // Parse components
            byte[] ciphertext = hexToBytes(encryptionResult.getCiphertext());
            byte[] salt = hexToBytes(encryptionResult.getSalt());
            byte[] iv = hexToBytes(encryptionResult.getIv());

            // Derive key
            SecretKey key = deriveKeyFromPassword(password, salt);

            // Decrypt
            Cipher cipher = Cipher.getInstance(ENCRYPTION_TRANSFORMATION);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, key, parameterSpec);

            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (Exception e) {
            logger.error("Decryption failed", e);
            throw new SecurityException("Decryption failed", e);
        }
    }

    // === SECURE RANDOM GENERATION ===

    /**
     * Generate cryptographically secure random token
     */
    public static String generateSecureToken() {
        return generateSecureToken(TOKEN_LENGTH);
    }

    /**
     * Generate secure token with specified length
     */
    public static String generateSecureToken(int length) {
        byte[] tokenBytes = new byte[length];
        secureRandom.nextBytes(tokenBytes);
        return bytesToHex(tokenBytes);
    }

    /**
     * Generate secure session ID
     */
    public static String generateSessionId() {
        return generateSecureToken(SESSION_ID_LENGTH);
    }

    /**
     * Generate secure salt
     */
    public static byte[] generateSalt() {
        byte[] salt = new byte[DEFAULT_SALT_LENGTH];
        secureRandom.nextBytes(salt);
        return salt;
    }

    /**
     * Generate secure random string with custom character set
     */
    public static String generateSecureRandomString(int length, String characterSet) {
        if (length <= 0 || StringUtils.isEmpty(characterSet)) {
            throw new IllegalArgumentException("Invalid length or character set");
        }

        StringBuilder result = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            int randomIndex = secureRandom.nextInt(characterSet.length());
            result.append(characterSet.charAt(randomIndex));
        }

        return result.toString();
    }

    /**
     * Generate secure API key
     */
    public static String generateApiKey() {
        String charset = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        return generateSecureRandomString(32, charset);
    }

    // === PASSWORD VALIDATION ===

    /**
     * Validate password strength
     */
    public static PasswordStrength validatePasswordStrength(String password) {
        if (StringUtils.isEmpty(password)) {
            return new PasswordStrength(PasswordStrengthLevel.VERY_WEAK, "Password cannot be empty");
        }

        List<String> issues = new ArrayList<>();
        int score = 0;

        // Length checks
        if (password.length() < MIN_PASSWORD_LENGTH) {
            issues.add("Password must be at least " + MIN_PASSWORD_LENGTH + " characters long");
        } else if (password.length() >= STRONG_PASSWORD_LENGTH) {
            score += 2;
        } else if (password.length() >= RECOMMENDED_PASSWORD_LENGTH) {
            score += 1;
        }

        // Character type checks
        boolean hasLower = password.chars().anyMatch(Character::isLowerCase);
        boolean hasUpper = password.chars().anyMatch(Character::isUpperCase);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        boolean hasSpecial = password.chars().anyMatch(c -> "!@#$%^&*()_+-=[]{}|;:,.<>?".indexOf(c) >= 0);

        if (hasLower) score++;
        else issues.add("Password should contain lowercase letters");

        if (hasUpper) score++;
        else issues.add("Password should contain uppercase letters");

        if (hasDigit) score++;
        else issues.add("Password should contain numbers");

        if (hasSpecial) score++;
        else issues.add("Password should contain special characters");

        // Common pattern checks
        if (isCommonPassword(password)) {
            issues.add("Password is too common");
            score -= 2;
        }

        if (hasSequentialCharacters(password)) {
            issues.add("Password contains sequential characters");
            score -= 1;
        }

        if (hasRepeatingCharacters(password)) {
            issues.add("Password contains too many repeating characters");
            score -= 1;
        }

        // Determine strength level
        PasswordStrengthLevel level;
        if (!issues.isEmpty() && score < 3) {
            level = PasswordStrengthLevel.VERY_WEAK;
        } else if (score < 4) {
            level = PasswordStrengthLevel.WEAK;
        } else if (score < 6) {
            level = PasswordStrengthLevel.MEDIUM;
        } else if (score < 7) {
            level = PasswordStrengthLevel.STRONG;
        } else {
            level = PasswordStrengthLevel.VERY_STRONG;
        }

        return new PasswordStrength(level, String.join("; ", issues));
    }

    /**
     * Generate secure password
     */
    public static String generateSecurePassword(int length) {
        if (length < MIN_PASSWORD_LENGTH) {
            length = RECOMMENDED_PASSWORD_LENGTH;
        }

        String lowercase = "abcdefghijklmnopqrstuvwxyz";
        String uppercase = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        String digits = "0123456789";
        String special = "!@#$%^&*()_+-=[]{}|;:,.<>?";
        String allChars = lowercase + uppercase + digits + special;

        StringBuilder password = new StringBuilder(length);

        // Ensure at least one character from each category
        password.append(lowercase.charAt(secureRandom.nextInt(lowercase.length())));
        password.append(uppercase.charAt(secureRandom.nextInt(uppercase.length())));
        password.append(digits.charAt(secureRandom.nextInt(digits.length())));
        password.append(special.charAt(secureRandom.nextInt(special.length())));

        // Fill remaining length with random characters
        for (int i = 4; i < length; i++) {
            password.append(allChars.charAt(secureRandom.nextInt(allChars.length())));
        }

        // Shuffle the password
        return shuffleString(password.toString());
    }

    // === SECURITY HEADERS ===

    /**
     * Get recommended security headers
     */
    public static Map<String, String> getSecurityHeaders() {
        return new HashMap<>(SECURITY_HEADERS);
    }

    /**
     * Generate Content Security Policy header
     */
    public static String generateCSP(CSPPolicy policy) {
        if (policy == null) {
            policy = CSPPolicy.createDefault();
        }

        List<String> directives = new ArrayList<>();

        if (!policy.getDefaultSrc().isEmpty()) {
            directives.add("default-src " + String.join(" ", policy.getDefaultSrc()));
        }
        if (!policy.getScriptSrc().isEmpty()) {
            directives.add("script-src " + String.join(" ", policy.getScriptSrc()));
        }
        if (!policy.getStyleSrc().isEmpty()) {
            directives.add("style-src " + String.join(" ", policy.getStyleSrc()));
        }
        if (!policy.getImgSrc().isEmpty()) {
            directives.add("img-src " + String.join(" ", policy.getImgSrc()));
        }
        if (!policy.getConnectSrc().isEmpty()) {
            directives.add("connect-src " + String.join(" ", policy.getConnectSrc()));
        }
        if (!policy.getFontSrc().isEmpty()) {
            directives.add("font-src " + String.join(" ", policy.getFontSrc()));
        }
        if (!policy.getObjectSrc().isEmpty()) {
            directives.add("object-src " + String.join(" ", policy.getObjectSrc()));
        }
        if (!policy.getMediaSrc().isEmpty()) {
            directives.add("media-src " + String.join(" ", policy.getMediaSrc()));
        }
        if (!policy.getFrameSrc().isEmpty()) {
            directives.add("frame-src " + String.join(" ", policy.getFrameSrc()));
        }

        return String.join("; ", directives);
    }

    // === SECURITY AUDITING ===

    /**
     * Log security event
     */
    public static void logSecurityEvent(SecurityEventType eventType, String message, String userContext) {
        Map<String, Object> event = new HashMap<>();
        event.put("timestamp", System.currentTimeMillis());
        event.put("type", eventType.name());
        event.put("message", message);
        event.put("user", userContext);
        event.put("thread", Thread.currentThread().getName());

        switch (eventType) {
            case AUTHENTICATION_FAILURE:
            case AUTHORIZATION_FAILURE:
            case SUSPICIOUS_ACTIVITY:
            case SECURITY_VIOLATION:
                logger.warn("SECURITY EVENT [{}]: {} (User: {})", eventType, message, userContext);
                break;
            case AUTHENTICATION_SUCCESS:
            case AUTHORIZATION_SUCCESS:
                logger.info("Security event [{}]: {} (User: {})", eventType, message, userContext);
                break;
            default:
                logger.debug("Security event [{}]: {} (User: {})", eventType, message, userContext);
        }

        // Store in security audit log
        storeSecurityEvent(event);
    }

    /**
     * Get security configuration
     */
    public static Object getSecurityConfig(String key) {
        return securityConfig.get(key);
    }

    /**
     * Set security configuration
     */
    public static void setSecurityConfig(String key, Object value) {
        securityConfig.put(key, value);
        logger.debug("Updated security configuration: {} = {}", key, value);
    }

    // === SUPPORTING CLASSES ===

    /**
     * Hashed password result
     */
    public static class HashedPassword {
        private final String hash;
        private final String salt;
        private final int iterations;
        private final String algorithm;

        public HashedPassword(String hash, String salt, int iterations, String algorithm) {
            this.hash = hash;
            this.salt = salt;
            this.iterations = iterations;
            this.algorithm = algorithm;
        }

        public String getHash() { return hash; }
        public String getSalt() { return salt; }
        public int getIterations() { return iterations; }
        public String getAlgorithm() { return algorithm; }
    }

    /**
     * Encryption result
     */
    public static class EncryptionResult {
        private final String ciphertext;
        private final String salt;
        private final String iv;
        private final String algorithm;

        public EncryptionResult(String ciphertext, String salt, String iv, String algorithm) {
            this.ciphertext = ciphertext;
            this.salt = salt;
            this.iv = iv;
            this.algorithm = algorithm;
        }

        public String getCiphertext() { return ciphertext; }
        public String getSalt() { return salt; }
        public String getIv() { return iv; }
        public String getAlgorithm() { return algorithm; }
    }

    /**
     * Password strength assessment
     */
    public static class PasswordStrength {
        private final PasswordStrengthLevel level;
        private final String feedback;

        public PasswordStrength(PasswordStrengthLevel level, String feedback) {
            this.level = level;
            this.feedback = feedback;
        }

        public PasswordStrengthLevel getLevel() { return level; }
        public String getFeedback() { return feedback; }
        public boolean isAcceptable() { return level.ordinal() >= PasswordStrengthLevel.MEDIUM.ordinal(); }
    }

    /**
     * Content Security Policy builder
     */
    public static class CSPPolicy {
        private final Set<String> defaultSrc = new HashSet<>();
        private final Set<String> scriptSrc = new HashSet<>();
        private final Set<String> styleSrc = new HashSet<>();
        private final Set<String> imgSrc = new HashSet<>();
        private final Set<String> connectSrc = new HashSet<>();
        private final Set<String> fontSrc = new HashSet<>();
        private final Set<String> objectSrc = new HashSet<>();
        private final Set<String> mediaSrc = new HashSet<>();
        private final Set<String> frameSrc = new HashSet<>();

        public static CSPPolicy createDefault() {
            CSPPolicy policy = new CSPPolicy();
            policy.defaultSrc.add("'self'");
            policy.scriptSrc.addAll(Arrays.asList("'self'", "'unsafe-inline'"));
            policy.styleSrc.addAll(Arrays.asList("'self'", "'unsafe-inline'"));
            policy.imgSrc.addAll(Arrays.asList("'self'", "data:"));
            policy.connectSrc.add("'self'");
            policy.fontSrc.addAll(Arrays.asList("'self'", "data:"));
            policy.objectSrc.add("'none'");
            policy.frameSrc.add("'none'");
            return policy;
        }

        public static CSPPolicy createStrict() {
            CSPPolicy policy = new CSPPolicy();
            policy.defaultSrc.add("'none'");
            policy.scriptSrc.add("'self'");
            policy.styleSrc.add("'self'");
            policy.imgSrc.addAll(Arrays.asList("'self'", "data:"));
            policy.connectSrc.add("'self'");
            policy.fontSrc.add("'self'");
            policy.objectSrc.add("'none'");
            policy.frameSrc.add("'none'");
            return policy;
        }

        // Getters
        public Set<String> getDefaultSrc() { return defaultSrc; }
        public Set<String> getScriptSrc() { return scriptSrc; }
        public Set<String> getStyleSrc() { return styleSrc; }
        public Set<String> getImgSrc() { return imgSrc; }
        public Set<String> getConnectSrc() { return connectSrc; }
        public Set<String> getFontSrc() { return fontSrc; }
        public Set<String> getObjectSrc() { return objectSrc; }
        public Set<String> getMediaSrc() { return mediaSrc; }
        public Set<String> getFrameSrc() { return frameSrc; }

        // Fluent API
        public CSPPolicy addDefaultSrc(String... sources) {
            defaultSrc.addAll(Arrays.asList(sources));
            return this;
        }

        public CSPPolicy addScriptSrc(String... sources) {
            scriptSrc.addAll(Arrays.asList(sources));
            return this;
        }

        public CSPPolicy addStyleSrc(String... sources) {
            styleSrc.addAll(Arrays.asList(sources));
            return this;
        }
    }

    // === ENUMS ===

    public enum PasswordStrengthLevel {
        VERY_WEAK, WEAK, MEDIUM, STRONG, VERY_STRONG
    }

    public enum SecurityEventType {
        AUTHENTICATION_SUCCESS,
        AUTHENTICATION_FAILURE,
        AUTHORIZATION_SUCCESS,
        AUTHORIZATION_FAILURE,
        INPUT_VALIDATION_FAILURE,
        SUSPICIOUS_ACTIVITY,
        SECURITY_VIOLATION,
        CONFIGURATION_CHANGE,
        AUDIT_EVENT
    }

    // === PRIVATE HELPER METHODS ===

    private static boolean containsSQLInjection(String input) {
        return SQL_INJECTION_PATTERN.matcher(input).find();
    }

    private static boolean containsCommandInjection(String input) {
        return COMMAND_INJECTION_PATTERN.matcher(input).find();
    }

    private static boolean containsPathTraversal(String input) {
        return PATH_TRAVERSAL_PATTERN.matcher(input).find();
    }

    private static SecretKey deriveKeyFromPassword(String password, byte[] salt) throws Exception {
        KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, DEFAULT_KEY_LENGTH);
        javax.crypto.SecretKeyFactory factory = javax.crypto.SecretKeyFactory.getInstance(PBKDF2_ALGORITHM);
        byte[] keyBytes = factory.generateSecret(spec).getEncoded();
        return new SecretKeySpec(keyBytes, ENCRYPTION_ALGORITHM);
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }

    private static byte[] hexToBytes(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return a == b;
        }

        if (a.length() != b.length()) {
            return false;
        }

        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }

        return result == 0;
    }

    private static boolean isCommonPassword(String password) {
        Set<String> commonPasswords = Set.of(
                "password", "123456", "password123", "admin", "qwerty",
                "letmein", "welcome", "monkey", "dragon", "123456789"
        );
        return commonPasswords.contains(password.toLowerCase());
    }

    private static boolean hasSequentialCharacters(String password) {
        for (int i = 0; i < password.length() - 2; i++) {
            char c1 = password.charAt(i);
            char c2 = password.charAt(i + 1);
            char c3 = password.charAt(i + 2);

            if (c2 == c1 + 1 && c3 == c2 + 1) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasRepeatingCharacters(String password) {
        Map<Character, Integer> charCount = new HashMap<>();
        for (char c : password.toCharArray()) {
            charCount.merge(c, 1, Integer::sum);
        }

        return charCount.values().stream().anyMatch(count -> count > password.length() / 2);
    }

    private static String shuffleString(String input) {
        List<Character> characters = input.chars().mapToObj(c -> (char) c).collect(Collectors.toList());
        Collections.shuffle(characters, secureRandom);
        return characters.stream().map(String::valueOf).collect(Collectors.joining());
    }

    private static void storeSecurityEvent(Map<String, Object> event) {
        // In a real implementation, this would store to a secure audit log
        // For now, we just ensure it's logged appropriately
        logger.trace("Security audit event stored: {}", event);
    }
}
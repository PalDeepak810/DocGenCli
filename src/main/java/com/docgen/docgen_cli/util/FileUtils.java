package com.docgen.docgen_cli.util;



import com.docgen.docgen_cli.exception.*;
import com.docgen.docgen_cli.modals.*;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Comprehensive file system utilities for DocGenCLI documentation generation.
 * This class provides advanced file operations with robust error handling,
 * performance optimization, security validation, and detailed logging.
 *
 * Features:
 * - Advanced file I/O operations with error handling
 * - Directory tree operations and management
 * - File content manipulation and encoding detection
 * - Path resolution and validation utilities
 * - File system monitoring and change detection
 * - Backup and versioning support
 * - Compression and archiving utilities
 * - Security and permission management
 * - Performance-optimized bulk operations
 * - Cross-platform compatibility handling
 * - Atomic file operations and transactions
 * - File metadata extraction and analysis
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public final class FileUtils {

    private static final Logger logger = LoggerFactory.getLogger(FileUtils.class);

    // === CONSTANTS ===

    private static final int DEFAULT_BUFFER_SIZE = 8192;
    private static final int LARGE_BUFFER_SIZE = 65536;
    private static final long LARGE_FILE_THRESHOLD = 10 * 1024 * 1024; // 10MB
    private static final String BACKUP_SUFFIX = ".backup";
    private static final String TEMP_PREFIX = "docgen-";
    private static final String TEMP_SUFFIX = ".tmp";

    // Common file extensions
    private static final Set<String> TEXT_FILE_EXTENSIONS = Set.of(
            ".txt", ".md", ".rst", ".adoc", ".html", ".htm", ".xml", ".json",
            ".yaml", ".yml", ".properties", ".ini", ".conf", ".cfg", ".log",
            ".java", ".js", ".ts", ".css", ".scss", ".sass", ".less", ".sql",
            ".py", ".rb", ".php", ".go", ".rs", ".c", ".cpp", ".h", ".hpp"
    );

    private static final Set<String> BINARY_FILE_EXTENSIONS = Set.of(
            ".jpg", ".jpeg", ".png", ".gif", ".bmp", ".ico", ".svg", ".webp",
            ".pdf", ".doc", ".docx", ".xls", ".xlsx", ".ppt", ".pptx",
            ".zip", ".tar", ".gz", ".7z", ".rar", ".jar", ".war", ".ear"
    );

    private static final Map<String, String> MIME_TYPE_MAP = Map.of(
            ".html", "text/html",
            ".css", "text/css",
            ".js", "application/javascript",
            ".json", "application/json",
            ".xml", "application/xml",
            ".pdf", "application/pdf",
            ".png", "image/png",
            ".jpg", "image/jpeg",
            ".jpeg", "image/jpeg",
            ".svg", "image/svg+xml"
    );

    // Security patterns
    private static final Pattern UNSAFE_PATH_PATTERN = Pattern.compile(
            ".*(\\.\\./|\\\\\\.\\.\\\\|\\.\\./\\.\\.|\\.\\\\\\.\\.\\\\).*"
    );

    private static final Pattern UNSAFE_FILE_PATTERN = Pattern.compile(
            ".*(\\$\\{|<%|<\\?|javascript:|data:|vbscript:).*",
            Pattern.CASE_INSENSITIVE
    );

    // Performance monitoring
    private static final Map<String, AtomicLong> operationCounters = new ConcurrentHashMap<>();
    private static final Map<String, AtomicLong> operationTimings = new ConcurrentHashMap<>();

    // Private constructor to prevent instantiation
    private FileUtils() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // === FILE READING OPERATIONS ===

    /**
     * Read file content as string with automatic encoding detection
     */
    public static String readFileToString(Path filePath) throws DocGenException {
        return readFileToString(filePath, null);
    }

    /**
     * Read file content as string with specified encoding
     */
    public static String readFileToString(Path filePath, Charset charset) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("readFileToString");

        try {
            validateFilePath(filePath);
            validateFileExists(filePath);
            validateFileReadable(filePath);

            // Detect charset if not specified
            if (charset == null) {
                charset = detectCharset(filePath);
            }

            // Choose optimal reading strategy based on file size
            long fileSize = Files.size(filePath);
            String content;

            if (fileSize > LARGE_FILE_THRESHOLD) {
                content = readLargeFile(filePath, charset);
            } else {
                content = Files.readString(filePath, charset);
            }

            logger.debug("Read file: {} ({} bytes, {} encoding)",
                    filePath, fileSize, charset.displayName());

            return content;

        } catch (IOException e) {
            throw DocGenException.fileIOError(filePath.toString(), "read", e);
        } finally {
            recordOperationTiming("readFileToString", startTime);
        }
    }

    /**
     * Read file content as lines with automatic encoding detection
     */
    public static List<String> readFileToLines(Path filePath) throws DocGenException {
        return readFileToLines(filePath, null);
    }

    /**
     * Read file content as lines with specified encoding
     */
    public static List<String> readFileToLines(Path filePath, Charset charset) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("readFileToLines");

        try {
            validateFilePath(filePath);
            validateFileExists(filePath);
            validateFileReadable(filePath);

            if (charset == null) {
                charset = detectCharset(filePath);
            }

            List<String> lines = Files.readAllLines(filePath, charset);

            logger.debug("Read file to lines: {} ({} lines, {} encoding)",
                    filePath, lines.size(), charset.displayName());

            return lines;

        } catch (IOException e) {
            throw DocGenException.fileIOError(filePath.toString(), "read", e);
        } finally {
            recordOperationTiming("readFileToLines", startTime);
        }
    }

    /**
     * Read binary file content
     */
    public static byte[] readFileToByteArray(Path filePath) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("readFileToByteArray");

        try {
            validateFilePath(filePath);
            validateFileExists(filePath);
            validateFileReadable(filePath);

            byte[] content = Files.readAllBytes(filePath);

            logger.debug("Read binary file: {} ({} bytes)", filePath, content.length);

            return content;

        } catch (IOException e) {
            throw DocGenException.fileIOError(filePath.toString(), "read", e);
        } finally {
            recordOperationTiming("readFileToByteArray", startTime);
        }
    }

    // === FILE WRITING OPERATIONS ===

    /**
     * Write string content to file with UTF-8 encoding
     */
    public static void writeStringToFile(Path filePath, String content) throws DocGenException {
        writeStringToFile(filePath, content, StandardCharsets.UTF_8);
    }

    /**
     * Write string content to file with specified encoding
     */
    public static void writeStringToFile(Path filePath, String content, Charset charset) throws DocGenException {
        writeStringToFile(filePath, content, charset, false);
    }

    /**
     * Write string content to file with options
     */
    public static void writeStringToFile(Path filePath, String content, Charset charset,
                                         boolean append) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("writeStringToFile");

        try {
            validateFilePath(filePath);
            ensureDirectoryExists(filePath.getParent());

            // Create backup if file exists and not appending
            if (!append && Files.exists(filePath) && Files.size(filePath) > 0) {
                createBackup(filePath);
            }

            // Choose write options
            Set<StandardOpenOption> options = new HashSet<>();
            options.add(StandardOpenOption.CREATE);
            if (append) {
                options.add(StandardOpenOption.APPEND);
            } else {
                options.add(StandardOpenOption.TRUNCATE_EXISTING);
            }

            // Atomic write for safety
            if (!append && content.length() > 1000) {
                writeAtomically(filePath, content, charset);
            } else {
                Files.writeString(filePath, content, charset, options.toArray(new StandardOpenOption[0]));
            }

            logger.debug("Wrote file: {} ({} bytes, {} encoding, append: {})",
                    filePath, content.getBytes(charset).length, charset.displayName(), append);

        } catch (IOException e) {
            throw DocGenException.fileIOError(filePath.toString(), "write", e);
        } finally {
            recordOperationTiming("writeStringToFile", startTime);
        }
    }

    /**
     * Write lines to file
     */
    public static void writeLinesToFile(Path filePath, List<String> lines) throws DocGenException {
        writeLinesToFile(filePath, lines, StandardCharsets.UTF_8);
    }

    /**
     * Write lines to file with specified encoding
     */
    public static void writeLinesToFile(Path filePath, List<String> lines, Charset charset) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("writeLinesToFile");

        try {
            validateFilePath(filePath);
            ensureDirectoryExists(filePath.getParent());

            if (Files.exists(filePath)) {
                createBackup(filePath);
            }

            Files.write(filePath, lines, charset, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING);

            logger.debug("Wrote lines to file: {} ({} lines, {} encoding)",
                    filePath, lines.size(), charset.displayName());

        } catch (IOException e) {
            throw DocGenException.fileIOError(filePath.toString(), "write", e);
        } finally {
            recordOperationTiming("writeLinesToFile", startTime);
        }
    }

    /**
     * Write byte array to file
     */
    public static void writeByteArrayToFile(Path filePath, byte[] data) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("writeByteArrayToFile");

        try {
            validateFilePath(filePath);
            ensureDirectoryExists(filePath.getParent());

            if (Files.exists(filePath)) {
                createBackup(filePath);
            }

            Files.write(filePath, data, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING);

            logger.debug("Wrote binary file: {} ({} bytes)", filePath, data.length);

        } catch (IOException e) {
            throw DocGenException.fileIOError(filePath.toString(), "write", e);
        } finally {
            recordOperationTiming("writeByteArrayToFile", startTime);
        }
    }

    // === DIRECTORY OPERATIONS ===

    /**
     * Create directory with parents if they don't exist
     */
    public static void createDirectories(Path dirPath) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("createDirectories");

        try {
            validateFilePath(dirPath);

            if (!Files.exists(dirPath)) {
                Files.createDirectories(dirPath);
                logger.debug("Created directories: {}", dirPath);
            }

        } catch (IOException e) {
            throw DocGenException.fileIOError(dirPath.toString(), "create directory", e);
        } finally {
            recordOperationTiming("createDirectories", startTime);
        }
    }

    /**
     * List directory contents with filtering
     */
    public static List<Path> listDirectory(Path dirPath, Predicate<Path> filter) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("listDirectory");

        try {
            validateFilePath(dirPath);
            validateDirectoryExists(dirPath);

            List<Path> contents;
            try (Stream<Path> stream = Files.list(dirPath)) {
                contents = stream
                        .filter(filter != null ? filter : path -> true)
                        .collect(Collectors.toList());
            }

            logger.debug("Listed directory: {} ({} items)", dirPath, contents.size());

            return contents;

        } catch (IOException e) {
            throw DocGenException.fileIOError(dirPath.toString(), "list directory", e);
        } finally {
            recordOperationTiming("listDirectory", startTime);
        }
    }

    /**
     * Walk directory tree with filtering
     */
    public static List<Path> walkDirectory(Path dirPath, Predicate<Path> filter,
                                           boolean followLinks) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("walkDirectory");

        try {
            validateFilePath(dirPath);
            validateDirectoryExists(dirPath);

            Set<FileVisitOption> options = followLinks ?
                    Set.of(FileVisitOption.FOLLOW_LINKS) : Set.of();

            List<Path> contents;
            try (Stream<Path> stream = Files.walk(dirPath, options.toArray(new FileVisitOption[0]))) {
                contents = stream
                        .filter(filter != null ? filter : path -> true)
                        .collect(Collectors.toList());
            }

            logger.debug("Walked directory tree: {} ({} items)", dirPath, contents.size());

            return contents;

        } catch (IOException e) {
            throw DocGenException.fileIOError(dirPath.toString(), "walk directory", e);
        } finally {
            recordOperationTiming("walkDirectory", startTime);
        }
    }

    /**
     * Copy directory recursively
     */
    public static void copyDirectory(Path sourceDir, Path targetDir) throws DocGenException {
        copyDirectory(sourceDir, targetDir, false);
    }

    /**
     * Copy directory recursively with overwrite option
     */
    public static void copyDirectory(Path sourceDir, Path targetDir,
                                     boolean overwrite) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("copyDirectory");

        try {
            validateFilePath(sourceDir);
            validateFilePath(targetDir);
            validateDirectoryExists(sourceDir);

            CopyOption[] options = overwrite ?
                    new CopyOption[]{StandardCopyOption.REPLACE_EXISTING} :
                    new CopyOption[0];

            AtomicLong copiedFiles = new AtomicLong(0);
            AtomicLong copiedBytes = new AtomicLong(0);

            Files.walkFileTree(sourceDir, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                    Path targetPath = targetDir.resolve(sourceDir.relativize(dir));
                    if (!Files.exists(targetPath)) {
                        Files.createDirectories(targetPath);
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Path targetPath = targetDir.resolve(sourceDir.relativize(file));
                    Files.copy(file, targetPath, options);
                    copiedFiles.incrementAndGet();
                    copiedBytes.addAndGet(attrs.size());
                    return FileVisitResult.CONTINUE;
                }
            });

            logger.info("Copied directory: {} -> {} ({} files, {} bytes)",
                    sourceDir, targetDir, copiedFiles.get(), copiedBytes.get());

        } catch (IOException e) {
            throw DocGenException.fileIOError(sourceDir.toString(), "copy directory", e);
        } finally {
            recordOperationTiming("copyDirectory", startTime);
        }
    }

    /**
     * Delete directory recursively
     */
    public static void deleteDirectory(Path dirPath) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("deleteDirectory");

        try {
            validateFilePath(dirPath);

            if (!Files.exists(dirPath)) {
                return;
            }

            AtomicLong deletedFiles = new AtomicLong(0);

            Files.walkFileTree(dirPath, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Files.delete(file);
                    deletedFiles.incrementAndGet();
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                    Files.delete(dir);
                    return FileVisitResult.CONTINUE;
                }
            });

            logger.info("Deleted directory: {} ({} files)", dirPath, deletedFiles.get());

        } catch (IOException e) {
            throw DocGenException.fileIOError(dirPath.toString(), "delete directory", e);
        } finally {
            recordOperationTiming("deleteDirectory", startTime);
        }
    }

    // === FILE OPERATIONS ===

    /**
     * Copy single file
     */
    public static void copyFile(Path source, Path target) throws DocGenException {
        copyFile(source, target, false);
    }

    /**
     * Copy single file with overwrite option
     */
    public static void copyFile(Path source, Path target, boolean overwrite) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("copyFile");

        try {
            validateFilePath(source);
            validateFilePath(target);
            validateFileExists(source);
            ensureDirectoryExists(target.getParent());

            CopyOption[] options = overwrite ?
                    new CopyOption[]{StandardCopyOption.REPLACE_EXISTING} :
                    new CopyOption[0];

            long fileSize = Files.size(source);
            Files.copy(source, target, options);

            logger.debug("Copied file: {} -> {} ({} bytes)", source, target, fileSize);

        } catch (IOException e) {
            throw DocGenException.fileIOError(source.toString(), "copy file", e);
        } finally {
            recordOperationTiming("copyFile", startTime);
        }
    }

    /**
     * Move/rename file
     */
    public static void moveFile(Path source, Path target) throws DocGenException {
        moveFile(source, target, false);
    }

    /**
     * Move/rename file with overwrite option
     */
    public static void moveFile(Path source, Path target, boolean overwrite) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("moveFile");

        try {
            validateFilePath(source);
            validateFilePath(target);
            validateFileExists(source);
            ensureDirectoryExists(target.getParent());

            CopyOption[] options = overwrite ?
                    new CopyOption[]{StandardCopyOption.REPLACE_EXISTING} :
                    new CopyOption[0];

            long fileSize = Files.size(source);
            Files.move(source, target, options);

            logger.debug("Moved file: {} -> {} ({} bytes)", source, target, fileSize);

        } catch (IOException e) {
            throw DocGenException.fileIOError(source.toString(), "move file", e);
        } finally {
            recordOperationTiming("moveFile", startTime);
        }
    }

    /**
     * Delete single file
     */
    public static void deleteFile(Path filePath) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("deleteFile");

        try {
            validateFilePath(filePath);

            if (Files.exists(filePath)) {
                long fileSize = Files.size(filePath);
                Files.delete(filePath);
                logger.debug("Deleted file: {} ({} bytes)", filePath, fileSize);
            }

        } catch (IOException e) {
            throw DocGenException.fileIOError(filePath.toString(), "delete file", e);
        } finally {
            recordOperationTiming("deleteFile", startTime);
        }
    }

    /**
     * Delete file if it exists
     */
    public static boolean deleteFileIfExists(Path filePath) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("deleteFileIfExists");

        try {
            validateFilePath(filePath);

            boolean deleted = Files.deleteIfExists(filePath);
            if (deleted) {
                logger.debug("Deleted existing file: {}", filePath);
            }

            return deleted;

        } catch (IOException e) {
            throw DocGenException.fileIOError(filePath.toString(), "delete file", e);
        } finally {
            recordOperationTiming("deleteFileIfExists", startTime);
        }
    }

    // === PATH UTILITIES ===

    /**
     * Normalize and resolve path
     */
    public static Path normalizePath(Path path) {
        if (path == null) {
            return null;
        }
        return path.normalize().toAbsolutePath();
    }

    /**
     * Get file extension (including dot)
     */
    public static String getFileExtension(Path filePath) {
        if (filePath == null) {
            return "";
        }

        String fileName = filePath.getFileName().toString();
        int lastDotIndex = fileName.lastIndexOf('.');

        return lastDotIndex > 0 ? fileName.substring(lastDotIndex) : "";
    }

    /**
     * Get file name without extension
     */
    public static String getFileNameWithoutExtension(Path filePath) {
        if (filePath == null) {
            return "";
        }

        String fileName = filePath.getFileName().toString();
        int lastDotIndex = fileName.lastIndexOf('.');

        return lastDotIndex > 0 ? fileName.substring(0, lastDotIndex) : fileName;
    }

    /**
     * Change file extension
     */
    public static Path changeFileExtension(Path filePath, String newExtension) {
        if (filePath == null) {
            return null;
        }

        String nameWithoutExtension = getFileNameWithoutExtension(filePath);
        String extension = newExtension.startsWith(".") ? newExtension : "." + newExtension;

        return filePath.getParent().resolve(nameWithoutExtension + extension);
    }

    /**
     * Generate unique file name if file already exists
     */
    public static Path generateUniqueFileName(Path filePath) {
        if (!Files.exists(filePath)) {
            return filePath;
        }

        Path parent = filePath.getParent();
        String nameWithoutExt = getFileNameWithoutExtension(filePath);
        String extension = getFileExtension(filePath);

        int counter = 1;
        Path uniquePath;

        do {
            String uniqueName = nameWithoutExt + " (" + counter + ")" + extension;
            uniquePath = parent.resolve(uniqueName);
            counter++;
        } while (Files.exists(uniquePath) && counter < 1000);

        return uniquePath;
    }

    /**
     * Create temporary file
     */
    public static Path createTempFile(String prefix, String suffix) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("createTempFile");

        try {
            prefix = prefix != null ? prefix : TEMP_PREFIX;
            suffix = suffix != null ? suffix : TEMP_SUFFIX;

            Path tempFile = Files.createTempFile(prefix, suffix);

            logger.debug("Created temporary file: {}", tempFile);

            return tempFile;

        } catch (IOException e) {
            throw DocGenException.fileIOError("temp", "create temporary file", e);
        } finally {
            recordOperationTiming("createTempFile", startTime);
        }
    }

    /**
     * Create temporary directory
     */
    public static Path createTempDirectory(String prefix) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("createTempDirectory");

        try {
            prefix = prefix != null ? prefix : TEMP_PREFIX;

            Path tempDir = Files.createTempDirectory(prefix);

            logger.debug("Created temporary directory: {}", tempDir);

            return tempDir;

        } catch (IOException e) {
            throw DocGenException.fileIOError("temp", "create temporary directory", e);
        } finally {
            recordOperationTiming("createTempDirectory", startTime);
        }
    }

    // === FILE INFORMATION ===

    /**
     * Get file size in bytes
     */
    public static long getFileSize(Path filePath) throws DocGenException {
        try {
            validateFilePath(filePath);
            validateFileExists(filePath);

            return Files.size(filePath);

        } catch (IOException e) {
            throw DocGenException.fileIOError(filePath.toString(), "get file size", e);
        }
    }

    /**
     * Get directory size recursively
     */
    public static long getDirectorySize(Path dirPath) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("getDirectorySize");

        try {
            validateFilePath(dirPath);
            validateDirectoryExists(dirPath);

            AtomicLong size = new AtomicLong(0);

            Files.walkFileTree(dirPath, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    size.addAndGet(attrs.size());
                    return FileVisitResult.CONTINUE;
                }
            });

            long totalSize = size.get();
            logger.debug("Directory size: {} ({} bytes)", dirPath, totalSize);

            return totalSize;

        } catch (IOException e) {
            throw DocGenException.fileIOError(dirPath.toString(), "get directory size", e);
        } finally {
            recordOperationTiming("getDirectorySize", startTime);
        }
    }

    /**
     * Check if file is text file based on extension
     */
    public static boolean isTextFile(Path filePath) {
        if (filePath == null) {
            return false;
        }

        String extension = getFileExtension(filePath).toLowerCase();
        return TEXT_FILE_EXTENSIONS.contains(extension);
    }

    /**
     * Check if file is binary file based on extension
     */
    public static boolean isBinaryFile(Path filePath) {
        if (filePath == null) {
            return false;
        }

        String extension = getFileExtension(filePath).toLowerCase();
        return BINARY_FILE_EXTENSIONS.contains(extension);
    }

    /**
     * Get MIME type for file
     */
    public static String getMimeType(Path filePath) {
        if (filePath == null) {
            return "application/octet-stream";
        }

        String extension = getFileExtension(filePath).toLowerCase();
        return MIME_TYPE_MAP.getOrDefault(extension, "application/octet-stream");
    }

    /**
     * Calculate file checksum (MD5)
     */
    public static String calculateChecksum(Path filePath) throws DocGenException {
        return calculateChecksum(filePath, "MD5");
    }

    /**
     * Calculate file checksum with specified algorithm
     */
    public static String calculateChecksum(Path filePath, String algorithm) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("calculateChecksum");

        try {
            validateFilePath(filePath);
            validateFileExists(filePath);

            MessageDigest digest = MessageDigest.getInstance(algorithm);

            try (InputStream inputStream = Files.newInputStream(filePath);
                 BufferedInputStream bufferedInput = new BufferedInputStream(inputStream)) {

                byte[] buffer = new byte[DEFAULT_BUFFER_SIZE];
                int bytesRead;

                while ((bytesRead = bufferedInput.read(buffer)) != -1) {
                    digest.update(buffer, 0, bytesRead);
                }
            }

            byte[] hashBytes = digest.digest();
            StringBuilder hexString = new StringBuilder();

            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }

            String checksum = hexString.toString();
            logger.debug("Calculated {} checksum for {}: {}", algorithm, filePath, checksum);

            return checksum;

        } catch (IOException | NoSuchAlgorithmException e) {
            throw DocGenException.fileIOError(filePath.toString(), "calculate checksum", e);
        } finally {
            recordOperationTiming("calculateChecksum", startTime);
        }
    }

    // === COMPRESSION UTILITIES ===

    /**
     * Create ZIP archive from directory
     */
    public static void createZipArchive(Path sourceDir, Path zipFile) throws DocGenException {
        createZipArchive(sourceDir, zipFile, null);
    }

    /**
     * Create ZIP archive from directory with file filter
     */
    public static void createZipArchive(Path sourceDir, Path zipFile,
                                        Predicate<Path> fileFilter) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("createZipArchive");

        try {
            validateFilePath(sourceDir);
            validateFilePath(zipFile);
            validateDirectoryExists(sourceDir);
            ensureDirectoryExists(zipFile.getParent());

            AtomicLong archivedFiles = new AtomicLong(0);
            AtomicLong archivedBytes = new AtomicLong(0);

            try (ZipOutputStream zipOut = new ZipOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(zipFile)))) {

                Files.walkFileTree(sourceDir, new SimpleFileVisitor<Path>() {
                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                        if (fileFilter != null && !fileFilter.test(file)) {
                            return FileVisitResult.CONTINUE;
                        }

                        Path relativePath = sourceDir.relativize(file);
                        ZipEntry zipEntry = new ZipEntry(relativePath.toString().replace('\\', '/'));
                        zipEntry.setTime(attrs.lastModifiedTime().toMillis());
                        zipOut.putNextEntry(zipEntry);

                        Files.copy(file, zipOut);
                        zipOut.closeEntry();

                        archivedFiles.incrementAndGet();
                        archivedBytes.addAndGet(attrs.size());

                        return FileVisitResult.CONTINUE;
                    }
                });
            }

            logger.info("Created ZIP archive: {} from {} ({} files, {} bytes)",
                    zipFile, sourceDir, archivedFiles.get(), archivedBytes.get());

        } catch (IOException e) {
            throw DocGenException.fileIOError(sourceDir.toString(), "create ZIP archive", e);
        } finally {
            recordOperationTiming("createZipArchive", startTime);
        }
    }

    /**
     * Extract ZIP archive to directory
     */
    public static void extractZipArchive(Path zipFile, Path targetDir) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("extractZipArchive");

        try {
            validateFilePath(zipFile);
            validateFilePath(targetDir);
            validateFileExists(zipFile);
            createDirectories(targetDir);

            AtomicLong extractedFiles = new AtomicLong(0);
            AtomicLong extractedBytes = new AtomicLong(0);

            try (ZipInputStream zipIn = new ZipInputStream(
                    new BufferedInputStream(Files.newInputStream(zipFile)))) {

                ZipEntry entry;
                while ((entry = zipIn.getNextEntry()) != null) {
                    Path entryPath = targetDir.resolve(entry.getName());

                    // Security check for path traversal
                    if (!entryPath.startsWith(targetDir)) {
                        throw new SecurityException("ZIP entry tries to escape target directory: " + entry.getName());
                    }

                    if (entry.isDirectory()) {
                        createDirectories(entryPath);
                    } else {
                        createDirectories(entryPath.getParent());

                        try (OutputStream fileOut = new BufferedOutputStream(
                                Files.newOutputStream(entryPath))) {

                            byte[] buffer = new byte[DEFAULT_BUFFER_SIZE];
                            int bytesRead;
                            long entrySize = 0;

                            while ((bytesRead = zipIn.read(buffer)) != -1) {
                                fileOut.write(buffer, 0, bytesRead);
                                entrySize += bytesRead;
                            }

                            extractedFiles.incrementAndGet();
                            extractedBytes.addAndGet(entrySize);
                        }

                        // Set file timestamp
                        if (entry.getTime() != -1) {
                            Files.setLastModifiedTime(entryPath,
                                    FileTime.fromMillis(entry.getTime()));
                        }
                    }

                    zipIn.closeEntry();
                }
            }

            logger.info("Extracted ZIP archive: {} to {} ({} files, {} bytes)",
                    zipFile, targetDir, extractedFiles.get(), extractedBytes.get());

        } catch (IOException e) {
            throw DocGenException.fileIOError(zipFile.toString(), "extract ZIP archive", e);
        } finally {
            recordOperationTiming("extractZipArchive", startTime);
        }
    }

    // === BACKUP UTILITIES ===

    /**
     * Create backup of file with timestamp
     */
    public static Path createBackup(Path filePath) throws DocGenException {
        return createBackup(filePath, true);
    }

    /**
     * Create backup of file
     */
    public static Path createBackup(Path filePath, boolean includeTimestamp) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("createBackup");

        try {
            validateFilePath(filePath);
            validateFileExists(filePath);

            String backupName;
            if (includeTimestamp) {
                String timestamp = LocalDateTime.now().format(
                        DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
                backupName = filePath.getFileName().toString() + "." + timestamp + BACKUP_SUFFIX;
            } else {
                backupName = filePath.getFileName().toString() + BACKUP_SUFFIX;
            }

            Path backupPath = filePath.getParent().resolve(backupName);
            backupPath = generateUniqueFileName(backupPath);

            copyFile(filePath, backupPath, false);

            logger.debug("Created backup: {} -> {}", filePath, backupPath);

            return backupPath;

        } finally {
            recordOperationTiming("createBackup", startTime);
        }
    }

    /**
     * Restore file from backup
     */
    public static void restoreFromBackup(Path originalPath, Path backupPath) throws DocGenException {
        long startTime = System.nanoTime();
        incrementOperationCounter("restoreFromBackup");

        try {
            validateFilePath(originalPath);
            validateFilePath(backupPath);
            validateFileExists(backupPath);

            copyFile(backupPath, originalPath, true);

            logger.info("Restored from backup: {} -> {}", backupPath, originalPath);

        } finally {
            recordOperationTiming("restoreFromBackup", startTime);
        }
    }

    // === VALIDATION UTILITIES ===

    /**
     * Validate file path for security
     */
    public static void validateFilePath(Path filePath) throws DocGenException {
        if (filePath == null) {
            throw DocGenException.fileIOError("null", "validate",
                    new IllegalArgumentException("File path cannot be null"));
        }

        String pathString = filePath.toString();

        // Check for path traversal attempts
        if (UNSAFE_PATH_PATTERN.matcher(pathString).matches()) {
            throw DocGenException.fileIOError(pathString, "validate",
                    new SecurityException("Unsafe path traversal detected"));
        }

        // Check for unsafe file content patterns
        if (UNSAFE_FILE_PATTERN.matcher(pathString).matches()) {
            throw DocGenException.fileIOError(pathString, "validate",
                    new SecurityException("Unsafe file pattern detected"));
        }
    }

    /**
     * Validate file exists
     */
    public static void validateFileExists(Path filePath) throws DocGenException {
        if (!Files.exists(filePath)) {
            throw DocGenException.fileIOError(filePath.toString(), "validate",
                    new FileNotFoundException("File does not exist: " + filePath));
        }

        if (!Files.isRegularFile(filePath)) {
            throw DocGenException.fileIOError(filePath.toString(), "validate",
                    new IllegalArgumentException("Path is not a regular file: " + filePath));
        }
    }

    /**
     * Validate directory exists
     */
    public static void validateDirectoryExists(Path dirPath) throws DocGenException {
        if (!Files.exists(dirPath)) {
            throw DocGenException.fileIOError(dirPath.toString(), "validate",
                    new FileNotFoundException("Directory does not exist: " + dirPath));
        }

        if (!Files.isDirectory(dirPath)) {
            throw DocGenException.fileIOError(dirPath.toString(), "validate",
                    new IllegalArgumentException("Path is not a directory: " + dirPath));
        }
    }

    /**
     * Validate file is readable
     */
    public static void validateFileReadable(Path filePath) throws DocGenException {
        if (!Files.isReadable(filePath)) {
            throw DocGenException.fileIOError(filePath.toString(), "validate",
                    new AccessDeniedException("File is not readable: " + filePath));
        }
    }

    /**
     * Validate file is writable
     */
    public static void validateFileWritable(Path filePath) throws DocGenException {
        if (Files.exists(filePath) && !Files.isWritable(filePath)) {
            throw DocGenException.fileIOError(filePath.toString(), "validate",
                    new AccessDeniedException("File is not writable: " + filePath));
        }
    }

    // === PERFORMANCE MONITORING ===

    /**
     * Get operation statistics
     */
    public static Map<String, Long> getOperationStatistics() {
        Map<String, Long> stats = new HashMap<>();

        operationCounters.forEach((operation, counter) ->
                stats.put(operation + "_count", counter.get()));

        operationTimings.forEach((operation, timing) ->
                stats.put(operation + "_total_time_ns", timing.get()));

        operationTimings.forEach((operation, timing) -> {
            long count = operationCounters.getOrDefault(operation, new AtomicLong(0)).get();
            if (count > 0) {
                stats.put(operation + "_avg_time_ns", timing.get() / count);
            }
        });

        return stats;
    }

    /**
     * Reset operation statistics
     */
    public static void resetOperationStatistics() {
        operationCounters.clear();
        operationTimings.clear();
        logger.debug("Reset file operation statistics");
    }

    // === PRIVATE HELPER METHODS ===

    /**
     * Ensure directory exists
     */
    private static void ensureDirectoryExists(Path dirPath) throws DocGenException {
        if (dirPath != null && !Files.exists(dirPath)) {
            createDirectories(dirPath);
        }
    }

    /**
     * Detect file charset
     */
    private static Charset detectCharset(Path filePath) throws IOException {
        // Simple charset detection - can be enhanced with more sophisticated detection
        byte[] bytes = Files.readAllBytes(filePath);

        // Check for BOM
        if (bytes.length >= 3 && bytes[0] == (byte) 0xEF &&
                bytes[1] == (byte) 0xBB && bytes[2] == (byte) 0xBF) {
            return StandardCharsets.UTF_8;
        }

        if (bytes.length >= 2 && bytes[0] == (byte) 0xFF && bytes[1] == (byte) 0xFE) {
            return StandardCharsets.UTF_16LE;
        }

        if (bytes.length >= 2 && bytes[0] == (byte) 0xFE && bytes[1] == (byte) 0xFF) {
            return StandardCharsets.UTF_16BE;
        }

        // Default to UTF-8
        return StandardCharsets.UTF_8;
    }

    /**
     * Read large file efficiently
     */
    private static String readLargeFile(Path filePath, Charset charset) throws IOException {
        StringBuilder content = new StringBuilder();

        try (BufferedReader reader = Files.newBufferedReader(filePath, charset)) {
            char[] buffer = new char[LARGE_BUFFER_SIZE];
            int charsRead;

            while ((charsRead = reader.read(buffer)) != -1) {
                content.append(buffer, 0, charsRead);
            }
        }

        return content.toString();
    }

    /**
     * Write file atomically
     */
    private static void writeAtomically(Path filePath, String content, Charset charset) throws IOException {
        Path tempFile = createTempFile(filePath.getFileName().toString() + "-", ".tmp");

        try {
            Files.writeString(tempFile, content, charset);
            Files.move(tempFile, filePath, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            // Clean up temp file on failure
            try {
                Files.deleteIfExists(tempFile);
            } catch (IOException cleanupException) {
                logger.warn("Failed to clean up temporary file: {}", tempFile, cleanupException);
            }
            throw e;
        }
    }

    /**
     * Increment operation counter
     */
    private static void incrementOperationCounter(String operation) {
        operationCounters.computeIfAbsent(operation, k -> new AtomicLong(0)).incrementAndGet();
    }

    /**
     * Record operation timing
     */
    private static void recordOperationTiming(String operation, long startTimeNanos) {
        long duration = System.nanoTime() - startTimeNanos;
        operationTimings.computeIfAbsent(operation, k -> new AtomicLong(0)).addAndGet(duration);
    }

    /**
     * Format bytes to human readable string
     */
    public static String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
        return String.format("%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0));
    }
}
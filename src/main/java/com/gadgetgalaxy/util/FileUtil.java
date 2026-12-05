package com.gadgetgalaxy.util;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Handles operations related to File I/O: system logs, CSV exports, backups, invoices, and images.
 * Automatically resolves a writable base directory (~/.nexastock when packaged in read-only locations).
 */
public final class FileUtil {

    private static final String LOG_DIR = "logs";
    private static final String BACKUP_DIR = "backups";
    private static final String REPORT_DIR = "reports";
    private static final String IMAGE_DIR = "images";
    private static final String LOG_FILE_NAME = "system_audit.log";

    private FileUtil() {}

    /**
     * Resolves the writable root directory for runtime outputs.
     * Uses the current working directory during development (when pom.xml is present and writable),
     * or ~/.nexastock when launched from read-only app bundles (/Applications or Program Files).
     */
    public static Path getWritableBaseDir() {
        String override = System.getProperty("nexastock.data.dir");
        if (override != null && !override.isBlank()) {
            return Paths.get(override);
        }
        Path cwd = Paths.get(".").toAbsolutePath().normalize();
        if (Files.isRegularFile(cwd.resolve("pom.xml")) && Files.isWritable(cwd)) {
            return cwd;
        }
        String userHome = System.getProperty("user.home");
        if (userHome != null && !userHome.isBlank()) {
            return Paths.get(userHome, ".nexastock");
        }
        return cwd;
    }

    public static Path getDataDir(String subDir) throws IOException {
        Path dir = getWritableBaseDir().resolve(subDir);
        Files.createDirectories(dir);
        return dir;
    }

    /**
     * Resolves a stored product image path cross-platform (normalizing Windows backslashes)
     * and checking both the writable data directory and working directory fallback.
     */
    public static File resolveImageFile(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) return null;
        String normalized = storedPath.replace('\\', '/');
        Path direct = Paths.get(normalized);
        if (Files.isRegularFile(direct)) {
            return direct.toFile();
        }
        Path inWritableBase = getWritableBaseDir().resolve(normalized);
        if (Files.isRegularFile(inWritableBase)) {
            return inWritableBase.toFile();
        }
        String fileName = direct.getFileName() != null ? direct.getFileName().toString() : normalized;
        Path inRepoImages = Paths.get(IMAGE_DIR, fileName);
        if (Files.isRegularFile(inRepoImages)) {
            return inRepoImages.toFile();
        }
        return null;
    }

    /**
     * Appends an audit log message to the log file.
     */
    public static synchronized void logAction(String username, String action) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String entry = String.format("[%s] User: %s | Action: %s%n", timestamp, username, action);

        try {
            Path logFile = getDataDir(LOG_DIR).resolve(LOG_FILE_NAME);
            try (BufferedWriter writer = Files.newBufferedWriter(logFile, StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND)) {
                writer.write(entry);
            }
        } catch (IOException e) {
            System.err.println("Failed to write to audit log file: " + e.getMessage());
        }
    }

    /**
     * Exports arbitrary tabular data to a CSV report file and returns its path.
     */
    public static Path exportToCSV(List<String[]> data, String filename) throws IOException {
        Path target = getDataDir(REPORT_DIR).resolve(filename);
        writeCsvFile(target, data);
        return target;
    }

    /**
     * Backs up database data (represented as list of CSV rows) to the backup directory and returns its path.
     */
    public static Path saveBackup(String tableName, List<String[]> data) throws IOException {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String filename = String.format("%s_backup_%s.csv", tableName, timestamp);
        Path target = getDataDir(BACKUP_DIR).resolve(filename);
        writeCsvFile(target, data);
        return target;
    }

    /**
     * Shared CSV writer that safely quotes fields and escapes inner quotes.
     */
    private static void writeCsvFile(Path target, List<String[]> data) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            for (String[] row : data) {
                StringBuilder line = new StringBuilder();
                for (int i = 0; i < row.length; i++) {
                    String cell = row[i] == null ? "" : row[i].replace("\"", "\"\"");
                    line.append("\"").append(cell).append("\"");
                    if (i < row.length - 1) {
                        line.append(",");
                    }
                }
                writer.write(line.toString());
                writer.newLine();
            }
        }
    }

    /**
     * Writes full text content to a specific subdirectory file.
     */
    public static Path writeTextFile(String directory, String filename, String content) throws IOException {
        Path dir = getDataDir(directory);
        Path target = dir.resolve(filename);
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(target.toFile(), StandardCharsets.UTF_8))) {
            writer.write(content);
        }
        return target;
    }
}

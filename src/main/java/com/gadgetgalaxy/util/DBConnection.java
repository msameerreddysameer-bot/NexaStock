package com.gadgetgalaxy.util;

import com.gadgetgalaxy.exception.DatabaseException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Queue;

/**
 * Manages database connections using a lightweight synchronized connection pool.
 * Loads configuration from .env (working directory, JAR directory, or ~/.nexastock/.env)
 * with optional classpath db.properties fallback, and enforces TLS for remote MySQL hosts.
 */
public final class DBConnection {
    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final int INITIAL_POOL_SIZE = 2;
    private static final Queue<Connection> connectionPool = new LinkedList<>();

    private static String host;
    private static String port;
    private static String database;
    private static String user;
    private static String password;
    private static String sslMode;
    private static String url;
    private static boolean poolInitialized = false;

    static {
        try {
            Class.forName(DRIVER);
        } catch (ClassNotFoundException e) {
            System.err.println("JDBC Driver not found: " + e.getMessage());
        }
        reloadConfig();
    }

    private DBConnection() {}

    /**
     * Reloads database configuration from .env / db.properties and resets pooled connections.
     */
    public static synchronized void reloadConfig() {
        shutdownQuietly();
        Map<String, String> config = loadConfiguration();
        host = config.getOrDefault("DB_HOST", "localhost");
        port = config.getOrDefault("DB_PORT", "3306");
        database = config.getOrDefault("DB_NAME", "nexastock_db");
        user = config.getOrDefault("DB_USER", "root");
        password = config.getOrDefault("DB_PASSWORD", "");
        sslMode = resolveSslMode(host, config);
        url = buildJdbcUrl(host, port, database, sslMode);
        poolInitialized = false;
    }

    /**
     * Saves user-entered database settings to ~/.nexastock/.env and reloads the pool.
     */
    public static synchronized void saveUserConfig(String dbHost, String dbPort, String dbName,
                                                   String dbUser, String dbPassword, String dbSslMode) throws IOException {
        Path configPath = getUserEnvPath();
        if (configPath.getParent() != null) {
            Files.createDirectories(configPath.getParent());
        }
        List<String> lines = List.of(
                "DB_HOST=" + safeVal(dbHost, "localhost"),
                "DB_PORT=" + safeVal(dbPort, "3306"),
                "DB_NAME=" + safeVal(dbName, "nexastock_db"),
                "DB_USER=" + safeVal(dbUser, "root"),
                "DB_PASSWORD=" + (dbPassword == null ? "" : dbPassword),
                "DB_SSL_MODE=" + safeVal(dbSslMode, isLocalHost(dbHost) ? "DISABLED" : "REQUIRED")
        );
        Files.write(configPath, lines, StandardCharsets.UTF_8);
        reloadConfig();
    }

    /**
     * Borrows an active connection from the pool, lazily populating connections on first use.
     */
    public static synchronized Connection getConnection() throws DatabaseException {
        try {
            ensurePoolInitialized();
            Connection connection = connectionPool.poll();
            if (connection == null) {
                return createNewConnection();
            }
            if (connection.isClosed() || !connection.isValid(2)) {
                try {
                    connection.close();
                } catch (SQLException ignored) {}
                return createNewConnection();
            }
            return connection;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to acquire database connection: " + e.getMessage(), e);
        }
    }

    /**
     * Returns a connection to the pool without blocking on an extra network round-trip.
     */
    public static synchronized void releaseConnection(Connection connection) {
        if (connection == null) return;
        try {
            if (!connection.isClosed() && connectionPool.size() < INITIAL_POOL_SIZE) {
                connectionPool.offer(connection);
            } else {
                connection.close();
            }
        } catch (SQLException e) {
            System.err.println("Error closing surplus or invalid connection: " + e.getMessage());
        }
    }

    /**
     * Performs a lightweight live health check against the configured MySQL database.
     */
    public static boolean isDatabaseReachable() {
        Connection conn = null;
        try {
            conn = getConnection();
            return conn != null && !conn.isClosed() && conn.isValid(2);
        } catch (Exception e) {
            return false;
        } finally {
            releaseConnection(conn);
        }
    }

    /**
     * Returns a non-sensitive summary of the active database target for UI/diagnostics.
     */
    public static synchronized String getActiveTargetDisplay() {
        return host + ":" + port + "/" + database + " (SSL: " + sslMode + ")";
    }

    public static synchronized String getHost() { return host; }
    public static synchronized String getPort() { return port; }
    public static synchronized String getDatabase() { return database; }
    public static synchronized String getUser() { return user; }
    public static synchronized String getSslMode() { return sslMode; }

    /**
     * Closes all connections in the pool (useful during system shutdown).
     */
    public static synchronized void shutdown() {
        shutdownQuietly();
        System.out.println("Connection pool shut down successfully.");
    }

    private static void ensurePoolInitialized() throws SQLException {
        if (poolInitialized) return;
        for (int i = 0; i < INITIAL_POOL_SIZE; i++) {
            connectionPool.offer(createNewConnection());
        }
        poolInitialized = true;
        System.out.println("Connection pool initialized with " + INITIAL_POOL_SIZE + " connections.");
    }

    private static Connection createNewConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    private static void shutdownQuietly() {
        Connection connection;
        while ((connection = connectionPool.poll()) != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {}
        }
        poolInitialized = false;
    }

    static String resolveSslMode(String dbHost, Map<String, String> config) {
        String explicitMode = config.get("DB_SSL_MODE");
        if (explicitMode != null && !explicitMode.trim().isEmpty()) {
            return explicitMode.trim().toUpperCase();
        }
        String legacyUseSsl = config.get("DB_USE_SSL");
        if (legacyUseSsl != null && !legacyUseSsl.trim().isEmpty()) {
            return Boolean.parseBoolean(legacyUseSsl.trim()) ? "REQUIRED" : "DISABLED";
        }
        return isLocalHost(dbHost) ? "DISABLED" : "REQUIRED";
    }

    static String buildJdbcUrl(String dbHost, String dbPort, String dbName, String dbSslMode) {
        return "jdbc:mysql://" + dbHost + ":" + dbPort + "/" + dbName
                + "?sslMode=" + dbSslMode
                + "&allowPublicKeyRetrieval=true&serverTimezone=UTC&connectTimeout=8000&socketTimeout=15000";
    }

    static Map<String, String> parseEnvLines(List<String> lines) {
        Map<String, String> values = new HashMap<>();
        if (lines == null) return values;
        for (String rawLine : lines) {
            if (rawLine == null) continue;
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int eqIdx = line.indexOf('=');
            if (eqIdx <= 0) {
                continue;
            }
            String key = line.substring(0, eqIdx).trim();
            String val = line.substring(eqIdx + 1).trim();
            if ((val.startsWith("\"") && val.endsWith("\"")) || (val.startsWith("'") && val.endsWith("'"))) {
                if (val.length() >= 2) {
                    val = val.substring(1, val.length() - 1);
                }
            }
            values.put(key, val);
        }
        return values;
    }

    private static Map<String, String> loadConfiguration() {
        Map<String, String> values = loadClasspathProperties();
        Path envPath = resolveEnvPath();
        if (envPath != null && Files.isRegularFile(envPath)) {
            try {
                values.putAll(parseEnvLines(Files.readAllLines(envPath, StandardCharsets.UTF_8)));
            } catch (IOException e) {
                System.err.println("Failed to read .env file: " + e.getMessage());
            }
        }
        return values;
    }

    private static Map<String, String> loadClasspathProperties() {
        Map<String, String> values = new HashMap<>();
        try (InputStream is = DBConnection.class.getResourceAsStream("/db.properties")) {
            if (is != null) {
                Properties props = new Properties();
                props.load(is);
                for (String name : props.stringPropertyNames()) {
                    values.put(name, props.getProperty(name));
                }
            }
        } catch (IOException ignored) {}
        return values;
    }

    private static Path resolveEnvPath() {
        String explicitEnv = System.getProperty("nexastock.env.file");
        if (explicitEnv != null && !explicitEnv.isBlank()) {
            Path p = Path.of(explicitEnv);
            if (Files.isRegularFile(p)) return p;
        }
        Path cwdEnv = Path.of(".env");
        if (Files.isRegularFile(cwdEnv)) {
            return cwdEnv;
        }
        try {
            Path codeLocation = Path.of(DBConnection.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path parent = codeLocation.getParent();
            if (parent != null) {
                Path jarDirEnv = parent.resolve(".env");
                if (Files.isRegularFile(jarDirEnv)) {
                    return jarDirEnv;
                }
            }
        } catch (Exception ignored) {}
        Path homeEnv = getUserEnvPath();
        if (Files.isRegularFile(homeEnv)) {
            return homeEnv;
        }
        return null;
    }

    public static Path getUserEnvPath() {
        String userHome = System.getProperty("user.home", ".");
        return Path.of(userHome, ".nexastock", ".env");
    }

    private static boolean isLocalHost(String h) {
        if (h == null) return true;
        String trimmed = h.trim().toLowerCase();
        return trimmed.isEmpty() || "localhost".equals(trimmed) || "127.0.0.1".equals(trimmed);
    }

    private static String safeVal(String value, String fallback) {
        return (value == null || value.trim().isEmpty()) ? fallback : value.trim();
    }
}

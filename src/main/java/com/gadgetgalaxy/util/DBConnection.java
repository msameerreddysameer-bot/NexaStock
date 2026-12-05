package com.gadgetgalaxy.util;

import com.gadgetgalaxy.exception.DatabaseException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;

/**
 * Manages database connections using a simple simulation of a Connection Pool.
 * Loads database configuration from a .env file (DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD).
 */
public class DBConnection {
    private static final Map<String, String> ENV = loadEnvFile();

    // Database settings loaded from .env
    private static final String HOST = ENV.getOrDefault("DB_HOST", "localhost");
    private static final String PORT = ENV.getOrDefault("DB_PORT", "3306");
    private static final String DATABASE = ENV.getOrDefault("DB_NAME", "nexastock_db");
    private static final String USER = ENV.getOrDefault("DB_USER", "root");
    private static final String PASSWORD = ENV.getOrDefault("DB_PASSWORD", "");
    private static final String USE_SSL = ENV.getOrDefault("DB_USE_SSL", "false");
    private static final String URL = "jdbc:mysql://" + HOST + ":" + PORT + "/" + DATABASE
            + "?useSSL=" + USE_SSL + "&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";

    // Pool size
    private static final int INITIAL_POOL_SIZE = 5;
    private static final Queue<Connection> connectionPool = new LinkedList<>();

    // Static initializer block to load the JDBC driver and pre-populate the connection pool
    static {
        try {
            Class.forName(DRIVER);
            initializePool();
        } catch (ClassNotFoundException e) {
            System.err.println("JDBC Driver not found: " + e.getMessage());
        } catch (SQLException e) {
            System.err.println("Failed to initialize database connection pool: " + e.getMessage());
        }
    }

    // Private constructor to prevent instantiation (Utility class)
    private DBConnection() {}

    /**
     * Fills the connection pool with active JDBC connections.
     */
    private static void initializePool() throws SQLException {
        for (int i = 0; i < INITIAL_POOL_SIZE; i++) {
            connectionPool.offer(createNewConnection());
        }
        System.out.println("Connection pool initialized with " + INITIAL_POOL_SIZE + " connections.");
    }

    /**
     * Establishes a new JDBC connection.
     */
    private static Connection createNewConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /**
     * Borrows an active connection from the pool.
     * If the pool is empty, creates a new connection on demand.
     */
    public static synchronized Connection getConnection() throws DatabaseException {
        try {
            Connection connection = connectionPool.poll();
            if (connection == null) {
                return createNewConnection();
            }
            // Check if connection is still valid, else create a new one
            if (connection.isClosed() || !connection.isValid(2)) {
                return createNewConnection();
            }
            return connection;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to acquire database connection: " + e.getMessage(), e);
        }
    }

    /**
     * Returns a connection to the pool.
     */
    public static synchronized void releaseConnection(Connection connection) {
        if (connection == null) return;
        try {
            if (!connection.isClosed() && connection.isValid(2)) {
                // Return to pool if size is within limits
                if (connectionPool.size() < INITIAL_POOL_SIZE) {
                    connectionPool.offer(connection);
                } else {
                    connection.close(); // Close surplus connections
                }
            }
        } catch (SQLException e) {
            System.err.println("Error closing surplus or invalid connection: " + e.getMessage());
        }
    }

    /**
     * Closes all connections in the pool (useful during system shutdown).
     */
    public static synchronized void shutdown() {
        Connection connection;
        while ((connection = connectionPool.poll()) != null) {
            try {
                connection.close();
            } catch (SQLException e) {
                // Silently ignore during shutdown
            }
        }
        System.out.println("Connection pool shut down successfully.");
    }

    /**
     * Loads key=value pairs from .env in the working directory, JAR directory, or ~/.nexastock/.env.
     */
    private static Map<String, String> loadEnvFile() {
        Map<String, String> values = new HashMap<>();
        Path envPath = resolveEnvPath();
        if (envPath == null || !Files.isRegularFile(envPath)) {
            return values;
        }
        try {
            for (String rawLine : Files.readAllLines(envPath, StandardCharsets.UTF_8)) {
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
        } catch (IOException e) {
            System.err.println("Failed to read .env file: " + e.getMessage());
        }
        return values;
    }

    private static Path resolveEnvPath() {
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
        } catch (Exception ignored) {
            // Fall through to user home lookup
        }
        String userHome = System.getProperty("user.home");
        if (userHome != null && !userHome.isBlank()) {
            Path homeEnv = Path.of(userHome, ".nexastock", ".env");
            if (Files.isRegularFile(homeEnv)) {
                return homeEnv;
            }
        }
        return null;
    }
}

package com.gadgetgalaxy.service;

import com.gadgetgalaxy.dao.AuditLogDAO;
import com.gadgetgalaxy.dao.UserDAO;
import com.gadgetgalaxy.exception.AuthenticationException;
import com.gadgetgalaxy.exception.DatabaseException;
import com.gadgetgalaxy.model.User;
import com.gadgetgalaxy.util.FileUtil;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Handles user authentication, salted PBKDF2 password hashing, legacy SHA-256 verification,
 * and session tracking.
 */
public class AuthenticationService {
    private static final String PBKDF2_PREFIX = "PBKDF2$";
    private static final int PBKDF2_ITERATIONS = 65536;
    private static final int PBKDF2_KEY_BITS = 256;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserDAO userDAO;
    private final AuditLogDAO auditLogDAO;

    private static User currentUser;

    public AuthenticationService() {
        this(new UserDAO(), new AuditLogDAO());
    }

    AuthenticationService(UserDAO userDAO, AuditLogDAO auditLogDAO) {
        this.userDAO = userDAO;
        this.auditLogDAO = auditLogDAO;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    /**
     * Authenticates credentials, transparently upgrades legacy SHA-256 hashes to PBKDF2,
     * and starts user session.
     */
    public User login(String username, String password) throws AuthenticationException, DatabaseException {
        User user = userDAO.findByUsername(username);
        if (user == null) {
            throw new AuthenticationException("Invalid username or password.");
        }

        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new AuthenticationException("This account is inactive. Contact the Store Manager.");
        }

        if (!verifyPassword(password, user.getPasswordHash())) {
            throw new AuthenticationException("Invalid username or password.");
        }

        // Transparently upgrade legacy unsalted SHA-256 hashes upon successful login
        if (user.getPasswordHash() != null && !user.getPasswordHash().startsWith(PBKDF2_PREFIX)) {
            try {
                user.setPasswordHash(hashPassword(password));
                userDAO.update(user);
            } catch (Exception ignored) {
                // Keep login working even if stub/read-only user store declines update
            }
        }

        currentUser = user;

        auditLogDAO.insert(user.getUserId(), "User successfully logged in.");
        FileUtil.logAction(user.getUsername(), "LOGIN SUCCESS");

        return user;
    }

    /**
     * Logs out the current user.
     */
    public void logout() {
        if (currentUser != null) {
            try {
                auditLogDAO.insert(currentUser.getUserId(), "User logged out.");
                FileUtil.logAction(currentUser.getUsername(), "LOGOUT SUCCESS");
            } catch (Exception e) {
                System.err.println("Logout log failed: " + e.getMessage());
            }
            currentUser = null;
        }
    }

    /**
     * Hashes a password with a random 16-byte salt using PBKDF2WithHmacSHA256.
     */
    public static String hashPassword(String password) {
        try {
            byte[] salt = new byte[16];
            SECURE_RANDOM.nextBytes(salt);
            byte[] derived = pbkdf2(password, salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS);
            HexFormat hex = HexFormat.of();
            return PBKDF2_PREFIX + PBKDF2_ITERATIONS + "$" + hex.formatHex(salt) + "$" + hex.formatHex(derived);
        } catch (Exception e) {
            throw new RuntimeException("Error hashing password", e);
        }
    }

    /**
     * Verifies a raw password against either PBKDF2$... or legacy SHA-256 hex hashes.
     */
    public static boolean verifyPassword(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null || storedHash.isEmpty()) {
            return false;
        }
        if (storedHash.startsWith(PBKDF2_PREFIX)) {
            String[] parts = storedHash.split("\\$");
            if (parts.length != 4) return false;
            try {
                int iterations = Integer.parseInt(parts[1]);
                HexFormat hex = HexFormat.of();
                byte[] salt = hex.parseHex(parts[2]);
                byte[] expected = hex.parseHex(parts[3]);
                byte[] actual = pbkdf2(rawPassword, salt, iterations, expected.length * 8);
                return MessageDigest.isEqual(expected, actual);
            } catch (Exception e) {
                return false;
            }
        }
        String legacy = legacySha256(rawPassword);
        return MessageDigest.isEqual(
                legacy.getBytes(StandardCharsets.UTF_8),
                storedHash.toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    static String legacySha256(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new RuntimeException("Error hashing password", e);
        }
    }

    private static byte[] pbkdf2(String password, byte[] salt, int iterations, int keyBits) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, keyBits);
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
}

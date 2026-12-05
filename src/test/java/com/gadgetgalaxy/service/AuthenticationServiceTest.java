package com.gadgetgalaxy.service;

import com.gadgetgalaxy.dao.AuditLogDAO;
import com.gadgetgalaxy.dao.UserDAO;
import com.gadgetgalaxy.exception.AuthenticationException;
import com.gadgetgalaxy.model.StoreManager;
import com.gadgetgalaxy.model.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthenticationServiceTest {

    private static class StubAuditLogDAO extends AuditLogDAO {
        @Override
        public boolean insert(Integer userId, String action) {
            return true;
        }
    }

    @Test
    void loginThrowsAuthenticationExceptionWhenUserDoesNotExist() {
        UserDAO stubUserDAO = new UserDAO() {
            @Override
            public User findByUsername(String username) {
                return null;
            }
        };
        AuthenticationService authService = new AuthenticationService(stubUserDAO, new StubAuditLogDAO());

        AuthenticationException ex = assertThrows(
                AuthenticationException.class,
                () -> authService.login("unknown", "password123")
        );
        assertTrue(ex.getMessage().contains("Invalid username or password"));
    }

    @Test
    void loginThrowsAuthenticationExceptionWhenPasswordIsWrong() {
        String validHash = AuthenticationService.hashPassword("admin123");
        User activeUser = new StoreManager("Admin", "admin", validHash, "admin@nexastock.com", "0771234567", "ACTIVE");

        UserDAO stubUserDAO = new UserDAO() {
            @Override
            public User findByUsername(String username) {
                return activeUser;
            }
        };
        AuthenticationService authService = new AuthenticationService(stubUserDAO, new StubAuditLogDAO());

        AuthenticationException ex = assertThrows(
                AuthenticationException.class,
                () -> authService.login("admin", "wrong-password")
        );
        assertTrue(ex.getMessage().contains("Invalid username or password"));
    }

    @Test
    void loginThrowsAuthenticationExceptionWhenAccountIsInactive() {
        String validHash = AuthenticationService.hashPassword("admin123");
        User inactiveUser = new StoreManager("Admin", "admin", validHash, "admin@nexastock.com", "0771234567", "INACTIVE");

        UserDAO stubUserDAO = new UserDAO() {
            @Override
            public User findByUsername(String username) {
                return inactiveUser;
            }
        };
        AuthenticationService authService = new AuthenticationService(stubUserDAO, new StubAuditLogDAO());

        AuthenticationException ex = assertThrows(
                AuthenticationException.class,
                () -> authService.login("admin", "admin123")
        );
        assertTrue(ex.getMessage().contains("inactive"));
    }

    @Test
    void loginUpgradesLegacySha256PasswordToPbkdf2() throws Exception {
        String legacyHash = AuthenticationService.legacySha256("admin123");
        User activeUser = new StoreManager(1, "Admin", "admin", legacyHash, "admin@nexastock.com", "0771234567", null, "ACTIVE");
        final boolean[] updated = {false};

        UserDAO stubUserDAO = new UserDAO() {
            @Override
            public User findByUsername(String username) {
                return activeUser;
            }

            @Override
            public boolean update(User user) {
                updated[0] = true;
                return true;
            }
        };
        AuthenticationService authService = new AuthenticationService(stubUserDAO, new StubAuditLogDAO());

        User loggedIn = authService.login("admin", "admin123");
        assertTrue(updated[0]);
        assertTrue(loggedIn.getPasswordHash().startsWith("PBKDF2$"));
        assertTrue(AuthenticationService.verifyPassword("admin123", loggedIn.getPasswordHash()));
    }
}

package com.gadgetgalaxy.util;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DBConnectionTest {

    @Test
    void parseEnvLinesHandlesCommentsQuotesAndHashInPasswords() {
        Map<String, String> parsed = DBConnection.parseEnvLines(List.of(
                "# Comment line",
                "",
                "DB_HOST=db.example.com",
                "DB_PORT=\"12345\"",
                "DB_NAME='nexastock_db'",
                "DB_PASSWORD=#PassWithHash123"
        ));

        assertEquals("db.example.com", parsed.get("DB_HOST"));
        assertEquals("12345", parsed.get("DB_PORT"));
        assertEquals("nexastock_db", parsed.get("DB_NAME"));
        assertEquals("#PassWithHash123", parsed.get("DB_PASSWORD"));
    }

    @Test
    void resolveSslModeDefaultsToDisabledLocallyAndRequiredRemotely() {
        assertEquals("DISABLED", DBConnection.resolveSslMode("localhost", Map.of()));
        assertEquals("DISABLED", DBConnection.resolveSslMode("127.0.0.1", Map.of()));
        assertEquals("REQUIRED", DBConnection.resolveSslMode("db.example.com", Map.of()));
        assertEquals("REQUIRED", DBConnection.resolveSslMode("localhost", Map.of("DB_USE_SSL", "true")));
        assertEquals("DISABLED", DBConnection.resolveSslMode("db.example.com", Map.of("DB_SSL_MODE", "disabled")));
    }

    @Test
    void buildJdbcUrlIncludesSslModeAndTimeouts() {
        String jdbcUrl = DBConnection.buildJdbcUrl("db.example.com", "12345", "nexastock_db", "REQUIRED");
        assertTrue(jdbcUrl.startsWith("jdbc:mysql://db.example.com:12345/nexastock_db?"));
        assertTrue(jdbcUrl.contains("sslMode=REQUIRED"));
        assertTrue(jdbcUrl.contains("connectTimeout="));
    }
}

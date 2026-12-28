package com.smartspend;

import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.Properties;

// SQL database connection. Hosted mode never falls back to an ephemeral database.
public final class Database {
    private final String url, username, password;
    public Database(boolean cloud) throws IOException {
        Properties props = new Properties();
        if (!cloud && Files.exists(Path.of("database.properties"))) {
            try (var reader = Files.newBufferedReader(Path.of("database.properties"))) { props.load(reader); }
        }
        url = setting("DB_URL", props, "db.url", cloud ? "" : "jdbc:h2:file:./data/smartspend;MODE=MySQL;DATABASE_TO_LOWER=TRUE");
        username = setting("DB_USER", props, "db.user", cloud ? "" : "sa");
        password = setting("DB_PASSWORD", props, "db.password", "");
        if (cloud && (!url.startsWith("jdbc:mysql:") || !url.matches("(?s).*\\?[^#]*sslMode=VERIFY_IDENTITY(?:&[^#]*)?$") || username.isBlank() || password.isBlank()))
            throw new IllegalStateException("Cloud mode requires DB_URL (MySQL JDBC with sslMode=VERIFY_IDENTITY), DB_USER and DB_PASSWORD.");
        if (url.startsWith("jdbc:h2:file:")) Files.createDirectories(Path.of("data"));
    }
    private static String setting(String env, Properties props, String key, String fallback) {
        String value = System.getenv(env);
        return value != null ? value : props.getProperty(key, fallback);
    }
    public Connection connect() throws SQLException {
        if (!url.startsWith("jdbc:mysql:")) return DriverManager.getConnection(url, username, password);
        Properties p = new Properties();
        p.setProperty("user", username); p.setProperty("password", password);
        p.setProperty("connectTimeout", "10000"); p.setProperty("socketTimeout", "15000");
        return DriverManager.getConnection(url,p);
    }
    public void initialize() throws SQLException {
        // New tables deliberately leave the old transactions and profile tables untouched.
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.executeUpdate("""
              CREATE TABLE IF NOT EXISTS ss_users (
                id VARCHAR(36) PRIMARY KEY, email VARCHAR(254) NOT NULL UNIQUE,
                name VARCHAR(100) NOT NULL, password_salt VARCHAR(32) NOT NULL,
                password_hash VARCHAR(64) NOT NULL, monthly_budget DECIMAL(14,2) NOT NULL DEFAULT 0
              )
            """);
            s.executeUpdate("""
              CREATE TABLE IF NOT EXISTS ss_transactions (
                id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id VARCHAR(36) NOT NULL,
                type VARCHAR(10) NOT NULL, amount DECIMAL(14,2) NOT NULL,
                description VARCHAR(200) NOT NULL, category VARCHAR(30) NOT NULL,
                transaction_date DATE NOT NULL, status VARCHAR(12) NOT NULL,
                INDEX ss_transaction_owner (user_id)
              )
            """);
            s.executeUpdate("""
              CREATE TABLE IF NOT EXISTS ss_sessions (
                token_hash VARCHAR(64) PRIMARY KEY, user_id VARCHAR(36) NOT NULL,
                expires_at BIGINT NOT NULL, INDEX ss_session_expiry (expires_at)
              )
            """);
        }
    }
    public String driverName() { return url.startsWith("jdbc:mysql:") ? "MySQL-compatible database" : "H2 database"; }
}

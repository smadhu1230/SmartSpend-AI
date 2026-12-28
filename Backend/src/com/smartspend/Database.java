package com.smartspend;

import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.Properties;

// JDBC connects Java directly to a relational database. No Spring Boot.
public final class Database {
    private final String url, username, password;
    public Database(boolean demo) throws IOException {
        if (demo) {
            // Public demos NEVER use local configuration or real financial records.
            url = "jdbc:h2:mem:smartspend_demo;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
            username = "sa";
            password = "";
            return;
        }
        Properties props = new Properties();
        Path config = Path.of("database.properties");
        if (Files.exists(config)) {
            try (var reader = Files.newBufferedReader(config)) { props.load(reader); }
        }
        url = setting("DB_URL", props, "db.url", "jdbc:h2:file:./data/smartspend;MODE=MySQL;DATABASE_TO_LOWER=TRUE");
        username = setting("DB_USER", props, "db.user", "sa");
        password = setting("DB_PASSWORD", props, "db.password", "");
        Files.createDirectories(Path.of("data"));
    }
    private static String setting(String env, Properties props, String key, String fallback) {
        String value = System.getenv(env);
        return value != null ? value : props.getProperty(key, fallback);
    }
    public Connection connect() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }
    public void initialize() throws SQLException {
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.executeUpdate("""
                CREATE TABLE IF NOT EXISTS transactions (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    type VARCHAR(10) NOT NULL,
                    amount DECIMAL(14,2) NOT NULL,
                    description VARCHAR(200) NOT NULL,
                    category VARCHAR(30) NOT NULL,
                    transaction_date DATE NOT NULL,
                    status VARCHAR(12) NOT NULL
                )
                """);
            s.executeUpdate("""
                CREATE TABLE IF NOT EXISTS profile (
                    id INT PRIMARY KEY,
                    name VARCHAR(100) NOT NULL,
                    email VARCHAR(254) NOT NULL,
                    monthly_budget DECIMAL(14,2) NOT NULL
                )
                """);
            try (ResultSet r = s.executeQuery("SELECT id FROM profile WHERE id=1")) {
                if (r.next()) return;
            }
            s.executeUpdate("INSERT INTO profile (id,name,email,monthly_budget) VALUES (1,'','',0)");
        }
    }
    public String driverName() { return url.startsWith("jdbc:mysql:") ? "MySQL" : "H2 file database"; }
}

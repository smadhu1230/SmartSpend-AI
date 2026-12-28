package com.smartspend;

import java.security.*;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;

// Password verification and expiring session tokens, using only JDK and JDBC.
final class AuthService {
    static final int SESSION_SECONDS = 86400;
    private static final SecureRandom RANDOM = new SecureRandom();
    private final Database database;
    AuthService(Database database) { this.database = database; }
    record Credentials(String name, String email, String password) {}
    static String email(String value) {
        String email = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if (email.length() > 254 || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
            throw new IllegalArgumentException("Enter a valid email address.");
        return email;
    }
    private static String randomHex(int length) {
        byte[] bytes = new byte[length]; RANDOM.nextBytes(bytes); return HexFormat.of().formatHex(bytes);
    }
    private static byte[] derive(String password, String salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), HexFormat.of().parseHex(salt), 600000, 256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        catch (GeneralSecurityException e) { throw new IllegalStateException("Password hashing unavailable.",e); }
        finally { spec.clearPassword(); }
    }
    private static String tokenHash(String token) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII))); }
        catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
    }
    private static boolean tokenValid(String token) { return token != null && token.matches("[a-f0-9]{64}"); }
    String register(Credentials c) throws SQLException {
        if(c == null) throw new IllegalArgumentException("Enter your details.");
        String name = c.name() == null ? "" : c.name().trim();
        String email = email(c.email()), password = c.password();
        if (name.isEmpty() || name.length() > 100) throw new IllegalArgumentException("Enter a name (1–100 characters).");
        if(password == null || password.length() < 12 || password.length() > 128) throw new IllegalArgumentException("Use a password of 12–128 characters.");
        String id = UUID.randomUUID().toString(), salt = randomHex(16);
        String hash = HexFormat.of().formatHex(derive(password,salt));
        try (Connection conn = database.connect(); PreparedStatement p = conn.prepareStatement(
                "INSERT INTO ss_users(id,email,name,password_salt,password_hash,monthly_budget) VALUES(?,?,?,?,?,0)")) {
            p.setString(1,id); p.setString(2,email); p.setString(3,name); p.setString(4,salt); p.setString(5,hash); p.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException duplicate) {
            throw new IllegalArgumentException("Unable to create account. If you already registered, sign in.");
        }
        return id;
    }
    String login(Credentials c) throws SQLException {
        if(c == null || c.password() == null || c.password().length() > 128) return null;
        String email;
        try { email = email(c.email()); } catch (IllegalArgumentException e) { return null; }
        String id=null, salt="00000000000000000000000000000000", stored="0".repeat(64);
        try (Connection conn = database.connect(); PreparedStatement p = conn.prepareStatement(
                "SELECT id,password_salt,password_hash FROM ss_users WHERE email=?")) {
            p.setString(1,email);
            try (ResultSet r=p.executeQuery()) { if(r.next()) { id=r.getString(1); salt=r.getString(2); stored=r.getString(3); } }
        }
        boolean good = MessageDigest.isEqual(derive(c.password(),salt), HexFormat.of().parseHex(stored));
        return good ? id : null;
    }
    String newSession(String userId) throws SQLException {
        String token = randomHex(32);
        long now = Instant.now().getEpochSecond();
        try (Connection conn=database.connect()) {
            try(PreparedStatement p=conn.prepareStatement("DELETE FROM ss_sessions WHERE expires_at<=?")){p.setLong(1,now);p.executeUpdate();}
            try(PreparedStatement p=conn.prepareStatement("INSERT INTO ss_sessions(token_hash,user_id,expires_at) VALUES(?,?,?)")){
                p.setString(1,tokenHash(token));p.setString(2,userId);p.setLong(3,now+SESSION_SECONDS);p.executeUpdate();
            }
        }
        return token;
    }
    String sessionUser(String token) throws SQLException {
        if(!tokenValid(token)) return null;
        try(Connection conn=database.connect();PreparedStatement p=conn.prepareStatement(
            "SELECT user_id FROM ss_sessions WHERE token_hash=? AND expires_at>?")){
            p.setString(1,tokenHash(token));p.setLong(2,Instant.now().getEpochSecond());
            try(ResultSet r=p.executeQuery()){return r.next()?r.getString(1):null;}
        }
    }
    void logout(String token) throws SQLException {
        if(!tokenValid(token))return;
        try(Connection c=database.connect();PreparedStatement p=c.prepareStatement("DELETE FROM ss_sessions WHERE token_hash=?")){
            p.setString(1,tokenHash(token));p.executeUpdate();
        }
    }
}

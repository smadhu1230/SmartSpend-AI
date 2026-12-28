package com.smartspend;

import java.sql.*;
import java.util.*;

// Each method performs one SQL operation with prepared statements.
public final class TransactionRepository {
    private final Database database;
    public TransactionRepository(Database database) { this.database = database; }
    private Transaction read(ResultSet r) throws SQLException {
        return new Transaction(r.getLong("id"), r.getString("type"), r.getBigDecimal("amount"),
            r.getString("description"), r.getString("category"), r.getDate("transaction_date").toString(), r.getString("status"));
    }
    public List<Transaction> findAll() throws SQLException {
        try (Connection c = database.connect(); PreparedStatement p = c.prepareStatement(
                "SELECT * FROM transactions ORDER BY transaction_date DESC, id DESC");
                ResultSet r = p.executeQuery()) {
            List<Transaction> list = new ArrayList<>();
            while (r.next()) list.add(read(r));
            return list;
        }
    }
    public Transaction find(long id) throws SQLException {
        try (Connection c = database.connect(); PreparedStatement p = c.prepareStatement("SELECT * FROM transactions WHERE id=?")) {
            p.setLong(1, id);
            try (ResultSet r = p.executeQuery()) { return r.next() ? read(r) : null; }
        }
    }
    private void bind(PreparedStatement p, Transaction t) throws SQLException {
        p.setString(1, t.type()); p.setBigDecimal(2, t.amount());
        p.setString(3, t.description()); p.setString(4, t.category());
        p.setDate(5, java.sql.Date.valueOf(t.date())); p.setString(6, t.status());
    }
    public Transaction add(Transaction t) throws SQLException {
        try (Connection c = database.connect(); PreparedStatement p = c.prepareStatement(
                "INSERT INTO transactions (type,amount,description,category,transaction_date,status) VALUES (?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            bind(p, t); p.executeUpdate();
            try (ResultSet r = p.getGeneratedKeys()) {
                if (!r.next()) throw new SQLException("No generated transaction ID");
                return new Transaction(r.getLong(1), t.type(), t.amount(), t.description(), t.category(), t.date(), t.status());
            }
        }
    }
    public Transaction update(long id, Transaction t) throws SQLException {
        try (Connection c = database.connect(); PreparedStatement p = c.prepareStatement(
                "UPDATE transactions SET type=?,amount=?,description=?,category=?,transaction_date=?,status=? WHERE id=?")) {
            bind(p,t); p.setLong(7,id);
            int changed = p.executeUpdate();
            if (changed == 0 && find(id) == null) return null;
            return new Transaction(id,t.type(),t.amount(),t.description(),t.category(),t.date(),t.status());
        }
    }
    public boolean delete(long id) throws SQLException {
        try (Connection c = database.connect(); PreparedStatement p = c.prepareStatement("DELETE FROM transactions WHERE id=?")) {
            p.setLong(1,id); return p.executeUpdate() > 0;
        }
    }
    public Profile profile() throws SQLException {
        try (Connection c = database.connect(); PreparedStatement p = c.prepareStatement("SELECT name,email,monthly_budget FROM profile WHERE id=1");
             ResultSet r = p.executeQuery()) {
            if (!r.next()) throw new SQLException("Profile not initialized");
            return new Profile(r.getString(1),r.getString(2),r.getBigDecimal(3));
        }
    }
    public Profile saveProfile(Profile profile) throws SQLException {
        try (Connection c = database.connect(); PreparedStatement p = c.prepareStatement(
                "UPDATE profile SET name=?,email=?,monthly_budget=? WHERE id=1")) {
            p.setString(1,profile.name()); p.setString(2,profile.email()); p.setBigDecimal(3,profile.monthlyBudget()); p.executeUpdate();
            return profile;
        }
    }
}

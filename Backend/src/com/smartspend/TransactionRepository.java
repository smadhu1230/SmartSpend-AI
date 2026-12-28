package com.smartspend;

import java.sql.*;
import java.util.*;

// One repository per authenticated request. All records are scoped to that account.
public final class TransactionRepository {
    private final Database database;
    private final String userId;
    public TransactionRepository(Database database, String userId) { this.database=database; this.userId=Objects.requireNonNull(userId); }
    private Transaction read(ResultSet r) throws SQLException {
        return new Transaction(r.getLong("id"), r.getString("type"), r.getBigDecimal("amount"),
            r.getString("description"),r.getString("category"),r.getDate("transaction_date").toString(),r.getString("status"));
    }
    public List<Transaction> findAll() throws SQLException {
        try(Connection c=database.connect();PreparedStatement p=c.prepareStatement("SELECT * FROM ss_transactions WHERE user_id=? ORDER BY transaction_date DESC,id DESC")) {
            p.setString(1,userId);
            try(ResultSet r=p.executeQuery()) { List<Transaction> list=new ArrayList<>();while(r.next())list.add(read(r));return list; }
        }
    }
    public Transaction find(long id) throws SQLException {
        try(Connection c=database.connect();PreparedStatement p=c.prepareStatement("SELECT * FROM ss_transactions WHERE id=? AND user_id=?")) {
            p.setLong(1,id);p.setString(2,userId);
            try(ResultSet r=p.executeQuery()){return r.next()?read(r):null;}
        }
    }
    private void bind(PreparedStatement p,Transaction t) throws SQLException {
        p.setString(1,t.type());p.setBigDecimal(2,t.amount());p.setString(3,t.description());p.setString(4,t.category());
        p.setDate(5,java.sql.Date.valueOf(t.date()));p.setString(6,t.status());
    }
    public Transaction add(Transaction t) throws SQLException {
        try(Connection c=database.connect();PreparedStatement p=c.prepareStatement(
            "INSERT INTO ss_transactions(type,amount,description,category,transaction_date,status,user_id) VALUES(?,?,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)){
            bind(p,t);p.setString(7,userId);p.executeUpdate();
            try(ResultSet r=p.getGeneratedKeys()){if(!r.next())throw new SQLException("No generated ID");return new Transaction(r.getLong(1),t.type(),t.amount(),t.description(),t.category(),t.date(),t.status());}
        }
    }
    public Transaction update(long id,Transaction t) throws SQLException {
        try(Connection c=database.connect();PreparedStatement p=c.prepareStatement(
            "UPDATE ss_transactions SET type=?,amount=?,description=?,category=?,transaction_date=?,status=? WHERE id=? AND user_id=?")){
            bind(p,t);p.setLong(7,id);p.setString(8,userId);
            if(p.executeUpdate()==0 && find(id)==null)return null;
            return new Transaction(id,t.type(),t.amount(),t.description(),t.category(),t.date(),t.status());
        }
    }
    public boolean delete(long id) throws SQLException {
        try(Connection c=database.connect();PreparedStatement p=c.prepareStatement("DELETE FROM ss_transactions WHERE id=? AND user_id=?")){
            p.setLong(1,id);p.setString(2,userId);return p.executeUpdate()>0;
        }
    }
    public Profile profile() throws SQLException {
        try(Connection c=database.connect();PreparedStatement p=c.prepareStatement("SELECT name,email,monthly_budget FROM ss_users WHERE id=?")){
            p.setString(1,userId);
            try(ResultSet r=p.executeQuery()){if(!r.next())throw new SQLException("Account not found.");return new Profile(r.getString(1),r.getString(2),r.getBigDecimal(3));}
        }
    }
    public Profile saveProfile(Profile profile) throws SQLException {
        if(profile.name().isBlank())throw new IllegalArgumentException("Name cannot be empty.");
        try(Connection c=database.connect();PreparedStatement p=c.prepareStatement("UPDATE ss_users SET name=?,monthly_budget=? WHERE id=?")){
            p.setString(1,profile.name());p.setBigDecimal(2,profile.monthlyBudget());p.setString(3,userId);p.executeUpdate();
        }
        return profile();
    }
}

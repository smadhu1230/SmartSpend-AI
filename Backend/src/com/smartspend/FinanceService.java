package com.smartspend;

import java.math.*;
import java.time.*;
import java.sql.SQLException;
import java.util.*;
import static java.math.BigDecimal.ZERO;

// Java business logic: validation, totals, and explainable spending insights.
public final class FinanceService {
    private final TransactionRepository repo;
    public FinanceService(TransactionRepository repo) { this.repo = repo; }
    public static Transaction validate(Transaction t) {
        if (t == null) throw new IllegalArgumentException("Transaction is required.");
        String type = t.type();
        if (!"income".equals(type) && !"expense".equals(type)) throw new IllegalArgumentException("Choose income or expense.");
        BigDecimal amount = money(t.amount(), false);
        String description = length(t.description(), 200, "Description");
        String category = t.category() == null || t.category().isBlank() ? "Other" : t.category();
        if (!Set.of("Food","Travel","Shopping","Bills","Salary","Other").contains(category)) throw new IllegalArgumentException("Choose a valid category.");
        String date = t.date() == null || t.date().isBlank() ? LocalDate.now().toString() : t.date();
        try { LocalDate parsed = LocalDate.parse(date); if (parsed.getYear() < 1900 || parsed.getYear() > 9999) throw new IllegalArgumentException("Invalid date."); }
        catch (DateTimeException e) { throw new IllegalArgumentException("Enter a valid date (YYYY-MM-DD)."); }
        String status = t.status() == null ? "completed" : t.status();
        if (!Set.of("completed","pending").contains(status)) throw new IllegalArgumentException("Invalid status.");
        return new Transaction(null,type,amount,description,category,date,status);
    }
    public static Profile validate(Profile p) {
        if (p == null) throw new IllegalArgumentException("Profile is required.");
        String email = length(p.email(),254,"Email");
        if (!email.isEmpty() && !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) throw new IllegalArgumentException("Enter a valid email.");
        return new Profile(length(p.name(),100,"Name"),email,money(p.monthlyBudget(),true));
    }
    private static String length(String s, int max, String field) {
        s = s == null ? "" : s.trim();
        if (s.length() > max) throw new IllegalArgumentException(field + " is too long.");
        return s;
    }
    private static BigDecimal money(BigDecimal n, boolean allowZero) {
        if (n == null || n.signum() < 0 || (!allowZero && n.signum() == 0) || n.compareTo(new BigDecimal("999999999999.99")) > 0)
            throw new IllegalArgumentException("Enter a valid " + (allowZero ? "nonnegative" : "positive") + " amount.");
        try { return n.setScale(2,RoundingMode.UNNECESSARY); }
        catch (ArithmeticException e) { throw new IllegalArgumentException("Use at most 2 decimal places."); }
    }
    public record Summary(BigDecimal income, BigDecimal expense, BigDecimal balance, BigDecimal savingsRate) {}
    public static Summary summarize(List<Transaction> list) {
        BigDecimal income=ZERO, expense=ZERO;
        for (Transaction t : list) {
            if (!"completed".equals(t.status())) continue;
            if ("income".equals(t.type())) income = income.add(t.amount());
            else expense = expense.add(t.amount());
        }
        BigDecimal balance=income.subtract(expense);
        BigDecimal rate=income.signum()==0 ? ZERO : balance.multiply(BigDecimal.valueOf(100)).divide(income,2,RoundingMode.HALF_UP);
        return new Summary(income,expense,balance,rate);
    }
    public Summary summary() throws SQLException { return summarize(repo.findAll()); }
    public record Insights(String month, BigDecimal monthIncome, BigDecimal monthExpense, BigDecimal savingsRate,
      BigDecimal budget, BigDecimal remaining, BigDecimal budgetUsage, String topCategory, BigDecimal topCategoryAmount,
      BigDecimal forecast, int historyMonths, List<String> messages) {}
    public Insights insights() throws SQLException {
        List<Transaction> all = repo.findAll();
        YearMonth month = YearMonth.now();
        List<Transaction> current = new ArrayList<>();
        Map<YearMonth,BigDecimal> history = new TreeMap<>();
        Map<String,BigDecimal> categories = new TreeMap<>();
        for (Transaction t : all) {
            if (!"completed".equals(t.status())) continue;
            YearMonth tm = YearMonth.from(LocalDate.parse(t.date()));
            if (tm.equals(month) && !LocalDate.parse(t.date()).isAfter(LocalDate.now())) {
                current.add(t);
                if ("expense".equals(t.type())) categories.merge(t.category(),t.amount(),BigDecimal::add);
            } else if (tm.isBefore(month) && "expense".equals(t.type())) history.merge(tm,t.amount(),BigDecimal::add);
        }
        Summary s = summarize(current);
        BigDecimal budget=repo.profile().monthlyBudget();
        BigDecimal remaining=budget.subtract(s.expense());
        BigDecimal usage=budget.signum()==0 ? ZERO : s.expense().multiply(BigDecimal.valueOf(100)).divide(budget,2,RoundingMode.HALF_UP);
        var top=categories.entrySet().stream().max(Map.Entry.comparingByValue()).orElse(null);
        int count=history.size();
        BigDecimal forecast=count==0 ? null : history.values().stream().reduce(ZERO,BigDecimal::add).divide(BigDecimal.valueOf(count),2,RoundingMode.HALF_UP);
        List<String> messages=new ArrayList<>();
        messages.add(top==null ? "No completed expenses recorded this month yet." : "Top expense category: "+top.getKey()+" (₹"+top.getValue()+").");
        messages.add(budget.signum()==0 ? "Set a monthly budget in Profile to track your spending limit." :
            usage.compareTo(BigDecimal.valueOf(100))>=0 ? "Your monthly spending has reached or exceeded your budget." :
            usage.compareTo(BigDecimal.valueOf(80))>=0 ? "You have used at least 80% of your monthly budget." :
            "You have ₹"+remaining+" remaining in your monthly budget.");
        messages.add(forecast==null ? "Add expenses from a completed previous month for a historical estimate." :
            "Past recorded monthly expense average: ₹"+forecast+" across "+count+" month(s). This is an estimate, not a guarantee.");
        return new Insights(month.toString(),s.income(),s.expense(),s.savingsRate(),budget,remaining,usage,
            top==null ? null : top.getKey(),top==null ? ZERO : top.getValue(),forecast,count,messages);
    }
    public String answer(String question) throws SQLException {
        if (question == null || question.isBlank() || question.length()>500) throw new IllegalArgumentException("Enter a question (1–500 characters).");
        Insights i=insights();
        String q=question.toLowerCase(Locale.ROOT);
        if (q.contains("over") || q.contains("categor")) return i.messages().get(0)+" "+i.messages().get(1);
        if (q.contains("budget") || q.contains("limit")) return i.messages().get(1);
        if (q.contains("forecast") || q.contains("predict") || q.contains("next month")) return i.messages().get(2);
        if (q.contains("save") || q.contains("saving")) return "Recorded net savings this month: ₹"+i.monthIncome().subtract(i.monthExpense())+". Review the largest expense category and choose a realistic spending limit.";
        if (q.contains("income")) return "Recorded completed income this month: ₹"+i.monthIncome()+".";
        if (q.contains("spend") || q.contains("expense")) return "Recorded completed expenses this month: ₹"+i.monthExpense()+". "+i.messages().get(0);
        return "I am a rule-based assistant. Ask about this month's expenses, income, savings, categories, budget, or historical forecast.";
    }
}

package com.smartspend;

import java.math.BigDecimal;

// A transaction is an object with the same fields as a database row.
public record Transaction(Long id, String type, BigDecimal amount,
                          String description, String category, String date, String status) {}

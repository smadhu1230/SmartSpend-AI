package com.smartspend;

import java.math.BigDecimal;

public record Profile(String name, String email, BigDecimal monthlyBudget) {}

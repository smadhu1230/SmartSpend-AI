// Shared types for SmartSpend AI
export type TransactionType = "income" | "expense";

export type Category =
  | "Food"
  | "Travel"
  | "Shopping"
  | "Bills"
  | "Salary"
  | "Other";

export interface Transaction {
  id?: number | string;
  type: TransactionType;
  amount: number;
  description?: string;
  category?: Category;
  date?: string; // ISO
  status?: "completed" | "pending";
}

export interface BalanceResponse {
  balance?: number;
  income?: number;
  expense?: number;
  // Spring Boot may return a number directly — handled in caller
  [k: string]: unknown;
}

export interface AddTransactionPayload {
  status?: "completed" | "pending";
  type: TransactionType;
  amount: number;
  description?: string;
  category?: Category;
  date?: string;
}

export interface Profile {
  name: string;
  email: string;
  monthlyBudget: number;
}
export interface Summary {
  balance: number;
  income: number;
  expense: number;
  savingsRate: number;
}
export interface Insights {
  month: string;
  monthIncome: number;
  monthExpense: number;
  savingsRate: number;
  budget: number;
  remaining: number;
  budgetUsage: number;
  topCategory: string | null;
  topCategoryAmount: number;
  forecast: number | null;
  historyMonths: number;
  messages: string[];
}

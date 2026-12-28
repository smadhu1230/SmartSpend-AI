// Relative URL works both with Vite's dev proxy and Java's built-in web server.
import type { Transaction, AddTransactionPayload, Profile, Insights, Summary } from "./types";
const API_BASE = "/api";
export class ApiError extends Error {
  constructor(message: string, public status: number) { super(message); }
}

async function request<T>(path: string, method = "GET", data?: unknown): Promise<T> {
  let response: Response;
  try {
    response = await fetch(API_BASE + path, {
      method, credentials: "same-origin", headers: { "X-SmartSpend-Request": "1", ...(data === undefined ? {} : { "Content-Type": "application/json" }) },
      body: data === undefined ? undefined : JSON.stringify(data),
    });
  } catch {
    throw new Error("Cannot connect to the Java backend. Keep START.cmd running.");
  }
  if (!response.ok) {
    let message = "Request failed (" + response.status + "). Check the backend.";
    try { const data = await response.json(); if (data.message) message = data.message; } catch { /* use default */ }
    if (response.status === 401 && !path.startsWith("/auth/")) window.dispatchEvent(new Event("smartspend:expired"));
    throw new ApiError(message, response.status);
  }
  return response.json() as Promise<T>;
}
export const getTransactions = () => request<Transaction[]>("/all");
export const getBalance = () => request<number>("/balance");
export const getSummary = () => request<Summary>("/summary");
export const addTransaction = (data: AddTransactionPayload) => request<Transaction>("/add", "POST", data);
export const updateTransaction = (id: number | string, data: AddTransactionPayload) => request<Transaction>("/transactions/" + id, "PUT", data);
export const deleteTransaction = (id: number | string) => request<{message:string}>("/transactions/" + id, "DELETE");
export const getProfile = () => request<Profile>("/profile");
export const saveProfile = (data: Profile) => request<Profile>("/profile", "PUT", data);
export const getInsights = () => request<Insights>("/insights");
export const askAdvisor = (question: string) => request<{message:string}>("/advisor", "POST", {question});

export const currentAccount = () => request<Profile>("/auth/me");
export const register = (data: {name:string;email:string;password:string}) => request<Profile>("/auth/register", "POST", data);
export const login = (data: {email:string;password:string}) => request<Profile>("/auth/login", "POST", data);
export const logout = () => request<{message:string}>("/auth/logout", "POST");

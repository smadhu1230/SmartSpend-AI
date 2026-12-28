import { useQuery, useQueryClient } from "@tanstack/react-query";
import * as api from "@/lib/api";
import type { AddTransactionPayload } from "@/lib/types";

// React Query keeps the shared records current across dashboard, reports and history.
export function useFinance() {
  const client = useQueryClient();
  const query = useQuery({ queryKey: ["transactions"], queryFn: api.getTransactions, retry: false });
  const summary = useQuery({ queryKey: ["summary"], queryFn: api.getSummary, retry: false });
  const transactions = query.data ?? [];
  const refresh = async () => {
    await Promise.all([
      client.invalidateQueries({ queryKey: ["transactions"] }),
      client.invalidateQueries({ queryKey: ["summary"] }),
      client.invalidateQueries({ queryKey: ["insights"] }),
    ]);
  };
  async function add(data: AddTransactionPayload) { await api.addTransaction(data); await refresh(); }
  async function update(id: number | string, data: AddTransactionPayload) { await api.updateTransaction(id,data); await refresh(); }
  async function remove(id: number | string) { await api.deleteTransaction(id); await refresh(); }
  return {
    transactions, loading: query.isPending || summary.isPending,
    error: query.error ?? summary.error, refresh, add, update, remove,
    balance: summary.data?.balance ?? 0,
    income: summary.data?.income ?? 0,
    expense: summary.data?.expense ?? 0,
    savingsRate: summary.data?.savingsRate ?? 0,
  };
}

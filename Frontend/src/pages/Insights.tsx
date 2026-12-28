import { PageLayout } from "@/components/PageLayout";
import { AIAdvisor } from "@/components/AIAdvisor";
import { getInsights } from "@/lib/api";
import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { TrendingUp, Target, Brain } from "lucide-react";
const money = (n:number) => "₹" + n.toLocaleString("en-IN",{maximumFractionDigits:2});

export default function Insights() {
  const {data:i,isPending,error}=useQuery({queryKey:["insights"],queryFn:getInsights,retry:false});
  return <PageLayout>
    <div className="mb-8"><div className="inline-flex items-center gap-2 rounded-full glass px-3 py-1.5 text-xs font-semibold mb-3"><Brain className="h-4 w-4"/> Java rule-based analysis</div><h1 className="font-display text-3xl md:text-4xl font-bold">Smart Spending Advisor</h1><p className="text-muted-foreground mt-1">Insights calculated from your actual saved transactions, not a generative AI model.</p></div>
    {isPending ? <p>Loading insights…</p> : error ? <p role="alert">{error.message}</p> : i && <>
      <p className="text-sm text-muted-foreground mb-3">Current month: {i.month} · completed transactions</p>
      <section className="grid gap-4 md:grid-cols-3 mb-8">
        <div className="glass-card p-6"><TrendingUp className="h-5 w-5 text-violet mb-2"/><h2 className="text-sm font-semibold">Historical spending estimate</h2><div className="font-display text-3xl font-bold mt-2">{i.forecast===null?"—":money(i.forecast)}</div><p className="text-xs text-muted-foreground mt-1">{i.forecast===null?"Not enough previous-month data":`Average of ${i.historyMonths} recorded past month(s)`}</p></div>
        <div className="glass-card p-6"><Target className="h-5 w-5 text-emerald mb-2"/><h2 className="text-sm font-semibold">Monthly net savings</h2><div className="font-display text-3xl font-bold mt-2">{money(i.monthIncome-i.monthExpense)}</div><p className="text-xs text-muted-foreground mt-1">Income {money(i.monthIncome)} · Expense {money(i.monthExpense)}</p></div>
        <div className="glass-card p-6"><Target className="h-5 w-5 text-amber mb-2"/><h2 className="text-sm font-semibold">Monthly budget usage</h2><div className="font-display text-3xl font-bold mt-2">{i.budget>0 ? i.budgetUsage.toFixed(1)+"%" : "Not set"}</div><div className="h-2 mt-3 rounded-full bg-secondary"><div className="h-2 rounded-full bg-gradient-rose" style={{width:Math.max(0,Math.min(100,i.budgetUsage))+"%"}}/></div><p className="text-xs text-muted-foreground mt-2">{i.budget>0 ? money(i.remaining)+" remaining" : <Link to="/profile" className="underline">Set your limit</Link>}</p></div>
      </section>
      <AIAdvisor insights={i.messages}/>
    </>}
  </PageLayout>
}

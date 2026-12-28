// Reports page
import { PageLayout } from "@/components/PageLayout";
import { useFinance } from "@/hooks/useFinance";
import { CategoryPieChart, IncomeVsExpenseLine, SavingsTrendChart } from "@/components/Charts";
import { Button } from "@/components/ui/button";
import { Download, FileText, TrendingUp, PiggyBank } from "lucide-react";
import { CountUp } from "@/components/CountUp";


const Reports = () => {
  const { transactions, income, expense, balance, savingsRate } = useFinance();

  const exportPdf = () => {
    window.print();
  };

  const exportCsv = () => {
    const quote = (x: unknown) => {
      let v=String(x ?? "");
      if (/^[=+@\-\t\r]/.test(v)) v="'"+v;
      return '"' + v.replace(/"/g,'""') + '"';
    };
    const header=["Date","Description","Category","Type","Amount","Status"];
    const rows=transactions.map(t=>[t.date,t.description,t.category,t.type,t.amount,t.status]);
    const csv=[header,...rows].map(row=>row.map(quote).join(",")).join("\r\n");
    const url=URL.createObjectURL(new Blob(["\uFEFF"+csv],{type:"text/csv;charset=utf-8"}));
    const link=document.createElement("a");link.href=url;link.download="smartspend-transactions.csv";link.click();
    setTimeout(()=>URL.revokeObjectURL(url),1000);
  };
  return (
    <PageLayout>
      <div className="flex flex-wrap items-end justify-between gap-4 mb-8">
        <div>
          <h1 className="font-display text-3xl md:text-4xl font-bold tracking-tight">Reports & Analytics</h1>
          <p className="text-muted-foreground mt-1">Deep dive into your financial story.</p>
        </div>
        <div className="flex gap-2 flex-wrap"><Button onClick={exportCsv} variant="outline"><Download className="mr-2 h-4 w-4"/> Export CSV</Button><Button onClick={exportPdf} className="bg-gradient-primary text-white border-0 hover-lift">
          <Download className="mr-2 h-4 w-4" /> Print / Save PDF
        </Button></div>
      </div>

      <section className="grid gap-4 md:grid-cols-4 mb-6">
        {[
          { label: "Income", value: income, icon: TrendingUp, color: "from-emerald to-mint" },
          { label: "Expense", value: expense, icon: FileText, color: "from-rose to-amber" },
          { label: "Net Savings", value: balance, icon: PiggyBank, color: "from-sky to-violet" },
          { label: "Savings Rate", value: savingsRate, icon: TrendingUp, color: "from-violet to-rose", suffix: "%", prefix: "" },
        ].map((c) => (
          <div key={c.label} className="glass-card p-5 hover-lift">
            <div className="text-xs font-semibold text-muted-foreground">{c.label.toUpperCase()}</div>
            <div className="mt-1 text-2xl font-display font-bold tabular-nums">
              <CountUp value={c.value} prefix={c.prefix ?? "₹"} />{c.suffix}
            </div>
          </div>
        ))}
      </section>

      <section className="grid gap-4 lg:grid-cols-2 mb-6">
        <div className="glass-card p-6">
          <h3 className="font-display font-semibold text-lg mb-1">Income vs Expense</h3>
          <p className="text-xs text-muted-foreground mb-4">Trend over time</p>
          <IncomeVsExpenseLine transactions={transactions} />
        </div>
        <div className="glass-card p-6">
          <h3 className="font-display font-semibold text-lg mb-1">Category Breakdown</h3>
          <p className="text-xs text-muted-foreground mb-4">Distribution of expenses</p>
          <CategoryPieChart transactions={transactions} />
        </div>
      </section>

      <section className="glass-card p-6">
        <h3 className="font-display font-semibold text-lg mb-1">Savings Trend</h3>
        <p className="text-xs text-muted-foreground mb-4">Net savings by month</p>
        <SavingsTrendChart transactions={transactions} />
      </section>
    </PageLayout>
  );
};

export default Reports;

import { publicDemo } from "@/lib/demo";
// Wraps every page with navbar + footer
import { ReactNode } from "react";
import { Navbar } from "./Navbar";
import { Footer } from "./Footer";
import { useFinance } from "@/hooks/useFinance";
import { Button } from "@/components/ui/button";

export function PageLayout({ children }: { children: ReactNode }) {
  const { error, refresh } = useFinance();
  return (
    <div className="min-h-screen flex flex-col">
      <Navbar />
      <main className="flex-1 container py-8 animate-fade-in">{publicDemo && <div role="note" className="mb-5 rounded-xl border border-emerald/30 bg-emerald/10 p-4 text-sm"><strong>Public portfolio demo.</strong> Fictional sample records only. Add, edit, delete and profile saving are disabled. Run the project locally for full CRUD and MySQL.</div>}{error && <div role="alert" className="mb-5 rounded-xl border border-rose/30 bg-rose/10 p-4 text-sm flex items-center justify-between gap-3"><span>{error.message} Totals may be unavailable.</span><Button size="sm" variant="outline" onClick={() => void refresh()}>Retry</Button></div>}{children}</main>
      <Footer />
    </div>
  );
}

// Footer
import { Sparkles, Github } from "lucide-react";

export function Footer() {
  return (
    <footer className="mt-20 border-t border-border/60 bg-white/40 backdrop-blur">
      <div className="container py-10 grid gap-8 md:grid-cols-4">
        <div>
          <div className="flex items-center gap-2 mb-3">
            <div className="h-8 w-8 rounded-lg bg-gradient-emerald flex items-center justify-center text-white">
              <Sparkles className="h-4 w-4" />
            </div>
            <span className="font-display font-bold gradient-text">SmartSpend AI</span>
          </div>
          <p className="text-sm text-muted-foreground">Track income, expenses and budget limits.</p>
        </div>
        <div><h4 className="font-display font-semibold mb-3 text-sm">Project</h4><p className="text-sm text-muted-foreground">Local, single-user budget tracker. Built with React, Java and JDBC.</p></div>
        <div><h4 className="font-display font-semibold mb-3 text-sm">Privacy</h4><p className="text-sm text-muted-foreground">Your transactions stay in your configured local database.</p></div>
        <div><a href="https://github.com/smadhu1230/spendcraft-ai" target="_blank" rel="noreferrer" className="inline-flex items-center gap-2 text-sm text-muted-foreground hover:text-emerald"><Github className="h-4 w-4" /> Original GitHub project</a></div>
      </div>
      <div className="border-t border-border/60 py-4 text-center text-xs text-muted-foreground">
        © 2026 SmartSpend AI · Personal finance project
      </div>
    </footer>
  );
}

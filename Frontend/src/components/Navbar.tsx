// Top navigation with glassmorphism
import { Link, useLocation } from "react-router-dom";
import { Sparkles, LayoutDashboard, ArrowLeftRight, Brain, BarChart3, User, LogOut } from "lucide-react";
import { useFinance } from "@/hooks/useFinance";
import { cn, profileInitials } from "@/lib/utils";
import { useQuery } from "@tanstack/react-query";
import { getProfile, logout } from "@/lib/api";
import { toast } from "sonner";
import { announceSessionChange } from "@/components/AccountGate";

const links = [
  { to: "/", label: "Dashboard", icon: LayoutDashboard },
  { to: "/transactions", label: "Transactions", icon: ArrowLeftRight },
  { to: "/insights", label: "Insights", icon: Brain },
  { to: "/reports", label: "Reports", icon: BarChart3 },
  { to: "/profile", label: "Profile", icon: User },
];

export function Navbar() {
  const { pathname } = useLocation();
  const { error, loading } = useFinance();
  const { data: profile } = useQuery({ queryKey: ["profile"], queryFn: getProfile, retry: false });
  return (
    <header className="sticky top-0 z-50 w-full">
      <div className="glass border-b border-white/40">
        <div className="container flex h-16 items-center justify-between gap-4">
          <Link to="/" className="flex items-center gap-2 group">
            <div className="relative">
              <div className="absolute inset-0 bg-gradient-emerald blur-md opacity-60 group-hover:opacity-100 transition-opacity rounded-full" />
              <div className="relative h-9 w-9 rounded-xl bg-gradient-emerald flex items-center justify-center text-white">
                <Sparkles className="h-5 w-5" />
              </div>
            </div>
            <div className="leading-tight">
              <div className="font-display font-bold text-lg gradient-text">SmartSpend AI</div>
              <div className="text-[10px] text-muted-foreground -mt-0.5 hidden sm:block">Track smarter. Spend wiser.</div>
            </div>
          </Link>

          <nav className="hidden md:flex items-center gap-1">
            {links.map(({ to, label, icon: Icon }) => {
              const active = pathname === to;
              return (
                <Link
                  key={to}
                  to={to}
                  className={cn(
                    "relative flex items-center gap-2 px-4 py-2 rounded-full text-sm font-medium transition-all",
                    active
                      ? "text-white bg-gradient-primary shadow-lg"
                      : "text-muted-foreground hover:text-foreground hover:bg-white/60"
                  )}
                >
                  <Icon className="h-4 w-4" />
                  {label}
                </Link>
              );
            })}
          </nav>

          <div className="flex items-center gap-2">
            <div className="hidden sm:flex items-center gap-2 px-3 py-1.5 rounded-full bg-emerald/10 border border-emerald/20">
              <div className="h-2 w-2 rounded-full bg-emerald" />
              <span className="text-xs font-medium text-emerald">{error ? "Backend offline" : loading ? "Connecting…" : "Database connected"}</span>
            </div>
            <Link to="/profile" aria-label="Open profile" title={profile?.name || "Your profile"} className="h-9 w-9 rounded-full bg-gradient-violet flex items-center justify-center text-white text-sm font-semibold shadow-lg">
              {profileInitials(profile?.name)}
            </Link>
            <button type="button" aria-label="Sign out" title="Sign out" className="p-2 rounded-lg text-muted-foreground hover:bg-white/60 hover:text-foreground" onClick={async () => { try { await logout(); announceSessionChange(); } catch (e) { toast.error(e instanceof Error ? e.message : "Unable to sign out"); } }}>
              <LogOut className="h-4 w-4" />
            </button>
          </div>
        </div>

        {/* Mobile nav */}
        <nav className="md:hidden flex items-center justify-around border-t border-white/40 px-2 py-2">
          {links.map(({ to, icon: Icon, label }) => {
            const active = pathname === to;
            return (
              <Link key={to} to={to} className={cn("flex flex-col items-center gap-0.5 px-3 py-1 rounded-lg text-[10px]", active ? "text-emerald" : "text-muted-foreground")}>
                <Icon className="h-4 w-4" />
                {label}
              </Link>
            );
          })}
        </nav>
      </div>
    </header>
  );
}

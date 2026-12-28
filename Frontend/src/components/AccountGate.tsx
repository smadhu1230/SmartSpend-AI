import { useCallback, useEffect, useRef, useState, type ReactNode } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { currentAccount, ApiError, login, register } from "@/lib/api";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Button } from "@/components/ui/button";
import { Sparkles, LockKeyhole, Wallet } from "lucide-react";
import type { Profile } from "@/lib/types";

// Signal cookie/account changes between tabs. No credentials or tokens are stored here.
export function announceSessionChange() {
  try { localStorage.setItem("smartspend-session-change", crypto.randomUUID()); } catch { /* storage may be disabled */ }
  window.dispatchEvent(new Event("smartspend:changed"));
}

function AuthPage({ onSuccess }: { onSuccess: (account: Profile) => void }) {
  const [create,setCreate]=useState(false);
  const [name,setName]=useState("");
  const [email,setEmail]=useState("");
  const [password,setPassword]=useState("");
  const [error,setError]=useState("");
  const [busy,setBusy]=useState(false);
  async function submit(e: React.FormEvent) {
    e.preventDefault();setError("");setBusy(true);
    try { const account=create?await register({name,email,password}):await login({email,password});setPassword("");onSuccess(account); }
    catch(e) {setError(e instanceof Error?e.message:"Unable to sign in.");}
    finally {setBusy(false);}
  }
  return <main className="min-h-screen flex items-center justify-center p-5 md:p-12">
    <div className="w-full max-w-5xl grid md:grid-cols-2 glass-card overflow-hidden">
      <section className="relative bg-gradient-hero p-9 md:p-12 flex flex-col justify-center gap-5 border-b md:border-b-0 md:border-r border-white/50">
        <div className="flex items-center gap-3"><span className="h-12 w-12 bg-gradient-emerald rounded-2xl flex items-center justify-center text-white"><Sparkles className="h-6 w-6"/></span><div><div className="font-display font-bold text-xl gradient-text">SmartSpend AI</div><div className="text-sm text-muted-foreground">Track smarter. Spend wiser.</div></div></div>
        <h1 className="font-display text-4xl font-bold tracking-tight">Take control of your money.</h1>
        <p className="text-muted-foreground text-lg">Track your income, expenses and monthly budget in one personal workspace.</p>
        <div className="flex items-center gap-2 text-sm"><Wallet className="h-5 w-5 text-emerald"/> Personal dashboard and spending insights</div>
        <div className="flex items-center gap-2 text-sm"><LockKeyhole className="h-5 w-5 text-emerald"/> Separate records for each account</div>
      </section>
      <section className="p-8 md:p-12">
        <h2 className="font-display text-3xl font-bold">{create?"Create your account":"Welcome back"}</h2>
        <p className="text-muted-foreground text-sm mt-2 mb-6">{create?"Get started with your personal budget.":"Sign in to view and manage your finances."}</p>
        <form className="space-y-4" onSubmit={submit}>
          {create && <div><Label htmlFor="auth-name">Full name</Label><Input id="auth-name" autoComplete="name" required maxLength={100} value={name} onChange={e=>setName(e.target.value)}/></div>}
          <div><Label htmlFor="auth-email">Email address</Label><Input id="auth-email" autoComplete="email" type="email" required maxLength={254} value={email} onChange={e=>setEmail(e.target.value)}/></div>
          <div><Label htmlFor="auth-password">Password</Label><Input id="auth-password" type="password" autoComplete={create?"new-password":"current-password"} required minLength={create?12:1} maxLength={128} value={password} onChange={e=>setPassword(e.target.value)}/>{create && <p className="text-xs text-muted-foreground mt-1">Use at least 12 characters. Do not reuse your banking password.</p>}</div>
          {error && <p role="alert" className="text-sm font-medium text-rose">{error}</p>}
          <Button type="submit" disabled={busy} className="w-full bg-gradient-emerald text-white">{busy?"Please wait…":create?"Create account":"Sign in"}</Button>
        </form>
        <p className="mt-5 text-center text-sm text-muted-foreground">{create?"Already have an account?":"New to SmartSpend?"} <button className="font-semibold text-emerald hover:underline" disabled={busy} onClick={()=>{setCreate(!create);setPassword("");setError("");}}>{create?"Sign in":"Create account"}</button></p>
        <p className="mt-6 text-xs text-muted-foreground">Student portfolio application. Use sample financial amounts, not bank credentials or sensitive information. Password recovery and email verification are not configured.</p>
      </section>
    </div>
  </main>;
}
export function AccountGate({children}:{children:ReactNode}) {
  const client=useQueryClient();
  const [state,setState]=useState<{account:Profile|null;loading:boolean;error:string}>({account:null,loading:true,error:""});
  const revision=useRef(0);
  const refresh=useCallback(async()=>{
    const version=++revision.current;
    setState({account:null,loading:true,error:""});client.clear();
    try {const account=await currentAccount(); if(version===revision.current)setState({account,loading:false,error:""});}
    catch(e){if(version===revision.current)setState({account:null,loading:false,error:e instanceof ApiError&&e.status===401?"":e instanceof Error?e.message:"Unable to connect."});}
  },[client]);
  useEffect(()=>{
    void refresh();
    const changed=()=>void refresh();
    const storage=(e:StorageEvent)=>{if(e.key==="smartspend-session-change")changed();};
    const expired=()=>{++revision.current;client.clear();setState({account:null,loading:false,error:""});};
    window.addEventListener("smartspend:changed",changed);window.addEventListener("smartspend:expired",expired);window.addEventListener("storage",storage);
    return ()=>{window.removeEventListener("smartspend:changed",changed);window.removeEventListener("smartspend:expired",expired);window.removeEventListener("storage",storage);};
  },[refresh,client]);
  if(state.loading)return <main className="min-h-screen grid place-items-center text-muted-foreground">Connecting to SmartSpend…</main>;
  if(state.error)return <main className="min-h-screen grid place-items-center p-6"><div className="glass-card p-6 text-center"><p role="alert">{state.error}</p><Button className="mt-4" onClick={()=>void refresh()}>Retry</Button></div></main>;
  if(!state.account)return <AuthPage onSuccess={()=>announceSessionChange()}/>;
  return <>{children}</>;
}

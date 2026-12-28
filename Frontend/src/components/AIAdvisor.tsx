import { publicDemo } from "@/lib/demo";
import { useState } from "react";
import { Brain, Send, Sparkles, Lightbulb } from "lucide-react";
import { Input } from "@/components/ui/input";
import { Button } from "@/components/ui/button";
import { askAdvisor } from "@/lib/api";
const prompts=["How much did I spend this month?","How much have I saved?","Where am I overspending?","What is my budget?","Forecast next month"];
export function AIAdvisor({insights}:{insights:string[]}) {
  const [messages,setMessages]=useState<{role:"user"|"advisor";text:string}[]>([{role:"advisor",text:"Ask me about your saved expenses, income, savings, and budget. I use Java rules and database totals."}]);
  const [input,setInput]=useState("");
  const [busy,setBusy]=useState(false);
  async function send(text:string) {
    if(!text.trim()||busy)return;
    setBusy(true);setInput("");setMessages(m=>[...m,{role:"user",text}]);
    try {const r=await askAdvisor(text);setMessages(m=>[...m,{role:"advisor",text:r.message}]);}
    catch(e){setMessages(m=>[...m,{role:"advisor",text:e instanceof Error?e.message:"Could not load advice."}]);}
    finally{setBusy(false);}
  }
  return <div className="grid gap-4 lg:grid-cols-5">
    <div className="lg:col-span-2 space-y-3">{insights.map((s,i)=><div key={i} className="glass-card p-4 flex gap-3"><Lightbulb className="shrink-0 h-5 w-5 text-emerald"/><p className="text-sm">{s}</p></div>)}</div>
    <div className="lg:col-span-3 glass-card p-5 flex flex-col min-h-[420px]"><div className="flex gap-2 items-center border-b pb-3 mb-3"><Brain className="h-6 w-6 text-violet"/><div><h3 className="font-display font-semibold">SmartSpend Advisor</h3><p className="text-xs text-muted-foreground">Rule-based · {publicDemo ? "sample data" : "runs locally"}</p></div></div>
      <div className="flex-1 max-h-72 overflow-auto space-y-3" aria-live="polite">{messages.map((m,i)=><div key={i} className={"flex "+(m.role==="user"?"justify-end":"justify-start")}><div className={"rounded-xl max-w-[85%] p-3 text-sm "+(m.role==="user"?"bg-gradient-primary text-white":"bg-secondary")}>{m.text}</div></div>)}</div>
      <div className="flex flex-wrap gap-2 my-3">{prompts.map(p=><button disabled={busy} key={p} onClick={()=>void send(p)} className="rounded-full bg-emerald/10 px-3 py-1 text-xs text-emerald"><Sparkles className="inline h-3 w-3 mr-1"/>{p}</button>)}</div>
      <form className="flex gap-2" onSubmit={e=>{e.preventDefault();void send(input)}}><Input aria-label="Ask advisor" placeholder={publicDemo ? "Ask about the sample spending" : "Ask about your spending"} value={input} maxLength={500} onChange={e=>setInput(e.target.value)}/><Button disabled={busy} type="submit" aria-label="Send question" size="icon" className="bg-gradient-emerald text-white"><Send className="h-4 w-4"/></Button></form>
    </div>
  </div>
}

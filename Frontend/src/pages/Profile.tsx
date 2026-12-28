import { publicDemo } from "@/lib/demo";
import { PageLayout } from "@/components/PageLayout";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Button } from "@/components/ui/button";
import { Mail, User, Target } from "lucide-react";
import { useState, useEffect } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { getProfile, saveProfile } from "@/lib/api";
import { toast } from "sonner";
import { profileInitials } from "@/lib/utils";

export default function Profile() {
  const client = useQueryClient();
  const { data, isPending, error } = useQuery({queryKey:["profile"],queryFn:getProfile,retry:false});
  const [name,setName] = useState("");
  const [email,setEmail] = useState("");
  const [budget,setBudget] = useState("0");
  const [saving,setSaving] = useState(false);
  useEffect(() => { if(data) { setName(data.name);setEmail(data.email);setBudget(String(data.monthlyBudget)); } },[data]);
  async function save(e: React.FormEvent) {
    e.preventDefault();setSaving(true);
    try {
      const result=await saveProfile({name,email,monthlyBudget:Number(budget)});
      client.setQueryData(["profile"],result);
      await client.invalidateQueries({queryKey:["insights"]});
      toast.success("Profile and budget saved to the database.");
    } catch(e) { toast.error(e instanceof Error ? e.message : "Unable to save profile"); }
    finally { setSaving(false); }
  }
  return <PageLayout>
    <div className="mb-8"><h1 className="font-display text-3xl md:text-4xl font-bold">Profile</h1><p className="text-muted-foreground mt-1">Manage your local profile and monthly budget.</p></div>
    {error ? <p role="alert">{error.message}</p> : <div className="grid gap-6 lg:grid-cols-3">
      <div className="glass-card p-6 text-center"><div className="h-24 w-24 rounded-full bg-gradient-violet flex items-center justify-center text-white text-3xl font-bold mx-auto">{profileInitials(data?.name)}</div><h2 className="mt-4 font-semibold text-xl">{data?.name || "Your profile"}</h2><p className="text-sm text-muted-foreground">{data?.email || "No email added"}</p><p className="mt-6 text-xs text-muted-foreground">{publicDemo ? "Sample profile only. No personal data is stored." : "Local single-user project. No sign-in or notifications."}</p></div>
      <form className="glass-card p-6 lg:col-span-2 space-y-5" onSubmit={save}>
        <div><Label htmlFor="name"><User className="inline h-4 w-4 mr-1"/> Full name</Label><Input readOnly={publicDemo} id="name" maxLength={100} value={name} onChange={e=>setName(e.target.value)} /></div>
        <div><Label htmlFor="email"><Mail className="inline h-4 w-4 mr-1"/> Email (optional)</Label><Input readOnly={publicDemo} id="email" type="email" maxLength={254} value={email} onChange={e=>setEmail(e.target.value)} /></div>
        <div><Label htmlFor="budget"><Target className="inline h-4 w-4 mr-1"/> Monthly expense limit (₹)</Label><Input readOnly={publicDemo} id="budget" type="number" min="0" max="999999999999.99" step=".01" required value={budget} onChange={e=>setBudget(e.target.value)}/><p className="text-xs text-muted-foreground mt-2">Set 0 for no limit. The Insights page tracks this month's completed expenses against your limit.</p></div>
        <Button disabled={publicDemo || saving || isPending} className="bg-gradient-emerald text-white">{saving?"Saving…":"Save changes"}</Button>
      </form>
    </div>}
  </PageLayout>
}

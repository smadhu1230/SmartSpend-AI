import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { expect, it, vi } from "vitest";
import { AccountGate, announceSessionChange } from "@/components/AccountGate";

const mocks=vi.hoisted(()=>({account:null as null|{name:string;email:string;monthlyBudget:number}}));
vi.mock("@/lib/api",()=>{
  class ApiError extends Error { constructor(message:string,public status:number){super(message);} }
  return {
    ApiError,
    currentAccount: async()=>{if(!mocks.account)throw new ApiError("Please sign in.",401);return mocks.account;},
    register: async (v:{name:string;email:string})=>mocks.account={name:v.name,email:v.email,monthlyBudget:0},
    login: async (v:{email:string})=>mocks.account={name:"Account Test",email:v.email,monthlyBudget:0},
  };
});
it("requires sign in, registers an account, and clears private state at sign out",async()=>{
  const queryClient=new QueryClient();
  render(<QueryClientProvider client={queryClient}><AccountGate><div>Private dashboard</div></AccountGate></QueryClientProvider>);
  await screen.findByText("Welcome back");
  expect(screen.queryByText("Private dashboard")).not.toBeInTheDocument();
  fireEvent.click(screen.getByRole("button",{name:"Create account"}));
  fireEvent.change(screen.getByLabelText("Full name"),{target:{value:"Account Test"}});
  fireEvent.change(screen.getByLabelText("Email address"),{target:{value:"test@example.com"}});
  fireEvent.change(screen.getByLabelText("Password"),{target:{value:"test-only-passphrase"}});
  fireEvent.click(screen.getByRole("button",{name:"Create account"}));
  await screen.findByText("Private dashboard");
  queryClient.setQueryData(["transactions"],[{description:"private record"}]);
  mocks.account=null;announceSessionChange();
  await waitFor(()=>expect(screen.getByText("Welcome back")).toBeInTheDocument());
  expect(queryClient.getQueryData(["transactions"])).toBeUndefined();
});

import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import Profile from "@/pages/Profile";
import { profileInitials } from "@/lib/utils";
import type { Profile as ProfileData } from "@/lib/types";

vi.mock("@/lib/api", () => {
  let saved: ProfileData = { name: "Smart Spend", email: "", monthlyBudget: 0 };
  return {
    getProfile: async () => saved,
    saveProfile: async (value: ProfileData) => { saved = { ...value }; return saved; },
    getTransactions: async () => [],
    getSummary: async () => ({ income: 0, expense: 0, balance: 0, savingsRate: 0 }),
  };
});

function showProfile() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(<QueryClientProvider client={client}><MemoryRouter initialEntries={["/profile"]}><Profile /></MemoryRouter></QueryClientProvider>);
}

describe("Profile initials", () => {
  it("uses first and last name initials and handles blank and single names", () => {
    expect(profileInitials("  Asha   Kumar ")).toBe("AK");
    expect(profileInitials("Asha")).toBe("AS");
    expect(profileInitials("")).toBe("SS");
  });

  it("updates both avatars after Save changes and fetches the saved initials on a new mount", async () => {
    const view = showProfile();
    const avatar = screen.getByRole("link", { name: "Open profile" });
    const name = await screen.findByDisplayValue("Smart Spend");
    expect(avatar).toHaveTextContent("SS");
    fireEvent.change(name, { target: { value: "Asha Kumar" } });
    expect(avatar).toHaveTextContent("SS");
    fireEvent.click(screen.getByRole("button", { name: "Save changes" }));
    await waitFor(() => expect(avatar).toHaveTextContent("AK"));
    expect(screen.getAllByText("AK")).toHaveLength(2);
    expect(avatar).toHaveAttribute("href", "/profile");
    view.unmount();
    showProfile();
    await waitFor(() => expect(screen.getByRole("link", { name: "Open profile" })).toHaveTextContent("AK"));
  });
});

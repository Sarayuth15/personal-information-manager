import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { TooltipProvider } from "@/components/ui/tooltip";
import type { DashboardStats } from "@/types/dashboard";
import { AppSidebar } from "./app-sidebar";
import { SidebarProvider, useSidebar } from "./sidebar-context";

const NOW = new Date(2026, 0, 21, 10, 0); // Wednesday
const STATS: DashboardStats = {
  timeZone: "Asia/Bangkok",
  totalMessages: 12,
  todayMessages: 2,
  weekMessages: 5,
  monthMessages: 9,
  recentMessages: [],
  activity: [16, 17, 18, 19, 20, 21].map((day) => ({ date: `2026-01-${day}`, count: day })),
};

vi.mock("next/navigation", () => ({
  usePathname: () => "/",
  useRouter: () => ({ replace: vi.fn() }),
  useSearchParams: () => new URLSearchParams("from=2026-01-19&to=2026-01-21"),
}));
vi.mock("@/hooks/use-now", () => ({ useNow: () => NOW }));
vi.mock("@/features/dashboard/hooks/use-dashboard-stats", () => ({ useDashboardStats: () => ({ status: "success", data: STATS }) }));
vi.mock("./user-card", () => ({ UserCard: () => null }));

/** Stands in for the header's menu button. */
function Opener() {
  const { setMobileOpen } = useSidebar();
  return <button onClick={() => setMobileOpen(true)}>Open</button>;
}

const link = (label: string, count: number) => screen.getByRole("link", { name: new RegExp(`^${label}\\s*${count}$`) });

function show() {
  render(
    <TooltipProvider>
      <SidebarProvider>
        <Opener />
        <AppSidebar />
      </SidebarProvider>
    </TooltipProvider>,
  );
}

describe("AppSidebar", () => {
  it("links to date ranges with their counts and marks the active one", () => {
    show();
    expect(link("All messages", 12)).toHaveAttribute("href", "/");
    const week = link("This week", 5);
    expect(week).toHaveAttribute("href", "/?from=2026-01-19&to=2026-01-21");
    expect(week).toHaveAttribute("aria-current", "page");
    expect(link("All messages", 12)).not.toHaveAttribute("aria-current");
  });

  it("lists the last five days, newest first", () => {
    show();
    const labels = ["Today", "Yesterday", "Monday", "Sunday", "Saturday"];
    const days = labels.map((label, index) => link(label, 21 - index));
    for (let i = 1; i < days.length; i++) {
      expect(days[i - 1].compareDocumentPosition(days[i])).toBe(Node.DOCUMENT_POSITION_FOLLOWING);
    }
    expect(screen.queryByRole("link", { name: /^Friday/ })).not.toBeInTheDocument();
  });

  it("is hidden from the keyboard on phones until opened, and Escape closes it", () => {
    show();
    const sidebar = screen.getByRole("complementary", { name: "Sidebar" });
    expect(sidebar).toHaveClass("invisible", "lg:visible");

    fireEvent.click(screen.getByRole("button", { name: "Open" }));
    expect(sidebar).not.toHaveClass("invisible");

    fireEvent.keyDown(window, { key: "Escape" });
    expect(sidebar).toHaveClass("invisible");
  });
});

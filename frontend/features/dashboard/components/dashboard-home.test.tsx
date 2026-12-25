import { render as rtlRender, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { TooltipProvider } from "@/components/ui/tooltip";
import type { QueryState } from "@/lib/query-state";
import type { DashboardStats } from "@/types/dashboard";
import { DashboardHome } from "./dashboard-home";

const statsState = vi.hoisted(() => ({ current: { status: "loading" } as QueryState<DashboardStats> }));
const nowState = vi.hoisted(() => ({ current: new Date(2026, 0, 21, 9, 30) as Date | null }));

/** The root layout provides TooltipProvider; tests must too. */
function render(ui: React.ReactElement) {
  return rtlRender(ui, { wrapper: TooltipProvider });
}

vi.mock("../hooks/use-dashboard-stats", () => ({ useDashboardStats: () => statsState.current }));
vi.mock("@/hooks/use-now", () => ({ useNow: () => nowState.current }));
vi.mock("@/features/auth/hooks/use-current-user", () => ({
  useCurrentUser: () => ({ status: "success", data: { id: 1, username: "maya", displayName: "Maya" } }),
}));

const STATS: DashboardStats = {
  timeZone: "Asia/Bangkok",
  totalMessages: 12,
  todayMessages: 2,
  weekMessages: 5,
  monthMessages: 9,
  recentMessages: [
    {
      id: 3,
      text: "Newsletter idea\nmore lines",
      messageType: "TEXT",
      messageDate: new Date(2026, 0, 21, 8, 0).toISOString(),
      createdAt: new Date(2026, 0, 21, 8, 0).toISOString(),
    },
  ],
  activity: Array.from({ length: 30 }, (_, i) => ({ date: `2026-01-${String(i + 1).padStart(2, "0")}`, count: i % 3 })),
};

describe("DashboardHome", () => {
  beforeEach(() => {
    nowState.current = new Date(2026, 0, 21, 9, 30);
  });

  it("shows a loading state", () => {
    statsState.current = { status: "loading" };
    render(<DashboardHome />);
    expect(screen.getByRole("status")).toHaveTextContent("Loading dashboard");
  });

  it("shows an error state", () => {
    statsState.current = { status: "error", message: "Backend unreachable" };
    render(<DashboardHome />);
    expect(screen.getByRole("alert")).toHaveTextContent("Backend unreachable");
  });

  it("greets the user and shows stats, latest and recent messages", () => {
    statsState.current = { status: "success", data: STATS };
    render(<DashboardHome />);

    expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent("Good morning, Maya!");
    expect(screen.getByText("Latest message").closest("a")).toHaveAttribute("href", "/messages/3");
    expect(screen.getAllByText("Newsletter idea")).toHaveLength(2);
    expect(screen.getByText("Asia/Bangkok")).toBeInTheDocument();
    expect(screen.getByText("Total messages").closest("div")).toHaveTextContent("12");
    expect(screen.getByRole("list", { name: "Messages per day, last 30 days" }).children).toHaveLength(30);
  });

  it("handles an account with no messages", () => {
    statsState.current = {
      status: "success",
      data: { ...STATS, totalMessages: 0, recentMessages: [], activity: STATS.activity.map((d) => ({ ...d, count: 0 })) },
    };
    render(<DashboardHome />);

    expect(screen.queryByText("Latest message")).not.toBeInTheDocument();
    expect(screen.getByText(/No messages yet/)).toBeInTheDocument();
  });

  it("renders no greeting text before the client clock is known", () => {
    nowState.current = null;
    statsState.current = { status: "success", data: STATS };
    render(<DashboardHome />);
    expect(screen.getByRole("heading", { level: 1 })).not.toHaveTextContent("Good");
  });
});

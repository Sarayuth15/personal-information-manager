import { render as rtlRender, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { TooltipProvider } from "@/components/ui/tooltip";
import type { MessageSummary } from "@/types/message";
import type { MessageFilters, MessagesResult } from "../hooks/use-messages";
import { MessageListColumn } from "./message-list-column";

const NOW = new Date(2026, 0, 21, 10, 0); // Wednesday
const mocks = vi.hoisted(() => ({
  filters: {} as MessageFilters,
  result: {} as MessagesResult,
  clear: vi.fn(),
  setSort: vi.fn(),
}));

vi.mock("next/navigation", () => ({ useParams: () => ({ id: "2" }), usePathname: () => "/" }));
vi.mock("@/hooks/use-now", () => ({ useNow: () => NOW }));
vi.mock("@/features/dashboard/hooks/use-dashboard-stats", () => ({ useDashboardStats: () => ({ status: "loading" }) }));
vi.mock("../hooks/use-messages", () => ({ useMessages: () => mocks.result }));
vi.mock("../hooks/use-message-filters", () => ({
  useMessageFilters: () => ({
    filters: mocks.filters,
    hasFilters: Boolean(mocks.filters.q || mocks.filters.from || mocks.filters.to),
    setQuery: vi.fn(),
    setRange: vi.fn(),
    setSort: mocks.setSort,
    clear: mocks.clear,
  }),
}));

function message(id: number, sent: Date): MessageSummary {
  return { id, text: `Message ${id}`, messageType: "TEXT", messageDate: sent.toISOString(), createdAt: sent.toISOString() };
}

const MESSAGES = [
  message(3, new Date(2026, 0, 21, 9, 0)),
  message(2, new Date(2026, 0, 5, 9, 0)),
  message(1, new Date(2026, 0, 4, 9, 0)),
];

function show(result: Partial<MessagesResult>, filters: Partial<MessageFilters> = {}) {
  mocks.filters = { q: "", from: null, to: null, sort: "newest", ...filters };
  mocks.result = { state: { status: "loading" }, loadMore: vi.fn(), loadingMore: false, loadMoreError: null, ...result };
  rtlRender(<MessageListColumn />, { wrapper: TooltipProvider });
}

const loaded = (messages: MessageSummary[], hasMore = false): Partial<MessagesResult> => ({
  state: { status: "success", data: { messages, totalElements: 80, hasMore } },
});

beforeEach(() => {
  mocks.clear.mockReset();
  mocks.setSort.mockReset();
});

describe("MessageListColumn", () => {
  it("shows a loading state", () => {
    show({});
    expect(screen.getByRole("status")).toHaveTextContent("Loading messages");
  });

  it("shows why loading failed", () => {
    show({ state: { status: "error", message: "Can't reach the server." } });
    expect(screen.getByText("Couldn't load messages")).toBeInTheDocument();
    expect(screen.getByText("Can't reach the server.")).toBeInTheDocument();
  });

  it("explains an empty account", () => {
    show(loaded([]));
    expect(screen.getByText("No messages yet")).toBeInTheDocument();
  });

  it("offers to clear filters that match nothing", async () => {
    show(loaded([]), { q: "zzz" });
    const empty = screen.getByText("No matching messages").parentElement!;
    await userEvent.click(within(empty).getByRole("button", { name: "Clear filters" }));
    expect(mocks.clear).toHaveBeenCalledOnce();
  });

  it("groups messages, keeps the filters in links and marks the open message", () => {
    show(loaded(MESSAGES), { q: "a&b", sort: "oldest" });
    expect(screen.getByRole("region", { name: "Today" })).toBeInTheDocument();
    const january = screen.getByRole("region", { name: "January 2026" });
    expect(within(january).getAllByRole("link")).toHaveLength(2);
    const open = within(january).getByRole("link", { name: /Message 2/ });
    expect(open).toHaveAttribute("href", "/messages/2?q=a%26b&sort=oldest");
    expect(open).toHaveAttribute("aria-current", "page");
  });

  it("shows the count of a group that may continue on the next page as incomplete", () => {
    show(loaded(MESSAGES, true));
    const heading = (name: string) => screen.getByRole("heading", { name }).parentElement;
    expect(heading("Today")).toHaveTextContent(/^Today1$/);
    expect(heading("January 2026")).toHaveTextContent(/^January 20262\+$/);
  });

  it("shows exact counts once everything is loaded", () => {
    show(loaded(MESSAGES));
    expect(screen.getByRole("heading", { name: "January 2026" }).parentElement).toHaveTextContent(/^January 20262$/);
    expect(screen.queryByRole("button", { name: "Load more" })).not.toBeInTheDocument();
  });

  it("loads more, and shows the error if that fails", async () => {
    const loadMore = vi.fn();
    show({ ...loaded(MESSAGES, true), loadMore, loadMoreError: "Can't reach the server." });
    expect(screen.getByRole("alert")).toHaveTextContent("Can't reach the server.");
    await userEvent.click(screen.getByRole("button", { name: "Load more" }));
    expect(loadMore).toHaveBeenCalledOnce();
  });

  it("switches the sort order", async () => {
    show(loaded(MESSAGES));
    await userEvent.click(screen.getByRole("button", { name: /Sorted newest first/ }));
    expect(mocks.setSort).toHaveBeenCalledWith("oldest");
  });
});

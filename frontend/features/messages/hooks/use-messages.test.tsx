import { QueryClientProvider } from "@tanstack/react-query";
import { act, renderHook, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useDashboardStats } from "@/features/dashboard/hooks/use-dashboard-stats";
import { getQueryClient } from "@/lib/query-client";
import { redirectToLogin } from "@/lib/session-redirect";
import type { MessageSummary } from "@/types/message";
import { deleteMessage, useMessage, useMessages, type MessageFilters } from "./use-messages";

vi.mock("@/lib/session-redirect", () => ({ redirectToLogin: vi.fn() }));

const fetchMock = vi.fn<typeof fetch>();
const NO_FILTERS: MessageFilters = { q: "", from: null, to: null, sort: "newest" };

function message(id: number): MessageSummary {
  const at = new Date(2026, 0, 1, 12, id).toISOString();
  return { id, text: `Message ${id}`, messageType: "TEXT", messageDate: at, createdAt: at };
}

function ok(data: unknown): Response {
  return new Response(JSON.stringify({ success: true, data, timestamp: "" }), { status: 200 });
}

function fail(status: number, code: string, text: string): Response {
  return new Response(JSON.stringify({ success: false, error: { code, message: text }, timestamp: "" }), { status });
}

function page(ids: number[], number: number, totalPages: number, totalElements: number): Response {
  return ok({
    content: ids.map(message),
    page: number,
    size: 50,
    totalElements,
    totalPages,
    first: number === 0,
    last: number >= totalPages - 1,
  });
}

function requestedUrl(call: number): URL {
  return new URL(String(fetchMock.mock.calls[call][0]));
}

function wrapper({ children }: { children: React.ReactNode }) {
  return <QueryClientProvider client={getQueryClient()}>{children}</QueryClientProvider>;
}

beforeEach(() => {
  fetchMock.mockReset();
  vi.mocked(redirectToLogin).mockReset();
  vi.stubGlobal("fetch", fetchMock);
  document.cookie = "XSRF-TOKEN=token";
});

afterEach(() => {
  getQueryClient().clear();
  vi.unstubAllGlobals();
});

describe("useMessages", () => {
  it("sends the filters, with days converted to local-time instants", async () => {
    fetchMock.mockResolvedValue(page([1], 0, 1, 1));
    const { result } = renderHook(
      () => useMessages({ q: "  milk ", from: "2026-01-18", to: "2026-01-20", sort: "oldest" }),
      { wrapper },
    );
    expect(result.current.state.status).toBe("loading");
    await waitFor(() => expect(result.current.state.status).toBe("success"));

    expect(Object.fromEntries(requestedUrl(0).searchParams)).toEqual({
      q: "milk",
      from: new Date(2026, 0, 18).toISOString(),
      to: new Date(2026, 0, 21).toISOString(), // Exclusive, so the 20th is included.
      sort: "oldest",
      page: "0",
      size: "50",
    });
  });

  it("loads more pages without repeating a message that shifted between them", async () => {
    fetchMock.mockResolvedValueOnce(page([5, 4, 3], 0, 2, 5)).mockResolvedValueOnce(page([3, 2, 1], 1, 2, 6));
    const { result } = renderHook(() => useMessages(NO_FILTERS), { wrapper });
    await waitFor(() => expect(result.current.state).toMatchObject({ status: "success", data: { hasMore: true, totalElements: 5 } }));

    act(() => result.current.loadMore());
    await waitFor(() => expect(result.current.state).toMatchObject({ data: { hasMore: false, totalElements: 6 } }));

    expect(requestedUrl(1).searchParams.get("page")).toBe("1");
    const { state } = result.current;
    expect(state.status === "success" && state.data.messages.map((m) => m.id)).toEqual([5, 4, 3, 2, 1]);
  });

  it("keeps the loaded messages when loading more fails", async () => {
    fetchMock.mockResolvedValueOnce(page([2], 0, 2, 2)).mockResolvedValueOnce(fail(400, "VALIDATION_FAILED", "Bad page"));
    const { result } = renderHook(() => useMessages(NO_FILTERS), { wrapper });
    await waitFor(() => expect(result.current.state.status).toBe("success"));

    act(() => result.current.loadMore());
    await waitFor(() => expect(result.current.loadMoreError).toBe("Bad page"));
    expect(result.current.state).toMatchObject({ status: "success", data: { hasMore: true } });
  });

  it("reports a failed request", async () => {
    fetchMock.mockResolvedValue(fail(400, "VALIDATION_FAILED", "Request validation failed"));
    const { result } = renderHook(() => useMessages(NO_FILTERS), { wrapper });
    await waitFor(() => expect(result.current.state).toEqual({ status: "error", message: "Request validation failed" }));
    expect(fetchMock).toHaveBeenCalledOnce(); // 4xx responses are not retried.
  });

  it("goes to the sign-in page when the session has expired", async () => {
    fetchMock.mockResolvedValue(fail(401, "UNAUTHORIZED", "Not signed in"));
    const { result } = renderHook(() => useMessages(NO_FILTERS), { wrapper });
    await waitFor(() => expect(redirectToLogin).toHaveBeenCalled());
    expect(result.current.state.status).toBe("loading"); // No error flashes before the redirect.
  });
});

describe("refreshing", () => {
  it("looks for new messages when the user returns from another window", async () => {
    fetchMock.mockResolvedValueOnce(page([1], 0, 1, 1)).mockResolvedValueOnce(page([2, 1], 0, 1, 2));
    const { result } = renderHook(() => useMessages(NO_FILTERS), { wrapper });
    await waitFor(() => expect(result.current.state).toMatchObject({ data: { totalElements: 1 } }));

    await getQueryClient().invalidateQueries({ refetchType: "none" }); // As if 5 seconds had passed.
    act(() => void window.dispatchEvent(new Event("focus")));
    await waitFor(() => expect(result.current.state).toMatchObject({ data: { totalElements: 2 } }));
  });
});

describe("useMessage", () => {
  it("returns null for a message that does not exist", async () => {
    fetchMock.mockResolvedValue(fail(404, "RESOURCE_NOT_FOUND", "Message not found"));
    const { result } = renderHook(() => useMessage(9), { wrapper });
    await waitFor(() => expect(result.current).toEqual({ status: "success", data: null }));
  });

  it.each([Number.NaN, -1, 0, 1.5])("does not call the API for the invalid ID %s", (id) => {
    const { result } = renderHook(() => useMessage(id), { wrapper });
    expect(result.current).toEqual({ status: "success", data: null });
    expect(fetchMock).not.toHaveBeenCalled();
  });
});

describe("deleteMessage", () => {
  it("refreshes the list and the statistics", async () => {
    let deleted = false;
    fetchMock.mockImplementation(async (input, init) => {
      const { pathname } = new URL(String(input));
      if (init?.method === "DELETE") {
        deleted = true;
        return new Response(null, { status: 204 });
      }
      if (pathname === "/api/dashboard/stats") return ok({ totalMessages: deleted ? 1 : 2 });
      return deleted ? page([1], 0, 1, 1) : page([2, 1], 0, 1, 2);
    });
    const { result } = renderHook(() => ({ list: useMessages(NO_FILTERS).state, stats: useDashboardStats() }), { wrapper });
    await waitFor(() => expect(result.current).toMatchObject({ list: { data: { totalElements: 2 } }, stats: { data: { totalMessages: 2 } } }));

    await act(() => deleteMessage(2));
    await waitFor(() => expect(result.current).toMatchObject({ list: { data: { totalElements: 1 } }, stats: { data: { totalMessages: 1 } } }));
  });

  it("rejects with the server's message so the dialog can show it", async () => {
    fetchMock.mockResolvedValue(fail(404, "RESOURCE_NOT_FOUND", "Message not found"));
    await expect(deleteMessage(2)).rejects.toThrow("Message not found");
    expect(redirectToLogin).not.toHaveBeenCalled();
  });

  it("goes to the sign-in page when the session has expired", async () => {
    fetchMock.mockResolvedValue(fail(401, "UNAUTHORIZED", "Not signed in"));
    await expect(deleteMessage(2)).rejects.toThrow();
    expect(redirectToLogin).toHaveBeenCalledOnce();
  });
});

describe("useDashboardStats", () => {
  it("sends the browser's time zone and shares one request between components", async () => {
    fetchMock.mockResolvedValue(ok({ totalMessages: 3 }));
    const { result } = renderHook(() => [useDashboardStats(), useDashboardStats()], { wrapper });
    await waitFor(() => expect(result.current[1].status).toBe("success"));
    expect(fetchMock).toHaveBeenCalledOnce();
    expect(requestedUrl(0).searchParams.get("tz")).toBe(Intl.DateTimeFormat().resolvedOptions().timeZone);
  });
});

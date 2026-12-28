import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, render, screen } from "@testing-library/react";
import { hydrateRoot, type Root } from "react-dom/client";
import { renderToString } from "react-dom/server";
import { afterEach, describe, expect, it, vi } from "vitest";
import { useDashboardStats } from "@/features/dashboard/hooks/use-dashboard-stats";
import { queryKeys } from "./query-client";

function Count() {
  const stats = useDashboardStats();
  return <p>Messages{stats.status === "success" && <span>{stats.data.totalMessages}</span>}</p>;
}

function app(client: QueryClient) {
  return (
    <QueryClientProvider client={client}>
      <Count />
    </QueryClientProvider>
  );
}

/** A browser cache that another part of the page has already filled. */
function filledClient(): QueryClient {
  const client = new QueryClient({ defaultOptions: { queries: { staleTime: Infinity } } });
  client.setQueryData(queryKeys.dashboardStats, { totalMessages: 7 });
  return client;
}

let root: Root | undefined;

afterEach(() => {
  act(() => root?.unmount());
  root = undefined;
  document.body.innerHTML = "";
});

describe("data that arrives before a component hydrates", () => {
  it("matches the server HTML first, then shows the data", async () => {
    const container = document.createElement("div");
    document.body.append(container);
    container.innerHTML = renderToString(app(new QueryClient()));
    expect(container).toHaveTextContent(/^Messages$/);

    const onRecoverableError = vi.fn();
    await act(async () => {
      root = hydrateRoot(container, app(filledClient()), { onRecoverableError });
    });

    expect(onRecoverableError).not.toHaveBeenCalled();
    expect(container).toHaveTextContent("Messages7");
  });

  it("shows cached data immediately when navigating in the browser", () => {
    render(app(filledClient()));
    expect(screen.getByText("7")).toBeInTheDocument();
  });
});

import { focusManager, QueryCache, QueryClient } from "@tanstack/react-query";
import { ApiRequestError, isUnauthorized } from "./api-client";
import { redirectToLogin } from "./session-redirect";

/** Keys of all cached queries, so mutations can refresh what they change. */
export const queryKeys = {
  currentUser: ["current-user"] as const,
  dashboardStats: ["dashboard-stats"] as const,
  messageLists: ["messages", "list"] as const,
  messageDetail: (id: number) => ["messages", "detail", id] as const,
};

export function createQueryClient(): QueryClient {
  return new QueryClient({
    queryCache: new QueryCache({
      onError: (error) => {
        if (isUnauthorized(error)) redirectToLogin();
      },
    }),
    defaultOptions: {
      queries: {
        // Components that mount together share one request. Older data is
        // refreshed when the user returns to the page, e.g. after writing to
        // the bot. There is deliberately no polling: it would keep the
        // session alive and defeat the backend's inactivity timeout.
        staleTime: 5_000,
        // Retry only when the server is unreachable or failing, not on 4xx.
        retry: (failureCount, error) =>
          failureCount < 1 && error instanceof ApiRequestError && (error.status === 0 || error.status >= 500),
        // The backend may be on this machine, so being offline is no reason to wait.
        networkMode: "always",
      },
    },
  });
}

/**
 * By default only switching tabs counts as returning to the page. Coming back
 * from another window must count too: with Telegram next to the browser, the
 * page stays visible the whole time.
 */
function refreshOnWindowFocus(): void {
  focusManager.setEventListener((onFocus) => {
    const listener = () => onFocus();
    window.addEventListener("visibilitychange", listener);
    window.addEventListener("focus", listener);
    return () => {
      window.removeEventListener("visibilitychange", listener);
      window.removeEventListener("focus", listener);
    };
  });
}

let browserQueryClient: QueryClient | undefined;

/** One client per browser tab; a new one for each server render. */
export function getQueryClient(): QueryClient {
  if (typeof window === "undefined") return createQueryClient();
  if (!browserQueryClient) {
    refreshOnWindowFocus();
    browserQueryClient = createQueryClient();
  }
  return browserQueryClient;
}

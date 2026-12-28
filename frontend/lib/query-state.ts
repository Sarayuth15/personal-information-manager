import { useSyncExternalStore } from "react";
import { isUnauthorized } from "./api-client";

/** Result of loading data: every consumer handles loading, error and success. */
export type QueryState<T> =
  | { status: "loading" }
  | { status: "error"; message: string }
  | { status: "success"; data: T };

const subscribeToNothing = () => () => {};

/** False during server rendering and hydration, true afterwards. */
function useHydrated(): boolean {
  return useSyncExternalStore(
    subscribeToNothing,
    () => true,
    () => false,
  );
}

/**
 * Converts a TanStack Query result. Data that is already loaded stays visible
 * when a background refresh fails. An expired session counts as loading,
 * because the browser is already on its way to the sign-in page.
 *
 * Always loading while hydrating: parts of the page hydrate at different times,
 * so an earlier part may already have filled the cache, while the server's HTML
 * shows the loading state.
 */
export function useQueryState<T>(query: { data: T | undefined; error: Error | null }): QueryState<T> {
  const hydrated = useHydrated();
  if (!hydrated) return { status: "loading" };
  if (query.data !== undefined) return { status: "success", data: query.data };
  if (query.error && !isUnauthorized(query.error)) return { status: "error", message: query.error.message };
  return { status: "loading" };
}

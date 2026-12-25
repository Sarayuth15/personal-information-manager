import { isUnauthorized } from "./api-client";

/** Result of loading data: every consumer handles loading, error and success. */
export type QueryState<T> =
  | { status: "loading" }
  | { status: "error"; message: string }
  | { status: "success"; data: T };

/**
 * Converts a TanStack Query result. Data that is already loaded stays visible
 * when a background refresh fails. An expired session counts as loading,
 * because the browser is already on its way to the sign-in page.
 */
export function toQueryState<T>(query: { data: T | undefined; error: Error | null }): QueryState<T> {
  if (query.data !== undefined) return { status: "success", data: query.data };
  if (query.error && !isUnauthorized(query.error)) return { status: "error", message: query.error.message };
  return { status: "loading" };
}

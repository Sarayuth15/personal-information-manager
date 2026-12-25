import type { ApiError, ApiResponse } from "@/types/api";
import { apiBaseUrl } from "./config";

/**
 * HTTP client for the backend API (docs/api.md). Sends the session cookie,
 * adds the CSRF token to state-changing requests, unwraps the response
 * envelope and turns every failure into an ApiRequestError.
 */

const CSRF_COOKIE = "XSRF-TOKEN";
const CSRF_HEADER = "X-XSRF-TOKEN";

export class ApiRequestError extends Error {
  constructor(
    /** User-facing message. */
    message: string,
    /** HTTP status, or 0 when the server could not be reached. */
    readonly status: number,
    /** `error.code` from the backend, or a client-side code. */
    readonly code: string,
    readonly details: ApiError["details"] = undefined,
  ) {
    super(message);
    this.name = "ApiRequestError";
  }
}

export function isUnauthorized(error: unknown): boolean {
  return error instanceof ApiRequestError && error.status === 401;
}

export interface ApiRequestOptions {
  method?: "GET" | "POST" | "DELETE";
  /** Query parameters; null, undefined and empty values are left out. */
  params?: Record<string, string | number | null | undefined>;
  /** Sent as JSON. */
  body?: unknown;
  signal?: AbortSignal;
}

function buildUrl(path: string, params: ApiRequestOptions["params"]): string {
  const query = new URLSearchParams();
  for (const [key, value] of Object.entries(params ?? {})) {
    if (value !== null && value !== undefined && value !== "") query.set(key, String(value));
  }
  const search = query.toString();
  return `${apiBaseUrl}${path}${search ? `?${search}` : ""}`;
}

async function send(url: string, init: RequestInit): Promise<Response> {
  try {
    return await fetch(url, { ...init, credentials: "include", cache: "no-store" });
  } catch (cause) {
    // A cancelled request is not a failure; let the caller handle it.
    if (init.signal?.aborted) throw cause;
    throw new ApiRequestError("Can't reach the server. Check that it is running and try again.", 0, "NETWORK_ERROR");
  }
}

function readCsrfCookie(): string | null {
  const entry = document.cookie.split("; ").find((cookie) => cookie.startsWith(`${CSRF_COOKIE}=`));
  return entry ? decodeURIComponent(entry.slice(CSRF_COOKIE.length + 1)) : null;
}

/** The CSRF token; asks the backend for one when there is no cookie yet. */
async function csrfToken(signal?: AbortSignal): Promise<string> {
  const existing = readCsrfCookie();
  if (existing) return existing;
  await send(buildUrl("/api/auth/csrf", undefined), { signal });
  // Missing only if the browser blocked the cookie; the backend then answers 403.
  return readCsrfCookie() ?? "";
}

async function toError(response: Response): Promise<ApiRequestError> {
  const body = (await response.json().catch(() => null)) as ApiResponse<unknown> | null;
  if (body && body.success === false && body.error) {
    return new ApiRequestError(body.error.message, response.status, body.error.code, body.error.details);
  }
  return new ApiRequestError("Something went wrong. Please try again.", response.status, "UNEXPECTED_RESPONSE");
}

/** Calls the API and returns the envelope's `data` (undefined for 204 No Content). */
export async function apiRequest<T>(path: string, options: ApiRequestOptions = {}): Promise<T> {
  const { method = "GET", params, body, signal } = options;
  const headers: Record<string, string> = {};
  if (body !== undefined) headers["Content-Type"] = "application/json";
  if (method !== "GET") headers[CSRF_HEADER] = await csrfToken(signal);

  const response = await send(buildUrl(path, params), {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
    signal,
  });
  if (!response.ok) throw await toError(response);
  if (response.status === 204) return undefined as T;

  const envelope = (await response.json().catch(() => null)) as ApiResponse<T> | null;
  if (!envelope?.success) {
    throw new ApiRequestError("Something went wrong. Please try again.", response.status, "UNEXPECTED_RESPONSE");
  }
  return envelope.data;
}

import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ApiRequestError, apiRequest } from "./api-client";

const fetchMock = vi.fn<typeof fetch>();

function json(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });
}

function clearCsrfCookie() {
  document.cookie = "XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT";
}

describe("apiRequest", () => {
  beforeEach(() => {
    fetchMock.mockReset();
    vi.stubGlobal("fetch", fetchMock);
    clearCsrfCookie();
  });
  afterEach(() => vi.unstubAllGlobals());

  it("unwraps data, sends the session cookie and skips empty parameters", async () => {
    fetchMock.mockResolvedValue(json(200, { success: true, data: { id: 1 }, timestamp: "" }));

    await expect(apiRequest("/api/x", { params: { q: "a&b %", from: null, to: "", page: 0 } })).resolves.toEqual({ id: 1 });

    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toBe("http://localhost:8585/api/x?q=a%26b+%25&page=0");
    expect(init).toMatchObject({ method: "GET", credentials: "include" });
    expect(init?.headers).not.toHaveProperty("X-XSRF-TOKEN");
  });

  it("sends the CSRF cookie's value on state-changing requests", async () => {
    document.cookie = "XSRF-TOKEN=token-1";
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }));

    await expect(apiRequest("/api/messages/1", { method: "DELETE" })).resolves.toBeUndefined();

    expect(fetchMock).toHaveBeenCalledOnce();
    expect(fetchMock.mock.calls[0][1]?.headers).toMatchObject({ "X-XSRF-TOKEN": "token-1" });
  });

  it("requests a CSRF token first when there is no cookie", async () => {
    fetchMock.mockImplementation(async (url) => {
      if (String(url).endsWith("/api/auth/csrf")) document.cookie = "XSRF-TOKEN=fresh";
      return new Response(null, { status: 204 });
    });

    await apiRequest("/api/auth/logout", { method: "POST" });

    expect(fetchMock.mock.calls.map(([url]) => String(url))).toEqual([
      "http://localhost:8585/api/auth/csrf",
      "http://localhost:8585/api/auth/logout",
    ]);
    expect(fetchMock.mock.calls[1][1]?.headers).toMatchObject({ "X-XSRF-TOKEN": "fresh" });
  });

  it("turns an error envelope into an ApiRequestError", async () => {
    fetchMock.mockResolvedValue(
      json(400, {
        success: false,
        error: { code: "VALIDATION_FAILED", message: "Request validation failed", details: [{ field: "size", message: "too big" }] },
        timestamp: "",
      }),
    );

    const error = await apiRequest("/api/messages").catch((cause) => cause);
    expect(error).toBeInstanceOf(ApiRequestError);
    expect(error).toMatchObject({
      status: 400,
      code: "VALIDATION_FAILED",
      message: "Request validation failed",
      details: [{ field: "size", message: "too big" }],
    });
  });

  it("gives a generic message when the response is not from the API", async () => {
    fetchMock.mockResolvedValue(new Response("<html>Bad gateway</html>", { status: 502 }));
    await expect(apiRequest("/api/messages")).rejects.toMatchObject({ status: 502, code: "UNEXPECTED_RESPONSE" });
  });

  it("reports an unreachable server", async () => {
    fetchMock.mockRejectedValue(new TypeError("Failed to fetch"));
    await expect(apiRequest("/api/messages")).rejects.toMatchObject({
      status: 0,
      code: "NETWORK_ERROR",
      message: expect.stringContaining("Can't reach the server"),
    });
  });

  it("passes cancellation through unchanged", async () => {
    const controller = new AbortController();
    controller.abort();
    const abort = new DOMException("Aborted", "AbortError");
    fetchMock.mockRejectedValue(abort);
    await expect(apiRequest("/api/messages", { signal: controller.signal })).rejects.toBe(abort);
  });
});

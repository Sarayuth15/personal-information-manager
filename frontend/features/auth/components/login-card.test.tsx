import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { LoginCard } from "./login-card";

const replace = vi.hoisted(() => vi.fn());
vi.mock("next/navigation", () => ({ useRouter: () => ({ replace }) }));

const fetchMock = vi.fn<typeof fetch>();

beforeEach(() => {
  replace.mockReset();
  fetchMock.mockReset();
  vi.stubGlobal("fetch", fetchMock);
  document.cookie = "XSRF-TOKEN=token";
});
afterEach(() => {
  vi.unstubAllGlobals();
  window.history.replaceState(null, "", "/");
});

function respond(status: number, body: object) {
  fetchMock.mockResolvedValue(new Response(JSON.stringify({ timestamp: "", ...body }), { status }));
}

async function signIn() {
  render(<LoginCard />);
  await userEvent.type(screen.getByLabelText("Username"), "maya");
  await userEvent.type(screen.getByLabelText("Password"), "pw");
  await userEvent.click(screen.getByRole("button", { name: "Sign in" }));
}

describe("LoginCard", () => {
  it("sends the credentials and returns to the remembered page", async () => {
    window.history.replaceState(null, "", "/login?next=%2Fmessages%2F7%3Fq%3Dmilk");
    respond(200, { success: true, data: { id: 1, username: "maya", displayName: "Maya" } });
    await signIn();
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/messages/7?q=milk"));
    expect(JSON.parse(String(fetchMock.mock.calls[0][1]?.body))).toEqual({ username: "maya", password: "pw" });
  });

  it("never leaves this website", async () => {
    window.history.replaceState(null, "", "/login?next=//evil.example");
    respond(200, { success: true, data: { id: 1, username: "maya", displayName: null } });
    await signIn();
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/"));
  });

  it.each([
    [401, "UNAUTHORIZED", "Invalid username or password"],
    [429, "TOO_MANY_REQUESTS", "Too many failed sign-in attempts. Try again in 15 minutes."],
    [500, "INTERNAL_ERROR", "An unexpected error occurred"],
  ])("stays on the page and explains a %s response", async (status, code, message) => {
    respond(status, { success: false, error: { code, message } });
    await signIn();
    expect(await screen.findByRole("alert")).toHaveTextContent(message);
    expect(replace).not.toHaveBeenCalled();
  });
});

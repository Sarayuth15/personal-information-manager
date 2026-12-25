import { QueryClientProvider } from "@tanstack/react-query";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { getQueryClient } from "@/lib/query-client";
import { leaveToLogin } from "@/lib/session-redirect";
import { UserCard } from "./user-card";

vi.mock("@/lib/session-redirect", () => ({ redirectToLogin: vi.fn(), leaveToLogin: vi.fn() }));

const fetchMock = vi.fn<typeof fetch>();
let logout: () => Promise<Response>;

beforeEach(() => {
  vi.mocked(leaveToLogin).mockReset();
  document.cookie = "XSRF-TOKEN=token";
  fetchMock.mockImplementation(async (input) => {
    const { pathname } = new URL(String(input));
    if (pathname === "/api/auth/logout") return logout();
    const data =
      pathname === "/api/auth/me"
        ? { id: 1, username: "maya", displayName: "Maya" }
        : { totalMessages: 12, monthMessages: 9 };
    return new Response(JSON.stringify({ success: true, data, timestamp: "" }), { status: 200 });
  });
  vi.stubGlobal("fetch", fetchMock);
});

afterEach(() => {
  getQueryClient().clear();
  vi.unstubAllGlobals();
});

function renderCard() {
  render(
    <QueryClientProvider client={getQueryClient()}>
      <UserCard />
    </QueryClientProvider>,
  );
}

describe("UserCard", () => {
  it("shows the signed-in user and signs out", async () => {
    logout = async () => new Response(null, { status: 204 });
    renderCard();
    expect(await screen.findByText("@maya")).toBeInTheDocument();
    expect(await screen.findByText("12")).toBeInTheDocument();

    await userEvent.click(screen.getByRole("button", { name: "Sign out" }));
    await waitFor(() => expect(leaveToLogin).toHaveBeenCalledOnce());
  });

  it("stays on the page and says why when signing out fails", async () => {
    logout = async () => {
      throw new TypeError("Failed to fetch");
    };
    renderCard();
    await userEvent.click(screen.getByRole("button", { name: "Sign out" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("Can't reach the server");
    expect(leaveToLogin).not.toHaveBeenCalled();
    expect(screen.getByRole("button", { name: "Sign out" })).toBeEnabled();
  });
});

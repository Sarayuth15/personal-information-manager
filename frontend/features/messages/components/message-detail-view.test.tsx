import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import type { QueryState } from "@/lib/query-state";
import type { MessageDetail } from "@/types/message";
import { MessageDetailView } from "./message-detail-view";

const mocks = vi.hoisted(() => ({
  state: { status: "loading" } as QueryState<MessageDetail | null>,
  push: vi.fn(),
  deleteMessage: vi.fn(),
}));

vi.mock("next/navigation", () => ({
  useParams: () => ({ id: "7" }),
  useSearchParams: () => new URLSearchParams("q=milk"),
  useRouter: () => ({ push: mocks.push }),
}));
vi.mock("../hooks/use-messages", () => ({ useMessage: () => mocks.state, deleteMessage: mocks.deleteMessage }));

const TEXT = "  Buy  milk 🥛 & <b>eggs</b>\n\n\t회의 메모  ";
const MESSAGE: MessageDetail = {
  id: 7,
  text: TEXT,
  messageType: "TEXT",
  messageDate: new Date(2026, 0, 18, 11, 3).toISOString(),
  createdAt: new Date(2026, 0, 18, 11, 4).toISOString(),
  telegramMessageId: 1001,
  telegramChatId: 2002,
  telegramUpdateId: 3003,
  telegramUserId: 4004,
};

function show(state: QueryState<MessageDetail | null>) {
  mocks.state = state;
  render(<MessageDetailView />);
}

beforeEach(() => {
  mocks.push.mockReset();
  mocks.deleteMessage.mockReset().mockResolvedValue(undefined);
});

describe("MessageDetailView", () => {
  it("shows a loading state", () => {
    show({ status: "loading" });
    expect(screen.getByRole("status")).toHaveTextContent("Loading message");
  });

  it("shows why loading failed", () => {
    show({ status: "error", message: "Can't reach the server." });
    expect(screen.getByRole("heading")).toHaveTextContent("Couldn't load this message");
    expect(screen.getByText("Can't reach the server.")).toBeInTheDocument();
  });

  it("links back to the filtered list when the message does not exist", () => {
    show({ status: "success", data: null });
    expect(screen.getByRole("heading")).toHaveTextContent("Message not found");
    expect(screen.getByRole("link", { name: "Back to messages" })).toHaveAttribute("href", "/?q=milk");
  });

  it("shows the original text exactly, never as HTML, with its Telegram IDs", () => {
    show({ status: "success", data: MESSAGE });
    const section = screen.getByRole("region", { name: "Message text" });
    expect(section.textContent).toBe(TEXT);
    expect(section.querySelector("b")).toBeNull();
    for (const id of ["1001", "2002", "3003", "4004"]) expect(screen.getByText(id)).toBeInTheDocument();
  });

  it("deletes after confirmation and returns to the filtered list", async () => {
    show({ status: "success", data: MESSAGE });
    await userEvent.click(screen.getByRole("button", { name: "Delete" }));
    expect(mocks.deleteMessage).not.toHaveBeenCalled();
    await userEvent.click(screen.getByRole("button", { name: "Delete" }));
    await waitFor(() => expect(mocks.push).toHaveBeenCalledWith("/?q=milk"));
    expect(mocks.deleteMessage).toHaveBeenCalledWith(7);
  });

  it("copies the original text", async () => {
    const user = userEvent.setup(); // Provides a clipboard.
    show({ status: "success", data: MESSAGE });
    await user.click(screen.getByRole("button", { name: "Copy" }));
    expect(await screen.findByRole("button", { name: "Copied" })).toBeInTheDocument();
    expect(await navigator.clipboard.readText()).toBe(TEXT);
  });

  it("says so when the browser refuses to copy", async () => {
    const user = userEvent.setup();
    vi.spyOn(navigator.clipboard, "writeText").mockRejectedValue(new DOMException("Denied", "NotAllowedError"));
    show({ status: "success", data: MESSAGE });
    await user.click(screen.getByRole("button", { name: "Copy" }));
    expect(await screen.findByRole("button", { name: "Couldn't copy" })).toBeInTheDocument();
  });
});

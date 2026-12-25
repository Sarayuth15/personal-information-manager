import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { MessageListItem } from "./message-list-item";

const NOW = new Date(2026, 0, 21, 10, 0);

describe("MessageListItem", () => {
  it("shows the first line, a relative date and links to the message", () => {
    render(
      <ul>
        <MessageListItem
          now={NOW}
          href="/messages/7?q=milk"
          selected={false}
          message={{
            id: 7,
            text: "Buy milk\nand eggs",
            messageType: "TEXT",
            messageDate: new Date(2026, 0, 20, 9, 0).toISOString(),
            createdAt: new Date(2026, 0, 20, 9, 0).toISOString(),
          }}
        />
      </ul>,
    );

    const link = screen.getByRole("link");
    expect(link).toHaveAttribute("href", "/messages/7?q=milk");
    expect(link).toHaveTextContent("Buy milk");
    expect(link).not.toHaveTextContent("and eggs");
    expect(screen.getByText("Yesterday")).toBeInTheDocument();
    expect(link).not.toHaveAttribute("aria-current");
  });

  it("marks the selected message", () => {
    render(
      <ul>
        <MessageListItem
          now={NOW}
          href="/messages/7"
          selected
          message={{ id: 7, text: "Hi", messageType: "TEXT", messageDate: NOW.toISOString(), createdAt: NOW.toISOString() }}
        />
      </ul>,
    );
    expect(screen.getByRole("link")).toHaveAttribute("aria-current", "page");
  });
});

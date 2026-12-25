import { describe, expect, it } from "vitest";
import type { MessageSummary } from "@/types/message";
import {
  calendarDaysBetween,
  groupMessagesByDay,
  messageTitle,
  relativeDayLabel,
  timeAgo,
} from "./message-format";

// Local-time constructors keep these tests independent of the machine's time zone.
const NOW = new Date(2026, 0, 21, 10, 0); // Wed 21 Jan 2026, 10:00

function message(id: number, sent: Date, text: string | null = `Message ${id}`): MessageSummary {
  return {
    id,
    text,
    messageType: text === null ? "PHOTO" : "TEXT",
    messageDate: sent.toISOString(),
    createdAt: sent.toISOString(),
  };
}

describe("messageTitle", () => {
  it("uses the first non-blank line without changing it otherwise", () => {
    expect(messageTitle({ text: "\n   \n  Buy milk 🥛  \nsecond line", messageType: "TEXT" })).toBe("Buy milk 🥛");
  });

  it("falls back to the message type when there is no text", () => {
    expect(messageTitle({ text: null, messageType: "VOICE" })).toBe("Voice message");
    expect(messageTitle({ text: "   ", messageType: "TEXT" })).toBe("Text message");
  });
});

describe("relativeDayLabel", () => {
  it("matches the reference's Today / Yesterday / Nd / date labels", () => {
    expect(relativeDayLabel(new Date(2026, 0, 21, 0, 1), NOW)).toBe("Today");
    expect(relativeDayLabel(new Date(2026, 0, 20, 23, 59), NOW)).toBe("Yesterday");
    expect(relativeDayLabel(new Date(2026, 0, 19, 12, 0), NOW)).toBe("2d");
    expect(relativeDayLabel(new Date(2026, 0, 15, 12, 0), NOW)).toBe("6d");
    expect(relativeDayLabel(new Date(2026, 0, 14, 12, 0), NOW)).toBe("Jan 14");
    expect(relativeDayLabel(new Date(2025, 11, 31, 12, 0), NOW)).toBe("Dec 31, 2025");
  });
});

describe("calendarDaysBetween", () => {
  it("counts calendar days, not 24-hour periods", () => {
    expect(calendarDaysBetween(new Date(2026, 0, 20, 23, 59), new Date(2026, 0, 21, 0, 1))).toBe(1);
    expect(calendarDaysBetween(new Date(2026, 0, 21, 0, 0), new Date(2026, 0, 21, 23, 59))).toBe(0);
  });
});

describe("timeAgo", () => {
  it("formats elapsed time compactly", () => {
    expect(timeAgo(new Date(NOW.getTime() - 30_000), NOW)).toBe("now");
    expect(timeAgo(new Date(NOW.getTime() - 15 * 60_000), NOW)).toBe("15m");
    expect(timeAgo(new Date(NOW.getTime() - 3 * 3_600_000), NOW)).toBe("3h");
    expect(timeAgo(new Date(NOW.getTime() - 50 * 3_600_000), NOW)).toBe("2d");
  });
});

describe("groupMessagesByDay", () => {
  it("groups into Today, Yesterday, This week and months, keeping order", () => {
    const messages = [
      message(1, new Date(2026, 0, 21, 9, 0)),
      message(2, new Date(2026, 0, 21, 8, 0)),
      message(3, new Date(2026, 0, 20, 18, 0)),
      message(4, new Date(2026, 0, 19, 8, 0)), // Monday
      message(5, new Date(2026, 0, 2, 18, 0)),
      message(6, new Date(2025, 11, 30, 18, 0)),
    ];

    const groups = groupMessagesByDay(messages, NOW);

    expect(groups.map((g) => g.label)).toEqual(["Today", "Yesterday", "This week", "January 2026", "December 2025"]);
    expect(groups[0].messages.map((m) => m.id)).toEqual([1, 2]);
    expect(groups.flatMap((g) => g.messages.map((m) => m.id))).toEqual([1, 2, 3, 4, 5, 6]);
  });

  it("starts the week on Monday, like the \"This week\" filter", () => {
    const sunday = message(1, new Date(2026, 0, 18, 23, 59));
    expect(groupMessagesByDay([sunday], NOW)[0].label).toBe("January 2026");
    // On a Monday, last Saturday belongs to its month.
    const monday = new Date(2026, 0, 19, 10, 0);
    expect(groupMessagesByDay([message(2, new Date(2026, 0, 17, 9, 0))], monday)[0].label).toBe("January 2026");
    // On a Sunday, Monday to Friday are still this week.
    const nextSunday = new Date(2026, 0, 25, 10, 0);
    expect(groupMessagesByDay([message(3, new Date(2026, 0, 19, 0, 0))], nextSunday)[0].label).toBe("This week");
  });

  it("returns no groups for no messages", () => {
    expect(groupMessagesByDay([], NOW)).toEqual([]);
  });
});

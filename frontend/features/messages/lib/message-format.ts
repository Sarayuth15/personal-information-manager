import type { MessageSummary, MessageType } from "@/types/message";

/**
 * Display helpers for messages. They never change the stored text: titles are
 * a *view* of the first line, and the full original is always shown on the
 * detail page.
 *
 * All date functions use the browser's local time zone and take `now`
 * explicitly so they are deterministic and testable.
 */

const TYPE_LABELS: Record<MessageType, string> = {
  TEXT: "Text message",
  PHOTO: "Photo",
  VIDEO: "Video",
  DOCUMENT: "Document",
  AUDIO: "Audio",
  VOICE: "Voice message",
  STICKER: "Sticker",
  OTHER: "Message",
};

export function messageTypeLabel(type: MessageType): string {
  return TYPE_LABELS[type];
}

/** First non-blank line of the message, for one-line list rows. */
export function messageTitle(message: Pick<MessageSummary, "text" | "messageType">): string {
  const firstLine = message.text
    ?.split(/\r?\n/)
    .map((line) => line.trim())
    .find((line) => line.length > 0);
  return firstLine ?? messageTypeLabel(message.messageType);
}

export function startOfDay(date: Date): Date {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate());
}

/** Whole calendar days between the two dates' local days (`later` - `earlier`). */
export function calendarDaysBetween(earlier: Date, later: Date): number {
  const ms = startOfDay(later).getTime() - startOfDay(earlier).getTime();
  return Math.round(ms / 86_400_000);
}

const shortDate = new Intl.DateTimeFormat("en-US", { month: "short", day: "numeric" });
const shortDateWithYear = new Intl.DateTimeFormat("en-US", {
  month: "short",
  day: "numeric",
  year: "numeric",
});
const timeOfDay = new Intl.DateTimeFormat("en-US", { hour: "numeric", minute: "2-digit" });
const monthYear = new Intl.DateTimeFormat("en-US", { month: "long", year: "numeric" });
const fullDateTime = new Intl.DateTimeFormat("en-US", {
  weekday: "long",
  month: "long",
  day: "numeric",
  year: "numeric",
  hour: "numeric",
  minute: "2-digit",
});

/** "Jan 18", or "Jan 18, 2025" outside the current year. */
export function formatShortDate(date: Date, now: Date): string {
  return date.getFullYear() === now.getFullYear()
    ? shortDate.format(date)
    : shortDateWithYear.format(date);
}

/** "11:03 AM". */
export function formatTime(date: Date): string {
  return timeOfDay.format(date);
}

/** "Sunday, January 18, 2026 at 11:03 AM". */
export function formatFullDateTime(date: Date): string {
  return fullDateTime.format(date);
}

/**
 * Compact date for list rows, as in the reference: "Today", "Yesterday",
 * "2d" ... "6d", then "Jan 18".
 */
export function relativeDayLabel(date: Date, now: Date): string {
  const days = calendarDaysBetween(date, now);
  if (days <= 0) return "Today";
  if (days === 1) return "Yesterday";
  if (days < 7) return `${days}d`;
  return formatShortDate(date, now);
}

/** "15m", "3h", "2d" since `date`; "now" under a minute. */
export function timeAgo(date: Date, now: Date): string {
  const minutes = Math.floor((now.getTime() - date.getTime()) / 60_000);
  if (minutes < 1) return "now";
  if (minutes < 60) return `${minutes}m`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return `${hours}h`;
  return `${Math.floor(hours / 24)}d`;
}

export interface MessageGroup {
  /** Stable key, e.g. "today" or "2026-01". */
  key: string;
  label: string;
  messages: MessageSummary[];
}

/**
 * Groups messages into Today / Yesterday / This week (since Monday, like the
 * "This week" filter) and then one group per month, keeping the incoming order
 * (newest- or oldest-first).
 */
export function groupMessagesByDay(messages: MessageSummary[], now: Date): MessageGroup[] {
  const groups = new Map<string, MessageGroup>();
  const daysSinceMonday = (now.getDay() + 6) % 7;
  for (const message of messages) {
    const date = new Date(message.messageDate);
    const days = calendarDaysBetween(date, now);
    let key: string;
    let label: string;
    if (days <= 0) {
      key = "today";
      label = "Today";
    } else if (days === 1) {
      key = "yesterday";
      label = "Yesterday";
    } else if (days <= daysSinceMonday) {
      key = "this-week";
      label = "This week";
    } else {
      key = `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}`;
      label = monthYear.format(date);
    }
    const group = groups.get(key) ?? { key, label, messages: [] };
    group.messages.push(message);
    groups.set(key, group);
  }
  return [...groups.values()];
}

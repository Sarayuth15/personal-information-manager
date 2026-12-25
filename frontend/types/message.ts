export type MessageType =
  | "TEXT"
  | "PHOTO"
  | "VIDEO"
  | "DOCUMENT"
  | "AUDIO"
  | "VOICE"
  | "STICKER"
  | "OTHER";

/** A stored Telegram message. `text` is the original, never modified. */
export interface MessageSummary {
  id: number;
  text: string | null;
  messageType: MessageType;
  /** ISO-8601 UTC instant the message was sent on Telegram. */
  messageDate: string;
  /** ISO-8601 UTC instant the backend stored it. */
  createdAt: string;
}

export interface MessageDetail extends MessageSummary {
  telegramMessageId: number;
  telegramChatId: number;
  telegramUpdateId: number;
  telegramUserId: number;
}

export type MessageSort = "newest" | "oldest";

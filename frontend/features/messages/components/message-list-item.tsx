import Link from "next/link";
import { cn } from "cn";
import type { MessageSummary } from "@/types/message";
import { messageTitle, relativeDayLabel } from "../lib/message-format";

/** One row in the message list: first line of the message and a compact date. */
export function MessageListItem({
  message,
  now,
  href,
  selected,
}: {
  message: MessageSummary;
  now: Date;
  href: string;
  selected: boolean;
}) {
  const sent = new Date(message.messageDate);
  return (
    <li>
      <Link
        href={href}
        aria-current={selected ? "page" : undefined}
        className={cn(
          "flex h-11 items-center gap-3 rounded-lg px-3 outline-none transition-colors",
          "hover:bg-accent focus-visible:ring-3 focus-visible:ring-ring/40",
          selected && "bg-accent",
        )}
      >
        <span className="min-w-0 flex-1 truncate text-[16px] font-medium text-foreground">
          {messageTitle(message)}
        </span>
        <time dateTime={message.messageDate} className="shrink-0 text-[13px] text-muted-foreground">
          {relativeDayLabel(sent, now)}
        </time>
      </Link>
    </li>
  );
}

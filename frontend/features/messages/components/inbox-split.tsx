"use client";

import { useParams } from "next/navigation";
import { cn } from "cn";
import { MessageListColumn } from "./message-list-column";

/**
 * Message list column + main pane. On wide screens both are visible, as in the
 * reference. On narrow screens only one is shown: the list on "/", the
 * message on "/messages/[id]".
 */
export function InboxSplit({ children }: { children: React.ReactNode }) {
  const { id } = useParams<{ id?: string }>();
  return (
    <>
      <MessageListColumn className={cn(id && "hidden md:flex")} />
      <main className={cn("min-w-0 flex-1 overflow-y-auto bg-background", !id && "hidden md:block")}>
        {children}
      </main>
    </>
  );
}

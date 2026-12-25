"use client";

import { ArrowLeft, Check, Copy, FileQuestion, FileText, Loader2 } from "lucide-react";
import Link from "next/link";
import { useParams, useRouter, useSearchParams } from "next/navigation";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { deleteMessage, useMessage } from "../hooks/use-messages";
import { formatFullDateTime, messageTypeLabel } from "../lib/message-format";
import { DeleteMessageDialog } from "./delete-message-dialog";

function DetailRow({ label, value }: { label: string; value: React.ReactNode }) {
  return (
    <div className="flex items-center justify-between gap-4 px-3 py-2.5 text-[14px]">
      <dt className="text-muted-foreground">{label}</dt>
      <dd className="text-right font-medium tabular-nums">{value}</dd>
    </div>
  );
}

function CopyButton({ text }: { text: string }) {
  const [result, setResult] = useState<"copied" | "failed" | null>(null);
  return (
    <Button
      variant="ghost"
      className="h-9 gap-1.5 text-[14px] text-foreground/75"
      onClick={async () => {
        try {
          // Browsers only allow this on HTTPS and localhost.
          await navigator.clipboard.writeText(text);
          setResult("copied");
        } catch {
          setResult("failed");
        }
        setTimeout(() => setResult(null), 1500);
      }}
    >
      {result === "copied" ? <Check className="size-4" /> : <Copy className="size-4" />}
      {result === "copied" ? "Copied" : result === "failed" ? "Couldn't copy" : "Copy"}
    </Button>
  );
}

/** Main pane for /messages/[id]: the full original message and its metadata. */
export function MessageDetailView() {
  const params = useParams<{ id: string }>();
  const searchParams = useSearchParams();
  const router = useRouter();
  const id = Number(params.id);
  const state = useMessage(Number.isSafeInteger(id) && id > 0 ? id : -1);
  const backHref = `/${searchParams.toString() ? `?${searchParams.toString()}` : ""}`;

  if (state.status === "loading") {
    return (
      <div className="flex justify-center py-24" role="status">
        <Loader2 className="size-6 animate-spin text-muted-foreground" aria-hidden="true" />
        <span className="sr-only">Loading message</span>
      </div>
    );
  }
  if (state.status === "error" || state.data === null) {
    return (
      <div className="flex flex-col items-center px-6 py-24 text-center">
        <FileQuestion className="size-10 text-muted-foreground/70" aria-hidden="true" />
        <h1 className="mt-4 text-[20px] font-semibold">
          {state.status === "error" ? "Couldn't load this message" : "Message not found"}
        </h1>
        <p className="mt-1 text-[15px] text-muted-foreground">
          {state.status === "error" ? state.message : "It may have been deleted."}
        </p>
        <Button asChild variant="outline" className="mt-6">
          <Link href={backHref}>Back to messages</Link>
        </Button>
      </div>
    );
  }

  const message = state.data;
  const sent = new Date(message.messageDate);

  return (
    <article className="mx-auto w-full max-w-[720px] px-5 pt-8 pb-24 sm:px-6 sm:pt-12">
      <Link href={backHref} className="mb-6 inline-flex items-center gap-1.5 text-[14px] text-muted-foreground hover:text-foreground md:hidden">
        <ArrowLeft className="size-4" aria-hidden="true" /> Messages
      </Link>

      <header className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <span className="flex size-10 items-center justify-center rounded-full bg-highlight text-primary">
            <FileText className="size-5" aria-hidden="true" />
          </span>
          <div>
            <p className="text-[13px] text-muted-foreground">{messageTypeLabel(message.messageType)}</p>
            <h1 className="text-[18px] font-medium">
              <time dateTime={message.messageDate}>{formatFullDateTime(sent)}</time>
            </h1>
          </div>
        </div>
        <div className="flex items-center gap-1">
          {message.text && <CopyButton text={message.text} />}
          <DeleteMessageDialog
            onConfirm={async () => {
              await deleteMessage(message.id);
              router.push(backHref);
            }}
          />
        </div>
      </header>

      <section aria-label="Message text" className="mt-6 rounded-2xl border border-border bg-card p-6">
        {message.text !== null ? (
          // The original text exactly as received: whitespace and line breaks preserved.
          <p className="text-[16px] leading-7 break-words whitespace-pre-wrap">{message.text}</p>
        ) : (
          <p className="text-[15px] text-muted-foreground">This {messageTypeLabel(message.messageType).toLowerCase()} has no text.</p>
        )}
      </section>

      <section aria-label="Details" className="mt-6 rounded-2xl border border-border bg-card p-4">
        <h2 className="flex items-center gap-2 px-3 pb-2 text-[16px] font-medium">
          <FileText className="size-[18px] text-primary" aria-hidden="true" /> Details
        </h2>
        <dl className="divide-y divide-border">
          <DetailRow label="Sent" value={formatFullDateTime(sent)} />
          <DetailRow label="Stored" value={formatFullDateTime(new Date(message.createdAt))} />
          <DetailRow label="Telegram message ID" value={message.telegramMessageId} />
          <DetailRow label="Chat ID" value={message.telegramChatId} />
          <DetailRow label="Update ID" value={message.telegramUpdateId} />
          <DetailRow label="Sender ID" value={message.telegramUserId} />
        </dl>
      </section>
    </article>
  );
}

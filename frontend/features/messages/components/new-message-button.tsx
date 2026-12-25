"use client";

import { Plus } from "lucide-react";
import { cn } from "cn";
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip";
import { telegramBotUrl } from "@/lib/config";

const HELP = "New messages are added by sending them to your Telegram bot.";

/**
 * "+ New" (toolbar) and "+ New message" (floating button). Messages can only
 * be created through Telegram, so this opens the bot chat when
 * NEXT_PUBLIC_TELEGRAM_BOT_USERNAME is configured.
 */
export function NewMessageButton({ variant }: { variant: "toolbar" | "floating" }) {
  const className = cn(
    "inline-flex items-center justify-center gap-1.5 font-medium text-primary-foreground outline-none transition-colors focus-visible:ring-3 focus-visible:ring-ring/50",
    variant === "toolbar"
      ? "h-9 rounded-lg bg-primary px-3.5 text-[15px] hover:bg-primary/90 max-[359px]:px-2"
      : "h-12 rounded-full bg-primary/90 px-5 text-[16px] shadow-lg shadow-primary/25 hover:bg-primary",
    !telegramBotUrl && "cursor-not-allowed opacity-60",
  );
  const label = variant === "toolbar" ? "New" : "New message";
  const icon = <Plus className={variant === "toolbar" ? "size-[18px]" : "size-5"} aria-hidden="true" />;

  return (
    <Tooltip>
      <TooltipTrigger asChild>
        {telegramBotUrl ? (
          <a href={telegramBotUrl} target="_blank" rel="noopener noreferrer" className={className}>
            {icon}
            {label}
          </a>
        ) : (
          <button type="button" aria-disabled="true" className={className} onClick={(e) => e.preventDefault()}>
            {icon}
            {label}
          </button>
        )}
      </TooltipTrigger>
      <TooltipContent className="max-w-60">
        {telegramBotUrl ? "Open your Telegram bot to send a new message." : `${HELP} Set NEXT_PUBLIC_TELEGRAM_BOT_USERNAME to link it here.`}
      </TooltipContent>
    </Tooltip>
  );
}

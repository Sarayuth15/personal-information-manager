import { ExternalLink } from "lucide-react";
import { Button } from "@/components/ui/button";
import { telegramBotUrl } from "@/lib/config";
import { FormSection, Notice, ReadOnlyField, SettingsPage } from "./settings-form";

export function TelegramSettings() {
  return (
    <SettingsPage title="Telegram">
      <FormSection
        title="Your bot"
        description="Send any text message to your bot and it appears in PIM exactly as written."
      >
        <ReadOnlyField
          id="bot-link"
          label="Bot link"
          value={telegramBotUrl ?? "Not configured"}
          hint="Set NEXT_PUBLIC_TELEGRAM_BOT_USERNAME for the frontend to show it."
        />
        {telegramBotUrl && (
          <Button asChild variant="outline">
            <a href={telegramBotUrl} target="_blank" rel="noopener noreferrer">
              Open in Telegram <ExternalLink />
            </a>
          </Button>
        )}
      </FormSection>
      <FormSection title="What gets stored">
        <ul className="list-disc space-y-1.5 pl-5 text-[14px] text-foreground/80">
          <li>Text messages from your linked Telegram account, unchanged.</li>
          <li>Photos, voice notes and other types are not stored yet.</li>
          <li>Messages from anyone else are ignored.</li>
        </ul>
      </FormSection>
      <Notice>
        Your Telegram account is linked on the server with <code>PIM_OWNER_TELEGRAM_USER_ID</code>. See
        docs/telegram.md for setup.
      </Notice>
    </SettingsPage>
  );
}

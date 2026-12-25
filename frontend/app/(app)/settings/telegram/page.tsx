import type { Metadata } from "next";
import { TelegramSettings } from "@/features/settings/components/telegram-settings";

export const metadata: Metadata = { title: "Telegram settings" };

export default function TelegramSettingsPage() {
  return <TelegramSettings />;
}

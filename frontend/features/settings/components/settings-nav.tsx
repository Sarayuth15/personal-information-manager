"use client";

import { KeyRound, Send, UserRound, type LucideIcon } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { cn } from "cn";

interface SettingsSection {
  href: string;
  icon: LucideIcon;
  title: string;
  description: string;
}

export const SETTINGS_SECTIONS: SettingsSection[] = [
  { href: "/settings", icon: UserRound, title: "Account", description: "Your name and sign-in username." },
  { href: "/settings/telegram", icon: Send, title: "Telegram", description: "How messages reach PIM from your bot." },
  { href: "/settings/security", icon: KeyRound, title: "Security", description: "Your session and signing out." },
];

/** Section list with descriptions (left column of settings.jpg). */
export function SettingsNav() {
  const pathname = usePathname();
  return (
    <nav aria-label="Settings sections" className="border-b border-border md:border-b-0">
      <h1 className="border-b border-border px-6 py-5 text-[16px] font-semibold">Settings</h1>
      <ul>
        {SETTINGS_SECTIONS.map(({ href, icon: Icon, title, description }) => {
          const active = pathname === href;
          return (
            <li key={href} className="border-b border-border">
              <Link
                href={href}
                aria-current={active ? "page" : undefined}
                className={cn(
                  "flex gap-3 px-6 py-4 outline-none transition-colors hover:bg-accent/60 focus-visible:ring-3 focus-visible:ring-ring/40 focus-visible:ring-inset",
                  active && "bg-highlight",
                )}
              >
                <Icon className={cn("mt-0.5 size-[18px] shrink-0", active ? "text-primary" : "text-foreground/70")} aria-hidden="true" />
                <span>
                  <span className="block text-[14px] font-medium">{title}</span>
                  <span className="mt-1 block text-[13px] leading-5 text-muted-foreground">{description}</span>
                </span>
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}

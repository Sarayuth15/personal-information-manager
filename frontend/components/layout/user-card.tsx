"use client";

import { CalendarDays, FileText, LogOut } from "lucide-react";
import { useCurrentUser } from "@/features/auth/hooks/use-current-user";
import { useSignOut } from "@/features/auth/hooks/use-sign-out";
import { useDashboardStats } from "@/features/dashboard/hooks/use-dashboard-stats";
import { initials } from "@/features/dashboard/lib/greeting";

function StatRow({ icon: Icon, label, value }: { icon: typeof FileText; label: string; value: number | string }) {
  return (
    <div className="flex items-center justify-between text-[14px]">
      <span className="flex items-center gap-2 text-foreground/75">
        <Icon className="size-4" aria-hidden="true" />
        {label}
      </span>
      <span className="font-medium tabular-nums">{value}</span>
    </div>
  );
}

/** Bottom of the sidebar: who is signed in, message counts and sign-out. */
export function UserCard() {
  const user = useCurrentUser();
  const stats = useDashboardStats();
  const { signOut, pending, error } = useSignOut();

  const name = user.status === "success" ? (user.data.displayName ?? user.data.username) : "";
  const value = (pick: (s: { totalMessages: number; monthMessages: number }) => number) =>
    stats.status === "success" ? pick(stats.data) : "–";

  return (
    <section aria-label="Account" className="rounded-xl bg-background/70 p-3">
      <div className="flex items-center gap-3">
        <span className="flex size-9 shrink-0 items-center justify-center rounded-full bg-highlight text-[13px] font-semibold text-primary">
          {name ? initials(name) : ""}
        </span>
        <div className="min-w-0">
          <p className="truncate text-[15px] font-semibold">{name || " "}</p>
          {user.status === "success" && (
            <p className="truncate text-[13px] text-muted-foreground">@{user.data.username}</p>
          )}
        </div>
      </div>
      <div className="mt-3 space-y-2">
        <StatRow icon={FileText} label="Messages" value={value((s) => s.totalMessages)} />
        <StatRow icon={CalendarDays} label="This month" value={value((s) => s.monthMessages)} />
      </div>
      <button
        type="button"
        onClick={signOut}
        disabled={pending}
        className="mt-3 flex h-10 w-full items-center justify-center gap-2 rounded-lg bg-highlight text-[15px] font-medium text-primary outline-none transition-colors hover:bg-highlight-border/60 focus-visible:ring-3 focus-visible:ring-ring/40 disabled:opacity-60"
      >
        <LogOut className="size-[18px]" aria-hidden="true" />
        Sign out
      </button>
      {error && <p role="alert" className="mt-2 text-[13px] text-destructive">{error}</p>}
    </section>
  );
}

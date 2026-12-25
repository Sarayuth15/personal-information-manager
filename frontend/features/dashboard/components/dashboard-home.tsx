"use client";

import {
  BarChart3,
  Calendar,
  CalendarRange,
  ChevronDown,
  ChevronRight,
  FileText,
  Globe,
  Loader2,
  Sun,
  TrendingUp,
} from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { cn } from "cn";
import { Collapsible, CollapsibleContent, CollapsibleTrigger } from "@/components/ui/collapsible";
import { useCurrentUser } from "@/features/auth/hooks/use-current-user";
import { NewMessageButton } from "@/features/messages/components/new-message-button";
import { formatShortDate, formatTime, messageTitle } from "@/features/messages/lib/message-format";
import { useNow } from "@/hooks/use-now";
import type { DashboardStats } from "@/types/dashboard";
import { useDashboardStats } from "../hooks/use-dashboard-stats";
import { greetingForHour } from "../lib/greeting";
import { ActivityChart } from "./activity-chart";
import { StatCard } from "./stat-card";

function Greeting({ now }: { now: Date | null }) {
  const user = useCurrentUser();
  const name = user.status === "success" ? (user.data.displayName ?? user.data.username) : null;
  return (
    <div className="text-center">
      <h1 className="flex items-center justify-center gap-3 text-[28px] font-semibold tracking-tight">
        <span aria-hidden="true">👋</span>
        {/* Greeting depends on the viewer's clock, so it renders after mount. */}
        <span>{now ? `${greetingForHour(now.getHours())}${name ? `, ${name}` : ""}!` : " "}</span>
      </h1>
      <p className="mt-2 text-[18px] text-muted-foreground">Let&apos;s be productive today</p>
    </div>
  );
}

function LatestMessageCard({ stats }: { stats: DashboardStats }) {
  const latest = stats.recentMessages[0];
  if (!latest) return null;
  return (
    <Link
      href={`/messages/${latest.id}`}
      className="mt-8 flex items-center gap-4 rounded-2xl border border-highlight-border bg-highlight px-5 py-5 outline-none transition-colors hover:border-primary/40 focus-visible:ring-3 focus-visible:ring-ring/40"
    >
      <FileText className="size-5 shrink-0 text-primary" aria-hidden="true" />
      <div className="min-w-0 flex-1">
        <p className="text-[13px] text-muted-foreground">Latest message</p>
        <p className="truncate text-[18px] font-medium">{messageTitle(latest)}</p>
      </div>
      <time dateTime={latest.messageDate} className="shrink-0 text-[14px] text-muted-foreground">
        {formatTime(new Date(latest.messageDate))}
      </time>
      <ChevronRight className="size-5 shrink-0 text-muted-foreground" aria-hidden="true" />
    </Link>
  );
}

function RecentMessagesCard({ stats, now }: { stats: DashboardStats; now: Date }) {
  return (
    <section aria-labelledby="recent-heading" className="mt-6 rounded-2xl border border-border bg-card p-4">
      <h2 id="recent-heading" className="flex items-center gap-2 px-3 pb-1 text-[16px] font-medium">
        <FileText className="size-[18px] text-primary" aria-hidden="true" /> Recent Messages
      </h2>
      {stats.recentMessages.length === 0 ? (
        <p className="px-3 py-4 text-[14px] text-muted-foreground">No messages yet. Send one to your Telegram bot.</p>
      ) : (
        <ul>
          {stats.recentMessages.map((message) => (
            <li key={message.id}>
              <Link
                href={`/messages/${message.id}`}
                className="flex h-12 items-center gap-4 rounded-lg px-3 outline-none transition-colors hover:bg-accent focus-visible:ring-3 focus-visible:ring-ring/40"
              >
                <span className="min-w-0 flex-1 truncate text-[16px]">{messageTitle(message)}</span>
                <time dateTime={message.messageDate} className="shrink-0 text-[13px] text-muted-foreground">
                  {formatShortDate(new Date(message.messageDate), now)}
                </time>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

function StatsSection({ stats }: { stats: DashboardStats }) {
  const [open, setOpen] = useState(true);
  const activeDays = stats.activity.filter((day) => day.count > 0).length;
  const busiest = stats.activity.reduce((best, day) => (day.count > best.count ? day : best), stats.activity[0]);

  return (
    <Collapsible open={open} onOpenChange={setOpen} className="mt-8">
      <CollapsibleTrigger className="flex w-full items-center justify-between rounded-lg px-4 py-2 text-[16px] font-medium outline-none hover:bg-accent/60 focus-visible:ring-3 focus-visible:ring-ring/40">
        Your Stats
        <ChevronDown className={cn("size-5 transition-transform", !open && "-rotate-90")} aria-hidden="true" />
      </CollapsibleTrigger>
      <CollapsibleContent>
        <section aria-label="Statistics" className="mt-3 rounded-2xl border border-border bg-card p-5">
          <div className="flex items-center justify-between gap-3">
            <h2 className="flex items-center gap-2 text-[16px] font-medium">
              <TrendingUp className="size-[18px] text-primary" aria-hidden="true" /> Your Stats
            </h2>
            <span className="flex items-center gap-1.5 rounded-lg bg-muted px-2.5 py-1 text-[13px] text-foreground/75" title="Time zone used for today, week and month">
              <Globe className="size-3.5" aria-hidden="true" /> {stats.timeZone}
            </span>
          </div>

          <div className="mt-4 grid gap-3 sm:grid-cols-2">
            <StatCard
              icon={FileText}
              label="Total messages"
              value={stats.totalMessages}
              unit={stats.totalMessages === 1 ? "message" : "messages"}
              progress={{ value: stats.totalMessages ? stats.monthMessages / stats.totalMessages : 0, label: "Share received this month" }}
              note={`${stats.monthMessages} this month`}
            />
            <StatCard icon={Sun} iconClassName="text-orange-500" label="Today" value={stats.todayMessages} unit={stats.todayMessages === 1 ? "message" : "messages"} note={`${activeDays} active ${activeDays === 1 ? "day" : "days"} in the last 30`} />
            <StatCard icon={CalendarRange} label="This week" value={stats.weekMessages} unit="since Monday" />
            <StatCard icon={Calendar} label="This month" value={stats.monthMessages} unit={stats.monthMessages === 1 ? "message" : "messages"} />
          </div>

          <div className="mt-3 rounded-xl border border-border p-4">
            <p className="flex items-center justify-between gap-2 text-[14px] text-foreground/75">
              <span className="flex items-center gap-2">
                <BarChart3 className="size-4 text-primary" aria-hidden="true" /> Activity, last 30 days
              </span>
              {busiest && busiest.count > 0 && (
                <span className="text-[13px] text-muted-foreground">Busiest day: {busiest.count}</span>
              )}
            </p>
            <div className="mt-4">
              <ActivityChart activity={stats.activity} />
            </div>
          </div>
        </section>
      </CollapsibleContent>
    </Collapsible>
  );
}

/** Main pane of "/" when no message is selected (dashboard.jpg). */
export function DashboardHome() {
  const now = useNow();
  const stats = useDashboardStats();

  return (
    <div className="relative mx-auto w-full max-w-[720px] px-5 pt-10 pb-28 sm:px-6 sm:pt-12">
      <Greeting now={now} />

      {(stats.status === "loading" || now === null) && (
        <div className="flex justify-center py-16" role="status">
          <Loader2 className="size-6 animate-spin text-muted-foreground" aria-hidden="true" />
          <span className="sr-only">Loading dashboard</span>
        </div>
      )}
      {stats.status === "error" && (
        <p role="alert" className="mt-10 rounded-xl border border-destructive/30 bg-destructive/5 p-4 text-center text-[15px] text-destructive">
          Couldn&apos;t load your dashboard: {stats.message}
        </p>
      )}
      {stats.status === "success" && now && (
        <>
          <LatestMessageCard stats={stats.data} />
          <RecentMessagesCard stats={stats.data} now={now} />
          <StatsSection stats={stats.data} />
        </>
      )}

      <div className="fixed right-6 bottom-6 z-30">
        <NewMessageButton variant="floating" />
      </div>
    </div>
  );
}

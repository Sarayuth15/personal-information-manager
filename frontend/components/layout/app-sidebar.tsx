"use client";

import { Calendar, CalendarDays, CalendarRange, ChevronDown, Inbox, PanelLeftClose, Sun, X } from "lucide-react";
import { usePathname } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import { cn } from "cn";
import { Button } from "@/components/ui/button";
import { Collapsible, CollapsibleContent, CollapsibleTrigger } from "@/components/ui/collapsible";
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip";
import { useDashboardStats } from "@/features/dashboard/hooks/use-dashboard-stats";
import { rangeHref, useMessageFilters } from "@/features/messages/hooks/use-message-filters";
import {
  singleDayRange,
  thisMonthRange,
  thisWeekRange,
  todayRange,
  type DayRange,
} from "@/features/messages/lib/date-ranges";
import { useNow } from "@/hooks/use-now";
import { SidebarNavItem } from "./sidebar-nav-item";
import { useSidebar } from "./sidebar-context";
import { UserCard } from "./user-card";

/** Colours of the reference's notebook icons, reused for the recent days. */
const DAY_ICON_COLORS = ["text-red-500", "text-violet-500", "text-amber-500", "text-emerald-500", "text-sky-500"];

const weekday = new Intl.DateTimeFormat("en-US", { weekday: "long" });

function dayLabel(day: string, index: number): string {
  if (index === 0) return "Today";
  if (index === 1) return "Yesterday";
  const [year, month, date] = day.split("-").map(Number);
  return weekday.format(new Date(year, month - 1, date));
}

function SidebarNavigation({ onNavigate }: { onNavigate: () => void }) {
  const now = useNow();
  const pathname = usePathname();
  const { filters } = useMessageFilters();
  const stats = useDashboardStats();
  const [daysOpen, setDaysOpen] = useState(true);
  const data = stats.status === "success" ? stats.data : null;

  const isActive = (range: DayRange | null) =>
    pathname === "/" &&
    !filters.q &&
    (range === null ? !filters.from && !filters.to : filters.from === range.from && filters.to === range.to);

  const ranges = now
    ? { today: todayRange(now), week: thisWeekRange(now), month: thisMonthRange(now) }
    : null;
  // Last five days including today, newest first.
  const recentDays = data ? data.activity.slice(-5).reverse() : [];

  return (
    <>
      <nav aria-label="Messages" className="rounded-xl bg-background/60 p-1.5">
        <SidebarNavItem href="/" icon={Inbox} label="All messages" count={data?.totalMessages} active={isActive(null)} onNavigate={onNavigate} />
        <SidebarNavItem href={rangeHref(ranges?.today ?? null)} icon={Sun} label="Today" count={data?.todayMessages} active={!!ranges && isActive(ranges.today)} onNavigate={onNavigate} />
        <SidebarNavItem href={rangeHref(ranges?.week ?? null)} icon={CalendarRange} label="This week" count={data?.weekMessages} active={!!ranges && isActive(ranges.week)} onNavigate={onNavigate} />
        <SidebarNavItem href={rangeHref(ranges?.month ?? null)} icon={Calendar} label="This month" count={data?.monthMessages} active={!!ranges && isActive(ranges.month)} onNavigate={onNavigate} />
      </nav>

      <Collapsible open={daysOpen} onOpenChange={setDaysOpen} className="mt-6">
        <CollapsibleTrigger className="flex w-full items-center gap-1.5 rounded-md px-2 py-1 text-[11.5px] font-semibold tracking-[0.08em] text-muted-foreground uppercase outline-none hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/40">
          <ChevronDown className={cn("size-3.5 transition-transform", !daysOpen && "-rotate-90")} aria-hidden="true" />
          Recent days
        </CollapsibleTrigger>
        <CollapsibleContent className="mt-2 space-y-0.5">
          {recentDays.map((day, index) => {
            const range = singleDayRange(day.date);
            return (
              <SidebarNavItem
                key={day.date}
                href={rangeHref(range)}
                icon={CalendarDays}
                iconClassName={DAY_ICON_COLORS[index % DAY_ICON_COLORS.length]}
                label={dayLabel(day.date, index)}
                count={day.count}
                active={isActive(range)}
                onNavigate={onNavigate}
              />
            );
          })}
        </CollapsibleContent>
      </Collapsible>
    </>
  );
}

/** Left sidebar panel. Hidden by the collapse button (⌘/) or as an overlay on small screens. */
export function AppSidebar() {
  const { collapsed, toggleCollapsed, mobileOpen, setMobileOpen } = useSidebar();
  const closeMobile = () => setMobileOpen(false);

  useEffect(() => {
    if (!mobileOpen) return;
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") setMobileOpen(false);
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [mobileOpen, setMobileOpen]);

  return (
    <>
      {mobileOpen && (
        <div className="fixed inset-0 z-40 bg-foreground/20 lg:hidden" aria-hidden="true" onClick={closeMobile} />
      )}
      <aside
        aria-label="Sidebar"
        className={cn(
          "z-50 w-[248px] shrink-0 p-2",
          "fixed inset-y-0 left-0 bg-background transition-[translate,visibility] lg:visible lg:static lg:translate-x-0 lg:bg-transparent",
          // Invisible as well, so the keyboard can't reach a closed sidebar.
          mobileOpen ? "translate-x-0" : "invisible -translate-x-full",
          collapsed && "lg:hidden",
        )}
      >
        <div className="flex h-full flex-col rounded-2xl bg-sidebar p-3">
          <div className="flex h-9 justify-end">
            <Tooltip>
              <TooltipTrigger asChild>
                <Button
                  variant="ghost"
                  size="icon"
                  className="hidden text-foreground/70 lg:inline-flex"
                  aria-label="Collapse sidebar"
                  onClick={toggleCollapsed}
                >
                  <PanelLeftClose className="size-[18px]" />
                </Button>
              </TooltipTrigger>
              <TooltipContent side="right">Collapse sidebar (⌘/)</TooltipContent>
            </Tooltip>
            <Button variant="ghost" size="icon" className="lg:hidden" aria-label="Close sidebar" onClick={closeMobile}>
              <X className="size-[18px]" />
            </Button>
          </div>

          <div className="mt-5 min-h-0 flex-1 overflow-y-auto">
            <Suspense fallback={null}>
              <SidebarNavigation onNavigate={closeMobile} />
            </Suspense>
          </div>

          <div className="mt-4">
            <UserCard />
          </div>
        </div>
      </aside>
    </>
  );
}

"use client";

import { ArrowUpDown, CalendarDays, Clock, FileText, FilterX, Loader2, SearchX } from "lucide-react";
import { useParams } from "next/navigation";
import { cn } from "cn";
import { Button } from "@/components/ui/button";
import { CountBadge } from "@/components/ui/count-badge";
import { ProgressBar } from "@/components/ui/progress-bar";
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip";
import { useDashboardStats } from "@/features/dashboard/hooks/use-dashboard-stats";
import { useNow } from "@/hooks/use-now";
import { useMessageFilters } from "../hooks/use-message-filters";
import { useMessages, type MessageFilters } from "../hooks/use-messages";
import { thisMonthRange, thisWeekRange, todayRange } from "../lib/date-ranges";
import { formatShortDate, groupMessagesByDay, timeAgo } from "../lib/message-format";
import { DateRangeFilter } from "./date-range-filter";
import { MessageListItem } from "./message-list-item";
import { MessageSearchInput } from "./message-search-input";
import { NewMessageButton } from "./new-message-button";

function parseDay(day: string): Date {
  const [year, month, date] = day.split("-").map(Number);
  return new Date(year, month - 1, date);
}

/** Column title, like "Inbox" in the reference. */
function listTitle(filters: MessageFilters, now: Date | null): string {
  if (!filters.from && !filters.to) return filters.q ? "Search results" : "All messages";
  if (now) {
    const same = (r: { from: string; to: string }) => r.from === filters.from && r.to === filters.to;
    if (same(todayRange(now))) return "Today";
    if (same(thisWeekRange(now))) return "This week";
    if (same(thisMonthRange(now))) return "This month";
  }
  const from = filters.from ?? filters.to!;
  const to = filters.to ?? filters.from!;
  const ref = now ?? new Date();
  return from === to
    ? formatShortDate(parseDay(from), ref)
    : `${formatShortDate(parseDay(from), ref)} – ${formatShortDate(parseDay(to), ref)}`;
}

function ListMessage({ icon: Icon, title, children }: { icon: typeof SearchX; title: string; children?: React.ReactNode }) {
  return (
    <div className="flex flex-col items-center px-6 py-12 text-center">
      <Icon className="size-8 text-muted-foreground/70" aria-hidden="true" />
      <p className="mt-3 text-[15px] font-medium">{title}</p>
      {children && <div className="mt-1 text-[13px] text-muted-foreground">{children}</div>}
    </div>
  );
}

/** Middle column: toolbar, filter, grouped messages and footer stats. */
export function MessageListColumn({ className }: { className?: string }) {
  const now = useNow();
  const params = useParams<{ id?: string }>();
  const { filters, hasFilters, setRange, setSort, clear } = useMessageFilters();
  const { state, loadMore, loadingMore, loadMoreError } = useMessages(filters);
  const stats = useDashboardStats();
  const query = new URLSearchParams(
    Object.entries({ q: filters.q, from: filters.from, to: filters.to, sort: filters.sort === "oldest" ? "oldest" : null })
      .filter((entry): entry is [string, string] => Boolean(entry[1])),
  ).toString();
  const selectedId = params.id ? Number(params.id) : null;
  const statsData = stats.status === "success" ? stats.data : null;
  const latest = statsData?.recentMessages[0];

  return (
    <section aria-label="Messages" className={cn("flex min-h-0 w-full min-w-0 flex-col bg-panel md:w-[376px] md:shrink-0", className)}>
      <h1 className="px-6 pt-8 text-[18px] font-semibold">{listTitle(filters, now)}</h1>

      <div role="toolbar" aria-label="Message list actions" className="mx-3 mt-5 flex items-center gap-1 rounded-xl bg-muted/70 p-2 max-[359px]:gap-0 max-[359px]:p-1.5">
        <NewMessageButton variant="toolbar" />
        <DateRangeFilter from={filters.from} to={filters.to} onApply={setRange} />
        <Button
          variant="ghost"
          className="h-9 gap-1.5 px-2.5 text-[15px] font-normal text-foreground/75 max-[359px]:px-1.5"
          onClick={() => setSort(filters.sort === "newest" ? "oldest" : "newest")}
          aria-label={`Sorted ${filters.sort} first. Change sort order`}
        >
          <ArrowUpDown className="size-[18px]" />
          {filters.sort === "newest" ? "Newest" : "Oldest"}
        </Button>
        <Tooltip>
          <TooltipTrigger asChild>
            <Button variant="ghost" size="icon-lg" className="ml-auto text-foreground/75" onClick={clear} disabled={!hasFilters} aria-label="Clear filters">
              <FilterX className="size-[18px]" />
            </Button>
          </TooltipTrigger>
          <TooltipContent>Clear filters</TooltipContent>
        </Tooltip>
      </div>

      <div className="mt-3">
        <MessageSearchInput variant="inline" resultCount={state.status === "success" ? state.data.totalElements : undefined} />
      </div>

      <div className="mt-2 min-h-0 flex-1 overflow-y-auto px-3 pb-4">
        {(state.status === "loading" || now === null) && (
          <div className="flex justify-center py-12" role="status">
            <Loader2 className="size-6 animate-spin text-muted-foreground" aria-hidden="true" />
            <span className="sr-only">Loading messages</span>
          </div>
        )}
        {state.status === "error" && (
          <ListMessage icon={SearchX} title="Couldn't load messages">{state.message}</ListMessage>
        )}
        {state.status === "success" && now && state.data.messages.length === 0 && (
          hasFilters ? (
            <ListMessage icon={SearchX} title="No matching messages">
              <button type="button" className="text-primary hover:underline" onClick={clear}>Clear filters</button>
            </ListMessage>
          ) : (
            <ListMessage icon={FileText} title="No messages yet">Send a message to your Telegram bot and it will appear here.</ListMessage>
          )
        )}
        {state.status === "success" && now &&
          groupMessagesByDay(state.data.messages, now).map((group, index, groups) => (
            <section key={group.key} aria-label={group.label} className="mb-2">
              <div className="flex items-center justify-between border-b border-border px-3 py-3">
                <h2 className="text-[12px] font-semibold tracking-[0.06em] text-muted-foreground uppercase">{group.label}</h2>
                {/* The last group may continue on the next page. */}
                <CountBadge count={group.messages.length} more={state.data.hasMore && index === groups.length - 1} />
              </div>
              <ul className="mt-1 space-y-0.5">
                {group.messages.map((message) => (
                  <MessageListItem
                    key={message.id}
                    message={message}
                    now={now}
                    selected={message.id === selectedId}
                    href={`/messages/${message.id}${query ? `?${query}` : ""}`}
                  />
                ))}
              </ul>
            </section>
          ))}
        {state.status === "success" && state.data.hasMore && (
          <div className="flex flex-col items-center gap-2 pt-2">
            {loadMoreError && <p role="alert" className="text-center text-[13px] text-destructive">{loadMoreError}</p>}
            <Button variant="outline" onClick={loadMore} disabled={loadingMore}>
              {loadingMore && <Loader2 className="animate-spin" />} Load more
            </Button>
          </div>
        )}
      </div>

      <footer className="flex h-10 shrink-0 items-center gap-4 border-t border-border px-4 text-[13px] text-muted-foreground">
        <span className="flex items-center gap-1.5" title="All messages">
          <FileText className="size-3.5" aria-hidden="true" />
          <span className="tabular-nums">{statsData?.totalMessages ?? "–"}</span>
        </span>
        <span className="flex items-center gap-1.5" title="This week">
          <CalendarDays className="size-3.5" aria-hidden="true" />
          <span className="tabular-nums">{statsData?.weekMessages ?? "–"}</span>
        </span>
        <span className="flex items-center gap-1.5" title="Last message received">
          <Clock className="size-3.5" aria-hidden="true" />
          {latest && now ? timeAgo(new Date(latest.messageDate), now) : "–"}
        </span>
        {state.status === "success" && statsData && (
          <span className="ml-auto flex items-center gap-2" title="Matching messages / all messages">
            <ProgressBar
              className="w-16"
              label="Matching messages"
              value={statsData.totalMessages ? state.data.totalElements / statsData.totalMessages : 0}
            />
            <span className="tabular-nums">
              {state.data.totalElements}/{statsData.totalMessages}
            </span>
          </span>
        )}
      </footer>
    </section>
  );
}

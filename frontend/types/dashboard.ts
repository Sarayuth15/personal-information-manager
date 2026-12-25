import type { MessageSummary } from "./message";

export interface DailyCount {
  /** Calendar date (YYYY-MM-DD) in `timeZone`. */
  date: string;
  count: number;
}

export interface DashboardStats {
  timeZone: string;
  totalMessages: number;
  todayMessages: number;
  weekMessages: number;
  monthMessages: number;
  recentMessages: MessageSummary[];
  /** Exactly 30 days, oldest first. */
  activity: DailyCount[];
}

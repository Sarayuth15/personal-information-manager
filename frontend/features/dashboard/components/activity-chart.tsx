import { cn } from "cn";
import type { DailyCount } from "@/types/dashboard";

const dayFormat = new Intl.DateTimeFormat("en-US", { month: "short", day: "numeric" });

function parseDay(day: string): Date {
  const [year, month, date] = day.split("-").map(Number);
  return new Date(year, month - 1, date);
}

/**
 * Messages per day for the last 30 days as simple bars. Each bar is labelled
 * for screen readers, and the busiest day sets the scale.
 */
export function ActivityChart({ activity }: { activity: DailyCount[] }) {
  const max = Math.max(1, ...activity.map((day) => day.count));
  const first = activity[0];
  const last = activity[activity.length - 1];

  return (
    <div>
      <ol aria-label="Messages per day, last 30 days" className="flex h-24 items-end gap-[3px]">
        {activity.map((day) => {
          const label = `${dayFormat.format(parseDay(day.date))}: ${day.count} ${day.count === 1 ? "message" : "messages"}`;
          return (
            <li key={day.date} className="flex h-full flex-1 items-end" title={label}>
              <span className="sr-only">{label}</span>
              <span
                aria-hidden="true"
                className={cn("w-full rounded-sm", day.count ? "bg-primary/80" : "bg-muted")}
                style={{ height: `${Math.max(6, (day.count / max) * 100)}%` }}
              />
            </li>
          );
        })}
      </ol>
      {first && last && (
        <div className="mt-2 flex justify-between text-[12px] text-muted-foreground" aria-hidden="true">
          <span>{dayFormat.format(parseDay(first.date))}</span>
          <span>Today</span>
        </div>
      )}
    </div>
  );
}

import { cn } from "cn";

/** Small round count, as next to "TODAY 2" in the message list. `more` shows it as "2+". */
export function CountBadge({ count, more = false, className }: { count: number; more?: boolean; className?: string }) {
  return (
    <span
      className={cn(
        "inline-flex h-[22px] min-w-[22px] items-center justify-center rounded-full bg-muted px-1 text-[11.5px] font-medium text-muted-foreground tabular-nums",
        className,
      )}
    >
      {count}
      {more && "+"}
    </span>
  );
}

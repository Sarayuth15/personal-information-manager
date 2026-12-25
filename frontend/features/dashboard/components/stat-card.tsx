import type { LucideIcon } from "lucide-react";
import { cn } from "cn";
import { ProgressBar } from "@/components/ui/progress-bar";

/** Stat tile from "Your Stats": icon + label, large value with unit, optional note or bar. */
export function StatCard({
  icon: Icon,
  iconClassName,
  label,
  value,
  unit,
  note,
  progress,
}: {
  icon: LucideIcon;
  iconClassName?: string;
  label: string;
  value: number | string;
  unit?: string;
  note?: string;
  /** 0-1; shows the thin progress bar under the value. */
  progress?: { value: number; label: string };
}) {
  return (
    <div className="rounded-xl border border-border bg-card p-4">
      <p className="flex items-center gap-2 text-[14px] text-foreground/75">
        <Icon className={cn("size-4 text-primary", iconClassName)} aria-hidden="true" />
        {label}
      </p>
      <p className="mt-2 flex items-baseline gap-1.5">
        <span className="text-[28px] leading-none font-bold tabular-nums">{value}</span>
        {unit && <span className="text-[14px] text-muted-foreground">{unit}</span>}
      </p>
      {progress && <ProgressBar className="mt-3" value={progress.value} label={progress.label} />}
      {note && <p className="mt-2.5 text-[13.5px] text-muted-foreground">{note}</p>}
    </div>
  );
}

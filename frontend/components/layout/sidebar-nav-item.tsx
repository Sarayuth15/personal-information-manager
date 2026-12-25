import type { LucideIcon } from "lucide-react";
import Link from "next/link";
import { cn } from "cn";

/** Sidebar row: icon, label and an optional right-aligned count. */
export function SidebarNavItem({
  href,
  icon: Icon,
  label,
  count,
  active = false,
  iconClassName,
  onNavigate,
}: {
  href: string;
  icon: LucideIcon;
  label: string;
  count?: number;
  active?: boolean;
  iconClassName?: string;
  onNavigate?: () => void;
}) {
  return (
    <Link
      href={href}
      onClick={onNavigate}
      aria-current={active ? "page" : undefined}
      className={cn(
        "flex h-[37px] items-center gap-3 rounded-lg px-2.5 text-[15px] text-sidebar-foreground outline-none transition-colors",
        "hover:bg-sidebar-accent/70 focus-visible:ring-3 focus-visible:ring-ring/40",
        active && "bg-sidebar-accent font-medium text-sidebar-accent-foreground",
      )}
    >
      <Icon className={cn("size-[18px] shrink-0 text-foreground/70", iconClassName)} aria-hidden="true" />
      <span className="min-w-0 flex-1 truncate">{label}</span>
      {count !== undefined && (
        <span className="text-[13px] text-muted-foreground tabular-nums">{count}</span>
      )}
    </Link>
  );
}

import { Inbox } from "lucide-react";
import Link from "next/link";

/** "PIM" with a round icon badge, in place of the reference's "Luma" logo. */
export function AppLogo() {
  return (
    <Link href="/" className="flex items-center gap-3 rounded-lg outline-none focus-visible:ring-3 focus-visible:ring-ring/50">
      <span className="flex size-10 items-center justify-center rounded-full border border-highlight-border bg-highlight text-primary">
        <Inbox className="size-5" aria-hidden="true" />
      </span>
      <span className="text-[26px] font-semibold tracking-tight text-foreground">PIM</span>
    </Link>
  );
}

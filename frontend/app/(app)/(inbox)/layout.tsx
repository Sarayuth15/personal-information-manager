import { Loader2 } from "lucide-react";
import { Suspense } from "react";
import { InboxSplit } from "@/features/messages/components/inbox-split";

function InboxFallback() {
  return (
    <div className="flex flex-1 items-center justify-center" role="status">
      <Loader2 className="size-6 animate-spin text-muted-foreground" aria-hidden="true" />
      <span className="sr-only">Loading</span>
    </div>
  );
}

/** List column + main pane, shared by "/" and "/messages/[id]". */
export default function InboxLayout({ children }: LayoutProps<"/">) {
  return (
    // The list reads URL filters (?q=&from=...), which are only known per request.
    <Suspense fallback={<InboxFallback />}>
      <InboxSplit>{children}</InboxSplit>
    </Suspense>
  );
}

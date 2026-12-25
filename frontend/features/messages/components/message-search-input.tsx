"use client";

import { Search } from "lucide-react";
import { usePathname } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { cn } from "cn";
import { Kbd } from "@/components/ui/kbd";
import { useModifierShortcut } from "@/hooks/use-keyboard-shortcut";
import { useMessageFilters } from "../hooks/use-message-filters";

const DEBOUNCE_MS = 300;

/**
 * Search box bound to the `q` URL parameter.
 * - `header`: bordered box with the ⌘K hint (top bar of the reference).
 * - `inline`: borderless "Filter…" row with a result count (list column).
 */
export function MessageSearchInput({
  variant,
  resultCount,
}: {
  variant: "header" | "inline";
  resultCount?: number;
}) {
  const { filters, setQuery } = useMessageFilters();
  const pathname = usePathname();
  const inputRef = useRef<HTMLInputElement>(null);
  const [value, setValue] = useState(filters.q);
  const [lastUrlQuery, setLastUrlQuery] = useState(filters.q);
  const [sentQuery, setSentQuery] = useState(filters.q);

  // Follow URL changes made elsewhere (other search box, "clear filters"), but
  // not this box's own: the user may have typed more in the meantime.
  if (filters.q !== lastUrlQuery) {
    setLastUrlQuery(filters.q);
    if (filters.q !== sentQuery) {
      setSentQuery(filters.q);
      setValue(filters.q);
    }
  }

  useEffect(() => {
    if (value === filters.q) return;
    const timer = setTimeout(() => {
      setSentQuery(value);
      // Searching from a page without the message list goes to the list.
      setQuery(value, pathname.startsWith("/settings") ? "/" : undefined);
    }, DEBOUNCE_MS);
    return () => clearTimeout(timer);
  }, [value, filters.q, setQuery, pathname]);

  useModifierShortcut("k", () => {
    if (variant === "header") inputRef.current?.focus();
  });

  const input = (
    <input
      ref={inputRef}
      type="search"
      value={value}
      maxLength={200}
      onChange={(event) => setValue(event.target.value)}
      onKeyDown={(event) => {
        if (event.key === "Escape") setValue("");
      }}
      placeholder={variant === "header" ? "Search messages..." : "Filter messages..."}
      aria-label={variant === "header" ? "Search messages" : "Filter messages"}
      className="min-w-0 flex-1 bg-transparent text-[15px] text-foreground outline-none placeholder:text-muted-foreground [&::-webkit-search-cancel-button]:hidden"
    />
  );

  if (variant === "header") {
    return (
      <label className="flex h-10 w-full max-w-[274px] items-center gap-3 rounded-xl border border-border bg-background pr-1.5 pl-3 transition-colors focus-within:border-ring focus-within:ring-3 focus-within:ring-ring/30">
        <Search className="size-[18px] shrink-0 text-muted-foreground" aria-hidden="true" />
        {input}
        <Kbd className="hidden sm:inline-flex">⌘K</Kbd>
      </label>
    );
  }

  return (
    <label className={cn("flex h-9 items-center gap-2.5 px-4")}>
      <Search className="size-4 shrink-0 text-muted-foreground" aria-hidden="true" />
      {input}
      {resultCount !== undefined && (
        <span className="shrink-0 text-[13px] text-muted-foreground tabular-nums">
          {resultCount} {resultCount === 1 ? "message" : "messages"}
        </span>
      )}
    </label>
  );
}

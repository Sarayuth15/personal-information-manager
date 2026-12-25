"use client";

import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useCallback, useMemo } from "react";
import type { MessageSort } from "@/types/message";
import { parseDayKey, type DayRange } from "../lib/date-ranges";
import type { MessageFilters } from "./use-messages";

const MAX_QUERY_LENGTH = 200;

/**
 * Message filters stored in the URL (?q=&from=&to=&sort=), so a filtered view
 * can be bookmarked and the header search, sidebar and list stay in sync.
 * Invalid values in the URL are ignored.
 */
export function useMessageFilters() {
  const searchParams = useSearchParams();
  const router = useRouter();
  const pathname = usePathname();

  const filters = useMemo<MessageFilters>(() => {
    const from = parseDayKey(searchParams.get("from"));
    const to = parseDayKey(searchParams.get("to"));
    const ordered = from && to && from > to;
    return {
      q: (searchParams.get("q") ?? "").slice(0, MAX_QUERY_LENGTH),
      from: ordered ? to : from,
      to: ordered ? from : to,
      sort: searchParams.get("sort") === "oldest" ? "oldest" : "newest",
    };
  }, [searchParams]);

  const update = useCallback(
    (changes: Record<string, string | null>, targetPath?: string) => {
      const next = new URLSearchParams(searchParams.toString());
      for (const [key, value] of Object.entries(changes)) {
        if (value === null || value === "") next.delete(key);
        else next.set(key, value);
      }
      const query = next.toString();
      router.replace(`${targetPath ?? pathname}${query ? `?${query}` : ""}`, { scroll: false });
    },
    [router, pathname, searchParams],
  );

  return {
    filters,
    hasFilters: Boolean(filters.q || filters.from || filters.to),
    setQuery: useCallback(
      (q: string, targetPath?: string) => update({ q: q.slice(0, MAX_QUERY_LENGTH) }, targetPath),
      [update],
    ),
    setRange: useCallback(
      (range: DayRange | null) => update({ from: range?.from ?? null, to: range?.to ?? null }),
      [update],
    ),
    setSort: useCallback(
      (sort: MessageSort) => update({ sort: sort === "newest" ? null : sort }),
      [update],
    ),
    clear: useCallback(() => update({ q: null, from: null, to: null }), [update]),
  };
}

/** Builds a link to the message list with the given date range (keeps other filters out). */
export function rangeHref(range: DayRange | null): string {
  return range ? `/?from=${range.from}&to=${range.to}` : "/";
}

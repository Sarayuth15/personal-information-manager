"use client";

import { useInfiniteQuery, useQuery } from "@tanstack/react-query";
import { useMemo } from "react";
import { ApiRequestError, apiRequest, isUnauthorized } from "@/lib/api-client";
import { getQueryClient, queryKeys } from "@/lib/query-client";
import { useQueryState, type QueryState } from "@/lib/query-state";
import { redirectToLogin } from "@/lib/session-redirect";
import type { PageResponse } from "@/types/api";
import type { MessageDetail, MessageSort, MessageSummary } from "@/types/message";
import { startOfDayInstant, startOfNextDayInstant } from "../lib/date-ranges";

const PAGE_SIZE = 50;

export interface MessageFilters {
  /** Search text (case-insensitive substring). */
  q: string;
  /** Inclusive start day, YYYY-MM-DD in the viewer's time zone. */
  from: string | null;
  /** Inclusive end day, YYYY-MM-DD in the viewer's time zone. */
  to: string | null;
  sort: MessageSort;
}

export interface MessageList {
  messages: MessageSummary[];
  totalElements: number;
  /** More pages can be loaded with `loadMore`. */
  hasMore: boolean;
}

export interface MessagesResult {
  state: QueryState<MessageList>;
  loadMore: () => void;
  loadingMore: boolean;
  /** Why the last `loadMore` failed; the messages already loaded stay visible. */
  loadMoreError: string | null;
}

function toMessageList(pages: PageResponse<MessageSummary>[]): MessageList {
  const lastPage = pages[pages.length - 1];
  // A message that arrives between two page requests shifts the rest down, so
  // the next page can repeat one that is already shown.
  const unique = new Map(pages.flatMap((page) => page.content).map((message) => [message.id, message]));
  return { messages: [...unique.values()], totalElements: lastPage.totalElements, hasMore: !lastPage.last };
}

/** Messages matching the filters, one page at a time. */
export function useMessages({ q, from, to, sort }: MessageFilters): MessagesResult {
  const search = q.trim();
  const query = useInfiniteQuery({
    queryKey: [...queryKeys.messageLists, { q: search, from, to, sort }],
    queryFn: ({ pageParam, signal }) =>
      apiRequest<PageResponse<MessageSummary>>("/api/messages", {
        params: {
          q: search,
          from: from && startOfDayInstant(from),
          to: to && startOfNextDayInstant(to),
          sort,
          page: pageParam,
          size: PAGE_SIZE,
        },
        signal,
      }),
    initialPageParam: 0,
    getNextPageParam: (lastPage) => (lastPage.last ? undefined : lastPage.page + 1),
  });

  const { data, error, fetchNextPage, isFetchingNextPage, isFetchNextPageError } = query;
  const list = useMemo(() => (data ? toMessageList(data.pages) : undefined), [data]);

  return {
    state: useQueryState({ data: list, error }),
    loadMore: () => void fetchNextPage(),
    loadingMore: isFetchingNextPage,
    loadMoreError: isFetchNextPageError && error ? error.message : null,
  };
}

/** One message, or `null` data when it does not exist. */
export function useMessage(id: number): QueryState<MessageDetail | null> {
  const validId = Number.isSafeInteger(id) && id > 0;
  const query = useQuery({
    queryKey: queryKeys.messageDetail(id),
    queryFn: async ({ signal }) => {
      try {
        return await apiRequest<MessageDetail>(`/api/messages/${id}`, { signal });
      } catch (error) {
        if (error instanceof ApiRequestError && error.status === 404) return null;
        throw error;
      }
    },
    enabled: validId,
  });
  const state = useQueryState(query);
  return validId ? state : { status: "success", data: null };
}

/** Deletes a message and refreshes the lists and statistics that included it. */
export async function deleteMessage(id: number): Promise<void> {
  const queryClient = getQueryClient();
  try {
    await apiRequest<void>(`/api/messages/${id}`, { method: "DELETE" });
  } catch (error) {
    if (isUnauthorized(error)) redirectToLogin();
    throw error;
  }
  queryClient.removeQueries({ queryKey: queryKeys.messageDetail(id) });
  // Not awaited: the delete is done, and the views refresh on their own.
  void queryClient.invalidateQueries({ queryKey: queryKeys.messageLists });
  void queryClient.invalidateQueries({ queryKey: queryKeys.dashboardStats });
}

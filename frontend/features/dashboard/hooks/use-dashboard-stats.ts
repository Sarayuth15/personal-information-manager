"use client";

import { useQuery } from "@tanstack/react-query";
import { apiRequest } from "@/lib/api-client";
import { queryKeys } from "@/lib/query-client";
import { useQueryState, type QueryState } from "@/lib/query-state";
import type { DashboardStats } from "@/types/dashboard";

/** Dashboard statistics, with day, week and month boundaries in the viewer's time zone. */
export function useDashboardStats(): QueryState<DashboardStats> {
  const query = useQuery({
    queryKey: queryKeys.dashboardStats,
    queryFn: ({ signal }) =>
      apiRequest<DashboardStats>("/api/dashboard/stats", {
        // Read here, in the browser: the server doesn't know the viewer's time zone.
        params: { tz: Intl.DateTimeFormat().resolvedOptions().timeZone },
        signal,
      }),
  });
  return useQueryState(query);
}

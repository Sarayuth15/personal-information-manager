"use client";

import { useQuery } from "@tanstack/react-query";
import { apiRequest } from "@/lib/api-client";
import { queryKeys } from "@/lib/query-client";
import { useQueryState, type QueryState } from "@/lib/query-state";
import type { CurrentUser } from "@/types/auth";

/** The signed-in user. */
export function useCurrentUser(): QueryState<CurrentUser> {
  const query = useQuery({
    queryKey: queryKeys.currentUser,
    queryFn: ({ signal }) => apiRequest<CurrentUser>("/api/auth/me", { signal }),
    staleTime: 5 * 60_000,
  });
  return useQueryState(query);
}

/** Signs in. Rejects with a user-facing message, e.g. for a wrong password. */
export function signIn(username: string, password: string): Promise<CurrentUser> {
  return apiRequest<CurrentUser>("/api/auth/login", { method: "POST", body: { username, password } });
}

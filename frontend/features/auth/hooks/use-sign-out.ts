"use client";

import { useState } from "react";
import { apiRequest } from "@/lib/api-client";
import { leaveToLogin } from "@/lib/session-redirect";

/**
 * Signs out and opens the sign-in page. On failure the user is still signed
 * in, so the page stays open and `error` says why.
 */
export function useSignOut() {
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function signOut() {
    setPending(true);
    setError(null);
    try {
      await apiRequest<void>("/api/auth/logout", { method: "POST" });
      leaveToLogin(); // Stay pending until the new page loads.
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Couldn't sign out. Please try again.");
      setPending(false);
    }
  }

  return { signOut, pending, error };
}

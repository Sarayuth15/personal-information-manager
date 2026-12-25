"use client";

import { useSyncExternalStore } from "react";

/**
 * The current time, refreshed every minute, or `null` during server rendering
 * and hydration.
 *
 * Date labels ("Today", "Good morning") depend on the viewer's clock and time
 * zone, which the server does not know. Rendering them only on the client
 * avoids hydration mismatches; components show a placeholder while `null`.
 */
let now = new Date();
const listeners = new Set<() => void>();
let timer: ReturnType<typeof setInterval> | undefined;

function subscribe(listener: () => void) {
  listeners.add(listener);
  if (!timer) {
    // The clock stood still while nothing was showing it (e.g. on the sign-in page).
    now = new Date();
    timer = setInterval(() => {
      now = new Date();
      listeners.forEach((notify) => notify());
    }, 60_000);
  }
  return () => {
    listeners.delete(listener);
    if (listeners.size === 0 && timer) {
      clearInterval(timer);
      timer = undefined;
    }
  };
}

export function useNow(): Date | null {
  return useSyncExternalStore(
    subscribe,
    () => now,
    () => null,
  );
}

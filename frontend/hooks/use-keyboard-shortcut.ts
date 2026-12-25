"use client";

import { useEffect } from "react";

/**
 * Calls `handler` when `key` is pressed together with ⌘ (macOS) or Ctrl
 * (other platforms), e.g. ⌘K / Ctrl+K.
 */
export function useModifierShortcut(key: string, handler: () => void) {
  useEffect(() => {
    function onKeyDown(event: KeyboardEvent) {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === key.toLowerCase()) {
        event.preventDefault();
        handler();
      }
    }
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [key, handler]);
}

"use client";

import { createContext, useCallback, useContext, useMemo, useState } from "react";
import { useModifierShortcut } from "@/hooks/use-keyboard-shortcut";

interface SidebarState {
  /** Desktop: sidebar hidden by the collapse button. */
  collapsed: boolean;
  /** Small screens: sidebar shown as an overlay. */
  mobileOpen: boolean;
  toggleCollapsed: () => void;
  setMobileOpen: (open: boolean) => void;
}

const SidebarContext = createContext<SidebarState | null>(null);

export function SidebarProvider({ children }: { children: React.ReactNode }) {
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const toggleCollapsed = useCallback(() => setCollapsed((value) => !value), []);
  useModifierShortcut("/", toggleCollapsed);

  const value = useMemo(
    () => ({ collapsed, mobileOpen, toggleCollapsed, setMobileOpen }),
    [collapsed, mobileOpen, toggleCollapsed],
  );
  return <SidebarContext.Provider value={value}>{children}</SidebarContext.Provider>;
}

export function useSidebar(): SidebarState {
  const context = useContext(SidebarContext);
  if (!context) throw new Error("useSidebar must be used inside <SidebarProvider>");
  return context;
}

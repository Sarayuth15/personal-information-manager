"use client";

import { LogOut, Mail, Menu, PanelLeftOpen, Settings, User } from "lucide-react";
import Link from "next/link";
import { Suspense } from "react";
import { Button } from "@/components/ui/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip";
import { useCurrentUser } from "@/features/auth/hooks/use-current-user";
import { useSignOut } from "@/features/auth/hooks/use-sign-out";
import { MessageSearchInput } from "@/features/messages/components/message-search-input";
import { AppLogo } from "./app-logo";
import { useSidebar } from "./sidebar-context";

function HeaderIconLink({ href, label, children }: { href: string; label: string; children: React.ReactNode }) {
  return (
    <Tooltip>
      <TooltipTrigger asChild>
        <Button asChild variant="ghost" size="icon-lg" className="text-foreground/80">
          <Link href={href} aria-label={label}>
            {children}
          </Link>
        </Button>
      </TooltipTrigger>
      <TooltipContent>{label}</TooltipContent>
    </Tooltip>
  );
}

/** Top bar: logo, search (⌘K), quick links and the account menu. */
export function AppHeader() {
  const { collapsed, toggleCollapsed, setMobileOpen } = useSidebar();
  const user = useCurrentUser();
  const { signOut, pending, error } = useSignOut();

  return (
    <header className="flex h-[76px] shrink-0 items-center gap-3 border-b border-border bg-background px-4 sm:px-5">
      <Button
        variant="ghost"
        size="icon-lg"
        className="lg:hidden"
        aria-label="Open sidebar"
        onClick={() => setMobileOpen(true)}
      >
        <Menu className="size-5" />
      </Button>
      {collapsed && (
        <Tooltip>
          <TooltipTrigger asChild>
            <Button
              variant="ghost"
              size="icon-lg"
              className="hidden lg:inline-flex"
              aria-label="Expand sidebar"
              onClick={toggleCollapsed}
            >
              <PanelLeftOpen className="size-5" />
            </Button>
          </TooltipTrigger>
          <TooltipContent>Expand sidebar (⌘/)</TooltipContent>
        </Tooltip>
      )}

      <AppLogo />

      <div className="ml-4 hidden min-w-0 flex-1 md:ml-9 md:block">
        {/* Reads the URL query; must be inside Suspense with Cache Components. */}
        <Suspense fallback={<div className="h-10 max-w-[274px] rounded-xl border border-border" />}>
          <MessageSearchInput variant="header" />
        </Suspense>
      </div>

      <nav aria-label="Quick links" className="ml-auto flex items-center gap-2 sm:gap-3">
        <HeaderIconLink href="/" label="Messages">
          <Mail className="size-5" />
        </HeaderIconLink>
        <HeaderIconLink href="/settings" label="Settings">
          <Settings className="size-5" />
        </HeaderIconLink>

        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <Button variant="ghost" size="lg" className="h-10 gap-2 px-3 text-[15px] font-medium" aria-label="Account">
              <User className="size-[18px]" />
              <span className="hidden sm:inline">Account</span>
            </Button>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end" className="w-56">
            {user.status === "success" && (
              <DropdownMenuLabel className="font-normal">
                <div className="truncate text-sm font-medium">{user.data.displayName ?? user.data.username}</div>
                <div className="truncate text-xs text-muted-foreground">@{user.data.username}</div>
              </DropdownMenuLabel>
            )}
            <DropdownMenuSeparator />
            <DropdownMenuItem asChild>
              <Link href="/settings">
                <Settings /> Settings
              </Link>
            </DropdownMenuItem>
            <DropdownMenuItem
              disabled={pending}
              onSelect={(event) => {
                event.preventDefault(); // Keep the menu open so a failure is visible.
                void signOut();
              }}
            >
              <LogOut /> Sign out
            </DropdownMenuItem>
            {error && <p role="alert" className="px-2 py-1.5 text-xs text-destructive">{error}</p>}
          </DropdownMenuContent>
        </DropdownMenu>
      </nav>
    </header>
  );
}

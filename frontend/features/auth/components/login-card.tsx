"use client";

import { Inbox } from "lucide-react";
import { useRouter } from "next/navigation";
import { safeNextPath } from "@/lib/session-redirect";
import { signIn } from "../hooks/use-current-user";
import { LoginForm } from "./login-form";

/** Centred sign-in card in the dashboard's visual style (no reference design exists). */
export function LoginCard() {
  const router = useRouter();
  return (
    <div className="w-full max-w-[400px] rounded-2xl border border-border bg-card p-8 shadow-sm">
      <div className="flex flex-col items-center text-center">
        <span className="flex size-12 items-center justify-center rounded-full border border-highlight-border bg-highlight text-primary">
          <Inbox className="size-6" aria-hidden="true" />
        </span>
        <h1 className="mt-4 text-[24px] font-semibold tracking-tight">Sign in to PIM</h1>
        <p className="mt-1 text-[15px] text-muted-foreground">Your Telegram messages, in one place.</p>
      </div>
      <div className="mt-7">
        <LoginForm
          onSubmit={async (username, password) => {
            await signIn(username, password);
            const next = new URLSearchParams(window.location.search).get("next");
            router.replace(safeNextPath(next, window.location.origin));
          }}
        />
      </div>
    </div>
  );
}

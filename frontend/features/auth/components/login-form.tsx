"use client";

import { Loader2 } from "lucide-react";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { PASSWORD_MAX, USERNAME_MAX, validateLogin, type LoginErrors } from "../lib/validate-login";

/**
 * Username/password form. `onSubmit` performs the sign-in and rejects with a
 * user-facing message on failure (e.g. wrong credentials, too many attempts).
 */
export function LoginForm({ onSubmit }: { onSubmit: (username: string, password: string) => Promise<void> }) {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [errors, setErrors] = useState<LoginErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [pending, setPending] = useState(false);

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const nextErrors = validateLogin({ username, password });
    setErrors(nextErrors);
    setFormError(null);
    if (Object.keys(nextErrors).length > 0) return;

    setPending(true);
    try {
      await onSubmit(username.trim(), password);
    } catch (cause) {
      setFormError(cause instanceof Error ? cause.message : "Couldn't sign in. Please try again.");
    } finally {
      // Also after success: Next.js keeps this page in memory after leaving it.
      setPassword("");
      setPending(false);
    }
  }

  return (
    <form noValidate onSubmit={handleSubmit} className="space-y-5">
      {formError && (
        <p role="alert" className="rounded-lg border border-destructive/30 bg-destructive/5 px-3 py-2.5 text-[14px] text-destructive">
          {formError}
        </p>
      )}
      <div className="space-y-1.5">
        <Label htmlFor="username" className="text-[13px] font-medium">Username</Label>
        <Input
          id="username"
          name="username"
          autoComplete="username"
          autoFocus
          maxLength={USERNAME_MAX}
          value={username}
          onChange={(e) => setUsername(e.target.value)}
          aria-invalid={Boolean(errors.username)}
          aria-describedby={errors.username ? "username-error" : undefined}
          className="h-10 text-[15px]"
        />
        {errors.username && <p id="username-error" className="text-[13px] text-destructive">{errors.username}</p>}
      </div>
      <div className="space-y-1.5">
        <Label htmlFor="password" className="text-[13px] font-medium">Password</Label>
        <Input
          id="password"
          name="password"
          type="password"
          autoComplete="current-password"
          maxLength={PASSWORD_MAX}
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          aria-invalid={Boolean(errors.password)}
          aria-describedby={errors.password ? "password-error" : undefined}
          className="h-10 text-[15px]"
        />
        {errors.password && <p id="password-error" className="text-[13px] text-destructive">{errors.password}</p>}
      </div>
      <Button type="submit" disabled={pending} className="h-10 w-full text-[15px]">
        {pending && <Loader2 className="animate-spin" />} Sign in
      </Button>
    </form>
  );
}

"use client";

import { LogOut } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useCurrentUser } from "@/features/auth/hooks/use-current-user";
import { useSignOut } from "@/features/auth/hooks/use-sign-out";
import { FormSection, Notice, ReadOnlyField, SettingsPage } from "./settings-form";

export function SecuritySettings() {
  const user = useCurrentUser();
  const { signOut, pending, error } = useSignOut();
  return (
    <SettingsPage title="Security">
      <FormSection
        title="Session"
        description="You stay signed in on this browser until you sign out or are inactive for a while."
      >
        <ReadOnlyField
          id="signed-in-as"
          label="Signed in as"
          prefix="@"
          value={user.status === "success" ? user.data.username : ""}
        />
        <div className="flex items-center justify-end gap-3">
          {error && <p role="alert" className="text-[13px] text-destructive">{error}</p>}
          <Button variant="outline" onClick={signOut} disabled={pending}>
            <LogOut /> Sign out
          </Button>
        </div>
      </FormSection>
      <Notice>
        Your password is set on the server with <code>PIM_OWNER_PASSWORD</code> when the account is first created.
        Changing it from here isn&apos;t supported yet.
      </Notice>
    </SettingsPage>
  );
}

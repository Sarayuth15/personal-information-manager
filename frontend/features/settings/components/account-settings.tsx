"use client";

import { useCurrentUser } from "@/features/auth/hooks/use-current-user";
import { FormSection, Notice, ReadOnlyField, SettingsPage } from "./settings-form";

export function AccountSettings() {
  const user = useCurrentUser();
  const data = user.status === "success" ? user.data : null;
  return (
    <SettingsPage title="Account">
      <FormSection title="Profile" description="Shown in the greeting and the sidebar.">
        <ReadOnlyField id="display-name" label="Display name" value={data?.displayName ?? ""} />
        <ReadOnlyField id="username" label="Username" prefix="@" value={data?.username ?? ""} hint="Used to sign in." />
      </FormSection>
      <Notice>
        These details come from the server settings (<code>PIM_OWNER_DISPLAY_NAME</code> and{" "}
        <code>PIM_OWNER_USERNAME</code>) and can&apos;t be edited here yet.
      </Notice>
    </SettingsPage>
  );
}

import { SettingsNav } from "@/features/settings/components/settings-nav";

/** settings.jpg inner layout (section list + form) inside the dashboard shell. */
export default function SettingsLayout({ children }: LayoutProps<"/settings">) {
  return (
    <div className="flex min-w-0 flex-1 flex-col overflow-y-auto md:flex-row md:overflow-hidden">
      <aside className="shrink-0 bg-background md:w-[300px] md:overflow-y-auto md:border-r md:border-border">
        <SettingsNav />
      </aside>
      <main className="min-w-0 flex-1 bg-panel md:overflow-y-auto">{children}</main>
    </div>
  );
}

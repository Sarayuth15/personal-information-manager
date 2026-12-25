import { Info } from "lucide-react";
import { cn } from "cn";
import { Label } from "@/components/ui/label";

/** Form building blocks styled after settings.jpg. */

export function SettingsPage({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <div className="mx-auto w-full max-w-[640px] px-5 py-8 sm:px-8 sm:py-10">
      <h2 className="text-[26px] font-bold tracking-tight">{title}</h2>
      <div className="mt-6 space-y-8">{children}</div>
    </div>
  );
}

export function FormSection({
  title,
  description,
  children,
  className,
}: {
  title: string;
  description?: string;
  children: React.ReactNode;
  className?: string;
}) {
  return (
    <section className={cn("border-b border-border pb-8 last:border-b-0", className)}>
      <h3 className="text-[16px] font-medium">{title}</h3>
      {description && <p className="mt-1 text-[13px] text-muted-foreground">{description}</p>}
      <div className="mt-5 space-y-5">{children}</div>
    </section>
  );
}

/** Read-only field. `prefix` renders the grey addon of settings.jpg's "workcation.com/" input. */
export function ReadOnlyField({
  id,
  label,
  value,
  prefix,
  hint,
}: {
  id: string;
  label: string;
  value: string;
  prefix?: string;
  hint?: string;
}) {
  return (
    <div className="space-y-1.5">
      <Label htmlFor={id} className="text-[13px] font-medium">
        {label}
      </Label>
      <div className="flex h-10 overflow-hidden rounded-lg border border-input bg-muted/40 text-[14px]">
        {prefix && (
          <span className="flex items-center border-r border-input bg-muted px-3 text-muted-foreground">{prefix}</span>
        )}
        <input id={id} readOnly value={value} className="min-w-0 flex-1 bg-transparent px-3 text-foreground outline-none" />
      </div>
      {hint && <p className="text-[12.5px] text-muted-foreground">{hint}</p>}
    </div>
  );
}

export function Notice({ children }: { children: React.ReactNode }) {
  return (
    <p className="flex gap-2.5 rounded-xl border border-highlight-border bg-highlight p-4 text-[13.5px] leading-5 text-foreground/80">
      <Info className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
      <span>{children}</span>
    </p>
  );
}

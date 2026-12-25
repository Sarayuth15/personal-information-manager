"use client";

import { CalendarRange } from "lucide-react";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover";
import { FIRST_DAY, LAST_DAY, type DayRange } from "../lib/date-ranges";

/** "Dates" toolbar button: pick an inclusive from/to day range. */
export function DateRangeFilter({
  from,
  to,
  onApply,
}: {
  from: string | null;
  to: string | null;
  onApply: (range: DayRange | null) => void;
}) {
  const [open, setOpen] = useState(false);
  const [draftFrom, setDraftFrom] = useState(from ?? "");
  const [draftTo, setDraftTo] = useState(to ?? "");
  const invalid = Boolean(draftFrom && draftTo && draftFrom > draftTo);
  const active = Boolean(from || to);

  return (
    <Popover
      open={open}
      onOpenChange={(next) => {
        if (next) {
          setDraftFrom(from ?? "");
          setDraftTo(to ?? "");
        }
        setOpen(next);
      }}
    >
      <PopoverTrigger asChild>
        <Button
          variant="ghost"
          className={`h-9 gap-1.5 px-2.5 text-[15px] font-normal max-[359px]:px-1.5 ${active ? "text-primary" : "text-foreground/75"}`}
        >
          <CalendarRange className="size-[18px]" />
          Dates
        </Button>
      </PopoverTrigger>
      <PopoverContent align="start" className="w-72">
        <form
          className="space-y-3"
          onSubmit={(event) => {
            event.preventDefault();
            if (invalid) return;
            const start = draftFrom || draftTo;
            const end = draftTo || draftFrom;
            onApply(start ? { from: start, to: end } : null);
            setOpen(false);
          }}
        >
          <div className="grid grid-cols-2 gap-2">
            <div className="space-y-1.5">
              <Label htmlFor="filter-from">From</Label>
              <Input id="filter-from" type="date" value={draftFrom} min={FIRST_DAY} max={draftTo || LAST_DAY} onChange={(e) => setDraftFrom(e.target.value)} />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="filter-to">To</Label>
              <Input id="filter-to" type="date" value={draftTo} min={draftFrom || FIRST_DAY} max={LAST_DAY} onChange={(e) => setDraftTo(e.target.value)} />
            </div>
          </div>
          {invalid && <p role="alert" className="text-xs text-destructive">&quot;From&quot; must be on or before &quot;To&quot;.</p>}
          <div className="flex justify-end gap-2">
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => {
                onApply(null);
                setOpen(false);
              }}
            >
              Clear
            </Button>
            <Button type="submit" size="sm" disabled={invalid}>
              Apply
            </Button>
          </div>
        </form>
      </PopoverContent>
    </Popover>
  );
}

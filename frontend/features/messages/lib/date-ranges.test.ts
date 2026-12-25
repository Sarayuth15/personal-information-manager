import { describe, expect, it } from "vitest";
import { parseDayKey, startOfDayInstant, startOfNextDayInstant, thisMonthRange, thisWeekRange, toDayKey, todayRange } from "./date-ranges";

describe("date ranges", () => {
  it("formats local days as YYYY-MM-DD", () => {
    expect(toDayKey(new Date(2026, 0, 5, 23, 59))).toBe("2026-01-05");
  });

  it("starts weeks on Monday", () => {
    expect(thisWeekRange(new Date(2026, 0, 21))).toEqual({ from: "2026-01-19", to: "2026-01-21" }); // Wednesday
    expect(thisWeekRange(new Date(2026, 0, 25))).toEqual({ from: "2026-01-19", to: "2026-01-25" }); // Sunday
    expect(thisWeekRange(new Date(2026, 0, 19))).toEqual({ from: "2026-01-19", to: "2026-01-19" }); // Monday
  });

  it("builds today and this month", () => {
    const now = new Date(2026, 1, 14);
    expect(todayRange(now)).toEqual({ from: "2026-02-14", to: "2026-02-14" });
    expect(thisMonthRange(now)).toEqual({ from: "2026-02-01", to: "2026-02-14" });
  });

  it("accepts only real calendar days from the URL", () => {
    expect(parseDayKey("2026-01-31")).toBe("2026-01-31");
    expect(parseDayKey("2026-02-30")).toBeNull();
    expect(parseDayKey("2026-1-5")).toBeNull();
    expect(parseDayKey("<script>")).toBeNull();
    expect(parseDayKey(null)).toBeNull();
  });

  it("rejects years that can only be typing mistakes", () => {
    expect(parseDayKey("0026-01-18")).toBeNull();
    expect(parseDayKey("9999-12-31")).toBeNull();
  });

  it("converts days to instants, across a month end", () => {
    expect(startOfDayInstant("2026-01-31")).toBe(new Date(2026, 0, 31).toISOString());
    expect(startOfNextDayInstant("2026-01-31")).toBe(new Date(2026, 1, 1).toISOString());
  });
});

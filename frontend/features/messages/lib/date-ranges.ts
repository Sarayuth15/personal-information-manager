/** Local calendar-day helpers for the date filters (YYYY-MM-DD strings). */

export function toDayKey(date: Date): string {
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${date.getFullYear()}-${month}-${day}`;
}

export interface DayRange {
  from: string;
  to: string;
}

export function todayRange(now: Date): DayRange {
  const today = toDayKey(now);
  return { from: today, to: today };
}

/** Monday of the current week through today (weeks start on Monday). */
export function thisWeekRange(now: Date): DayRange {
  const monday = new Date(now.getFullYear(), now.getMonth(), now.getDate() - ((now.getDay() + 6) % 7));
  return { from: toDayKey(monday), to: toDayKey(now) };
}

export function thisMonthRange(now: Date): DayRange {
  return { from: toDayKey(new Date(now.getFullYear(), now.getMonth(), 1)), to: toDayKey(now) };
}

export function singleDayRange(day: string): DayRange {
  return { from: day, to: day };
}

function localDay(day: string, offsetDays: number): Date {
  const [year, month, date] = day.split("-").map(Number);
  return new Date(year, month - 1, date + offsetDays);
}

/** When the given local day starts, as the ISO-8601 instant the API expects for `from`. */
export function startOfDayInstant(day: string): string {
  return localDay(day, 0).toISOString();
}

/** When the day after the given local day starts: the API's `to` is exclusive. */
export function startOfNextDayInstant(day: string): string {
  return localDay(day, 1).toISOString();
}

/** Days the filters accept. Rejects slips such as the year 0026 for 26. */
export const FIRST_DAY = "2000-01-01";
export const LAST_DAY = "2999-12-31";

const DAY_KEY = /^\d{4}-\d{2}-\d{2}$/;

/** Returns the value only if it is a valid YYYY-MM-DD day within the accepted range. */
export function parseDayKey(value: string | null): string | null {
  if (!value || !DAY_KEY.test(value) || value < FIRST_DAY || value > LAST_DAY) return null;
  const [year, month, day] = value.split("-").map(Number);
  const date = new Date(year, month - 1, day);
  return date.getMonth() === month - 1 && date.getDate() === day ? value : null;
}

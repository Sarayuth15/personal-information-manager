import { act, renderHook } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useNow } from "./use-now";

beforeEach(() => vi.useFakeTimers({ now: new Date(2026, 0, 21, 23, 50) }));
afterEach(() => vi.useRealTimers());

describe("useNow", () => {
  it("is correct immediately after a time when nothing used it", () => {
    renderHook(() => useNow()).unmount();
    vi.setSystemTime(new Date(2026, 0, 22, 8, 0));
    const { result } = renderHook(() => useNow());
    expect(result.current).toEqual(new Date(2026, 0, 22, 8, 0));
  });

  it("moves on every minute", () => {
    const { result } = renderHook(() => useNow());
    const start = result.current!.getTime();
    act(() => vi.advanceTimersByTime(60_000));
    expect(result.current!.getTime() - start).toBe(60_000);
  });
});

import { act, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { MessageSearchInput } from "./message-search-input";

const url = vi.hoisted(() => ({ q: "", pathname: "/", setQuery: vi.fn() }));

vi.mock("next/navigation", () => ({ usePathname: () => url.pathname }));
vi.mock("../hooks/use-message-filters", () => ({
  useMessageFilters: () => ({ filters: { q: url.q, from: null, to: null, sort: "newest" }, setQuery: url.setQuery }),
}));

const box = () => screen.getByRole("searchbox");
const type = (value: string) => fireEvent.change(box(), { target: { value } });
const pause = () => act(() => vi.advanceTimersByTime(300));

beforeEach(() => {
  vi.useFakeTimers();
  Object.assign(url, { q: "", pathname: "/" });
  url.setQuery.mockReset();
});
afterEach(() => vi.useRealTimers());

describe("MessageSearchInput", () => {
  it("searches once typing pauses", () => {
    render(<MessageSearchInput variant="header" />);
    type("mi");
    type("milk");
    expect(url.setQuery).not.toHaveBeenCalled();
    pause();
    expect(url.setQuery).toHaveBeenCalledExactlyOnceWith("milk", undefined);
  });

  it("goes to the message list when searching from the settings", () => {
    url.pathname = "/settings/security";
    render(<MessageSearchInput variant="header" />);
    type("milk");
    pause();
    expect(url.setQuery).toHaveBeenCalledWith("milk", "/");
  });

  it("keeps what is typed while the previous search is still being applied", () => {
    const { rerender } = render(<MessageSearchInput variant="header" />);
    type("mil");
    pause();
    type("milk"); // Typed before the URL shows "mil".
    url.q = "mil";
    rerender(<MessageSearchInput variant="header" />);

    expect(box()).toHaveValue("milk");
    pause();
    expect(url.setQuery).toHaveBeenLastCalledWith("milk", undefined);
  });

  it("follows changes made elsewhere, even back to a query it sent before", () => {
    const { rerender } = render(<MessageSearchInput variant="header" />);
    const goTo = (q: string) => {
      url.q = q;
      rerender(<MessageSearchInput variant="header" />);
    };
    type("milk");
    pause();
    goTo("milk");
    goTo(""); // "Clear filters"
    expect(box()).toHaveValue("");
    goTo("milk"); // The other search box
    expect(box()).toHaveValue("milk");
  });

  it("shows the number of results", () => {
    const { rerender } = render(<MessageSearchInput variant="inline" resultCount={1} />);
    expect(screen.getByText("1 message")).toBeInTheDocument();
    rerender(<MessageSearchInput variant="inline" resultCount={0} />);
    expect(screen.getByText("0 messages")).toBeInTheDocument();
  });
});

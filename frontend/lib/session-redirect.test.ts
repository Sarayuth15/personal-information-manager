import { afterEach, describe, expect, it, vi } from "vitest";
import { leaveToLogin, redirectToLogin, safeNextPath } from "./session-redirect";

const ORIGIN = "http://localhost:3000";

describe("safeNextPath", () => {
  it("keeps paths on this website, including filters", () => {
    expect(safeNextPath("/messages/7?q=milk", ORIGIN)).toBe("/messages/7?q=milk");
    expect(safeNextPath("/settings", ORIGIN)).toBe("/settings");
  });

  it.each([null, "", "https://evil.example", "//evil.example", "/\\evil.example", "/\t/evil.example", "/.//evil.example", "javascript:alert(1)", "/login?next=/login"])(
    "falls back to the dashboard for %j",
    (next) => expect(safeNextPath(next, ORIGIN)).toBe("/"),
  );
});

describe("leaving the signed-in area", () => {
  afterEach(() => {
    vi.unstubAllGlobals();
    document.body.hidden = false;
  });

  function visit(pathname: string, search = "", leave = redirectToLogin) {
    const location = { pathname, search, replace: vi.fn(), reload: vi.fn() };
    const events = new EventTarget();
    vi.stubGlobal("window", { location, addEventListener: events.addEventListener.bind(events) });
    leave();
    return { ...location, events };
  }

  it("remembers the current page", () => {
    const { replace } = visit("/messages/7", "?q=a&sort=oldest");
    expect(replace).toHaveBeenCalledWith("/login?next=%2Fmessages%2F7%3Fq%3Da%26sort%3Doldest");
  });

  it("needs no next parameter for the dashboard", () => {
    expect(visit("/").replace).toHaveBeenCalledWith("/login");
  });

  it("does nothing on the sign-in page", () => {
    expect(visit("/login").replace).not.toHaveBeenCalled();
    expect(document.body.hidden).toBe(false);
  });

  it("does not remember the page after signing out", () => {
    expect(visit("/messages/7", "", leaveToLogin).replace).toHaveBeenCalledWith("/login");
  });

  it("hides the page, and reloads it if the browser restores it from memory", () => {
    const { events, reload } = visit("/messages/7", "", leaveToLogin);
    expect(document.body.hidden).toBe(true);

    events.dispatchEvent(Object.assign(new Event("pageshow"), { persisted: false }));
    expect(reload).not.toHaveBeenCalled();
    events.dispatchEvent(Object.assign(new Event("pageshow"), { persisted: true }));
    expect(reload).toHaveBeenCalledOnce();
  });
});

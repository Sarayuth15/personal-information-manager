import { describe, expect, it } from "vitest";
import { greetingForHour, initials } from "./greeting";

describe("greetingForHour", () => {
  it.each([
    [5, "Good morning"],
    [11, "Good morning"],
    [12, "Good afternoon"],
    [17, "Good afternoon"],
    [18, "Good evening"],
    [2, "Good evening"],
  ])("hour %i -> %s", (hour, expected) => {
    expect(greetingForHour(hour)).toBe(expected);
  });
});

describe("initials", () => {
  it("uses the first letters of two words, or two letters of one", () => {
    expect(initials("Maya Kim")).toBe("MK");
    expect(initials("maya")).toBe("MA");
    expect(initials("  ")).toBe("?");
  });
});

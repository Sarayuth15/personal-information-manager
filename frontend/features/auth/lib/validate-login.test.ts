import { describe, expect, it } from "vitest";
import { validateLogin } from "./validate-login";

describe("validateLogin", () => {
  it("accepts valid credentials", () => {
    expect(validateLogin({ username: "maya", password: "correct-horse" })).toEqual({});
  });

  it("requires both fields", () => {
    expect(validateLogin({ username: "   ", password: "" })).toEqual({
      username: "Enter your username.",
      password: "Enter your password.",
    });
  });

  it("enforces the backend's length limits", () => {
    const errors = validateLogin({ username: "u".repeat(51), password: "p".repeat(129) });
    expect(errors.username).toMatch(/at most 50/);
    expect(errors.password).toMatch(/at most 128/);
  });

  it("does not trim the password", () => {
    expect(validateLogin({ username: "maya", password: "  " })).toEqual({});
  });
});

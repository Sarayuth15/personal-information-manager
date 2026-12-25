import { defineConfig } from "vitest/config";
import react from "@vitejs/plugin-react";

// Run through `npm test` (scripts/vitest.mjs), which works around a Windows
// drive-letter casing issue.
export default defineConfig({
  plugins: [react()],
  resolve: {
    tsconfigPaths: true,
  },
  test: {
    environment: "jsdom",
    setupFiles: ["./vitest.setup.ts"],
    include: ["**/*.test.{ts,tsx}"],
    exclude: ["node_modules", ".next"],
  },
});

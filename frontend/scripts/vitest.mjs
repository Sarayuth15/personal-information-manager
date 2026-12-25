// Runs Vitest with a normalised working directory.
//
// On Windows, a lowercase drive letter in the working directory (e.g. "d:\...",
// as some editors open terminals) makes Vitest load modules under two paths
// and fail with "failed to find the current suite". Starting Vitest from the
// same directory with an uppercase drive letter avoids that. Elsewhere this
// is a plain pass-through.
import { spawnSync } from "node:child_process";
import path from "node:path";

const cwd = process.cwd().replace(/^[a-z]:/, (drive) => drive.toUpperCase());
const vitest = path.join(cwd, "node_modules", "vitest", "vitest.mjs");
const result = spawnSync(process.execPath, [vitest, ...process.argv.slice(2)], { cwd, stdio: "inherit" });
process.exit(result.status ?? 1);

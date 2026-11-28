import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const pairJs = readFileSync(join(root, "docs/pair/pair.js"), "utf8");
assert.match(pairJs, /api_key/);
assert.match(pairJs, /v:\s*1/);

const key = "cursor_" + "a".repeat(40);
const payload = JSON.stringify({ v: 1, api_key: key });
const parsed = JSON.parse(payload);
assert.equal(parsed.v, 1);
assert.equal(parsed.api_key, key);
assert.ok(parsed.api_key.length >= 16);
assert.match(pairJs, /MAX_KEY_LENGTH\s*=\s*512/);
assert.match(pairJs, /MIN_KEY_LENGTH\s*=\s*16/);
console.log("Cursor pairing payload contract ok");

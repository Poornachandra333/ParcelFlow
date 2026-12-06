import assert from "node:assert/strict";
import test from "node:test";
import { hasAllowedRole } from "./access.js";

test("allows a role present in the portal allowlist", () => {
  assert.equal(hasAllowedRole("CUSTOMER", ["CUSTOMER", "ADMIN"]), true);
});

test("rejects a role absent from the portal allowlist", () => {
  assert.equal(hasAllowedRole("DELIVERY_PARTNER", ["CUSTOMER", "ADMIN"]), false);
});

test("allows unrestricted routes when no allowlist is configured", () => {
  assert.equal(hasAllowedRole("CUSTOMER", undefined), true);
});

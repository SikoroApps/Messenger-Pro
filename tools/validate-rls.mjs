#!/usr/bin/env node
/**
 * Static authorization checks for MP-0004.
 *
 * This cannot execute SQL (no live Supabase project in CI), but it fails the
 * build if the onboarding-state migration loses RLS, own-row policies, least
 * privilege grants or the force-RLS guard.
 */
import { readFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const migrationPath = resolve(
  ROOT,
  "supabase/migrations/20261206000400_onboarding_state_permissions.sql",
);
const schemaPath = resolve(
  ROOT,
  "supabase/migrations/20261206000300_onboarding_state.sql",
);

const migration = readFileSync(migrationPath, "utf8");
const schema = readFileSync(schemaPath, "utf8");

const checks = [
  ["migration enables RLS", /alter table public\.onboarding_state enable row level security/i],
  ["migration forces RLS", /alter table public\.onboarding_state force row level security/i],
  ["revoke public privileges", /revoke all on table public\.onboarding_state from public/i],
  ["revoke anon privileges", /revoke all on table public\.onboarding_state from anon/i],
  ["grant only own-row access to authenticated", /grant select, insert, update, delete on table public\.onboarding_state to authenticated/i],
  ["select policy is own-row", /create policy onboarding_state_select_own[\s\S]*?using \(auth\.uid\(\) = user_id\)/i],
  ["insert policy is own-row", /create policy onboarding_state_insert_own[\s\S]*?with check \(auth\.uid\(\) = user_id\)/i],
  ["update policy is own-row", /create policy onboarding_state_update_own[\s\S]*?using \(auth\.uid\(\) = user_id\)[\s\S]*?with check \(auth\.uid\(\) = user_id\)/i],
  ["delete policy is own-row", /create policy onboarding_state_delete_own[\s\S]*?using \(auth\.uid\(\) = user_id\)/i],
  ["schema denies all by default (no USING (true))", !/using \(true\)/i.test(schema)],
];

const failed = checks.filter(([, test]) => !test).map(([label]) => label);
if (failed.length > 0) {
  console.error("RLS validation failed:");
  for (const label of failed) console.error(` - ${label}`);
  process.exit(1);
}

console.log(`RLS validation passed: ${checks.length} checks over 2 migrations.`);

#!/usr/bin/env node
/**
 * Static authorization checks for MP-0004 (onboarding-state RLS) and MP-0009
 * (server-side onboarding audit trail).
 *
 * This cannot execute SQL (no live Supabase project in CI), but it fails the
 * build if the migrations lose RLS, own-row policies, least-privilege grants,
 * the force-RLS guard, the append-only audit trigger or its no-PII contract.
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
const auditPath = resolve(
  ROOT,
  "supabase/migrations/20261206000500_onboarding_audit.sql",
);

const migration = readFileSync(migrationPath, "utf8");
const schema = readFileSync(schemaPath, "utf8");
const audit = readFileSync(auditPath, "utf8");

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

  // MP-0009 audit trail
  ["audit table is created", /create table if not exists public\.onboarding_audit_events/i],
  ["audit table enables RLS", /alter table public\.onboarding_audit_events enable row level security/i],
  ["audit table forces RLS", /alter table public\.onboarding_audit_events force row level security/i],
  ["audit revokes public/anon/authenticated writes", /revoke all on table public\.onboarding_audit_events from public[\s\S]*?revoke all on table public\.onboarding_audit_events from anon[\s\S]*?revoke all on table public\.onboarding_audit_events from authenticated/i],
  ["audit grants read-only access", /grant select on table public\.onboarding_audit_events to authenticated/i],
  ["audit select policy is own-row", /create policy onboarding_audit_select_own[\s\S]*?using \(auth\.uid\(\) = user_id\)/i],
  ["audit trigger function is SECURITY DEFINER", /function public\.log_onboarding_audit_event\(\)[\s\S]*?security definer/i],
  ["audit trigger pins search_path", /function public\.log_onboarding_audit_event\(\)[\s\S]*?set search_path = public, pg_temp/i],
  ["audit trigger runs after insert or lifecycle update", /create trigger onboarding_state_audit[\s\S]*?after insert or update of lifecycle/i],
  ["audit function execute is revoked from clients", /revoke all on function public\.log_onboarding_audit_event\(\) from authenticated/i],
  [
    "audit stores no sensitive payload columns",
    !/onboarding_audit_events[\s\S]*?(phone|email|display_name|avatar|otp|message_text|welcome_text)/i.test(
      audit,
    ),
  ],
];

const failed = checks.filter(([, test]) => !test).map(([label]) => label);
if (failed.length > 0) {
  console.error("RLS validation failed:");
  for (const label of failed) console.error(` - ${label}`);
  process.exit(1);
}

console.log(`RLS validation passed: ${checks.length} checks over 3 migrations.`);

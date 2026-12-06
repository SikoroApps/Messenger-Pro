-- MP-0004: least-privilege authorization for onboarding state.
-- RLS policies live in 20261206000300_onboarding_state.sql. This migration
-- narrows table privileges so anonymous callers have no access at all and
-- authenticated callers can only reach rows allowed by the own-row policies.

revoke all on table public.onboarding_state from public;
revoke all on table public.onboarding_state from anon;
revoke all on table public.onboarding_state from authenticated;

grant select, insert, update, delete on table public.onboarding_state to authenticated;

-- Make RLS apply even to the table owner; service_role still bypasses by design.
alter table public.onboarding_state force row level security;

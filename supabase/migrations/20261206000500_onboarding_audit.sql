-- MP-0009: Brand and welcome experience — security, privacy and abuse resistance.
-- Server-side audit trail for onboarding lifecycle changes.
--
-- Deliberately stores no sensitive payload: only the owning user id, the action,
-- and the from/to lifecycle values. Phone numbers, display names, avatar URLs,
-- OTP codes and welcome text are never copied into this table.
--
-- Not applied to a live project by this repository; the static checks in
-- tools/validate-rls.mjs fail the build if the guarantees below regress.

create table if not exists public.onboarding_audit_events (
  id bigint generated always as identity primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  action text not null check (action in ('state_created', 'lifecycle_changed')),
  from_lifecycle text check (
    from_lifecycle is null or from_lifecycle in ('active', 'completed', 'deleted')
  ),
  to_lifecycle text check (
    to_lifecycle is null or to_lifecycle in ('active', 'completed', 'deleted')
  ),
  created_at timestamptz not null default now()
);

create index if not exists onboarding_audit_user_created_idx
  on public.onboarding_audit_events (user_id, created_at desc);

alter table public.onboarding_audit_events enable row level security;
alter table public.onboarding_audit_events force row level security;

-- Audit rows are written only by the SECURITY DEFINER trigger below. Clients may
-- read their own rows but can never insert, rewrite or delete them.
revoke all on table public.onboarding_audit_events from public;
revoke all on table public.onboarding_audit_events from anon;
revoke all on table public.onboarding_audit_events from authenticated;
grant select on table public.onboarding_audit_events to authenticated;

drop policy if exists onboarding_audit_select_own on public.onboarding_audit_events;
create policy onboarding_audit_select_own
  on public.onboarding_audit_events for select to authenticated
  using (auth.uid() = user_id);

create or replace function public.log_onboarding_audit_event()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
begin
  if tg_op = 'INSERT' then
    insert into public.onboarding_audit_events (user_id, action, from_lifecycle, to_lifecycle)
    values (new.user_id, 'state_created', null, new.lifecycle);
  elsif new.lifecycle is distinct from old.lifecycle then
    insert into public.onboarding_audit_events (user_id, action, from_lifecycle, to_lifecycle)
    values (new.user_id, 'lifecycle_changed', old.lifecycle, new.lifecycle);
  end if;
  return new;
end;
$$;

revoke all on function public.log_onboarding_audit_event() from public;
revoke all on function public.log_onboarding_audit_event() from anon;
revoke all on function public.log_onboarding_audit_event() from authenticated;

drop trigger if exists onboarding_state_audit on public.onboarding_state;
create trigger onboarding_state_audit
  after insert or update of lifecycle on public.onboarding_state
  for each row execute function public.log_onboarding_audit_event();

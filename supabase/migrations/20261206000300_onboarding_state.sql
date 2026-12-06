-- MP-0002: Brand and welcome experience — data model and persistence.
-- Idempotent; no user data is rewritten.

create table if not exists public.onboarding_state (
  user_id uuid primary key references auth.users(id) on delete cascade,
  welcome_seen boolean not null default false,
  welcome_seen_at timestamptz,
  entry_point text check (entry_point is null or char_length(entry_point) <= 120),
  navigation_route text check (navigation_route is null or char_length(navigation_route) <= 240),
  lifecycle text not null default 'active' check (lifecycle in ('active', 'completed', 'deleted')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists onboarding_state_welcome_seen_idx
  on public.onboarding_state (welcome_seen);
create index if not exists onboarding_state_lifecycle_idx
  on public.onboarding_state (lifecycle);
create index if not exists onboarding_state_updated_at_idx
  on public.onboarding_state (updated_at desc);

alter table public.onboarding_state enable row level security;

drop trigger if exists onboarding_state_updated_at on public.onboarding_state;
create trigger onboarding_state_updated_at
  before update on public.onboarding_state
  for each row execute function public.set_updated_at();

drop policy if exists onboarding_state_select_own on public.onboarding_state;
create policy onboarding_state_select_own
  on public.onboarding_state for select to authenticated
  using (auth.uid() = user_id);

drop policy if exists onboarding_state_insert_own on public.onboarding_state;
create policy onboarding_state_insert_own
  on public.onboarding_state for insert to authenticated
  with check (auth.uid() = user_id);

drop policy if exists onboarding_state_update_own on public.onboarding_state;
create policy onboarding_state_update_own
  on public.onboarding_state for update to authenticated
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

drop policy if exists onboarding_state_delete_own on public.onboarding_state;
create policy onboarding_state_delete_own
  on public.onboarding_state for delete to authenticated
  using (auth.uid() = user_id);

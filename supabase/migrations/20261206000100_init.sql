-- Messenger Pro — initial schema, RLS, realtime and storage policies.
-- Run with: supabase db push   (or paste into the Supabase SQL editor)
--
-- Design rules:
--   * The Android app only uses the public anon key.
--   * Every user-owned table is protected by Row Level Security.
--   * Privileged multi-row work (direct-thread creation, discovery) is done in
--     SECURITY DEFINER functions that check auth.uid().
--   * No demo users, demo messages or fake OTP codes are created here.

create extension if not exists pgcrypto;

-- ---------------------------------------------------------------------------
-- Enums
-- ---------------------------------------------------------------------------
do $$ begin
  create type public.conversation_type as enum ('direct', 'group', 'community', 'channel');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.member_role as enum ('owner', 'admin', 'moderator', 'member');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.message_kind as enum ('text', 'image', 'video', 'audio', 'document', 'location', 'contact', 'system');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.presence_status as enum ('online', 'offline', 'available', 'busy', 'in_call');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.call_kind as enum ('voice', 'video');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.call_status as enum ('ringing', 'accepted', 'connected', 'declined', 'missed', 'ended', 'failed');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.build_status as enum ('queued', 'running', 'succeeded', 'failed', 'cancelled');
exception when duplicate_object then null; end $$;

-- ---------------------------------------------------------------------------
-- Core tables
-- ---------------------------------------------------------------------------
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  phone text unique,
  display_name text not null default 'Messenger user'
    check (char_length(display_name) between 1 and 60),
  avatar_url text,
  about text check (about is null or char_length(about) <= 280),
  onboarding_complete boolean not null default false,
  presence_status public.presence_status not null default 'offline',
  last_seen_at timestamptz,
  hide_read_receipts boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.privacy_settings (
  user_id uuid primary key references public.profiles(id) on delete cascade,
  share_presence_history boolean not null default false,
  presence_visibility text not null default 'contacts'
    check (presence_visibility in ('everyone', 'contacts', 'nobody')),
  read_receipts boolean not null default true,
  discovery_by_phone boolean not null default true,
  updated_at timestamptz not null default now()
);

create table if not exists public.contacts (
  owner_id uuid not null references public.profiles(id) on delete cascade,
  contact_id uuid not null references public.profiles(id) on delete cascade,
  status text not null default 'accepted' check (status in ('pending', 'accepted', 'blocked')),
  is_favorite boolean not null default false,
  is_hidden boolean not null default false,
  notify_presence boolean not null default false,
  presence_notifications_muted boolean not null default false,
  created_at timestamptz not null default now(),
  primary key (owner_id, contact_id),
  check (owner_id <> contact_id)
);

create table if not exists public.blocks (
  blocker_id uuid not null references public.profiles(id) on delete cascade,
  blocked_id uuid not null references public.profiles(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (blocker_id, blocked_id),
  check (blocker_id <> blocked_id)
);

create table if not exists public.conversations (
  id uuid primary key default gen_random_uuid(),
  type public.conversation_type not null default 'direct',
  title text not null default 'Conversation' check (char_length(title) between 1 and 120),
  avatar_url text,
  description text check (description is null or char_length(description) <= 500),
  created_by uuid not null references public.profiles(id),
  join_code text unique,
  is_public boolean not null default false,
  direct_key text unique,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.conversation_members (
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  role public.member_role not null default 'member',
  joined_at timestamptz not null default now(),
  is_muted boolean not null default false,
  is_archived boolean not null default false,
  is_pinned boolean not null default false,
  hidden boolean not null default false,
  last_read_at timestamptz,
  primary key (conversation_id, user_id)
);

create table if not exists public.messages (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  sender_id uuid not null references public.profiles(id) on delete cascade,
  kind public.message_kind not null default 'text',
  body text check (body is null or char_length(body) <= 10000),
  media_url text,
  media_meta jsonb not null default '{}'::jsonb,
  reply_to_id uuid references public.messages(id) on delete set null,
  client_id text,
  edited_at timestamptz,
  deleted_at timestamptz,
  created_at timestamptz not null default now(),
  check (body is not null or media_url is not null or kind = 'system')
);

create unique index if not exists messages_client_id_unique
  on public.messages (conversation_id, client_id)
  where client_id is not null;
create index if not exists messages_conversation_created_idx
  on public.messages (conversation_id, created_at desc);
create index if not exists messages_sender_idx
  on public.messages (sender_id, created_at desc);

alter table public.messages replica identity full;

create index if not exists conversation_members_user_idx
  on public.conversation_members (user_id, conversation_id);
create index if not exists contacts_owner_idx
  on public.contacts (owner_id, is_hidden, status);

create table if not exists public.message_receipts (
  message_id uuid not null references public.messages(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  delivered_at timestamptz,
  read_at timestamptz,
  primary key (message_id, user_id)
);

create table if not exists public.reactions (
  message_id uuid not null references public.messages(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  emoji text not null check (char_length(emoji) between 1 and 16),
  created_at timestamptz not null default now(),
  primary key (message_id, user_id, emoji)
);

create table if not exists public.starred_messages (
  message_id uuid not null references public.messages(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (message_id, user_id)
);

create table if not exists public.presence_history (
  id bigserial primary key,
  user_id uuid not null references public.profiles(id) on delete cascade,
  status public.presence_status not null,
  session_id text,
  changed_at timestamptz not null default now()
);
create index if not exists presence_history_user_changed_idx
  on public.presence_history (user_id, changed_at desc);

create table if not exists public.call_sessions (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  initiator_id uuid not null references public.profiles(id) on delete cascade,
  kind public.call_kind not null,
  status public.call_status not null default 'ringing',
  started_at timestamptz not null default now(),
  connected_at timestamptz,
  ended_at timestamptz,
  metadata jsonb not null default '{}'::jsonb
);
create index if not exists call_sessions_conversation_idx
  on public.call_sessions (conversation_id, started_at desc);

create table if not exists public.ai_conversations (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  title text not null default 'New conversation' check (char_length(title) between 1 and 160),
  model_slot integer,
  pinned boolean not null default false,
  archived boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.ai_messages (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.ai_conversations(id) on delete cascade,
  role text not null check (role in ('system', 'user', 'assistant', 'tool')),
  content text not null,
  model text,
  tokens_in integer,
  tokens_out integer,
  created_at timestamptz not null default now()
);
create index if not exists ai_messages_conversation_idx
  on public.ai_messages (conversation_id, created_at);

create table if not exists public.ai_memory (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  content text not null check (char_length(content) between 1 and 2000),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.ai_models (
  slot integer primary key check (slot between 1 and 20),
  tier text not null check (tier in ('primary', 'fallback')),
  provider text,
  model_id text,
  display_name text not null,
  enabled boolean not null default false,
  verified boolean not null default false,
  supports_vision boolean not null default false,
  context_window integer,
  priority integer not null default 0,
  cooldown_until timestamptz,
  last_health_at timestamptz,
  last_error text,
  updated_at timestamptz not null default now()
);

create table if not exists public.ai_requests (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  conversation_id uuid references public.ai_conversations(id) on delete set null,
  model_slot integer,
  task text,
  status text not null default 'pending' check (status in ('pending', 'streaming', 'succeeded', 'failed', 'cancelled')),
  error text,
  latency_ms integer,
  created_at timestamptz not null default now()
);

create table if not exists public.app_projects (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  name text not null check (char_length(name) between 1 and 120),
  brief text not null,
  plan jsonb not null default '{}'::jsonb,
  status text not null default 'draft' check (status in ('draft', 'planning', 'generating', 'building', 'ready', 'failed')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.app_builds (
  id uuid primary key default gen_random_uuid(),
  project_id uuid not null references public.app_projects(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  github_run_id text,
  status public.build_status not null default 'queued',
  version text,
  logs_url text,
  artifact_url text,
  failure_reason text,
  created_at timestamptz not null default now(),
  started_at timestamptz,
  finished_at timestamptz
);

create table if not exists public.reports (
  id uuid primary key default gen_random_uuid(),
  reporter_id uuid not null references public.profiles(id) on delete cascade,
  target_type text not null check (target_type in ('message', 'profile', 'conversation', 'community')),
  target_id uuid not null,
  reason text not null check (char_length(reason) between 3 and 120),
  details text check (details is null or char_length(details) <= 2000),
  status text not null default 'open' check (status in ('open', 'reviewing', 'resolved', 'dismissed')),
  created_at timestamptz not null default now()
);

create table if not exists public.audit_logs (
  id bigserial primary key,
  actor_id uuid references public.profiles(id) on delete set null,
  action text not null,
  target_type text,
  target_id text,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

create table if not exists public.devices (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  name text not null,
  platform text not null default 'android',
  last_seen_at timestamptz not null default now(),
  revoked_at timestamptz,
  created_at timestamptz not null default now()
);

-- Seed exactly 20 model slots. They stay disabled and unverified until an
-- operator verifies the provider/model against the real provider API.
insert into public.ai_models (slot, tier, display_name, enabled, verified)
select
  slot,
  case when slot <= 10 then 'primary' else 'fallback' end,
  case when slot <= 10 then 'Primary slot ' || slot else 'Fallback slot ' || slot end,
  false,
  false
from generate_series(1, 20) as slot
on conflict (slot) do nothing;

-- ---------------------------------------------------------------------------
-- Helper functions
-- ---------------------------------------------------------------------------
create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

create or replace function public.is_conversation_member(
  target_conversation uuid,
  check_user uuid default auth.uid()
)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1
    from public.conversation_members
    where conversation_id = target_conversation
      and user_id = check_user
  );
$$;

create or replace function public.can_manage_conversation(
  target_conversation uuid,
  check_user uuid default auth.uid()
)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1
    from public.conversation_members
    where conversation_id = target_conversation
      and user_id = check_user
      and role in ('owner', 'admin', 'moderator')
  );
$$;

create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.profiles (id, phone, display_name)
  values (
    new.id,
    new.phone,
    coalesce(nullif(new.raw_user_meta_data ->> 'display_name', ''), 'Messenger user')
  )
  on conflict (id) do update set phone = excluded.phone;

  insert into public.privacy_settings (user_id)
  values (new.id)
  on conflict (user_id) do nothing;

  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

create or replace function public.touch_conversation_on_message()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  update public.conversations
  set updated_at = new.created_at
  where id = new.conversation_id;
  return new;
end;
$$;

drop trigger if exists on_message_created on public.messages;
create trigger on_message_created
  after insert on public.messages
  for each row execute function public.touch_conversation_on_message();

drop trigger if exists profiles_updated_at on public.profiles;
create trigger profiles_updated_at before update on public.profiles
  for each row execute function public.set_updated_at();

drop trigger if exists conversations_updated_at on public.conversations;
create trigger conversations_updated_at before update on public.conversations
  for each row execute function public.set_updated_at();

drop trigger if exists privacy_updated_at on public.privacy_settings;
create trigger privacy_updated_at before update on public.privacy_settings
  for each row execute function public.set_updated_at();

drop trigger if exists ai_conversations_updated_at on public.ai_conversations;
create trigger ai_conversations_updated_at before update on public.ai_conversations
  for each row execute function public.set_updated_at();

drop trigger if exists app_projects_updated_at on public.app_projects;
create trigger app_projects_updated_at before update on public.app_projects
  for each row execute function public.set_updated_at();

-- ---------------------------------------------------------------------------
-- Application RPCs
-- ---------------------------------------------------------------------------
create or replace function public.find_profile_by_phone(lookup_phone text)
returns setof public.profiles
language sql
stable
security definer
set search_path = public
as $$
  select p.*
  from public.profiles p
  where auth.uid() is not null
    and lookup_phone ~ '^\+[1-9][0-9]{7,14}$'
    and p.phone = lookup_phone
    and p.id <> auth.uid()
    and p.onboarding_complete = true
    and exists (
      select 1
      from public.privacy_settings ps
      where ps.user_id = p.id
        and ps.discovery_by_phone = true
    )
    and not exists (
      select 1
      from public.blocks b
      where (b.blocker_id = auth.uid() and b.blocked_id = p.id)
         or (b.blocker_id = p.id and b.blocked_id = auth.uid())
    )
  limit 1;
$$;

create or replace function public.get_or_create_direct_conversation(other_user uuid)
returns uuid
language plpgsql
security definer
set search_path = public
as $$
declare
  me uuid := auth.uid();
  thread_key text;
  thread_id uuid;
begin
  if me is null then
    raise exception 'not authenticated';
  end if;
  if other_user is null or other_user = me then
    raise exception 'invalid conversation target';
  end if;
  if not exists (select 1 from public.profiles where id = other_user) then
    raise exception 'user not found';
  end if;
  if exists (
    select 1 from public.blocks
    where (blocker_id = me and blocked_id = other_user)
       or (blocker_id = other_user and blocked_id = me)
  ) then
    raise exception 'contact unavailable';
  end if;

  thread_key := least(me::text, other_user::text) || ':' || greatest(me::text, other_user::text);

  select id into thread_id from public.conversations where direct_key = thread_key;
  if thread_id is not null then
    return thread_id;
  end if;

  begin
    insert into public.conversations (type, title, created_by, direct_key)
    values ('direct', 'Direct chat', me, thread_key)
    returning id into thread_id;
  exception when unique_violation then
    select id into thread_id from public.conversations where direct_key = thread_key;
    return thread_id;
  end;

  insert into public.conversation_members (conversation_id, user_id, role)
  values (thread_id, me, 'owner'), (thread_id, other_user, 'member');

  return thread_id;
end;
$$;

create or replace function public.create_group(group_title text, member_ids uuid[])
returns uuid
language plpgsql
security definer
set search_path = public
as $$
declare
  me uuid := auth.uid();
  new_id uuid;
  member uuid;
begin
  if me is null then
    raise exception 'not authenticated';
  end if;
  if group_title is null or char_length(trim(group_title)) not between 2 and 120 then
    raise exception 'group title must be 2-120 characters';
  end if;

  insert into public.conversations (type, title, created_by)
  values ('group', trim(group_title), me)
  returning id into new_id;

  insert into public.conversation_members (conversation_id, user_id, role)
  values (new_id, me, 'owner');

  foreach member in array coalesce(member_ids, array[]::uuid[]) loop
    if member <> me
       and not exists (
         select 1 from public.blocks
         where (blocker_id = me and blocked_id = member)
            or (blocker_id = member and blocked_id = me)
       )
    then
      insert into public.conversation_members (conversation_id, user_id, role)
      values (new_id, member, 'member')
      on conflict do nothing;
    end if;
  end loop;

  return new_id;
end;
$$;

create or replace function public.join_conversation_by_code(code text)
returns uuid
language plpgsql
security definer
set search_path = public
as $$
declare
  me uuid := auth.uid();
  target uuid;
begin
  if me is null then
    raise exception 'not authenticated';
  end if;
  select id into target
  from public.conversations
  where join_code = code and is_public = true
  limit 1;
  if target is null then
    raise exception 'invite not found';
  end if;
  insert into public.conversation_members (conversation_id, user_id, role)
  values (target, me, 'member')
  on conflict do nothing;
  return target;
end;
$$;

create or replace function public.mark_conversation_read(target_conversation uuid)
returns void
language sql
security definer
set search_path = public
as $$
  update public.conversation_members
  set last_read_at = now()
  where conversation_id = target_conversation
    and user_id = auth.uid();
$$;

create or replace function public.set_presence(new_status text)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
  me uuid := auth.uid();
  parsed public.presence_status;
begin
  if me is null then
    raise exception 'not authenticated';
  end if;
  parsed := new_status::public.presence_status;

  update public.profiles
  set presence_status = parsed,
      last_seen_at = now()
  where id = me;

  if exists (
    select 1 from public.privacy_settings
    where user_id = me and share_presence_history = true
  ) then
    insert into public.presence_history (user_id, status)
    values (me, parsed);
  end if;
end;
$$;

create or replace function public.list_my_conversations()
returns table (
  conversation_id uuid,
  type text,
  title text,
  avatar_url text,
  last_message text,
  last_message_at timestamptz,
  unread_count integer,
  other_user_id uuid,
  other_user_name text
)
language sql
stable
security definer
set search_path = public
as $$
  with mine as (
    select cm.conversation_id, cm.last_read_at
    from public.conversation_members cm
    where cm.user_id = auth.uid()
      and cm.is_archived = false
  )
  select
    c.id,
    c.type::text,
    case
      when c.type = 'direct' then coalesce(other_profile.display_name, c.title)
      else c.title
    end,
    coalesce(c.avatar_url, other_profile.avatar_url),
    last_message.body,
    last_message.created_at,
    (
      select count(*)::integer
      from public.messages m
      where m.conversation_id = c.id
        and m.deleted_at is null
        and m.sender_id <> auth.uid()
        and m.created_at > coalesce(mine.last_read_at, 'epoch'::timestamptz)
    ),
    other_profile.id,
    other_profile.display_name
  from mine
  join public.conversations c on c.id = mine.conversation_id
  left join lateral (
    select p.id, p.display_name, p.avatar_url
    from public.conversation_members cm2
    join public.profiles p on p.id = cm2.user_id
    where cm2.conversation_id = c.id
      and cm2.user_id <> auth.uid()
      and c.type = 'direct'
    limit 1
  ) other_profile on true
  left join lateral (
    select
      coalesce(m.body, case when m.media_url is not null then '[attachment]' else '' end) as body,
      m.created_at
    from public.messages m
    where m.conversation_id = c.id
      and m.deleted_at is null
    order by m.created_at desc
    limit 1
  ) last_message on true
  order by coalesce(last_message.created_at, c.updated_at) desc;
$$;

-- ---------------------------------------------------------------------------
-- View used by the client for ordered message reads
-- ---------------------------------------------------------------------------
create or replace view public.message_feed
with (security_invoker = true)
as
select
  m.id,
  m.conversation_id,
  m.sender_id,
  p.display_name as sender_name,
  p.avatar_url as sender_avatar_url,
  m.kind::text as kind,
  case when m.deleted_at is null then m.body else null end as body,
  case when m.deleted_at is null then m.media_url else null end as media_url,
  m.created_at,
  m.edited_at,
  m.deleted_at,
  m.reply_to_id,
  m.client_id
from public.messages m
join public.profiles p on p.id = m.sender_id;

-- ---------------------------------------------------------------------------
-- Row Level Security
-- ---------------------------------------------------------------------------
alter table public.profiles enable row level security;
alter table public.privacy_settings enable row level security;
alter table public.contacts enable row level security;
alter table public.blocks enable row level security;
alter table public.conversations enable row level security;
alter table public.conversation_members enable row level security;
alter table public.messages enable row level security;
alter table public.message_receipts enable row level security;
alter table public.reactions enable row level security;
alter table public.starred_messages enable row level security;
alter table public.presence_history enable row level security;
alter table public.call_sessions enable row level security;
alter table public.ai_conversations enable row level security;
alter table public.ai_messages enable row level security;
alter table public.ai_memory enable row level security;
alter table public.ai_models enable row level security;
alter table public.ai_requests enable row level security;
alter table public.app_projects enable row level security;
alter table public.app_builds enable row level security;
alter table public.reports enable row level security;
alter table public.audit_logs enable row level security;
alter table public.devices enable row level security;

-- Profiles
drop policy if exists profiles_select on public.profiles;
create policy profiles_select on public.profiles
  for select to authenticated
  using (
    id = auth.uid()
    or exists (
      select 1
      from public.conversation_members me
      join public.conversation_members them
        on them.conversation_id = me.conversation_id
      where me.user_id = auth.uid()
        and them.user_id = profiles.id
    )
  );

drop policy if exists profiles_insert_own on public.profiles;
create policy profiles_insert_own on public.profiles
  for insert to authenticated
  with check (id = auth.uid());

drop policy if exists profiles_update_own on public.profiles;
create policy profiles_update_own on public.profiles
  for update to authenticated
  using (id = auth.uid())
  with check (id = auth.uid());

-- Privacy settings
drop policy if exists privacy_select_own on public.privacy_settings;
create policy privacy_select_own on public.privacy_settings
  for select to authenticated using (user_id = auth.uid());

drop policy if exists privacy_update_own on public.privacy_settings;
create policy privacy_update_own on public.privacy_settings
  for update to authenticated
  using (user_id = auth.uid())
  with check (user_id = auth.uid());

drop policy if exists privacy_insert_own on public.privacy_settings;
create policy privacy_insert_own on public.privacy_settings
  for insert to authenticated with check (user_id = auth.uid());

-- Contacts
drop policy if exists contacts_own on public.contacts;
create policy contacts_own on public.contacts
  for all to authenticated
  using (owner_id = auth.uid())
  with check (owner_id = auth.uid());

-- Blocks
drop policy if exists blocks_own on public.blocks;
create policy blocks_own on public.blocks
  for all to authenticated
  using (blocker_id = auth.uid())
  with check (blocker_id = auth.uid());

-- Conversations
drop policy if exists conversations_select_member on public.conversations;
create policy conversations_select_member on public.conversations
  for select to authenticated
  using (public.is_conversation_member(id));

drop policy if exists conversations_insert_self on public.conversations;
create policy conversations_insert_self on public.conversations
  for insert to authenticated
  with check (created_by = auth.uid());

drop policy if exists conversations_update_admin on public.conversations;
create policy conversations_update_admin on public.conversations
  for update to authenticated
  using (public.can_manage_conversation(id))
  with check (public.can_manage_conversation(id));

drop policy if exists conversations_delete_owner on public.conversations;
create policy conversations_delete_owner on public.conversations
  for delete to authenticated
  using (created_by = auth.uid());

-- Conversation members
drop policy if exists members_select_same_thread on public.conversation_members;
create policy members_select_same_thread on public.conversation_members
  for select to authenticated
  using (public.is_conversation_member(conversation_id));

drop policy if exists members_insert_admin on public.conversation_members;
create policy members_insert_admin on public.conversation_members
  for insert to authenticated
  with check (public.can_manage_conversation(conversation_id));

drop policy if exists members_update_self_or_admin on public.conversation_members;
create policy members_update_self_or_admin on public.conversation_members
  for update to authenticated
  using (user_id = auth.uid() or public.can_manage_conversation(conversation_id))
  with check (user_id = auth.uid() or public.can_manage_conversation(conversation_id));

drop policy if exists members_delete_self_or_admin on public.conversation_members;
create policy members_delete_self_or_admin on public.conversation_members
  for delete to authenticated
  using (user_id = auth.uid() or public.can_manage_conversation(conversation_id));

-- Messages
drop policy if exists messages_select_member on public.messages;
create policy messages_select_member on public.messages
  for select to authenticated
  using (public.is_conversation_member(conversation_id));

drop policy if exists messages_insert_member on public.messages;
create policy messages_insert_member on public.messages
  for insert to authenticated
  with check (
    sender_id = auth.uid()
    and public.is_conversation_member(conversation_id)
  );

drop policy if exists messages_update_sender on public.messages;
create policy messages_update_sender on public.messages
  for update to authenticated
  using (
    sender_id = auth.uid()
    and created_at > now() - interval '15 minutes'
  )
  with check (sender_id = auth.uid());

-- Receipts
drop policy if exists receipts_select_member on public.message_receipts;
create policy receipts_select_member on public.message_receipts
  for select to authenticated
  using (
    exists (
      select 1 from public.messages m
      where m.id = message_id
        and public.is_conversation_member(m.conversation_id)
    )
  );

drop policy if exists receipts_upsert_self on public.message_receipts;
create policy receipts_upsert_self on public.message_receipts
  for all to authenticated
  using (user_id = auth.uid())
  with check (user_id = auth.uid());

-- Reactions
drop policy if exists reactions_select_member on public.reactions;
create policy reactions_select_member on public.reactions
  for select to authenticated
  using (
    exists (
      select 1 from public.messages m
      where m.id = message_id
        and public.is_conversation_member(m.conversation_id)
    )
  );

drop policy if exists reactions_own on public.reactions;
create policy reactions_own on public.reactions
  for all to authenticated
  using (user_id = auth.uid())
  with check (user_id = auth.uid());

-- Starred messages
drop policy if exists starred_own on public.starred_messages;
create policy starred_own on public.starred_messages
  for all to authenticated
  using (user_id = auth.uid())
  with check (user_id = auth.uid());

-- Presence history: own rows, or an accepted contact who opted in.
drop policy if exists presence_history_select on public.presence_history;
create policy presence_history_select on public.presence_history
  for select to authenticated
  using (
    user_id = auth.uid()
    or exists (
      select 1
      from public.contacts c
      join public.privacy_settings ps on ps.user_id = presence_history.user_id
      where c.owner_id = auth.uid()
        and c.contact_id = presence_history.user_id
        and c.status = 'accepted'
        and ps.share_presence_history = true
    )
  );

drop policy if exists presence_history_insert_own on public.presence_history;
create policy presence_history_insert_own on public.presence_history
  for insert to authenticated with check (user_id = auth.uid());

-- Calls
drop policy if exists calls_select_member on public.call_sessions;
create policy calls_select_member on public.call_sessions
  for select to authenticated
  using (public.is_conversation_member(conversation_id));

drop policy if exists calls_insert_member on public.call_sessions;
create policy calls_insert_member on public.call_sessions
  for insert to authenticated
  with check (
    initiator_id = auth.uid()
    and public.is_conversation_member(conversation_id)
  );

drop policy if exists calls_update_member on public.call_sessions;
create policy calls_update_member on public.call_sessions
  for update to authenticated
  using (public.is_conversation_member(conversation_id))
  with check (public.is_conversation_member(conversation_id));

-- AI tables
drop policy if exists ai_conversations_own on public.ai_conversations;
create policy ai_conversations_own on public.ai_conversations
  for all to authenticated
  using (user_id = auth.uid())
  with check (user_id = auth.uid());

drop policy if exists ai_messages_own on public.ai_messages;
create policy ai_messages_own on public.ai_messages
  for all to authenticated
  using (
    exists (
      select 1 from public.ai_conversations c
      where c.id = conversation_id and c.user_id = auth.uid()
    )
  )
  with check (
    exists (
      select 1 from public.ai_conversations c
      where c.id = conversation_id and c.user_id = auth.uid()
    )
  );

drop policy if exists ai_memory_own on public.ai_memory;
create policy ai_memory_own on public.ai_memory
  for all to authenticated
  using (user_id = auth.uid())
  with check (user_id = auth.uid());

drop policy if exists ai_models_read on public.ai_models;
create policy ai_models_read on public.ai_models
  for select to authenticated using (true);

drop policy if exists ai_requests_own on public.ai_requests;
create policy ai_requests_own on public.ai_requests
  for all to authenticated
  using (user_id = auth.uid())
  with check (user_id = auth.uid());

-- AI Studio
drop policy if exists app_projects_own on public.app_projects;
create policy app_projects_own on public.app_projects
  for all to authenticated
  using (user_id = auth.uid())
  with check (user_id = auth.uid());

drop policy if exists app_builds_own on public.app_builds;
create policy app_builds_own on public.app_builds
  for all to authenticated
  using (user_id = auth.uid())
  with check (user_id = auth.uid());

-- Reports: a user can file and read their own reports. Moderators use a
-- separate service-role console; no broad client read policy exists.
drop policy if exists reports_own on public.reports;
create policy reports_own on public.reports
  for select to authenticated using (reporter_id = auth.uid());

drop policy if exists reports_insert_own on public.reports;
create policy reports_insert_own on public.reports
  for insert to authenticated with check (reporter_id = auth.uid());

-- Devices
drop policy if exists devices_own on public.devices;
create policy devices_own on public.devices
  for all to authenticated
  using (user_id = auth.uid())
  with check (user_id = auth.uid());

-- audit_logs intentionally has no client policy; only service-role/Edge
-- Functions may write or read it.

-- ---------------------------------------------------------------------------
-- Grants
-- ---------------------------------------------------------------------------
grant usage on schema public to authenticated;
grant select on public.message_feed to authenticated;
grant select on public.ai_models to authenticated;

revoke all on function public.find_profile_by_phone(text) from public;
revoke all on function public.get_or_create_direct_conversation(uuid) from public;
revoke all on function public.create_group(text, uuid[]) from public;
revoke all on function public.join_conversation_by_code(text) from public;
revoke all on function public.mark_conversation_read(uuid) from public;
revoke all on function public.set_presence(text) from public;
revoke all on function public.list_my_conversations() from public;

grant execute on function public.find_profile_by_phone(text) to authenticated;
grant execute on function public.get_or_create_direct_conversation(uuid) to authenticated;
grant execute on function public.create_group(text, uuid[]) to authenticated;
grant execute on function public.join_conversation_by_code(text) to authenticated;
grant execute on function public.mark_conversation_read(uuid) to authenticated;
grant execute on function public.set_presence(text) to authenticated;
grant execute on function public.list_my_conversations() to authenticated;
grant execute on function public.is_conversation_member(uuid, uuid) to authenticated;
grant execute on function public.can_manage_conversation(uuid, uuid) to authenticated;

-- ---------------------------------------------------------------------------
-- Realtime publication
-- ---------------------------------------------------------------------------
do $$
declare
  table_name text;
begin
  foreach table_name in array array[
    'messages',
    'conversations',
    'conversation_members',
    'profiles',
    'presence_history',
    'call_sessions',
    'ai_messages'
  ] loop
    if not exists (
      select 1 from pg_publication_tables
      where pubname = 'supabase_realtime'
        and schemaname = 'public'
        and tablename = table_name
    ) then
      execute format('alter publication supabase_realtime add table public.%I', table_name);
    end if;
  end loop;
end $$;

-- ---------------------------------------------------------------------------
-- Storage buckets and policies
-- ---------------------------------------------------------------------------
insert into storage.buckets (id, name, public, file_size_limit)
values
  ('avatars', 'avatars', true, 5242880),
  ('chat-media', 'chat-media', false, 52428800),
  ('vault', 'vault', false, 52428800),
  ('ai-images', 'ai-images', false, 20971520)
on conflict (id) do nothing;

-- Avatars: public read, owner-only write under <user-id>/...
drop policy if exists avatars_public_read on storage.objects;
create policy avatars_public_read on storage.objects
  for select using (bucket_id = 'avatars');

drop policy if exists avatars_owner_write on storage.objects;
create policy avatars_owner_write on storage.objects
  for insert to authenticated
  with check (
    bucket_id = 'avatars'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

drop policy if exists avatars_owner_update on storage.objects;
create policy avatars_owner_update on storage.objects
  for update to authenticated
  using (
    bucket_id = 'avatars'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

drop policy if exists avatars_owner_delete on storage.objects;
create policy avatars_owner_delete on storage.objects
  for delete to authenticated
  using (
    bucket_id = 'avatars'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

-- Chat media: path is <conversation-id>/<user-id>/<file>.
drop policy if exists chat_media_member_read on storage.objects;
create policy chat_media_member_read on storage.objects
  for select to authenticated
  using (
    bucket_id = 'chat-media'
    and public.is_conversation_member(((storage.foldername(name))[1])::uuid)
  );

drop policy if exists chat_media_owner_write on storage.objects;
create policy chat_media_owner_write on storage.objects
  for insert to authenticated
  with check (
    bucket_id = 'chat-media'
    and (storage.foldername(name))[2] = auth.uid()::text
    and public.is_conversation_member(((storage.foldername(name))[1])::uuid)
  );

drop policy if exists chat_media_owner_delete on storage.objects;
create policy chat_media_owner_delete on storage.objects
  for delete to authenticated
  using (
    bucket_id = 'chat-media'
    and (storage.foldername(name))[2] = auth.uid()::text
  );

-- Private vault: path is <user-id>/<item-id>/<file>.
drop policy if exists vault_owner_all on storage.objects;
create policy vault_owner_all on storage.objects
  for all to authenticated
  using (
    bucket_id = 'vault'
    and (storage.foldername(name))[1] = auth.uid()::text
  )
  with check (
    bucket_id = 'vault'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

-- Generated AI images: path is <user-id>/<image-id>.<ext>.
drop policy if exists ai_images_owner_all on storage.objects;
create policy ai_images_owner_all on storage.objects
  for all to authenticated
  using (
    bucket_id = 'ai-images'
    and (storage.foldername(name))[1] = auth.uid()::text
  )
  with check (
    bucket_id = 'ai-images'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

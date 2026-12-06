# Architecture

## 1. Overview

Messenger Pro is a native Android client backed by Supabase. There is no WebView and no second "web app" codebase.

```text
┌──────────────────────────── Android app (Kotlin/Compose) ────────────────────────────┐
│ MainActivity                                                                          │
│  └─ MessengerProApp                                                                   │
│      ├─ RootViewModel ── Auth session + profile gate                                 │
│      ├─ AuthViewModel ── country, phone, OTP state                                   │
│      ├─ HomeScreen ───── chats / planned-phase pages / settings                      │
│      ├─ ChatsViewModel ─ conversation list + exact-number thread creation            │
│      └─ ChatViewModel ── message timeline, send, realtime inserts                    │
│                                                                                       │
│ data/  SupabaseProvider, AuthRepository, ProfileRepository, ChatRepository            │
└───────────────────────────────────┬───────────────────────────────────────────────────┘
                                    │ HTTPS + WSS (public anon key + user JWT)
┌───────────────────────────────────▼───────────────────────────────────────────────────┐
│ Supabase project                                                                       │
│  Auth (phone OTP)                                                                      │
│  PostgreSQL + RLS + RPCs                                                               │
│  Realtime (postgres_changes on messages)                                               │
│  Storage (avatars, chat-media, vault, ai-images)                                       │
│  Edge Function ai-router (service role stays server-side)                              │
└───────────────────────────────────────────────────────────────────────────────────────┘
```

## 2. Client layers

| Layer | Location | Responsibility |
| --- | --- | --- |
| UI | `app/src/main/java/com/sikoro/messengerpro/ui/screens` | Compose screens; render state, no direct network calls |
| State holders | `ui/*ViewModel.kt` | Coroutine calls, validation, error mapping, navigation signals |
| Data | `data/*Repository.kt` | Supabase Auth/PostgREST/Realtime/Functions contracts |
| Models | `data/Models.kt` | `@Serializable` transport models |
| Platform utilities | `util/` | Phone normalization, country list |
| Theme/components | `ui/theme`, `ui/components` | Material 3 theme, shared UI primitives |

The repositories are intentionally thin. Privileged work lives in SQL functions or Edge Functions, never in the APK.

### Session gate

`RootViewModel` observes `Auth.sessionStatus`:

- `Initializing` → splash
- `NotAuthenticated` → welcome/auth flow
- `RefreshFailure` → signed-out notice asking for a fresh sign-in
- `Authenticated` → load `profiles` row
  - missing → profile setup
  - present → main navigation

The UI never constructs a fake session. If `SUPABASE_URL`/`SUPABASE_ANON_KEY` are missing or placeholders, the app shows `ConfigurationScreen` before any client is created.

### Phone and OTP flow

1. `AuthViewModel` normalizes the number to E.164 (`PhoneNumbers.normalize`).
2. `AuthRepository.requestOtp` calls `auth.signInWith(OTP) { phone = e164; createUser = true }`.
3. Supabase Auth sends the SMS through the configured provider.
4. `AuthRepository.verifyOtp` calls `auth.verifyPhoneOtp(OtpType.Phone.SMS, phone, token)`.
5. Supabase persists the session; `RootViewModel` reacts to the authenticated status.

There is no OTP constant, test bypass or client-side creation of an authenticated state.

### Direct chat flow

1. `ChatsViewModel` validates a full international number.
2. `ProfileRepository.findByPhone` calls `find_profile_by_phone` (security-definer, exact match, discovery setting and blocks checked).
3. `ChatRepository.directConversation` calls `get_or_create_direct_conversation`, which derives a deterministic `direct_key = least(me, other) : greatest(me, other)`.
4. The conversation appears through `list_my_conversations`.
5. `ChatViewModel` loads `message_feed` and sends rows into `messages`.
6. The insert is returned by PostgREST; the client appends only after the server confirms it.
7. `ChatRepository.messageEvents` subscribes to `postgres_changes` inserts filtered by `conversation_id`; new rows are merged by message ID.

### Failure philosophy

- Every network path uses `runCatching` and maps failures through `Throwable.toUserMessage()`.
- A send is never shown as delivered before PostgREST returns the row.
- Empty lists explain the next action.
- Realtime failure is non-fatal: the timeline still supports manual refresh.
- Planned capabilities render an explicit status page instead of fake controls.

## 3. Database model

The initial migration is `supabase/migrations/20261206000100_init.sql`.

| Table | Purpose |
| --- | --- |
| `profiles` | Public identity: phone, display name, avatar, about, presence fields |
| `privacy_settings` | Discovery, receipts, presence-history consent |
| `contacts` | Per-owner contact state: favorite, hidden, blocked relationship, presence alerts |
| `blocks` | Hard block pairs checked by discovery and thread creation |
| `conversations` | Direct/group/community/channel threads, optional join code |
| `conversation_members` | Membership, roles, mute/archive/pin/hidden, last-read marker |
| `messages` | Text/media/system rows, reply pointer, client idempotency key, edit/delete timestamps |
| `message_receipts` | Delivered/read timestamps per user |
| `reactions` | Per-user emoji reactions |
| `starred_messages` | Personal stars |
| `presence_history` | Opt-in presence events |
| `call_sessions` | Voice/video call lifecycle rows (schema ready, media not built) |
| `ai_conversations`, `ai_messages` | AI history |
| `ai_memory` | User-saved assistant context |
| `ai_models` | Exactly 20 model slots (10 primary, 10 fallback); disabled by default |
| `ai_requests` | Routing attempts, status and latency |
| `app_projects`, `app_builds` | AI Studio projects and cloud build records |
| `reports`, `audit_logs`, `devices` | Safety, audit and session inventory |

### Key functions and RPCs

| Function | Kind | Purpose |
| --- | --- | --- |
| `handle_new_user` | trigger | Creates `profiles` and `privacy_settings` on `auth.users` insert |
| `set_updated_at` | trigger | Maintains `updated_at` |
| `touch_conversation_on_message` | trigger | Bumps conversation ordering timestamp |
| `is_conversation_member(conversation, user)` | helper | Membership check used by policies |
| `can_manage_conversation(conversation, user)` | helper | Owner/admin/moderator check |
| `find_profile_by_phone(text)` | RPC | Exact-number discovery, respects discovery consent and blocks |
| `get_or_create_direct_conversation(uuid)` | RPC | Idempotent direct-thread creation |
| `create_group(text, uuid[])` | RPC | Group creation with block filtering |
| `join_conversation_by_code(text)` | RPC | Controlled public invite joining |
| `mark_conversation_read(uuid)` | RPC | Updates the caller's last-read marker |
| `set_presence(text)` | RPC | Validated presence transition, optional history |
| `list_my_conversations()` | RPC | Inbox projection with last message and unread count |

`message_feed` is a security-invoker view that joins sender profile data and redacts body/media after deletion.

### RLS model

- Every user-owned or conversation-owned table has RLS enabled.
- Profiles are readable by self or by someone who shares a conversation; writes are self-only.
- Conversations, members and messages are readable only by conversation members.
- Message inserts require `sender_id = auth.uid()` and membership.
- Receipts, reactions, stars, devices, AI data and app projects are self-owned.
- `audit_logs` has no client policy; only service-role/Edge Functions may use it.
- Storage bucket paths encode the owner: avatars `<user-id>/...`, chat media `<conversation-id>/<user-id>/...`, vault and AI images `<user-id>/...`.

The Android anon key can only do what these policies allow. There is no service-role key in the APK.

## 4. Realtime

The foundation subscribes only to `messages` inserts for the open conversation:

```kotlin
channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
    table = "messages"
    filter("conversation_id", FilterOperator.EQ, conversationId)
}
```

Realtime authorization follows the same RLS select policy as REST. The channel is unsubscribed when the collecting coroutine ends. Reconnect/resync for the whole inbox and outbox replay remain planned.

## 5. Storage

Buckets created by the migration:

| Bucket | Public | Intended use |
| --- | --- | --- |
| `avatars` | yes | Profile photos, path `<user-id>/...` |
| `chat-media` | no | Conversation media, path `<conversation-id>/<user-id>/...` |
| `vault` | no | Private vault items, path `<user-id>/...` |
| `ai-images` | no | Generated images, path `<user-id>/...` |

Policies are in the migration. The app currently accepts an avatar URL; upload/crop, media messages and vault UI are not built.

## 6. AI router

`supabase/functions/ai-router/index.ts` is a Deno Edge Function.

1. Requires a Supabase user JWT; verifies it with the service-role client.
2. Reads `ai_models` rows where `enabled = true` and `verified = true`.
3. Sorts preferred slot, then primary before fallback, then priority, then slot.
4. Resolves the provider key from Edge Function secrets only.
5. Applies cooldowns after failures and records `last_error`/`last_health_at`.
6. Calls OpenAI-compatible, Anthropic or Google adapters.
7. Records `ai_requests`.
8. Returns `503 ai_not_configured` when no slot is usable, or `502 ai_provider_failed` when every attempt fails.

The function never returns a fabricated answer. The APK never calls a provider directly.

Provider keys are not present in the repository or the app. An operator must authorize and configure a provider before AI can work. Slots are seeded disabled and unverified.

## 7. Build and delivery

GitHub Actions (`.github/workflows/android.yml`) is the authoritative build environment:

- Java 17, Android SDK 35, Gradle 8.11.1
- catalogue validation → JVM unit tests → `assembleDebug`
- APK uploaded as a workflow artifact

This allows builds to continue when the phone is off. Release signing, Play Store delivery and the AI Studio build queue are future work.

## 8. Known architectural gaps

- No offline cache/outbox, so sending requires connectivity.
- No pagination beyond the newest 100 messages.
- Realtime is limited to open-chat inserts; no inbox or presence channels.
- No notification service.
- No media upload pipeline.
- No WebRTC signaling or TURN integration.
- No message edit/delete UI even though columns and policies exist.
- No data export/deletion workflow.
- No E2E encryption or vault key management.
- AI routing is implemented but not exercised against a real provider yet.
- AI Studio tables exist, but generation and build orchestration do not.

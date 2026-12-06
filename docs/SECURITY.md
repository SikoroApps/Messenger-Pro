# Security

## Scope and honesty

This document describes the security properties that exist today. Messenger Pro has **not** been independently audited.

**End-to-end encryption is not implemented or claimed.** Messages are protected in transit by TLS and at rest by the Supabase/PostgreSQL deployment, with Row Level Security controlling access. The service operator can read message content. A future vault/E2E design must not be described as encrypted until the full key lifecycle is implemented and verified.

## Secret boundaries

| Secret | Where it may live | Where it must never live |
| --- | --- | --- |
| Supabase project URL | App build config | — |
| Supabase anon key | App build config | — |
| Supabase service-role key | Supabase runtime / trusted server | APK, repository, CI APK job, chat |
| AI provider keys | Supabase Edge Function secrets | APK, repository, client logs |
| SMS provider credentials | Supabase Auth configuration | APK, repository |
| TURN credentials (future) | Server-issued short-lived credentials | APK constants, repository |

The anon key is public by design. Security depends on RLS and on keeping the service-role key server-side.

If a secret is exposed, rotate it immediately. Removing a commit is not sufficient because clones, caches and artifacts may retain it.

## Authentication

- Phone OTP is handled by Supabase Auth. The app never generates, displays or hardcodes a code.
- A session is created only after `verifyPhoneOtp` succeeds.
- The app observes the library session status; a failed refresh returns the user to sign-in rather than continuing with a stale identity.
- The anon key alone cannot impersonate a user; requests carry the user JWT.
- OTP expiry, rate limiting and SMS fraud controls depend on the Supabase project and SMS provider configuration. They are not fully implemented in this repository.

Sensitive re-authentication (for example, revealing hidden chats) is not built.

## Authorization

- RLS is enabled on all user-owned and conversation-owned tables in the initial migration.
- Conversation access requires membership via `is_conversation_member`.
- Message inserts require `sender_id = auth.uid()` and membership.
- Direct-thread creation, discovery and group creation run in `SECURITY DEFINER` functions with explicit `auth.uid()` checks.
- Phone discovery is exact-match only, checks the target's `discovery_by_phone` setting and rejects blocked pairs.
- `audit_logs` has no client policy.
- Storage paths encode ownership; bucket policies restrict writes and reads.

The UI is not a security boundary. A modified client can still only perform actions the JWT and RLS allow.

Known gaps:

- No comprehensive automated RLS negative-test suite yet.
- No moderator role model for reports/audit console.
- No rate limiting inside custom RPCs beyond Supabase defaults.
- No column-level masking for phone numbers shared with conversation co-members.
- No device/session revocation UI.

## Data protection

- Android cleartext traffic is disabled (`usesCleartextTraffic="false"`).
- App backup and device-transfer extraction are disabled.
- Passwords do not exist; identity is phone OTP.
- Debug builds are debuggable by design. Release signing and hardening are not configured yet.
- No local encrypted database/cache exists yet, so offline data at rest is not a current exposure — and offline support is not a current feature.
- The vault bucket exists, but vault UI, client-side encryption and key management do not. Do not store real secrets there yet.

## AI security

- The Android app never holds provider keys and never calls providers directly.
- `ai-router` authenticates the user JWT, then uses the service-role client server-side.
- Only slots with `enabled = true and verified = true` are routable.
- Provider errors are sanitized before storage/return; keys are never returned.
- User memory is included only for that authenticated user's requests.
- Prompt/output content is untrusted. The router does not execute tool calls, shell commands or generated code.
- No provider is activated by default. Activation requires an operator to set a key and verify a slot.

Risks that remain: prompt injection inside user content, provider retention policies, model hallucination, and cost abuse once keys are enabled. Add per-user quotas before exposing AI broadly.

## Abuse and content safety

- Blocking is modeled and checked during discovery/thread creation.
- Reporting tables exist.
- Moderation queues, appeals, audit UI and admin tooling are not implemented.
- There is no automated media scanning because media upload is not implemented.
- No anti-spam heuristics exist beyond provider/platform defaults.

## Realtime

Realtime postgres changes use the same RLS authorization as REST reads. Do not add a channel that broadcasts conversation data outside the membership policy. The current client subscribes only to inserts in the open conversation.

## Build and supply chain

- GitHub Actions is the authoritative build; the APK artifact is tied to a workflow run.
- Dependencies are pinned in `app/build.gradle.kts` (AGP, Kotlin, Compose BOM, Supabase BOM, Ktor, Coil).
- No dependency verification/lockfile is configured yet.
- Release signing, reproducible builds and SBOM generation are future work.
- The workflow currently builds debug APKs only.

## Privacy

- No analytics SDK is included.
- No contacts upload exists; `READ_CONTACTS` is declared for a future phase and should be removed or justified if that phase slips.
- Presence history is opt-in at the schema level (`share_presence_history = false` by default), but the UI is not built.
- Data export and deletion are not implemented.
- AI memory is user-scoped but has no UI for inspection/deletion yet.

## Reporting a vulnerability

Do not open a public issue containing exploit details or personal data. Contact the repository owner privately with:

- affected component and version/commit,
- reproduction steps,
- impact,
- any suggested mitigation.

You should receive an acknowledgement before any public disclosure. There is no bug bounty program.

## Security checklist before any release

- [ ] Rotate any exposed key.
- [ ] Confirm no service-role/AI/SMS secret is in the APK or repository.
- [ ] Apply migrations and run the RLS negative tests with two users.
- [ ] Verify phone OTP with a real SMS provider.
- [ ] Confirm storage buckets deny cross-user access.
- [ ] Review AI slot enablement and per-user quotas.
- [ ] Verify backup/cleartext settings.
- [ ] Produce a signed release build.
- [ ] Publish accurate privacy/encryption/AI disclosures.
- [ ] Attach verification evidence to catalogue features.

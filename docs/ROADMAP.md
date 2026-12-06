# Roadmap

The roadmap follows the approved 1,000-feature catalogue. A phase is not "done" because screens exist; it is done when its catalogue features have evidence and the phase gate is exercised against the real configured service.

## Status vocabulary

| Status | Meaning |
| --- | --- |
| `PLANNED` | Defined and approved; no accepted implementation evidence |
| `IN PROGRESS` | Implementation started but incomplete |
| `IMPLEMENTED` | Primary path is wired to the real backend; tests/evidence not complete |
| `TESTED` | Automated tests pass in a recorded environment |
| `VERIFIED LIVE` | Exercised against the real configured Supabase project with attached evidence |

Initial state: **33 IMPLEMENTED, 2 IN PROGRESS, 965 PLANNED, 0 TESTED, 0 VERIFIED LIVE.** No phase gate is complete.

## Phase map

| Phase | Name | Catalogue | Priority | Current state |
| --- | --- | --- | --- | --- |
| 1 | Identity & Onboarding | MP-0001–MP-0100 | P0 | Partial foundation: welcome, country, phone, SMS, OTP, profile |
| 2 | Messaging Core | MP-0101–MP-0200 | P0 | Partial foundation: direct conversations, compose, render, realtime inserts |
| 3 | Rich Messaging & Communities | MP-0201–MP-0300 | P1 | Planned |
| 4 | Contacts, Presence & Privacy | MP-0301–MP-0400 | P0 | Schema only; no UI |
| 5 | Calls & Real-time Media | MP-0401–MP-0500 | P1 | Schema only; no WebRTC |
| 6 | AI Assistant | MP-0501–MP-0600 | P1 | Planned |
| 7 | AI Model Router & Generation | MP-0601–MP-0700 | P1 | Router function implemented; no live provider verification |
| 8 | AI Studio & Cloud Builds | MP-0701–MP-0800 | P2 | Schema only; no generator/orchestration |
| 9 | Security & Trust | MP-0801–MP-0900 | P0 | Partial: RLS, secret separation; many controls missing |
| 10 | Offline, Quality & Scale | MP-0901–MP-1000 | P2 | Planned |

## Phase 1 — Identity & Onboarding

Goal: trustworthy first run.

Foundation evidence:

- Welcome and configuration screens.
- Country selection and E.164 normalization.
- Real Supabase phone OTP request/verify.
- Profile creation with RLS.

Still required before the phase gate:

- Contacts-permission flow and privacy-safe discovery.
- Device/session inventory and revocation.
- First-run theme/language/accessibility preferences.
- Recovery and re-onboarding.
- Automated tests for auth and profile paths.
- Live verification on a real project with real SMS.

## Phase 2 — Messaging Core

Goal: real, ordered, honest messaging.

Foundation evidence:

- Exact-number direct-thread creation.
- Conversation inbox RPC with last message/unread projection.
- Message insert, ordered timeline, server-confirmed append.
- Open-chat realtime inserts and error states.

Still required:

- Groups, attachments, voice notes, replies/edits/deletes UI, reactions/stars/pins.
- Receipts and typing states backed by server truth.
- Search/archive/mute.
- Pagination and full reconnect/resync.
- Negative RLS tests and live multi-device verification.

Phase 1's gate (MP-0100) must be complete before Phase 2 can be marked complete.

## Phase 3 — Rich Messaging & Communities

Stickers/GIFs, consent-based location/contact sharing, scheduled messages, broadcast lists, channels, communities, moderation, invites, roles, forwarding.

Exit criteria: moderation and role enforcement demonstrated server-side; invite leakage tests; no recipient-list exposure.

## Phase 4 — Contacts, Presence & Privacy

Directory, profiles/actions, presence, opt-in notifications/history, hidden chats, hidden contacts, vault, blocking, privacy center.

Exit criteria: PIN/biometric concealment verified; vault encryption/key lifecycle designed and tested (not just RLS); negative tests prove hidden data is denied; presence cannot be used for stalking without consent.

## Phase 5 — Calls & Real-time Media

Voice/video setup, signaling, controls, lifecycle, resilience, TURN, group calls, devices, quality diagnostics.

Exit criteria: two-device WebRTC calls through real signaling; TURN credentials server-issued and short-lived; call records match reality; no phantom "connected" state.

## Phase 6 — AI Assistant

Chat, conversation management, streaming, writing/translation, code, documents, vision, real web research with citations, memory, privacy/export.

Exit criteria: UI uses the real router; streaming stop/retry; citations resolve; document/image permissions enforced; memory inspect/edit/delete; honest failures.

## Phase 7 — AI Model Router & Generation

20-slot registry, health checks, fallback, quota handling, task routing, capability checks, latency, failure reporting, image generation, media library.

Current: router function exists with registry enforcement, fallback, cooldown and truthful 503/502 responses. Not live-verified. Image generation is not built.

Exit criteria: at least two real providers exercised; automatic fallback observed on a forced failure; health/cooldown accurate; generated images have provenance; no key exposure.

## Phase 8 — AI Studio & Cloud Builds

Intake, planning, Kotlin/Compose generation, resources, Gradle config, checks/repair, GitHub Actions queue, logs/cancel/retry, artifacts/source export.

Exit criteria: a generated native project compiles in CI; the APK artifact exists and installs; failures are visible; no "build succeeded" without an artifact.

## Phase 9 — Security & Trust

Auth security, sessions, RLS, encryption/key management, secrets, OTP abuse, moderation, audit, data rights, compliance/transparency.

Exit criteria: policy test suite; secret scanning; OTP abuse controls; audit log access restricted; export/deletion verified; published disclosures match reality. E2E encryption is only claimed if the complete key lifecycle is implemented and verified.

## Phase 10 — Offline, Quality & Scale

Offline cache, outbox, downloads, performance, reliability, observability, accessibility/localization, admin console, scale/cost, release verification.

Exit criteria: offline read; idempotent outbox replay; performance budgets measured on low-end devices; accessibility checks; signed release; evidence attached to release features.

## Definition of done for any feature

1. Implementation is wired to a real service (or clearly marked client-only where the catalogue allows it).
2. Unit/integration/negative tests exist and pass.
3. Security requirements are demonstrated, including an unauthorized denial test where relevant.
4. Evidence is attached to the catalogue entry: file paths, test names, run date, environment.
5. The status is advanced only to the level the evidence supports.
6. The catalogue validator still passes.

## Next engineering slice

1. First green GitHub Actions run and APK artifact.
2. Apply the migration to a real Supabase project and verify phone OTP end to end.
3. Add live auth/profile/chat evidence to Phase 1–2 features.
4. Add pagination, reconnect/resync and receipt semantics.
5. Build the AI assistant UI against the existing router.
6. Add RLS negative tests (two-user conversation isolation).
7. Then proceed to media and calls.

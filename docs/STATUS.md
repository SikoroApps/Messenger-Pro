# Implementation status

Last updated: 2026-12-06

This is the honest state of the repository. It is intentionally narrower than the product vision.

## Summary

| Measure | Value |
| --- | --- |
| Catalogue features | 1,000 |
| `IMPLEMENTED` | 36 |
| `IN PROGRESS` | 1 |
| `PLANNED` | 954 |
| `TESTED` | 9 |
| `VERIFIED LIVE` | 0 |
| Unit tests written | 99 JVM test cases across 11 test classes |
| Unit tests passed in CI | Yes — [run 47697675741](https://github.com/SikoroApps/Messenger-Pro/actions/runs/47697675741) |
| Debug APK built in CI | Yes — `messenger-pro-debug-apk`, 21,869,907 bytes, `sha256:f709c0e83d0b7552657f3b748eeeaaa80275f085c445505a20f663ba4e65106d` |
| Real Supabase project exercised | No |
| Real SMS OTP exercised | No |
| Real AI provider exercised | No |

The catalogue remains the authoritative per-feature registry: [`feature-catalogue.json`](feature-catalogue.json).

## Foundation capabilities

| Capability | Implementation | Automated test | Live verification | Evidence |
| --- | --- | --- | --- | --- |
| Welcome/entry UI | Done | JVM tests pass in CI | No | `ui/screens/WelcomeScreen.kt`, `MessengerProApp.kt`, run 47672774734 |
| Onboarding state persistence | Done (device cache + remote row) | JVM tests pass in CI | No | `data/Onboarding*.kt`, `ui/OnboardingViewModel.kt`, migration `20261206000300_onboarding_state.sql`, run 47672774734 |
| Onboarding realtime/reconnect | Done (owner-scoped realtime + reconciler) | Reconciler JVM-tested; realtime/worker not tested | No | `OnboardingRepository.kt`, `OnboardingReconciler.kt`, `OnboardingCompletionWorker.kt`, run 47679764507 |
| Configuration guard | Done | None | No | `data/SupabaseProvider.kt`, `ui/screens/ConfigurationScreen.kt` |
| Country picker | Done (41 countries) | None | No | `util/Countries.kt`, `AuthScreens.kt` |
| Phone normalization | Done | JVM tests pass in CI | No | `util/PhoneNumbers.kt`, `PhoneNumbersTest.kt`, run 47645539497 |
| SMS OTP request | Done | None | No | `data/AuthRepository.kt` |
| OTP verification | Done | None | No | `data/AuthRepository.kt`, `AuthViewModel.kt` |
| Profile creation | Done | None | No | `ProfileRepository.kt`, `ProfileSetupViewModel.kt`, SQL |
| Direct-thread creation | Done | None | No | `ChatRepository.kt`, `get_or_create_direct_conversation` |
| Conversation inbox | Done (realtime refresh) | None | No | `list_my_conversations`, `ChatsViewModel.kt` |
| Message send | Done | None | No | `ChatRepository.sendMessage`, `messages` RLS |
| Ordered timeline | Done (newest page + older paging) | JVM tests pass in CI | No | `MessageTimeline.kt`, `MessageTimelineTest.kt`, `ChatScreen.kt`, run 47678975058 |
| Open-chat realtime inserts | Done (inserts + reconnect resync) | Timeline merge tests pass in CI | No | `ChatRepository.messageEvents`, `ChatViewModel.kt`, run 47678975058 |
| Read marker (unread clear) | Done (best-effort; failures are not yet shown) | None | No | `ChatRepository.markConversationRead`, `mark_conversation_read` RPC |
| Error mapping | Done | JVM tests pass in CI | No | `UserFacingError.kt`, `UserFacingErrorTest.kt`, run 47645539497 |
| Sign out | Done | None | No | `AuthRepository.signOut`, `RootViewModel` |
| RLS schema | Done | None | No | migration SQL |
| AI router function | Done, unconfigured | None | No | `supabase/functions/ai-router/index.ts` |
| GitHub Actions build | Done | Green CI | Pending | `.github/workflows/android.yml`, run 47697675741, `messenger-pro-debug-apk` + test report |

## What is not implemented

- Group creation UI, group management, communities, channels
- Media, voice notes, replies/edits/deletes UI, reactions, stars, pins
- Sender-facing read/delivery receipts and typing indicators (the app now calls `mark_conversation_read`; no receipt or typing UI exists)
- Search, archive, mute
- Contacts directory and discovery permission flow
- Presence updates, notifications and history UI
- Hidden chats/contacts, vault UI, vault encryption
- Blocking UI and abuse controls
- Voice/video calls, WebRTC signaling, TURN
- AI assistant screens, streaming, documents, vision, web search, memory UI
- Image generation and generated-media library
- AI Studio generation/build orchestration
- Notifications, offline cache, outbox, background sync
- Data export/deletion, moderation/audit consoles
- Release signing and store delivery
- End-to-end encryption

## Catalogue status changes

### Marked `IMPLEMENTED`

MP-0001, MP-0007, MP-0008, MP-0009, MP-0010, MP-0011, MP-0021, MP-0023, MP-0031, MP-0033, MP-0041, MP-0043, MP-0045, MP-0046, MP-0051–MP-0056, MP-0101–MP-0107, MP-0121–MP-0124, MP-0126, MP-0131–MP-0133, MP-0136, MP-0137.

- MP-0008 — welcome/auth/onboarding accessibility and localization; **not** `TESTED`. Hardcoded English externalized into `strings.xml` for `WelcomeScreen`, `AuthScreens`, `ProfileSetupScreen`, `OnboardingSyncBanner`, `PermissionRationaleDialog`, `ErrorBanner` and the empty-onboarding guidance; `OnboardingSyncPolicy` now exposes `@StringRes` ids (`statusMessageRes`/`retryLabelRes`) resolved in the banner; decorative icons `contentDescription=null`, interactive controls labelled, ≥48dp touch targets, scrollable layouts. Not machine-verified without a device; MP-0004 `PermissionRationales` explanation text and MP-0006 failure-detail messages remain non-localized constants.

- MP-0009 — onboarding security, privacy and abuse resistance; **not** `TESTED`. Threat model in `docs/SECURITY_ONBOARDING.md`; `20261206000500_onboarding_audit.sql` adds an append-only audit table (user id, action, from/to lifecycle only) written by a `SECURITY DEFINER` trigger with a pinned `search_path`; `tools/validate-rls.mjs` now runs 21 static checks over three migrations; negative `OnboardingAuthorizationTest` cases already deny cross-owner/blank/anonymous actors. Migration is not applied or denial-tested against a live project.

- MP-0010 — onboarding automated tests and verification evidence; **not** `TESTED`. `docs/VERIFICATION_ONBOARDING.md` records the 99-case JVM run (47697675741, 2026-12-06, ubuntu-latest/Temurin 17), maps the first-run success path and the denial/invalid-input/backend-failure negatives to named tests, and lists the evidence gaps (no instrumented UI, no live Supabase). The index is manual, so it cannot itself be `TESTED`.

- MP-0007 — onboarding realtime/reconnect and bounded background retry; owner-scoped realtime is enforced by RLS, `OnboardingReconciler` (newest-row merge, per-owner dedupe, no completed→active regression) is JVM-tested via `OnboardingReconcilerTest` ([run 47679764507](https://github.com/SikoroApps/Messenger-Pro/actions/runs/47679764507)), and the offline retry is a bounded, cancellable WorkManager job (network constraint, exponential backoff, 3-attempt cap); **not** marked `TESTED` because realtime delivery, reconnect behavior and background execution have no JVM test; live realtime/airplane-mode behavior is **not** claimed. Known gap: background work is bounded and cancellable but not explicitly battery-constrained (acceptance says battery-aware).

### Marked `TESTED`

- MP-0132 — message timeline data model, ordering and pagination; `MessageTimelineTest.kt` passes in CI ([run 47678975058](https://github.com/SikoroApps/Messenger-Pro/actions/runs/47678975058)). De-duplicates realtime inserts and page-boundary rows by id, keeps server order with a deterministic tie-break, and ends pagination when a page adds nothing new; live Supabase keyset/realtime behavior is **not** claimed live-verified.

- MP-0006 — onboarding error/loading/empty/offline states; `OnboardingSyncPolicyTest.kt` passes in CI ([run 47678438018](https://github.com/SikoroApps/Messenger-Pro/actions/runs/47678438018)). Queued offline completion is never shown as completed, and every visible failure has retry or dismiss; no live connectivity/offline test claimed.

- MP-0005 — onboarding input validation; `OnboardingStateValidationTest.kt` passes in CI ([run 47677010578](https://github.com/SikoroApps/Messenger-Pro/actions/runs/47677010578)). Field-specific errors, Unicode code-point bounds, ISO timestamp and per-owner invalid-attempt rate gate; server-side DB checks remain authoritative and are **not** live-exercised.

- MP-0004 — onboarding authorization; `OnboardingAuthorizationTest.kt` + `PermissionRationalesTest.kt` pass in CI ([run 47675700024](https://github.com/SikoroApps/Messenger-Pro/actions/runs/47675700024)). Static `tools/validate-rls.mjs` asserts own-row RLS + least-privilege grants; live two-account RLS denial is **not** claimed.

- MP-0003 — onboarding backend contract; `OnboardingFailureTest.kt` passes in CI ([run 47673632632](https://github.com/SikoroApps/Messenger-Pro/actions/runs/47673632632)). Covers actionable error mapping, timeout/retry semantics and idempotent upsert reasoning; live Supabase failures are **not** claimed verified.

- MP-0002 — onboarding-state data model and persistence; `OnboardingStateValidationTest.kt` passes in CI ([run 47672774734](https://github.com/SikoroApps/Messenger-Pro/actions/runs/47672774734)). Covers validation, encrypted-cache-compatible JSON and in-memory store; the `onboarding_state` migration and live remote merge are **not** claimed live-applied.

- MP-0125 — message composition validation; `MessageValidationTest.kt` passes in CI ([run 47661742189](https://github.com/SikoroApps/Messenger-Pro/actions/runs/47661742189)); added `messages` checks are not claimed live-applied.

- MP-0025 — phone-number validation; `PhoneNumbersTest.kt` passes in CI ([run 47645539497](https://github.com/SikoroApps/Messenger-Pro/actions/runs/47645539497)). Unit-level boundary coverage; live SMS/Supabase validation is not claimed.
- MP-0026 — error/empty/offline messaging; `UserFacingErrorTest.kt` passes in CI. Client error mapping only; backend denial tests are not yet attached.

### Marked `IN PROGRESS`

- MP-0030 — partial boundary tests pass in CI, but the required test matrix (primary success, negative denial, backend-failure, evidence with run id) is not complete.

### About `TESTED`

`TESTED` means the recorded automated tests pass in the linked CI run. It is not `VERIFIED LIVE`: no configured Supabase service has been exercised. MP-0002, MP-0003, MP-0004, MP-0005, MP-0006, MP-0025, MP-0026, MP-0125 and MP-0132 are limited to unit-level coverage of the listed code; SQL migrations added but not claimed applied to a live project.

### Why nothing is `VERIFIED LIVE`

No real Supabase project has been linked, no SMS provider has been exercised and no AI provider key has been authorized. The app therefore cannot claim live verification for any feature.

## Next evidence to collect

1. ✅ GitHub Actions run URL + APK artifact for first green build ([run 47645539497](https://github.com/SikoroApps/Messenger-Pro/actions/runs/47645539497)).
2. Unit test report artifact (`messenger-pro-unit-test-report`) on subsequent green runs.
3. Supabase migration application log.
4. Two-account phone OTP sign-in with real SMS.
5. Profile creation screenshots/records.
6. Direct chat send/receive and realtime insert evidence.
7. RLS denial evidence from the second account.
8. AI router 503 response before configuration, then a 200 from one verified provider.

Attach these to the relevant catalogue entries when available. Do not advance a status based on code inspection alone.

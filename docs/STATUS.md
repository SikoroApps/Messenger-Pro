# Implementation status

Last updated: 2026-12-06

This is the honest state of the repository. It is intentionally narrower than the product vision.

## Summary

| Measure | Value |
| --- | --- |
| Catalogue features | 1,000 |
| `IMPLEMENTED` | 33 |
| `IN PROGRESS` | 2 |
| `PLANNED` | 965 |
| `TESTED` | 0 |
| `VERIFIED LIVE` | 0 |
| Unit tests written | 16 JVM test cases across 2 test classes |
| Unit tests passed in CI | Pending first workflow run |
| Debug APK built in CI | Pending first workflow run |
| Real Supabase project exercised | No |
| Real SMS OTP exercised | No |
| Real AI provider exercised | No |

The catalogue remains the authoritative per-feature registry: [`feature-catalogue.json`](feature-catalogue.json).

## Foundation capabilities

| Capability | Implementation | Automated test | Live verification | Evidence |
| --- | --- | --- | --- | --- |
| Welcome/entry UI | Done | None | No | `ui/screens/WelcomeScreen.kt`, `MessengerProApp.kt` |
| Configuration guard | Done | None | No | `data/SupabaseProvider.kt`, `ui/screens/ConfigurationScreen.kt` |
| Country picker | Done (41 countries) | None | No | `util/Countries.kt`, `AuthScreens.kt` |
| Phone normalization | Done | JVM tests written | No | `util/PhoneNumbers.kt`, `PhoneNumbersTest.kt` |
| SMS OTP request | Done | None | No | `data/AuthRepository.kt` |
| OTP verification | Done | None | No | `data/AuthRepository.kt`, `AuthViewModel.kt` |
| Profile creation | Done | None | No | `ProfileRepository.kt`, `ProfileSetupViewModel.kt`, SQL |
| Direct-thread creation | Done | None | No | `ChatRepository.kt`, `get_or_create_direct_conversation` |
| Conversation inbox | Done | None | No | `list_my_conversations`, `ChatsViewModel.kt` |
| Message send | Done | None | No | `ChatRepository.sendMessage`, `messages` RLS |
| Ordered timeline | Done | None | No | `message_feed`, `ChatScreen.kt` |
| Open-chat realtime inserts | Partial | None | No | `ChatRepository.messageEvents` |
| Error mapping | Done | JVM tests written | No | `UserFacingError.kt`, `UserFacingErrorTest.kt` |
| Sign out | Done | None | No | `AuthRepository.signOut`, `RootViewModel` |
| RLS schema | Done | None | No | migration SQL |
| AI router function | Done, unconfigured | None | No | `supabase/functions/ai-router/index.ts` |
| GitHub Actions build | Configured | N/A | Pending | `.github/workflows/android.yml` |

## What is not implemented

- Group creation UI, group management, communities, channels
- Media, voice notes, replies/edits/deletes UI, reactions, stars, pins
- Receipts and typing indicators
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

MP-0001, MP-0011, MP-0021, MP-0023, MP-0025, MP-0026, MP-0031, MP-0033, MP-0041, MP-0043, MP-0045, MP-0046, MP-0051–MP-0056, MP-0101–MP-0106, MP-0121–MP-0124, MP-0126, MP-0131–MP-0133, MP-0136.

### Marked `IN PROGRESS`

- MP-0030 — tests exist but have not passed in CI yet.
- MP-0137 — realtime inserts work; reconnect/resync and inbox realtime are incomplete.

### Why nothing is `TESTED` yet

`TESTED` requires a recorded passing run. The JVM tests are written, but the first GitHub Actions run is the gate. Once it is green, the relevant test-aspect features can advance, with the workflow URL attached as evidence.

### Why nothing is `VERIFIED LIVE`

No real Supabase project has been linked, no SMS provider has been exercised and no AI provider key has been authorized. The app therefore cannot claim live verification for any feature.

## Next evidence to collect

1. GitHub Actions run URL + APK artifact for the first green build.
2. Supabase migration application log.
3. Two-account phone OTP sign-in with real SMS.
4. Profile creation screenshots/records.
5. Direct chat send/receive and realtime insert evidence.
6. RLS denial evidence from the second account.
7. AI router 503 response before configuration, then a 200 from one verified provider.

Attach these to the relevant catalogue entries when available. Do not advance a status based on code inspection alone.

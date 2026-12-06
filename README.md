# Messenger Pro

Messenger Pro is a native Android messaging app with a real Supabase backend and a server-side AI router. It is written in Kotlin with Jetpack Compose. There is no WebView wrapper, no demo sign-in, no hardcoded OTP and no simulated conversation data.

> **Current milestone: foundation, not a finished messenger.**
>
> The project has an approved 1,000-feature catalogue, a working phone-OTP/profile/direct-chat foundation, an initial RLS-protected schema, an AI router Edge Function and a GitHub Actions build. Calls, communities, the private vault, media messages, the AI assistant UI and AI Studio are still planned. No feature is **VERIFIED LIVE** yet.

## Honest status

| Area | Status | Notes |
| --- | --- | --- |
| Feature catalogue | **Implemented** | 1,000 features (MP-0001–MP-1000), 10 phases × 10 categories × 10 aspects. Validated in CI. |
| Phone OTP sign-in | **Implemented** | Real `supabase.auth.signInWith(OTP)` and `verifyPhoneOtp`. Requires a Supabase project with an SMS provider. |
| Profile setup | **Implemented** | Real `profiles` row with RLS. Avatar upload is not built; a direct image URL is accepted. |
| Direct conversations | **Implemented** | Exact-number discovery, idempotent direct-thread RPC, message send confirmed by the server. |
| Realtime messages | **Implemented** | New inserts in an open chat arrive over Supabase Realtime, the conversation list refreshes on new inserts, and the open timeline resyncs after a reconnect. Long conversations open on the newest page and load earlier pages backwards. |
| AI router Edge Function | **Implemented, not live-verified** | 20-slot registry, provider adapters, fallback and cooldown. Returns 503 until an operator configures keys and verifies slots. |
| AI assistant UI | **Planned** | The AI tab explains that it is planned. |
| Calls / communities / vault / hidden chats | **Planned** | Present in the catalogue only. |
| End-to-end encryption | **Not claimed** | Data is protected in transit and by RLS. No E2E key lifecycle exists. |
| Automated tests | **Passing in CI** | 99 JVM cases across 11 classes (phone normalization, error mapping, group validation, message validation, message timeline ordering/pagination, onboarding state/validation, onboarding backend contract, onboarding authorization, permission rationales, onboarding sync states, onboarding reconciliation). [Green run 47679764507](https://github.com/SikoroApps/Messenger-Pro/actions/runs/47679764507) uploaded both the test report and the APK. |
| Debug APK | **Built by CI** | `messenger-pro-debug-apk` artifact (21,865,426 bytes, `sha256:aaf617ad4a8bfa312bb1665984782dee2ffa47abadbe015f1ce6d6e0ec4553b0`). Builds continue when the phone is offline. |

The authoritative status for each feature is in [`docs/feature-catalogue.json`](docs/feature-catalogue.json). Statuses are changed only when evidence is attached. See [`docs/STATUS.md`](docs/STATUS.md).

## What actually works

1. Launch the app with `SUPABASE_URL` and `SUPABASE_ANON_KEY` configured.
2. Choose a country, enter a phone number and request a real SMS code.
3. Verify the code with Supabase Auth.
4. Create a profile (display name; optional image URL).
5. Open **Chats**, start a direct conversation with another registered user's full international number, and send messages.
6. Open a conversation and watch server-accepted inserts arrive over Realtime.
7. Sign out from **Settings**.

If Supabase is not configured, the app shows a configuration screen. It never invents a session or a message.

## What is deliberately not there yet

- Group creation UI, communities, channels, broadcast lists
- Media, voice notes, stickers, location sharing
- Sender-facing read/delivery receipts and typing indicators (the app sends a read marker; no receipt UI)
- Calls and WebRTC signaling
- Hidden chats, hidden contacts and the vault
- Notification delivery and background sync/outbox
- AI assistant screens, streaming, vision, documents and web search
- AI Studio source generation and APK build orchestration
- Data export/deletion, moderation console and audit UI
- End-to-end encryption

Those capabilities exist in the catalogue as `PLANNED` with acceptance criteria and dependencies. They are not represented by fake buttons.

## Feature catalogue

- Source matrix: [`tools/generate-catalogue.mjs`](tools/generate-catalogue.mjs)
- Generated registry: [`docs/feature-catalogue.json`](docs/feature-catalogue.json)
- Human summary: [`docs/FEATURES.md`](docs/FEATURES.md)
- Validator: [`tools/validate-catalogue.mjs`](tools/validate-catalogue.mjs)

```bash
node tools/generate-catalogue.mjs
node tools/validate-catalogue.mjs
```

The generator produces exactly 1,000 individually defined features. The validator fails the build if the count, ID sequence, phase/category structure, status vocabulary or evidence rules are wrong. Do not edit the JSON by hand.

Status vocabulary: `PLANNED` → `IN PROGRESS` → `IMPLEMENTED` → `TESTED` → `VERIFIED LIVE`.

## Build

### Prerequisites

- JDK 17
- Android SDK platform 35 and build-tools 35.0.0
- A Supabase project (for a functional app)
- Node 20 only for catalogue tooling

### Local debug build

```bash
export SUPABASE_URL="https://YOUR_PROJECT_REF.supabase.co"
export SUPABASE_ANON_KEY="YOUR_ANON_KEY"
./gradlew testDebugUnitTest assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`.

You can also put the two public values in `~/.gradle/gradle.properties`:

```properties
SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
SUPABASE_ANON_KEY=YOUR_ANON_KEY
```

Only the public anon key belongs in the app. Never put the service-role key, an AI provider key or an SMS provider secret in the APK.

### Cloud build

[`.github/workflows/android.yml`](.github/workflows/android.yml) runs on every push to `main`:

1. validates the 1,000-feature catalogue;
2. runs `testDebugUnitTest`;
3. uploads `messenger-pro-unit-test-report` (HTML report + JUnit XML);
4. runs `assembleDebug`;
5. uploads `messenger-pro-debug-apk`.

Add repository secrets `SUPABASE_URL` and `SUPABASE_ANON_KEY` to produce an APK that can talk to your project. Without them the APK still builds and shows the configuration screen.

## Backend setup

Follow [`docs/SETUP.md`](docs/SETUP.md). In short:

1. Create a Supabase project.
2. Apply [`supabase/migrations/20261206000100_init.sql`](supabase/migrations/20261206000100_init.sql).
3. Enable phone auth and configure a real SMS provider.
4. Deploy `supabase/functions/ai-router` and set server-side AI secrets if you want AI.
5. Add the public URL/anon key to the build.

## Documentation

- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — client/server design, data model, RLS, realtime, AI routing
- [`docs/SETUP.md`](docs/SETUP.md) — project, SMS, migrations, Edge Function, CI
- [`docs/ROADMAP.md`](docs/ROADMAP.md) — the 10 phases and exit criteria
- [`docs/SECURITY.md`](docs/SECURITY.md) — security model, secret handling, limitations
- [`docs/STATUS.md`](docs/STATUS.md) — current capability evidence and gaps

## Repository layout

```text
app/                         Android app (Kotlin + Compose)
docs/                        Catalogue and engineering documentation
supabase/migrations/         PostgreSQL schema, RLS, RPCs, storage policies
supabase/functions/ai-router 20-slot AI routing Edge Function
tools/                       Catalogue generator and validator
.github/workflows/           Android CI and APK artifact
```

## Ground rules

- Real backend calls only. No fake success paths.
- Server-side authorization is authoritative; the UI is not a security boundary.
- Secrets stay on the server.
- Do not claim encryption, delivery, AI or build success that has not been verified.
- A feature is complete only when its catalogue entry has evidence.

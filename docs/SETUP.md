# Setup

This guide takes a blank machine to a functioning Messenger Pro build. Nothing here creates demo users or fake data.

## 1. Prerequisites

| Tool | Version | Needed for |
| --- | --- | --- |
| JDK | 17 | Gradle/Android build |
| Android SDK | platform 35, build-tools 35.0.0 | APK |
| Supabase CLI | current | migrations, Edge Functions (optional if using the dashboard) |
| Node.js | 20 | catalogue generation/validation only |
| A Supabase project | free tier is enough to start | Auth, database, realtime, storage, functions |

The repository includes the Gradle wrapper. You do not need a separate Gradle installation.

## 2. Create the Supabase project

1. Create a project at <https://supabase.com/dashboard>.
2. Note the **Project URL** and the **anon public key** from Project Settings → API.
3. Keep the **service_role key** private. It must never be placed in the Android app, a committed file or a GitHub Actions secret used by the APK job.

## 3. Apply the database migration

The schema, RLS policies, RPCs, storage buckets and realtime publication are all in:

```text
supabase/migrations/20261206000100_init.sql
```

### Option A — Supabase CLI (recommended)

```bash
supabase login
supabase link --project-ref YOUR_PROJECT_REF
supabase db push
```

### Option B — SQL editor

Open the SQL editor in the dashboard and run the full migration file. It is written to be re-runnable where practical, but the first run is the supported path.

After applying it, verify:

- `profiles`, `conversations`, `messages`, `ai_models` exist in the `public` schema.
- Row Level Security is enabled on user-owned tables.
- `avatars`, `chat-media`, `vault` and `ai-images` buckets exist.
- `ai_models` contains exactly 20 rows, all `enabled = false`, `verified = false`.

Do not seed users or conversations. Real accounts are created by real phone verification.

## 4. Enable phone authentication

1. In Supabase Dashboard → Authentication → Providers → Phone, enable phone sign-in.
2. Configure a real SMS provider (Twilio, MessageBird, Textlocal, Vonage or another provider supported by your Supabase project).
3. Set a sensible OTP expiry and rate limit.
4. Add test numbers only for development if your provider/Supabase plan supports them. Production sign-in must use provider-backed SMS; the app has no hardcoded code and no bypass.

If SMS is not configured, requesting a code will fail with a provider error. The app surfaces the failure and does not continue.

### Auth URL configuration

The app uses the default Supabase session flow. Set the project site URL to a real value in Authentication → URL Configuration. The Android package is:

```text
com.sikoro.messengerpro
```

A deep-link callback scheme (`com.sikoro.messengerpro://auth-callback`) is listed in `supabase/config.toml` for future link-based flows; phone OTP verification does not depend on it.

## 5. Configure the Android build

The Gradle build reads `SUPABASE_URL` and `SUPABASE_ANON_KEY` from a Gradle property or environment variable, in that order.

### Environment variables

```bash
export SUPABASE_URL="https://YOUR_PROJECT_REF.supabase.co"
export SUPABASE_ANON_KEY="YOUR_ANON_KEY"
```

### Gradle properties

Add to `~/.gradle/gradle.properties`:

```properties
SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
SUPABASE_ANON_KEY=YOUR_ANON_KEY
```

`local.properties` is not read by this project for these values. Do not commit either key configuration file.

### Build

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

APK output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Install on a connected device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

If the values are absent, the APK still compiles and launches to a configuration screen. That is intentional: there is no demo mode.

## 6. Configure GitHub Actions builds

In the GitHub repository: Settings → Secrets and variables → Actions → New repository secret.

| Secret | Value |
| --- | --- |
| `SUPABASE_URL` | Project URL |
| `SUPABASE_ANON_KEY` | Anon public key |

Push to `main` or run the **Android CI** workflow manually. The workflow:

1. validates the 1,000-feature catalogue;
2. runs the JVM tests;
3. assembles the debug APK;
4. uploads `messenger-pro-debug-apk` for 14 days.

No service-role or AI key is needed for the APK build.

## 7. Deploy the AI router (optional)

AI is optional. Without configuration, the app must not pretend AI works.

```bash
supabase functions deploy ai-router
```

Set server-side secrets (choose only the providers you have authorized):

```bash
supabase secrets set \
  OPENAI_API_KEY=... \
  GROQ_API_KEY=... \
  OPENROUTER_API_KEY=... \
  DEEPSEEK_API_KEY=... \
  MISTRAL_API_KEY=... \
  TOGETHER_API_KEY=... \
  ANTHROPIC_API_KEY=... \
  GOOGLE_AI_API_KEY=...
```

`SUPABASE_URL` and `SUPABASE_SERVICE_ROLE_KEY` are provided to Edge Functions by the Supabase runtime. Do not add them to the Android build.

### Enable and verify model slots

The migration seeds 20 disabled slots. Configure a slot only after confirming the provider/model works:

```sql
update public.ai_models
set provider = 'groq',
    model_id = 'llama-3.3-70b-versatile',
    display_name = 'Llama 3.3 70B on Groq',
    enabled = true,
    verified = true,          -- set true only after a real provider test
    priority = 10,
    supports_vision = false
where slot = 1;
```

Set `enabled = true, verified = false` first if you want the slot present but not routable. The Edge Function selects only `enabled = true and verified = true`.

Test the function with a real user access token:

```bash
curl -i "https://YOUR_PROJECT_REF.supabase.co/functions/v1/ai-router" \
  -H "Authorization: Bearer USER_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"messages":[{"role":"user","content":"Say hello in one sentence."}]}'
```

Expected honest outcomes:

- `503 ai_not_configured` — no enabled+verified slot or no provider key.
- `502 ai_provider_failed` — attempts were made and every provider failed.
- `200` with a `reply` — one provider actually returned text.

## 8. Live verification checklist

Use two real accounts (two phone numbers) to verify the foundation:

1. Account A signs in with a real SMS code.
2. Account A creates a profile.
3. Account B signs in and creates a profile.
4. Account A opens **Chats → New chat**, enters B's full international number, sends a message.
5. Confirm the message row exists in `messages` and is returned by `message_feed`.
6. Keep the chat open on B and send from A. Confirm the insert arrives without a manual refresh.
7. Sign out and confirm the app returns to the welcome screen.
8. Attempt to read A's conversation from B's token with a direct PostgREST call. Confirm RLS denies it.

Record the run date, device(s), project ref and results before changing a catalogue feature to `TESTED` or `VERIFIED LIVE`.

## 9. Troubleshooting

| Symptom | Likely cause | Fix |
| --- | --- | --- |
| App shows “Backend not configured” | Empty URL/anon key in the APK | Rebuild with the Gradle properties/environment values |
| “Phone number was rejected” | Number not E.164 / provider policy | Use a full international number; check the selected country |
| OTP request fails | SMS provider not configured or quota | Configure/check the provider in Supabase Auth |
| OTP verify fails | Expired code, wrong number or rate limit | Request a new code; check Auth logs |
| `relation "profiles" does not exist` | Migration not applied | Run `supabase db push` |
| `permission denied for table ...` | RLS policy or grant missing | Re-apply the migration; check the policy for that table |
| No realtime messages | Publication/channel/RLS issue | Check Realtime logs; confirm `messages` is in the publication and the user is a member |
| AI returns 503 | No enabled+verified slot or key | Configure a slot and provider secret |
| AI returns 502 | Provider key/model/quota problem | Read the sanitized function logs and `ai_models.last_error` |
| Gradle cannot download SDK | Missing Android SDK packages | Install platform 35 and build-tools 35.0.0 |

## 10. Secret hygiene

- `.env`, `local.properties`, keystores and provider keys are git-ignored.
- Only `SUPABASE_URL` and the anon key may be embedded in the APK.
- The service-role key and AI keys belong only in Supabase Edge Function secrets.
- If a key is ever committed or shipped, rotate it immediately. Deleting the commit is not enough.

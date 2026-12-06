# Onboarding verification evidence (MP-0010)

This page records what the onboarding slice is actually verified against. It is a
manual evidence index, not an automated assertion, so MP-0010 stays `IMPLEMENTED`
rather than `TESTED`.

## Environment

| Field | Value |
| --- | --- |
| Workflow | `.github/workflows/android.yml` — `Unit tests and debug APK` |
| Runner | GitHub Actions `ubuntu-latest` |
| JDK | Temurin 17 |
| Android SDK | platform 35, build-tools 35.0.0 |
| Command | `./gradlew testDebugUnitTest --stacktrace` |
| Run | [47697297482](https://github.com/SikoroApps/Messenger-Pro/actions/runs/47697297482) |
| Commit | `0a4b2ef` |
| Run created | 2026-12-06T20:23:03Z |
| Result | success — 99 JVM cases across 11 classes |
| Not covered | device/instrumented Compose UI tests, live Supabase, real SMS OTP |

## Primary success path

| Check | Test | Result |
| --- | --- | --- |
| Valid first-run input is accepted (welcome seen, entry point and route set) | `OnboardingStateValidationTest.valid input accepted` | pass |
| Valid ISO timestamp accepted | `OnboardingStateValidationTest.valid iso timestamp accepted` | pass |
| Completion keeps the `completed` lifecycle once the server accepts it | `OnboardingSyncPolicyTest.synced completion keeps the completed lifecycle` | pass |
| Newest server row wins after reconnect | `OnboardingReconcilerTest.newer row wins` | pass |

No instrumented test drives the welcome screen through phone entry and OTP; that
path is only covered at the state/validation layer.

## Negative paths

| Requirement | Test | Result |
| --- | --- | --- |
| Unauthorized actor denied (cross-owner, blank, anonymous) | `OnboardingAuthorizationTest.another user or anonymous actor cannot read or mutate` | pass |
| Non-monotonic lifecycle denied | `OnboardingAuthorizationTest.lifecycle transitions are monotonic` | pass |
| Invalid input rejected with a field-specific error | `OnboardingStateValidationTest.field specific errors name the offending field` | pass |
| Boundary lengths and control characters rejected | `OnboardingStateValidationTest.entry point boundary`, `route boundary`, `controls rejected` | pass |
| Backend HTTP/transport failures mapped to actionable kinds | `OnboardingFailureTest.http statuses map to actionable kinds`, `throwable mapping covers validation and malformed payloads` | pass |
| Retry stops at the attempt cap and backoff is bounded | `OnboardingFailureTest.retry stops at max attempts`, `backoff is bounded` | pass |
| Offline completion is never shown as completed | `OnboardingSyncPolicyTest.offline completion is queued and never displayed as completed` | pass |
| Stale rows cannot regress completed state | `OnboardingReconcilerTest.stale active row never regresses completed state` | pass |

## Feature-to-evidence map

| Feature | Evidence |
| --- | --- |
| MP-0001 entry/branding | `WelcomeScreen` review; no automated UI test |
| MP-0002 persistence | `OnboardingStateValidationTest` (14 cases), migration `20261206000300_onboarding_state.sql` |
| MP-0003 backend contract | `OnboardingFailureTest` (8 cases) |
| MP-0004 permissions/authorization | `OnboardingAuthorizationTest` (3 cases), `tools/validate-rls.mjs` |
| MP-0005 validation | `OnboardingStateValidationTest` (14 cases) |
| MP-0006 error/offline states | `OnboardingSyncPolicyTest` (11 cases) |
| MP-0007 realtime/background | `OnboardingReconcilerTest` (8 cases); realtime and WorkManager not JVM-tested |
| MP-0008 accessibility/localization | static audit only; no screenshot or device evidence |
| MP-0009 security/audit | `docs/SECURITY_ONBOARDING.md`, `tools/validate-rls.mjs` (21 checks); migration not applied live |

## Evidence gaps

- No instrumented/Compose UI test and no device screenshot.
- No live Supabase project, so RLS denial, realtime scoping and the audit trigger
  are validated statically only.
- The evidence index is maintained by hand; a failing run is not detected by this
  document itself, only by CI.

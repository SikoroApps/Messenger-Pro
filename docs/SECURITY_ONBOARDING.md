# Onboarding security, privacy and abuse resistance (MP-0009)

Status: threat model documented and the server-side audit migration is added, but
the migration has **not** been applied to a live Supabase project. No live RLS,
realtime-scoping or multi-account denial has been exercised. See the residual
risks at the end.

## Scope

- `public.onboarding_state` (welcome-seen flag, entry point, navigation route,
  lifecycle, timestamps).
- `OnboardingAuthorization` and `OnboardingStateValidation` client guards.
- The owner-scoped Supabase Realtime subscription.
- The offline completion queue and its WorkManager retry.
- The new `public.onboarding_audit_events` append-only trail.

Out of scope: message content, media, AI prompts, phone/OTP transport security.

## Assets

- Ownership identity of an onboarding row (`user_id`).
- Onboarding lifecycle (`active`, `completed`, `deleted`) and route hints.
- Integrity of the audit trail.

No phone number, display name, avatar URL, OTP code or welcome text is stored in
the audit trail.

## Trust boundaries

1. The Android client is untrusted. It may be modified, rooted or scripted.
2. PostgREST and Realtime are authoritative. Row Level Security plus table
   grants are the real boundary; `OnboardingAuthorization` is defense in depth.
3. The audit trigger runs in the database, not in the client, so a modified app
   cannot skip or forge audit rows.

## Threats, mitigations and residual risk

| # | Threat | Mitigation | Residual risk |
| --- | --- | --- | --- |
| 1 | IDOR: read or write another user's onboarding row | Own-row RLS select/insert/update/delete policies; `force row level security`; public/anon privileges revoked; authenticated granted only the four own-row operations; client guard rejects mismatched or blank actors | Policies are validated statically, not against a live database |
| 2 | Replayed or stale write regresses `completed` to `active` | Monotonic `canTransition` check; `OnboardingReconciler` keeps the newest row and never regresses completed state; the audit trigger records the transition | Clock skew or identical timestamps fall back to deterministic tie-breaks |
| 3 | Realtime eavesdropping on another user's onboarding row | The channel is filtered to the caller's own row and RLS applies to realtime delivery | No live two-account realtime test |
| 4 | Tampering with the offline completion queue on a compromised device | A queued completion is never presented as complete until the server accepts it; local state is advisory only | A rooted device can change what its own UI shows; the server stays authoritative |
| 5 | Audit trail leaks personal data | The audit table stores only `user_id`, `action`, `from_lifecycle`, `to_lifecycle`, `created_at`; clients cannot insert, update or delete; the trigger runs `SECURITY DEFINER` with a pinned `search_path` | `user_id` is pseudonymous but still linkable; no retention/rotation job yet |
| 6 | Enumeration or abuse through onboarding writes | Text columns have `char_length` caps; repeated invalid submissions are rate-limited client-side; failures use generic user-facing messages | There is no dedicated server-side rate limit beyond the auth provider |
| 7 | Log injection into the audit trail | `action` and lifecycle columns are constrained to a fixed vocabulary by check constraints | None known |

## Verification evidence

- `tools/validate-rls.mjs`: 21 static checks over three migrations, including
  audit-table RLS, own-row select policy, append-only privileges,
  `SECURITY DEFINER` with a pinned `search_path`, the trigger shape and the
  absence of sensitive payload columns.
- `OnboardingAuthorizationTest`: negative cases for cross-owner, blank and
  anonymous actors, and for non-monotonic lifecycle transitions.
- `OnboardingStateValidationTest`: length/format bounds on the persisted fields.

## Residual risks and open work

- The audit migration and the onboarding RLS policies are **not** applied or
  denial-tested against a live Supabase project in this repository.
- No two-account realtime scoping test exists.
- No audit retention or deletion policy is implemented.
- Device compromise and rooted-device tampering are out of the app's control.
- These gaps are why MP-0009 is `IMPLEMENTED`, not `TESTED` or `VERIFIED`.

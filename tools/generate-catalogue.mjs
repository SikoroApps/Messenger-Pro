#!/usr/bin/env node
/**
 * Messenger Pro feature catalogue generator.
 *
 * The catalogue is intentionally explicit: 10 phases x 10 capability
 * categories x 10 implementation aspects = exactly 1,000 features.
 * The generated JSON is the authoritative registry; this file is the
 * reviewable source matrix used to produce it.
 *
 * Run: node tools/generate-catalogue.mjs
 */
import { mkdirSync, writeFileSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), "..");

const phases = [
  {
    id: 1,
    name: "Identity & Onboarding",
    goal: "A trustworthy first run: phone identity, SMS verification, profile, contacts permission and account recovery.",
    priority: "P0",
    categories: [
      ["welcome", "Brand and welcome experience", "Introduce Messenger Pro and route new, returning and recovering users to the right entry point.", "welcome screen", "onboarding state", "first-run introduction and entry points", "a confusing first launch"],
      ["country", "Country and calling-code selection", "Let users choose a country and international calling code with accurate formatting.", "country picker", "country selection", "international number formatting", "the wrong country code being applied"],
      ["phone", "Phone-number entry and validation", "Collect and normalize a phone number before requesting an SMS challenge.", "phone entry screen", "phone number draft", "E.164 normalization and validation", "invalid or spoofed phone numbers"],
      ["sms", "SMS OTP delivery", "Request a genuine SMS one-time code from the configured provider.", "OTP delivery status", "OTP challenge", "provider-backed SMS dispatch", "SMS delivery failures"],
      ["otp", "OTP verification and retry", "Verify the SMS code, enforce attempt limits and support safe retry.", "OTP verification screen", "verification attempt", "secure token verification and retry", "brute-force or replay attempts"],
      ["profile", "Profile creation", "Create the display name and avatar that identify the user across the app.", "profile setup", "user profile", "display name and avatar setup", "impersonation and unsafe profile content"],
      ["discovery", "Contact permission and discovery", "Ask for contacts permission and match registered users without leaking address books.", "contact discovery screen", "contact match", "permission-aware contact matching", "address-book privacy leaks"],
      ["device", "Device and session onboarding", "Register the current device as a manageable session and explain trusted access.", "device registration", "device session", "trusted device setup", "stolen or hijacked sessions"],
      ["personalize", "Theme, language and accessibility onboarding", "Capture first-run appearance, language and accessibility preferences.", "appearance setup", "user preference", "first-run personalization", "an inaccessible default UI"],
      ["recovery", "Account recovery and re-onboarding", "Restore access safely when a phone number, device or session changes.", "recovery flow", "recovery request", "safe account restoration", "account takeover through recovery"],
    ],
  },
  {
    id: 2,
    name: "Messaging Core",
    goal: "Real, ordered, honest one-to-one and group messaging with rich message actions.",
    priority: "P0",
    categories: [
      ["direct", "One-to-one conversations", "Create and maintain private direct threads with correct ordering and membership.", "direct chat", "direct conversation", "private thread creation and ordering", "messages crossing between threads"],
      ["group", "Group conversations", "Create groups with accurate membership, metadata and shared history.", "group chat", "group conversation", "membership and group metadata", "unauthorized access to group history"],
      ["compose", "Message composition", "Compose text and attach content with safe drafts and clear send affordances.", "composer", "message draft", "text entry, attachment selection and send", "lost drafts or accidental sends"],
      ["render", "Message rendering and history", "Render a stable, paginated timeline that matches server order.", "message timeline", "message page", "ordered rendering and pagination", "missing, duplicated or reordered messages"],
      ["mutate", "Replies, edits and deletions", "Support reply threading, edits and deletions with visible revision history.", "message actions", "message revision", "reply threading and safe mutation", "silently tampered message history"],
      ["engage", "Reactions, stars and pins", "Add lightweight reactions, personal stars and conversation pins.", "message engagement bar", "reaction", "lightweight message engagement", "reaction spam or confusing pin state"],
      ["media", "Media attachments", "Share images, video and documents through authorized storage access.", "attachment picker", "media attachment", "image, video and document sharing", "malicious or oversized files"],
      ["voice", "Voice messages", "Record, preview, send and play voice notes with honest duration and upload state.", "voice recorder", "voice note", "record, preview and playback", "exposed or accidentally retained recordings"],
      ["receipts", "Delivery, read and typing states", "Show only receipt and typing states that the backend can actually prove.", "message status row", "message receipt", "honest delivery and presence feedback", "false delivery or read claims"],
      ["organize", "Search, archive and mute", "Search message history and organize conversations with archive, pin and mute.", "chat organization", "conversation preference", "retrieval and inbox control", "search results leaking across private threads"],
    ],
  },
  {
    id: 3,
    name: "Rich Messaging & Communities",
    goal: "Expressive messaging, consent-based sharing, channels, communities and group governance.",
    priority: "P1",
    categories: [
      ["stickers", "Stickers and GIFs", "Provide curated sticker packs and GIF search without unsafe remote content.", "sticker and GIF picker", "sticker pack", "expressive media sharing", "offensive or unlicensed content"],
      ["share", "Location and contact sharing", "Share location or contact cards only with explicit consent and clear expiry.", "share sheet", "shared location", "consent-based location and contact cards", "location stalking or contact exposure"],
      ["scheduled", "Scheduled messages", "Schedule messages for a chosen time with visible pending and cancellation state.", "schedule composer", "scheduled message", "time-based delivery", "messages sent at the wrong time"],
      ["broadcast", "Broadcast lists", "Send one-to-many updates without exposing recipients to each other.", "broadcast composer", "broadcast list", "private one-to-many delivery", "recipient-list exposure"],
      ["channels", "Channels", "Publish one-way updates with subscriber counts and controlled posting rights.", "channel view", "channel", "one-way publishing and subscription", "unauthorized posting to a channel"],
      ["communities", "Communities", "Group related channels and groups into discoverable, moderated communities.", "community hub", "community", "community discovery and structure", "unsafe discovery or unmoderated spaces"],
      ["moderation", "Community moderation", "Give moderators report review, removal and restriction tools with an audit trail.", "moderation console", "moderation action", "report, remove and restrict", "abuse or moderator overreach"],
      ["invites", "Group invitations and join links", "Invite members through controlled links with expiry and revocation.", "invite flow", "invite link", "controlled group joining", "join-link leakage"],
      ["roles", "Group roles and permissions", "Assign owner, admin and member powers with server-enforced boundaries.", "member management", "role assignment", "admin and member powers", "privilege escalation"],
      ["forward", "Message forwarding and sharing", "Forward messages to permitted destinations with clear forwarded context.", "forward sheet", "forwarded message", "controlled redistribution", "loss of context or private-content leakage"],
    ],
  },
  {
    id: 4,
    name: "Contacts, Presence & Privacy",
    goal: "Contact discovery, opt-in presence, activity history, hidden chats and a genuine private vault.",
    priority: "P0",
    categories: [
      ["directory", "Contact directory", "Browse, search, favorite and organize discovered contacts.", "contacts list", "contact", "contact search and organization", "contact enumeration"],
      ["profiles", "Contact profiles and actions", "View a contact profile and perform message, call, favorite, hide and block actions.", "contact profile", "contact profile", "contact viewing and management", "harassment through profile actions"],
      ["presence", "Presence status", "Publish and display online, available, busy, in-call and last-seen state within privacy limits.", "presence indicator", "presence state", "online and availability display", "unwanted tracking"],
      ["presenceNotify", "Presence notifications", "Let users follow selected contacts' online and offline events without spam.", "presence alerts", "presence subscription", "opt-in activity alerts", "notification spam"],
      ["presenceHistory", "Presence history", "Record and display opt-in online/offline sessions and daily, weekly and monthly summaries.", "activity timeline", "presence event", "opt-in activity reports", "surveillance of another person"],
      ["hiddenChats", "Hidden chats", "Hide selected conversations behind PIN or biometric authentication.", "private folder", "hidden conversation", "PIN and biometric concealment", "shoulder surfing or forced disclosure"],
      ["hiddenContacts", "Hidden contacts", "Conceal selected contacts and restore them only after authentication.", "private contacts", "hidden contact", "concealed contact management", "coercive access to private contacts"],
      ["vault", "Private vault", "Store private messages, notes, photos and documents in encrypted, access-controlled storage.", "vault", "vault item", "encrypted private storage", "theft of private data"],
      ["blocking", "Blocking and abuse controls", "Block, unblock and restrict users with immediate effect across chat, calls and presence.", "safety actions", "block record", "immediate personal protection", "retaliation after blocking"],
      ["privacy", "Privacy settings and consent", "Expose granular controls for presence, receipts, history, discovery and hidden content.", "privacy center", "privacy preference", "granular consent management", "dark patterns or accidental oversharing"],
    ],
  },
  {
    id: 5,
    name: "Calls & Real-time Media",
    goal: "Real WebRTC voice and video calls with signaling, device control, resilience and diagnostics.",
    priority: "P1",
    categories: [
      ["voice", "Voice call setup", "Start, receive and answer one-to-one audio calls through real signaling.", "voice call screen", "voice call", "start and answer audio calls", "failed or phantom connections"],
      ["video", "Video call setup", "Start, receive and answer one-to-one video calls with explicit camera consent.", "video call screen", "video call", "start and answer video calls", "unwanted camera exposure"],
      ["signaling", "Call signaling", "Exchange authenticated WebRTC offers, answers and ICE candidates.", "signaling layer", "call signal", "WebRTC offer/answer exchange", "call hijacking"],
      ["controls", "Call controls", "Mute, unmute, switch camera, enable speaker and end calls predictably.", "in-call toolbar", "call control", "mute, camera and speaker control", "stuck microphone or camera"],
      ["lifecycle", "Call lifecycle and history", "Model ringing, accepted, connected, missed, declined and ended states in call history.", "call history", "call record", "ringing, connected and ended states", "phantom or missing call records"],
      ["resilience", "Network resilience", "Survive network changes and reconnect without pretending a dead call is live.", "connection status", "network transition", "reconnect and graceful degradation", "dropped or zombie calls"],
      ["turn", "STUN and TURN configuration", "Configure ICE servers securely for reliable NAT traversal.", "connectivity config", "ICE server", "NAT traversal", "exposed TURN credentials"],
      ["groupCalls", "Group calls", "Support multi-party audio and video rooms with participant state.", "group call room", "group call", "multi-party audio and video", "uninvited participants"],
      ["devices", "Camera and media devices", "Handle camera, microphone and speaker selection with runtime permissions.", "device controls", "media device", "camera, microphone and speaker handling", "permission abuse or device conflicts"],
      ["quality", "Call quality and diagnostics", "Measure latency, jitter, packet loss and connection quality with actionable diagnostics.", "quality panel", "quality sample", "measurement and troubleshooting", "misleading call-quality metrics"],
    ],
  },
  {
    id: 6,
    name: "AI Assistant",
    goal: "A real multi-turn assistant with streaming, tools, documents, vision, web research and user-controlled memory.",
    priority: "P1",
    categories: [
      ["chat", "AI chat experience", "Converse with the assistant in multi-turn threads with clear model and error state.", "AI assistant", "AI turn", "multi-turn conversation", "hallucinated or misleading answers"],
      ["manage", "AI conversation management", "Create, rename, pin, archive, search and delete AI conversations.", "AI history", "AI conversation", "conversation lifecycle management", "accidental loss of history"],
      ["stream", "Streaming responses", "Stream model output incrementally with stop, retry and finalization controls.", "streaming message", "stream", "incremental token rendering", "stuck or duplicated streams"],
      ["writing", "Writing and translation tools", "Rewrite, translate, summarize and adjust tone through explicit prompt actions.", "prompt actions", "writing task", "rewrite, translate and summarize", "meaning drift or mistranslation"],
      ["code", "Code and reasoning assistance", "Generate, explain and review code with visible reasoning and safety warnings.", "code assistant", "code answer", "code generation and analysis", "unsafe or non-compiling code"],
      ["docs", "Document analysis", "Upload documents for extraction, summarization and question answering.", "document workspace", "document", "document extraction and summarization", "leakage of confidential documents"],
      ["vision", "Image understanding", "Analyze, describe, OCR and question images through vision-capable models.", "vision workspace", "image analysis", "image description and extraction", "sensitive image exposure"],
      ["web", "Web research and citations", "Run real web searches and return answer text with verifiable source links.", "research panel", "web source", "real search with citations", "fabricated or stale sources"],
      ["memory", "AI memory and personalization", "Store user-approved memories and personalization instructions with inspect/edit/delete control.", "memory settings", "memory item", "user-controlled context", "privacy erosion through memory"],
      ["aiPrivacy", "AI history, export and privacy", "Export, delete and audit AI data with clear retention disclosure.", "AI data controls", "AI data export", "portability and deletion", "retained prompts or forgotten deletions"],
    ],
  },
  {
    id: 7,
    name: "AI Model Router & Generation",
    goal: "A remotely configurable 20-slot free-model pool with health checks, transparent fallback and real image generation.",
    priority: "P1",
    categories: [
      ["registry", "20-slot model registry", "Maintain ten primary and ten fallback free-model slots that can change without an APK update.", "model registry", "model slot", "primary and fallback configuration", "unverified or dead models"],
      ["health", "Model health checks", "Probe provider availability and model capability before routing work.", "health dashboard", "health probe", "availability detection", "models reported healthy when they are not"],
      ["fallback", "Automatic fallback", "Switch models automatically on rate limits, quota, timeouts, errors and capability mismatch.", "router timeline", "fallback attempt", "transparent model switching", "silent quality degradation"],
      ["quota", "Quota and rate-limit handling", "Classify quota events, apply cooldowns and preserve the prompt for retry.", "quota monitor", "quota event", "cooldown and retry", "quota exhaustion or lost prompts"],
      ["routing", "Task-aware routing", "Select models by task, modality, context size and policy rather than a single default.", "routing policy", "routing decision", "task-to-model matching", "using the wrong model for the task"],
      ["compatibility", "Vision and context compatibility", "Check image support, context length and output limits before dispatch.", "capability matrix", "model capability", "image and context checks", "truncated prompts or rejected images"],
      ["latency", "Latency and cooldown", "Track response latency and prefer fast healthy models while respecting cooldowns.", "latency panel", "latency sample", "fast-path model selection", "slow or hanging responses"],
      ["failures", "Failure reporting and recovery", "Classify failures and give the user a truthful explanation plus a recovery action.", "failure report", "failure record", "failure classification and recovery", "silently lost AI requests"],
      ["images", "Image generation", "Generate real images through a configured image service and label the producing model.", "image studio", "generated image", "text-to-image creation", "fake images presented as AI output"],
      ["library", "Generated media library", "Save, share, regenerate and delete generated images with provenance.", "generated library", "generated asset", "asset lifecycle management", "orphaned or misattributed files"],
    ],
  },
  {
    id: 8,
    name: "AI Studio & Cloud Builds",
    goal: "Turn an app brief into a native Kotlin/Compose project, build it in GitHub Actions and return a verified APK.",
    priority: "P2",
    categories: [
      ["intake", "App idea intake", "Capture a user's app idea, constraints, screens and must-have features.", "AI Studio prompt", "app brief", "structured idea capture", "vague or contradictory briefs"],
      ["planning", "Requirements and app planning", "Turn the brief into an explicit plan, file tree and acceptance criteria before code generation.", "app plan", "build plan", "structured specification", "missing scope or invented requirements"],
      ["kotlin", "Kotlin project generation", "Generate a native Kotlin project with a valid package, manifest and module layout.", "source generator", "generated project", "native project scaffolding", "broken or non-native projects"],
      ["compose", "Jetpack Compose screen generation", "Generate Compose screens and navigation that match the approved plan.", "screen generator", "generated screen", "Compose UI creation", "non-compiling or inaccessible UI"],
      ["resources", "Resources and launcher icons", "Generate strings, themes, vector assets and adaptive launcher icons.", "asset generator", "app resource", "branding and manifest assets", "invalid or missing resources"],
      ["gradle", "Dependency and Gradle configuration", "Pin compatible Android Gradle Plugin, Kotlin, Compose and library versions.", "build config", "module config", "reproducible dependencies", "dependency conflicts"],
      ["checks", "Code checks and repair", "Run compile, lint and test checks and repair failures before declaring success.", "repair loop", "check result", "compile and lint feedback", "silent breakage"],
      ["actions", "Build queue and GitHub Actions", "Run Android compilation in GitHub Actions even when the phone is offline.", "cloud build pipeline", "build job", "remote Android compilation", "stuck or duplicated builds"],
      ["logs", "Build logs, cancellation and retry", "Stream logs, support cancellation and retry with a clear failure reason.", "build console", "build log", "observable build control", "lost diagnostics"],
      ["artifacts", "APK artifacts and source export", "Expose only verified artifacts and allow source download for generated apps.", "artifact center", "APK artifact", "downloadable verified builds", "claiming an APK that does not exist"],
    ],
  },
  {
    id: 9,
    name: "Security & Trust",
    goal: "Server-enforced authorization, secret protection, abuse prevention, auditability and user data rights.",
    priority: "P0",
    categories: [
      ["auth", "Authentication security", "Secure phone authentication, token handling and re-authentication for sensitive actions.", "auth boundary", "auth event", "secure sign-in", "credential theft or session fixation"],
      ["sessions", "Session and device management", "List, revoke and audit signed-in devices and sessions.", "device list", "session", "revoke and audit devices", "persistent intruder access"],
      ["rls", "Row Level Security", "Enforce per-row authorization for every user-owned and conversation-owned table.", "database policy", "policy", "per-row authorization", "cross-tenant data leaks"],
      ["encryption", "Encryption and key management", "Protect data in transit and at rest and define key rotation for the private vault.", "crypto boundary", "key", "protect data at rest and in transit", "key compromise"],
      ["secrets", "Secret and API key protection", "Keep provider keys in server-side secrets and never in the APK or repository.", "secret store", "secret", "server-side credentials", "key exposure through reverse engineering"],
      ["otpAbuse", "OTP abuse prevention", "Rate-limit, monitor and block SMS pumping and OTP brute force.", "abuse controls", "OTP attempt", "rate limiting and fraud detection", "SMS bombing or toll fraud"],
      ["moderation", "Content moderation and reporting", "Provide reporting, triage, removal and appeal paths for abusive content.", "report flow", "report", "community safety operations", "unreviewed abuse or over-removal"],
      ["audit", "Audit logging", "Record security-relevant actions in a tamper-evident, privacy-aware log.", "audit log", "audit entry", "activity traceability", "untraceable privileged actions"],
      ["dataRights", "Data export and deletion", "Let users export and delete their data with verifiable completion.", "data controls", "data request", "portability and erasure", "incomplete deletion"],
      ["compliance", "Compliance and transparency", "Publish accurate privacy, encryption, retention and AI limitation disclosures.", "trust center", "policy acknowledgment", "clear disclosures", "misrepresentation of security claims"],
    ],
  },
  {
    id: 10,
    name: "Offline, Quality & Scale",
    goal: "Useful offline behavior, honest synchronization, performance, observability, admin operations and release evidence.",
    priority: "P2",
    categories: [
      ["cache", "Offline cache", "Read previously loaded conversations, contacts and media without a network.", "offline cache", "cached record", "offline read access", "stale or cross-account data"],
      ["outbox", "Outbox and synchronization", "Queue drafts and actions, replay them idempotently and show honest pending state.", "sync queue", "queued action", "reliable replay", "duplicate or lost sends"],
      ["downloads", "Media download management", "Control download quality, storage use and cleanup for cached media.", "download manager", "media download", "controlled storage use", "storage exhaustion"],
      ["performance", "Performance and startup", "Meet startup, frame-time, list-scroll and memory budgets on low-end devices.", "performance budget", "frame and time sample", "fast responsive UX", "jank or slow cold start"],
      ["reliability", "Reliability and crash handling", "Contain crashes, preserve drafts and report actionable diagnostics.", "crash boundary", "crash report", "graceful failure", "data loss after a crash"],
      ["observability", "Observability and analytics", "Collect privacy-safe metrics, traces and logs for real operational insight.", "telemetry pipeline", "telemetry event", "actionable monitoring", "privacy-invasive analytics"],
      ["accessibility", "Accessibility and localization", "Ship inclusive, translated, RTL-ready and screen-reader-friendly experiences.", "accessibility layer", "locale string", "inclusive use", "excluded users"],
      ["admin", "Admin and moderation console", "Give operators scoped tools for support, moderation, model health and feature flags.", "admin console", "admin action", "operational control", "privilege abuse"],
      ["scale", "Scalability and cost controls", "Plan capacity, quotas, caching and alerts so growth stays sustainable.", "capacity plan", "usage metric", "sustainable growth", "runaway infrastructure cost"],
      ["release", "Release quality and verification", "Gate releases on real tests, signed builds, migrations and evidence.", "release gate", "release candidate", "evidence-based shipping", "false completion claims"],
    ],
  },
];

const aspects = [
  {
    key: "ui",
    label: "Screen and navigation",
    purpose: "Provide a discoverable, coherent screen and navigation experience.",
    description: (c) =>
      `Implement the ${c.surface} for ${c.name.toLowerCase()}, covering ${c.capability}. The screen must expose a clear primary action, show the current state, and fit the app-wide navigation model.`,
    acceptance: (c) => [
      `${c.surface} is reachable from the expected entry point and can be exited without losing unsaved state.`,
      `The ${c.name.toLowerCase()} UI renders loading, empty, success, error and permission-denied states.`,
      `Navigation, back behavior and deep links preserve the ${c.entity} context.`,
    ],
    security: (c) => [
      `Do not display sensitive ${c.entity} data before authorization completes.`,
      `Hide private ${c.entity} content from the recents/app-switcher preview where required.`,
    ],
    platform: "android",
  },
  {
    key: "data",
    label: "Data model and persistence",
    purpose: "Define durable, queryable storage for the capability.",
    description: (c) =>
      `Model ${c.entity} for ${c.name.toLowerCase()} in Supabase/PostgreSQL, with a local encrypted cache where offline access is required. Include ownership, timestamps, lifecycle state and relationships needed by ${c.capability}.`,
    acceptance: (c) => [
      `Schema covers every field required by the ${c.name.toLowerCase()} acceptance criteria and declares nullability and defaults explicitly.`,
      `Migrations are idempotent and include indexes for the documented ${c.entity} access paths.`,
      `Local cache and remote schema remain compatible across app upgrades.`,
    ],
    security: (c) => [
      `Apply least-privilege column access and never store secrets in plaintext.`,
      `Define retention and deletion behavior for ${c.entity}.`,
    ],
    platform: "supabase",
  },
  {
    key: "backend",
    label: "Backend contract and integration",
    purpose: "Integrate the real backend contract, never a mocked success path.",
    description: (c) =>
      `Implement the Supabase-backed service contract for ${c.capability}, including request and response validation, idempotency and observable failure modes. No fake success response is permitted.`,
    acceptance: (c) => [
      `The ${c.name.toLowerCase()} flow performs a real Supabase Auth, Database, Storage or Edge Function call.`,
      `Timeouts, non-2xx responses and malformed payloads surface actionable errors.`,
      `Retries are idempotent and do not duplicate ${c.entity} records.`,
    ],
    security: () => [
      `All privileged operations run server-side or under Row Level Security.`,
      `Never ship service-role keys or private provider keys inside the Android APK.`,
    ],
    platform: "supabase",
  },
  {
    key: "permissions",
    label: "Permissions, roles and authorization",
    purpose: "Enforce authorization and platform permissions.",
    description: (c) =>
      `Define who may perform ${c.capability}, covering Android runtime permissions, Supabase Row Level Security and role checks. Denials must be explicit and recoverable.`,
    acceptance: (c) => [
      `Unauthorized actors cannot read or mutate ${c.entity} through the API, UI or a deep link.`,
      `Android permission rationales explain why each sensitive permission is needed.`,
      `Role or permission changes take effect without requiring a reinstall.`,
    ],
    security: () => [
      `Default deny and grant only the minimum permission required.`,
      `Re-check authorization server-side on every mutation, never only in the UI.`,
    ],
    platform: "supabase",
  },
  {
    key: "validation",
    label: "Input validation and edge cases",
    purpose: "Handle invalid, boundary and adversarial input.",
    description: (c) =>
      `Validate ${c.entity} inputs for ${c.name.toLowerCase()} on both client and server, including length, format, encoding, duplicates, boundary values and other edge cases relevant to ${c.capability}.`,
    acceptance: (c) => [
      `Invalid input is rejected with a field-specific message and no partial write of ${c.entity}.`,
      `Boundary values such as empty, maximum length, Unicode and duplicates are covered by tests.`,
      `Server-side validation remains authoritative even if client checks are bypassed.`,
    ],
    security: () => [
      `Sanitize and safely render user content to prevent injection.`,
      `Rate-limit repeated invalid or abusive submissions.`,
    ],
    platform: "android",
  },
  {
    key: "errors",
    label: "Error, empty and offline states",
    purpose: "Make failure, empty and offline states honest and recoverable.",
    description: (c) =>
      `Design and implement error, empty, offline and degraded states for ${c.name.toLowerCase()}, with a recovery action and no false success. ${capitalize(c.risk)} must be visible to the user and logged for diagnosis when appropriate.`,
    acceptance: (c) => [
      `Every failure path shows a specific message and a retry or repair action.`,
      `Offline behavior never displays queued ${c.entity} as completed.`,
      `Empty states explain what the user can do next.`,
    ],
    security: () => [
      `Error messages must not leak tokens, phone numbers, internal identifiers or stack traces.`,
      `Do not silently drop failed operations.`,
    ],
    platform: "android",
  },
  {
    key: "realtime",
    label: "Real-time and background behavior",
    purpose: "Keep state current without wasting battery or bandwidth.",
    description: (c) =>
      `Implement the realtime, background or scheduled behavior required by ${c.capability}, using Supabase Realtime, WorkManager or server jobs as appropriate. The ${c.surface} must converge to server truth after reconnect.`,
    acceptance: (c) => [
      `Updates arrive without manual refresh when the app is foregrounded.`,
      `Reconnect performs a resync and removes duplicate or stale ${c.entity} state.`,
      `Background work is bounded, cancellable and battery-aware.`,
    ],
    security: (c) => [
      `Realtime channels enforce the same authorization as REST reads.`,
      `Do not broadcast private ${c.entity} data to unauthorized subscribers.`,
    ],
    platform: "supabase",
  },
  {
    key: "a11y",
    label: "Accessibility and localization",
    purpose: "Make the capability usable by everyone and in every supported locale.",
    description: (c) =>
      `Apply accessibility, internationalization and responsive layout requirements to ${c.name.toLowerCase()}, including screen-reader labels, touch targets, contrast, RTL and localized ${c.entity} formatting.`,
    acceptance: (c) => [
      `All interactive elements expose content descriptions and meet minimum touch-target size.`,
      `Layouts survive font scaling, dark mode, RTL and small and large screens.`,
      `User-facing strings are externalized and translated through the shared resource system.`,
    ],
    security: (c) => [
      `Sensitive ${c.entity} values must not be announced in public or lock-screen contexts.`,
      `Accessibility services must not become a covert data-exfiltration path.`,
    ],
    platform: "android",
  },
  {
    key: "security",
    label: "Security, privacy and abuse resistance",
    purpose: "Protect the capability against abuse and data exposure.",
    description: (c) =>
      `Threat-model ${c.name.toLowerCase()} around ${c.risk}. Implement defense in depth across the Android client, Supabase policies, Edge Functions and Storage for ${c.capability}.`,
    acceptance: (c) => [
      `Threats are documented with mitigations and residual risk for ${c.entity}.`,
      `Security-relevant actions are audit logged without sensitive payloads.`,
      `A negative test proves an unauthorized actor is denied.`,
    ],
    security: () => [
      `Use established cryptography and platform secure storage; never invent a custom cipher.`,
      `Do not claim end-to-end encryption unless the full key lifecycle is implemented and verified.`,
    ],
    platform: "shared",
  },
  {
    key: "tests",
    label: "Automated tests and verification evidence",
    purpose: "Prove the capability with repeatable evidence.",
    description: (c) =>
      `Define unit, integration, UI and end-to-end tests for ${c.name.toLowerCase()}. Status remains PLANNED until the suite actually passes and evidence with a run identifier is attached.`,
    acceptance: (c) => [
      `At least one automated test covers the primary ${c.capability} success path.`,
      `Negative tests cover denial, invalid input and backend failure.`,
      `Evidence records the test name, run date, environment and result.`,
    ],
    security: () => [
      `Tests use synthetic data and never real user secrets.`,
      `Security tests fail closed if the test identity is misconfigured.`,
    ],
    platform: "shared",
  },
];

const phaseGate = (phaseId) => {
  if (phaseId === 1) return [];
  const previous = phaseId - 2;
  const lastCategory = phases[previous].categories[9];
  const number = previous * 100 + 10 * 10;
  return [featureId(number)];
};

const featureId = (number) => `MP-${String(number).padStart(4, "0")}`;
const capitalize = (value) => value.charAt(0).toUpperCase() + value.slice(1);

const features = [];
let counter = 1;

for (const phase of phases) {
  if (phase.categories.length !== 10) {
    throw new Error(`Phase ${phase.id} must have exactly 10 categories`);
  }
  for (let categoryIndex = 0; categoryIndex < phase.categories.length; categoryIndex += 1) {
    const [key, name, summary, surface, entity, capability, risk] = phase.categories[categoryIndex];
    const category = { key, name, summary, surface, entity, capability, risk };
    const categoryIds = [];

    for (const aspect of aspects) {
      const id = featureId(counter);
      categoryIds.push(id);
      const previousInCategory = categoryIds.slice(0, -1);
      let dependencies = [];

      if (aspect.key === "ui") {
        dependencies = phaseGate(phase.id);
      } else if (aspect.key === "tests") {
        dependencies = [...previousInCategory];
      } else if (aspect.key === "security") {
        dependencies = categoryIds.filter((_, index) => ["backend", "permissions"].includes(aspects[index].key));
      } else {
        dependencies = previousInCategory.slice(-1);
      }

      features.push({
        id,
        name: `${name} — ${aspect.label}`,
        phase: { id: phase.id, name: phase.name },
        category: { key, name },
        aspect: { key: aspect.key, label: aspect.label },
        summary,
        purpose: aspect.purpose,
        description: aspect.description(category),
        acceptanceCriteria: aspect.acceptance(category),
        dependencies: [...new Set(dependencies)],
        securityRequirements: aspect.security(category),
        platform: aspect.platform,
        priority: phase.priority,
        status: "PLANNED",
        testStatus: "NOT RUN",
        evidence: null,
      });
      counter += 1;
    }
  }
}

// ---------------------------------------------------------------------------
// Honest status overrides for the foundation slice.
//
// Only features with a real code path in this repository are marked beyond
// PLANNED. Nothing is marked TESTED until the CI run that exercises the test
// has passed, and nothing is marked VERIFIED LIVE until the configured
// Supabase project has been exercised with recorded evidence.
// ---------------------------------------------------------------------------
const CI_RUN = "https://github.com/SikoroApps/Messenger-Pro/actions/runs/47645539497";

const statusOverrides = {
  "MP-0001": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/ui/screens/WelcomeScreen.kt",
      "app/src/main/java/com/sikoro/messengerpro/MessengerProApp.kt",
    ],
  },
  "MP-0002": {
    status: "TESTED",
    testStatus: "PASSED",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingState.kt",
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingRepository.kt",
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingStateStore.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/OnboardingViewModel.kt",
      "app/src/main/java/com/sikoro/messengerpro/MessengerProApplication.kt",
      "app/src/test/java/com/sikoro/messengerpro/data/OnboardingStateValidationTest.kt",
      "supabase/migrations/20261206000300_onboarding_state.sql",
      "https://github.com/SikoroApps/Messenger-Pro/actions/runs/47672774734",
    ],
  },
  "MP-0003": {
    status: "TESTED",
    testStatus: "PASSED",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingRepository.kt",
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingFailure.kt",
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingRetry.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/OnboardingViewModel.kt",
      "app/src/test/java/com/sikoro/messengerpro/data/OnboardingFailureTest.kt",
      "supabase/migrations/20261206000300_onboarding_state.sql",
      "https://github.com/SikoroApps/Messenger-Pro/actions/runs/47673632632",
    ],
  },
  "MP-0004": {
    status: "TESTED",
    testStatus: "PASSED",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingAuthorization.kt",
      "app/src/main/java/com/sikoro/messengerpro/util/PermissionRationales.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/components/PermissionRationaleDialog.kt",
      "app/src/test/java/com/sikoro/messengerpro/data/OnboardingAuthorizationTest.kt",
      "app/src/test/java/com/sikoro/messengerpro/util/PermissionRationalesTest.kt",
      "supabase/migrations/20261206000400_onboarding_state_permissions.sql",
      "tools/validate-rls.mjs",
      "https://github.com/SikoroApps/Messenger-Pro/actions/runs/47675700024",
    ],
  },
  "MP-0005": {
    status: "TESTED",
    testStatus: "PASSED",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingState.kt",
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingRateLimiter.kt",
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingRepository.kt",
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingFailure.kt",
      "app/src/test/java/com/sikoro/messengerpro/data/OnboardingStateValidationTest.kt",
      "https://github.com/SikoroApps/Messenger-Pro/actions/runs/47677010578",
    ],
  },
  "MP-0006": {
    status: "TESTED",
    testStatus: "PASSED",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingSyncState.kt",
      "app/src/main/java/com/sikoro/messengerpro/data/PendingOnboardingCompletionStore.kt",
      "app/src/main/java/com/sikoro/messengerpro/data/NetworkStatus.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/OnboardingViewModel.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/components/OnboardingSyncBanner.kt",
      "app/src/test/java/com/sikoro/messengerpro/data/OnboardingSyncPolicyTest.kt",
      "https://github.com/SikoroApps/Messenger-Pro/actions/runs/47678438018",
    ],
  },
  "MP-0007": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingRepository.kt",
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingReconciler.kt",
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingCompletionWorker.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/OnboardingViewModel.kt",
      "app/src/test/java/com/sikoro/messengerpro/data/OnboardingReconcilerTest.kt",
      "https://github.com/SikoroApps/Messenger-Pro/actions/runs/47679764507",
    ],
  },
  "MP-0008": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/ui/screens/WelcomeScreen.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/screens/AuthScreens.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/screens/ProfileSetupScreen.kt",
      "app/src/main/java/com/sikoro/messengerpro/MessengerProApp.kt",
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingSyncState.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/components/OnboardingSyncBanner.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/components/PermissionRationaleDialog.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/components/Common.kt",
      "app/src/main/res/values/strings.xml",
      "app/src/test/java/com/sikoro/messengerpro/data/OnboardingSyncPolicyTest.kt",
    ],
  },
  "MP-0009": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: [
      "docs/SECURITY_ONBOARDING.md",
      "supabase/migrations/20261206000500_onboarding_audit.sql",
      "tools/validate-rls.mjs",
      "app/src/main/java/com/sikoro/messengerpro/data/OnboardingAuthorization.kt",
      "app/src/test/java/com/sikoro/messengerpro/data/OnboardingAuthorizationTest.kt",
    ],
  },
  "MP-0010": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: [
      "docs/VERIFICATION_ONBOARDING.md",
      "app/src/test/java/com/sikoro/messengerpro/data/OnboardingStateValidationTest.kt",
      "app/src/test/java/com/sikoro/messengerpro/data/OnboardingFailureTest.kt",
      "app/src/test/java/com/sikoro/messengerpro/data/OnboardingAuthorizationTest.kt",
      "app/src/test/java/com/sikoro/messengerpro/data/OnboardingSyncPolicyTest.kt",
      "app/src/test/java/com/sikoro/messengerpro/data/OnboardingReconcilerTest.kt",
      "https://github.com/SikoroApps/Messenger-Pro/actions/runs/47697297482",
    ],
  },
  "MP-0011": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/ui/screens/AuthScreens.kt",
      "app/src/main/java/com/sikoro/messengerpro/util/Countries.kt",
    ],
  },
  "MP-0021": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/ui/screens/AuthScreens.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/AuthViewModel.kt",
    ],
  },
  "MP-0023": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["app/src/main/java/com/sikoro/messengerpro/data/AuthRepository.kt"],
  },
  "MP-0025": {
    status: "TESTED",
    testStatus: "PASSED",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/util/PhoneNumbers.kt",
      "app/src/test/java/com/sikoro/messengerpro/util/PhoneNumbersTest.kt",
      CI_RUN,
    ],
  },
  "MP-0026": {
    status: "TESTED",
    testStatus: "PASSED",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/data/UserFacingError.kt",
      "app/src/test/java/com/sikoro/messengerpro/data/UserFacingErrorTest.kt",
      CI_RUN,
    ],
  },
  "MP-0030": {
    status: "IN PROGRESS",
    testStatus: "NOT RUN",
    evidence: [
      "app/src/test/java/com/sikoro/messengerpro/util/PhoneNumbersTest.kt",
      CI_RUN,
    ],
  },
  "MP-0031": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["app/src/main/java/com/sikoro/messengerpro/ui/AuthViewModel.kt"],
  },
  "MP-0033": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["app/src/main/java/com/sikoro/messengerpro/data/AuthRepository.kt"],
  },
  "MP-0041": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["app/src/main/java/com/sikoro/messengerpro/ui/screens/AuthScreens.kt"],
  },
  "MP-0043": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["app/src/main/java/com/sikoro/messengerpro/data/AuthRepository.kt"],
  },
  "MP-0045": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["app/src/main/java/com/sikoro/messengerpro/ui/AuthViewModel.kt"],
  },
  "MP-0046": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["app/src/main/java/com/sikoro/messengerpro/data/UserFacingError.kt"],
  },
  "MP-0051": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/ui/screens/ProfileSetupScreen.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/ProfileSetupViewModel.kt",
    ],
  },
  "MP-0052": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["supabase/migrations/20261206000100_init.sql"],
  },
  "MP-0053": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["app/src/main/java/com/sikoro/messengerpro/data/ProfileRepository.kt"],
  },
  "MP-0054": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["supabase/migrations/20261206000100_init.sql"],
  },
  "MP-0055": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["app/src/main/java/com/sikoro/messengerpro/ui/ProfileSetupViewModel.kt"],
  },
  "MP-0056": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["app/src/main/java/com/sikoro/messengerpro/data/UserFacingError.kt"],
  },
  "MP-0101": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/ui/screens/ChatsScreen.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/ChatsViewModel.kt",
    ],
  },
  "MP-0102": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["supabase/migrations/20261206000100_init.sql"],
  },
  "MP-0103": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/data/ChatRepository.kt",
      "supabase/migrations/20261206000100_init.sql",
    ],
  },
  "MP-0104": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["supabase/migrations/20261206000100_init.sql"],
  },
  "MP-0105": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["app/src/main/java/com/sikoro/messengerpro/ui/ChatsViewModel.kt"],
  },
  "MP-0106": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/ui/ChatsViewModel.kt",
      "app/src/main/java/com/sikoro/messengerpro/data/ChatRepository.kt",
    ],
  },
  "MP-0107": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/data/ChatRepository.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/ChatsViewModel.kt",
    ],
  },
  "MP-0121": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["app/src/main/java/com/sikoro/messengerpro/ui/screens/ChatScreen.kt"],
  },
  "MP-0122": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["supabase/migrations/20261206000100_init.sql"],
  },
  "MP-0123": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["app/src/main/java/com/sikoro/messengerpro/data/ChatRepository.kt"],
  },
  "MP-0124": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["supabase/migrations/20261206000100_init.sql"],
  },
  "MP-0125": {
    status: "TESTED",
    testStatus: "PASSED",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/util/MessageValidation.kt",
      "app/src/test/java/com/sikoro/messengerpro/util/MessageValidationTest.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/ChatViewModel.kt",
      "app/src/main/java/com/sikoro/messengerpro/data/ChatRepository.kt",
      "supabase/migrations/20261206000200_message_validation.sql",
      "https://github.com/SikoroApps/Messenger-Pro/actions/runs/47661742189",
    ],
  },
  "MP-0126": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["app/src/main/java/com/sikoro/messengerpro/ui/ChatViewModel.kt"],
  },
  "MP-0131": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["app/src/main/java/com/sikoro/messengerpro/ui/screens/ChatScreen.kt"],
  },
  "MP-0132": {
    status: "TESTED",
    testStatus: "PASSED",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/data/MessageTimeline.kt",
      "app/src/main/java/com/sikoro/messengerpro/data/ChatRepository.kt",
      "supabase/migrations/20261206000100_init.sql",
      "app/src/test/java/com/sikoro/messengerpro/data/MessageTimelineTest.kt",
      "https://github.com/SikoroApps/Messenger-Pro/actions/runs/47678975058",
    ],
  },
  "MP-0133": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/data/ChatRepository.kt",
      "supabase/migrations/20261206000100_init.sql",
    ],
  },
  "MP-0136": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: ["app/src/main/java/com/sikoro/messengerpro/ui/ChatViewModel.kt"],
  },
  "MP-0137": {
    status: "IMPLEMENTED",
    testStatus: "NOT RUN",
    evidence: [
      "app/src/main/java/com/sikoro/messengerpro/data/ChatRepository.kt",
      "app/src/main/java/com/sikoro/messengerpro/data/MessageTimeline.kt",
      "app/src/main/java/com/sikoro/messengerpro/ui/ChatViewModel.kt",
      "app/src/test/java/com/sikoro/messengerpro/data/MessageTimelineTest.kt",
    ],
  },
};

for (const feature of features) {
  const override = statusOverrides[feature.id];
  if (override) {
    feature.status = override.status;
    feature.testStatus = override.testStatus;
    feature.evidence = override.evidence;
  }
}

if (features.length !== 1000) {
  throw new Error(`Expected 1000 features, generated ${features.length}`);
}

const catalogue = {
  schemaVersion: "1.0.0",
  application: "Messenger Pro",
  packageName: "com.sikoro.messengerpro",
  generatedAt: process.env.CATALOGUE_DATE || new Date().toISOString(),
  structure: {
    phases: 10,
    categoriesPerPhase: 10,
    featuresPerCategory: 10,
    totalFeatures: 1000,
  },
  statusDefinitions: {
    PLANNED: "Defined and approved for implementation; no accepted implementation evidence yet.",
    "IN PROGRESS": "Implementation has started but is not complete.",
    IMPLEMENTED: "Code exists and the feature's primary path is wired to the real backend, but tests are not yet passing.",
    TESTED: "Automated tests pass in the recorded environment.",
    "VERIFIED LIVE": "The feature has been exercised against the real configured service and evidence is attached.",
  },
  phases: phases.map((phase) => ({
    id: phase.id,
    name: phase.name,
    goal: phase.goal,
    priority: phase.priority,
    featureRange: `${featureId((phase.id - 1) * 100 + 1)}–${featureId(phase.id * 100)}`,
    categories: phase.categories.map(([key, name]) => ({ key, name })),
  })),
  features,
};

mkdirSync(resolve(ROOT, "docs"), { recursive: true });
writeFileSync(resolve(ROOT, "docs/feature-catalogue.json"), `${JSON.stringify(catalogue, null, 2)}\n`);

const lines = [];
lines.push("# Messenger Pro Feature Catalogue");
lines.push("");
lines.push("> Generated by `node tools/generate-catalogue.mjs`. Do not edit by hand; edit the source matrix and regenerate. The JSON file is the authoritative registry.");
lines.push("");
lines.push(`- Total features: **${features.length}**`);
lines.push("- ID range: **MP-0001 – MP-1000**");
lines.push("- Structure: 10 phases × 10 categories × 10 implementation aspects");
const statusCounts = features.reduce((counts, feature) => {
  counts[feature.status] = (counts[feature.status] ?? 0) + 1;
  return counts;
}, {});
lines.push(`- Current status: ${Object.entries(statusCounts).map(([status, count]) => `**${status}**: ${count}`).join(" · ")}`);
lines.push("- No feature is **VERIFIED LIVE** until the configured Supabase project has been exercised with recorded evidence.");
lines.push("");
lines.push("## Status rules");
lines.push("");
lines.push("A feature is only **IMPLEMENTED** when code is wired to the real service; only **TESTED** when automated tests pass; only **VERIFIED LIVE** when the real configured service has been exercised with recorded evidence.");
lines.push("");
lines.push("## Phases");
lines.push("");
lines.push("| Phase | Name | Range | Priority | Categories |");
lines.push("| --- | --- | --- | --- | --- |");
for (const phase of phases) {
  lines.push(`| ${phase.id} | ${phase.name} | ${featureId((phase.id - 1) * 100 + 1)}–${featureId(phase.id * 100)} | ${phase.priority} | 10 |`);
}
lines.push("");
for (const phase of phases) {
  lines.push(`## Phase ${phase.id} — ${phase.name}`);
  lines.push("");
  lines.push(phase.goal);
  lines.push("");
  lines.push("| Category | Features |");
  lines.push("| --- | --- |");
  for (const [key, name] of phase.categories) {
    const range = features.filter((feature) => feature.phase.id === phase.id && feature.category.key === key);
    lines.push(`| ${name} | ${range[0].id}–${range[range.length - 1].id} |`);
  }
  lines.push("");
}
writeFileSync(resolve(ROOT, "docs/FEATURES.md"), `${lines.join("\n")}\n`);

console.log(`Generated ${features.length} features -> docs/feature-catalogue.json and docs/FEATURES.md`);

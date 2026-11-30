# Per-install quota on the shared TTS gateway: what this app sends and what it expects back

Lullaby Haven narrates its bundled stories through the shared gateway (`POST /api/tts` on listenai-backend, the ReadAloud stack).
Today the gateway has no quota of its own for this app, and the app has no account:

- `/api/tts` is mounted as `burstRateLimit, requireAuth, ttsRateLimitByTier` (ReadAloudAI `backend/src/index.ts:190`). `requireAuth`
  gives a request with no token the shared default pro user (`backend/src/middleware/auth.ts:36-44`), so every install, and anyone else
  who calls the endpoint without a token, shares one rate-limit bucket keyed `user:00000000-0000-0000-0000-000000000001`
  (`middleware/rateLimit.ts:13-19,63-65`). The limits are per minute; there is no daily or per-install quota and no cost budget.
- The text is whatever the caller sends. This app only ever sends its six bundled stories, and caches the audio on the device, so a
  well-behaved install needs at most six syntheses per voice, ever (plus the same again after a reinstall).

The gateway owner is expected to implement the following (the sibling ReadAloud change). Everything below is in the request this app
already sends or sends from this version on; nothing here needs a user account.

## Request headers (from this app)

| Header | Value | Status |
| --- | --- | --- |
| `X-Device-ID` | random UUID created at first launch (`DeviceIdProvider`) | already sent |
| `X-App-Id` | `lullaby-haven` | new, sent on every request |
| `X-Request-Key` | `<storyId>:<voiceId>`, for example `story_sunflower_moon:af_bella` | new, on `/api/tts` |

`X-Device-ID` is client generated, so it is an identity for fairness and accounting, not proof of a person. Treat it as a key, and
back it with the address limit below.

## What the gateway should do for `X-App-Id: lullaby-haven`

1. **Do not fall back to the shared default user.** Key counters on `app:lullaby-haven:device:<X-Device-ID>`. A missing or malformed
   device id (not a UUID) gets 400.
2. **Allowlist the text.** Compute SHA-256 of the UTF-8 `text` in the body and accept it only if it is in `docs/tts-text-allowlist.txt`
   (checked against the catalog by a unit test in this repo). Any other text gets 403 `TEXT_NOT_ALLOWED`. This stops the endpoint
   being used as a free general-purpose TTS through this app id, and caps the body size at 20,000 characters.
3. **Per-install quota**, in a durable store (Redis or Postgres, not process memory), counting only requests that reach synthesis:
   - a request with the same `X-Request-Key` for the same device within 24 h is served from the gateway's cache or counted once;
   - suggested limits: 12 distinct `X-Request-Key` values per device per UTC day and 30 per device in total;
   - above that: 429 `QUOTA_EXCEEDED` (body below) with `Retry-After`.
4. **Per-address burst**, keyed on `Fly-Client-IP` (never `X-Forwarded-For`; behind Cloudflare use `CF-Connecting-IP` only when the peer is
   a Cloudflare address): suggested 20 syntheses per address per hour for this app id.
5. **Per-app budget and kill switch.** A daily cost budget for `lullaby-haven` (suggested: 200 syntheses, adjust to GPU or CPU cost) and a flag
   `TTS_APP_LULLABY_ENABLED=false` that answers 503 `TTS_PAUSED` with `Retry-After`. Budget store down: refuse (503), because synthesis costs money.
6. **Report first.** Ship with `TTS_QUOTA_MODE=report` (count and log `would_refuse` with scope, never refuse), read the counts for a few days,
   then `enforce`.
7. **Visibility.** A read-only query or admin endpoint with, per app id and day: syntheses, distinct devices, refusals by scope, estimated cost.

## Responses this app handles

```
429  { "error": "QUOTA_EXCEEDED", "scope": "device_day" | "device_total" | "address" | "app_day",
       "limit": 12, "used": 12, "resetAt": "2026-12-01T00:00:00Z" }     Retry-After: <seconds>
503  { "error": "TTS_PAUSED" }                                          Retry-After: <seconds>
403  { "error": "TEXT_NOT_ALLOWED" }
```

On 429 or 503 the app waits for `Retry-After` (clamped to 30 s .. 24 h, default 5 min) before it tries again and shows its narration
unavailable message. It does not retry in a loop. The app keeps working without narration: the sound library, timer and mixer do not use the gateway.

## This app's own limit (backstop, off by default)

`NarrationQuota`: at most 10 network narrations per local day per install (more than the six stories). Counted always; refuses only when
`BuildConfig.NARRATION_QUOTA_ENFORCE` is true (default false), so the first release only measures. A modified client can bypass it; the
gateway quota above is the control that matters. The gateway's 429 and 503 are honoured in every mode.

## Rollout

1. Gateway: ship the quota in report mode, then enforce (separate change in ReadAloudAI).
2. App: this version sends the headers and honours refusals. Flip `NARRATION_QUOTA_ENFORCE` in a later release only if the report shows a need.
3. After the gateway enforces, the app's old versions (no `X-App-Id`) are the only callers without a policy: give them the same device and
   address limits under a legacy app id rather than the shared default user.

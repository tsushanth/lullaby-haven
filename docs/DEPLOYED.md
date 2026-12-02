# Lullaby Haven (com.kreativekoala.lullabyhaven) Play releases

## 2026-12-02 Android 1.2.1 (5): raised from 10% to 100% on Google Play production
- Raised on the owner's go on 2026-12-02 ("just test on my phone and go 100 on all"; the 48 h floors waived by the owner). Play read back after the commit: production 1.2.1 (5) completed, 1.2.0 (4) replaced. AAB sha256 `06b32d05db72aab587e08af152cd2c7693014f35739eb75094a170076b7ce1d0` (the same file was installed on the phone).
- Basis: Pixel 9 Pro, that AAB installed in place with bundletool (debug-key sideload over 1.0.0): cold start, Tonight and Stories tabs, background and foreground: 0 FATAL or ANR. No Play error cluster on the new versionCode (release-approvals evidence, 2026-12-02); Play crash and ANR rates are withheld at our volume, so no rate comparison was possible. The app does not report to the failure reporter. Exposure is very thin (about 23 device-days in 28 days).


## 1.2.1 (5), 2026-12-01, production staged rollout at 10%
- Built from origin/main a73786f56b6b1bedee514fce690d061f68cd5c8f (tag play/1.2.1-5), clean checkout, `LullabyHavenAndroid/`, `:app:testDebugUnitTest :app:bundleRelease`, unminified (minify and resource shrinking off).
- AAB sha256 06b32d05db72aab587e08af152cd2c7693014f35739eb75094a170076b7ce1d0, signed with the upload key (jarsigner verified; certificate SHA-256 ED:D1:37:83:69:02:CD:88:8B:BF:97:4D:E4:BC:68:11:58:73:BC:A7:DB:F6:66:A3:CF:4D:86:AB:C8:75:52:F7 equals the keystore alias).
- Unit tests: 21 pass, 0 fail, 0 skipped. Merged manifest permissions: INTERNET, ACCESS_NETWORK_STATE, FOREGROUND_SERVICE, FOREGROUND_SERVICE_MEDIA_PLAYBACK, POST_NOTIFICATIONS, WAKE_LOCK (no READ_MEDIA_*); AndroidManifest.xml, dependencies and version catalog are unchanged since tag play/1.2.0-4.
- Content: everything merged in #8 that 1.2.0 did not have: `X-App-Id: lullaby-haven` and `X-Request-Key` on narration requests, per-install narration count (`NARRATION_QUOTA_ENFORCE` false: counts and logs only), back-off on gateway 429 or 503 using Retry-After. Release notes (en-US only, the repo keeps only en-US changelogs): "Stability and reliability improvements."
- Track after commit (read back via the Play API): production 1.2.1 [5] inProgress userFraction 0.1; 1.2.0 [4] completed. Other tracks unchanged (internal, alpha, beta: versionCode 1).
- The server quota (ListenAI backend `appQuota`, flag `COST_GUARD_MODE_TTS_LULLABY`, default report) only sees this app's traffic from users who have updated to 1.2.1; 1.2.0 sends no `X-App-Id`.
- Rollback: halt the 10% rollout in Play Console (or API status `halted`); 1.2.0 (4) stays completed for everyone else.

## Merged 2026-11-30 22:50 UTC (PR #8, main c89f034); released in 1.2.1 (5), see above
- Per-install narration limit (`NarrationQuota`, `BuildConfig.NARRATION_QUOTA_ENFORCE` false: counts and logs only), `X-App-Id` and `X-Request-Key` headers, back-off on gateway 429 or 503 using Retry-After, and `docs/tts-quota-contract.md` (what the ReadAloud gateway is expected to enforce) with `docs/tts-text-allowlist.txt`.
- Android only; no gateway or server change here, no Play upload. It reaches users only in the next release (after 1.2.0 (4)). Unit tests 21 pass.
- Until the gateway change ships (separate, in ReadAloudAI), the quota that matters does not exist; the app version only measures and honours refusals.

## 1.2.0 (4), 2026-11-16, production at 20%
- Built from origin/main 20073584551153532cc781a0c94e79784d496a00 (tag play/1.2.0-4), `LullabyHavenAndroid/`, `:app:bundleRelease`, unminified.
- AAB sha256 7694d98ef58a039cba5843e63e1c7b7c13c00f8dc3c24dcb179dceedc0d6969d
- Unit tests: 12 pass. Lint: 1 error, pre-existing (NewApi: FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK in SoundService.kt:57, API 29 vs minSdk 26; code from the original sound service commit). MissingTranslation for app_name fixed in this release (translatable="false").
- Track after commit: production 1.2.0 [4] inProgress 0.2; 1.1.0 [3] completed.
- Content: UI in 27 languages + per-app language list. Stories and narration remain English.
- Rollback: halt the rollout, or re-upload versionCode 3 as the completed release via the Play API.

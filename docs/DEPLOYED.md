# Lullaby Haven (com.kreativekoala.lullabyhaven) Play releases

## 2026-12-31 Android 1.2.23 (28): production completed 100% (cozy redesign)
- Contains #85 (cozy redesign: dusk pastels by day, warm navy night, Nunito, illustrated story covers, player always night; heart no longer pushed off a long-titled card), #87 (screenshot test also runs in release unit tests). Version bump #86. Also contains #78 and #83 from 27 (narration slow/cancel fix, Play after end), confirmed ancestors of the build commit.
- Built from a detached worktree of origin/main `6b17c67`, `:app:testReleaseUnitTest :app:bundleRelease` + `.prtest` `:app:assembleRelease` through build-slot, exit-feedback key from the Keychain; R8 as configured (unchanged); signed with the upload key. AAB sha256 `77107074e22446ee4a659afcaecfb3e4ef741eb062c6bbadff85908592591bb1`.
- Play edit `08581215128698899684` (play-submit.py --go, gates changelog + check record ok), committed and sent for review; replaces 27. Read back: production 1.2.23 (28) completed. Notes from the feed entry (kreative-koala-legal #439).
- Pixel 9 (gesture) check on the `.prtest` copy, record `release-checks/com.kreativekoala.lullabyhaven/28.json` (pass, 19 checks: F1-F10, C1-C4, X1-X5). C1 narration 20 s; F3 offline message 14 s (was 25-29 s); C4 used our Audexa .prtest as the other audio app (uninstalled after). Test Lab skipped (daily cap). Follow-up: Tonight moon sits under the status bar icons (cosmetic).
- Rollback: fix forward as 29.

## 2026-12-31 Android 1.2.22 (27): production completed 100% (slow first narration, Play after the end)
- Contains #78 (slow first narration explained, Cancel, timeout = busy; server side listenai-backend v160 hedge), #81 (fix-notice card wiring, inert), #83 (Play on a finished story restarts; found in this release's phone check). Version bump #82.
- Built from a detached worktree of origin/main `0d164b6` (tree identical), `:app:bundleRelease` + `.prtest` `:app:assembleRelease` through build-slot, exit-feedback key from the Keychain (present in the dex); `:app:testDebugUnitTest` 87 tests, 0 failures; R8 as configured (unchanged); signed with the upload key. AAB sha256 `ecdc88f982846de3973362c207114ad589ea8a033930576a0064b7d9982298f7`.
- Play edit `06730097033620503218` (play-submit.py --go, gates changelog + check record ok), committed and sent for review. Read back: production 1.2.22 (27) completed. Notes from the feed entry (kreative-koala-legal #429).
- Pixel 9 (gesture) check on the `.prtest` copy, record `release-checks/com.kreativekoala.lullabyhaven/27.json` (pass, 17 checks): never-played story tap -> audio ~15 s (was 55 s); F3 offline message slow (~25-29 s, Preparing + Cancel shown meanwhile, follow-up). Test Lab robo on the parent build `e2c4492`: pass (daily cap reached before the rebuild).
- Rollback: fix forward as 28.

## 2026-12-29 Android 1.2.21 (26): production completed 100% (unresponsive-tap fixes)
- Contains #75 (unresponsive-tap audit); also rides #73/#74 (shared :update module). Version bump #76.
- Built from a detached worktree of origin default branch `06c073c` (tree identical), `:app:testDebugUnitTest :app:bundleRelease :app:assembleRelease` through build-slot: 83 unit tests, 0 failures; R8 as configured (unchanged); signed with the upload key (cert ED:D1:37:83). AAB sha256 `5af0e022129c3c3fc9ca50d40992a4e7c6c30a68501cf7f9b2dd51dd9fa8ac3a`.
- Play edit `13312582504461812223` (play-submit.py --go), committed and sent for review. Read back: production 1.2.21 (26) completed, the only production release; previous 25. Notes "Every button now responds: clear messages when something can't load."
- Not run on a device: the S22 went offline (airplane mode left on by another session, needs a physical touch) and the Pixel 9 was unreachable, 18:10-18:51 PT; shipped on the owner's low-usage fix-forward rule.
- Rollback: fix forward as 27.

## Android 1.2.19 (24) 2026-12-26: production completed 100% (failure counts)

- Ships #69 (squash `35ea588`): fe_story_load_failed, fe_voice_recorded / fe_voice_record_fail (voice recording screen is not reachable from navigation yet).
- Built from origin/main `35ea588` (tree-identical), R8 on, signed. Unit tests passed in the same build. AAB sha256 83a4c4f39d00d823c983cd2aa5471f09a445524b0dbd71643b69ef31bf59efec.
- Play edit `10871749503293848959`. Read back: production 1.2.19 (24) completed, the only production release.
- S22 test on the `.prtest` copy (uninstalled after): package-only network block, story narration failed, fe_story_load_failed.robot.prtest arrived after network restore.
- Privacy: kreative-koala-legal #359.

## Android 1.2.18 (23) 2026-12-26: production completed 100% (bedtime reminder)

- Ships #65 (squash `151ccb1`, owner approved the wording 26 Dec): optional bedtime reminder, offered on Tonight after a finished timer (no ask at launch), switch + time in Settings. Notice: "Bedtime soon" / "Tap to start Rain with a 15-minute timer."
- Built from origin/main `151ccb1` with private kit copies (rule 10), R8 on, signed. Unit tests passed in the same build.
- Play edit `10264077247095301431`. Read back: production 1.2.18 (23) completed, the only production release. Rollback: fix forward as 24.
- Pixel 9 test on the non-debuggable `.prtest` copy (uninstalled after): no ask at launch; offer "Want a bedtime reminder?" after a 15-min timer finished; Remind me -> permission; bedtime 9:55 PM posted the notice; switch off cancelled the alarm.
- Privacy: kreativekoala.llc/privacy section 18 (kreative-koala-legal #333/#334).

## Android 1.2.17 (22) 2026-12-26: production completed 100% (feature counters)

- Uploaded through the Play edit API (edit 03798562694889337554) on the owner's low-usage straight-to-100% rule. Read back after the commit: production 1.2.17 (22) completed, the only production release. Release note (en-US): "Improvements and fixes."
- Ships #66 (squash `56e9eaa`): id-free feature counters `fe_<name>` (screen_home/sounds/stories/story_player, mix_started, story_played, story_finished, timer_started, timer_finished) through the existing lifecycle endpoint (app_lifecycle.prompt_counters, family pulse). No install id, no story id or title, no new UI text. Privacy page: kreativekoala.llc/privacy (kreative-koala-legal #313/#314).
- Source: detached worktree of origin/main `56e9eaa` (tree `7a339b59`, identical to the built tree), `:app:testReleaseUnitTest :app:bundleRelease` built against private copies of RatingKit/UserSignalKit/PaywallKit (rule 10, repo settings unchanged). Kit classes checked inside the AAB. AAB sha256 `7ae4e85fc3a65679176eddd7947c5690a190ed6302565b144084152a2a66b84b` (as returned by Play).
- Device (Pixel 9): non-debuggable `.prtest` package-rename build, fresh install: timer 15 min, Rain on/off, Stories, a story narrated. Rows on the server (tagged .robot.prtest): fe_screen_home, fe_screen_sounds, fe_screen_stories, fe_screen_story_player, fe_mix_started, fe_timer_started, fe_story_played, fe_story_finished, plus act_first_open/act_core_done. .prtest uninstalled afterwards.
- Rollback: Play cannot lower a completed rollout; fix forward as 23.

## 2026-12-19 Android 1.2.6 (11) submitted to Play production

- Full rollout requested with ERROR_IF_IN_REVIEW. The production track returned completed for build 11. Google review and storefront availability are separate.
- In-app feedback question from #44, commit `aceee8da40`, tag `play/1.2.6-11`.
- Bundle SHA-256 `3d55e9212055eccde466e8bbb71712c13e1f20d474476e2b0e809827f0a49573`.
- Signed release launched in emulator. Isolated feedback stayed quiet at night on S22 and opened Gmail by day in emulator. No email sent.

## Android 1.2.5 (10) 2026-12-16: production completed 100% and internal completed, uploaded by hand through the Play edit API on the owner's instruction of 2026-12-17
- Owner: "just go 100 we will fix forward any issues we see". Read back from Play right after the two commits: production 1.2.5 (10) `completed`, the only production release; internal 1.2.5 (10) `completed`, the only internal release. Writing the internal track replaced everything that was on it: the empty draft release named "2026-12-06", 1.2.4 (9) inProgress 0.99 and 1.2.3 (8) completed are gone from internal.
- Ships #27 (merge `47ca8a2`, claudevin: sound synthesis moved out of the mixer lock, so turning a sound on or moving its level no longer blocks the UI while the sound renders). `git log play/1.2.4-9..origin/main` held only it plus docs records #32, #33, #34, #39, #40; #27 merged before the 1.2.4 (9) docs records but after the `play/1.2.4-9` build. Release note (en-US, translated to all 28 listing languages): "Turning a sound on or adjusting its volume no longer makes the app pause or freeze while the sound is being prepared."
- Source: clean worktree of origin/main `6804e0a` plus the version bump (9 -> 10, 1.2.4 -> 1.2.5), built in `LullabyHavenAndroid/` with `:app:testDebugUnitTest :app:bundleRelease`; signing from ~/.gradle/gradle.properties; gitignored local.properties copied from the main checkout. Sibling modules by absolute path: PaywallKit-Android `7cc9b87`, RatingKit-Android `c7509a0`.
- Tests: `:app:testDebugUnitTest` 29 tests, 0 failures, 0 errors, 0 skipped (the first compile and test run of #27, whose agent could not run Bash).
- AAB sha256 `5c73685f76f12991d274fb75e148c9659b8f4402c78bdef1f12da7e5327d2ad5`, equal to the sha256 Play returned. Upload-key signature (certificate SHA-256 ED:D1:37:83:69:02:CD:88:8B:BF:97:4D:E4:BC:68:11:58:73:BC:A7:DB:F6:66:A3:CF:4D:86:AB:C8:75:52:F7), manifest 1.2.5 (10).
- claudevin: `agentctl deploy-notes tsushanth/lullaby-haven` listed no PRs, so `agentctl deployed` was not run.
- Not verified: the app on a device (in particular, toggling sounds quickly and switching a layer off while it renders).
- Rollback: Play cannot lower a completed rollout; a fix goes out as a new versionCode above 10.

## Android 1.2.4 (9) 2026-12-16: production completed 100% (raised by the release-approvals engine on its normal 48 h ladder)
- Source: origin/main `2593108`, tag `play/1.2.4-9`. AAB sha256 `453e9eea3fe41ef763568ae9d6b91962ec1749590db1fb79b1ab57eb46457eba`. [ra-completed play/1.2.4-9]
- Every step of the rollout (time at each fraction, gate results, who changed it) is in the release-approvals ledger on the Mac mini; the earlier entry for this versionCode below records the internal upload and its checks.
## Android 1.2.4 (9) 2026-12-16: production inProgress 20% (staged by the release-approvals engine; 1.2.3 stays completed)
- Source: origin/main `2593108`, tag `play/1.2.4-9`. AAB sha256 `453e9eea3fe41ef763568ae9d6b91962ec1749590db1fb79b1ab57eb46457eba`. [ra-staged play/1.2.4-9]
- Every step of the rollout (time at each fraction, gate results, who changed it) is in the release-approvals ledger on the Mac mini; the earlier entry for this versionCode below records the internal upload and its checks.
## Android 1.2.3 (8) 2026-12-11: production completed 100% (raised by the release-approvals engine on its normal 48 h ladder)
- Source: origin/main `1cf3bb3`, tag `play/1.2.3-8`. AAB sha256 `f4ea47824a45cf837e7bdc443273d9de93b1f9aa2e6c5d2ae9cda2498edcbacd`. [ra-completed play/1.2.3-8]
- Every step of the rollout (time at each fraction, gate results, who changed it) is in the release-approvals ledger on the Mac mini; the earlier entry for this versionCode below records the internal upload and its checks.
## Android 1.2.3 (8) 2026-12-11: production inProgress 20% (staged by the release-approvals engine; 1.2.2 stays completed)
- Source: origin/main `1cf3bb3`, tag `play/1.2.3-8`. AAB sha256 `f4ea47824a45cf837e7bdc443273d9de93b1f9aa2e6c5d2ae9cda2498edcbacd`. [ra-staged play/1.2.3-8]
- Every step of the rollout (time at each fraction, gate results, who changed it) is in the release-approvals ledger on the Mac mini; the earlier entry for this versionCode below records the internal upload and its checks.
## Android 1.2.2 (6) 2026-12-11: production raised from 50% to 100% by hand
- 1.2.2 (6) went 20% -> 50% on the release-approvals ladder on 2026-12-07 (16:09Z, ledger). Its move from 50% to 100% was done by hand on 2026-12-11, under the owner's low-usage rule of 2026-12-11 ("go 100 for low usage apps automatically"; Lullaby Haven is on the engine's low-usage list, about 30 or fewer active devices, fix forward). The engine's ledger has no promotion record for that step. Evidence that it happened before the engine staged 1.2.3 (8): at 2026-12-11 18:09Z the engine saw production holding only completed releases and staged 1.2.3 (8) at 20% with 1.2.2 (6) `completed` (Play read-back in its ledger), which is the state in the entry above. 1.2.1 (5) is replaced. Same AAB and tag `play/1.2.2-6` as the 2026-12-03 entry below.
- Play read 2026-12-11 (read-only edit, closed without a commit): production 1.2.3 (8) inProgress 20% beside 1.2.2 (6) completed; internal 1.2.4 (9) inProgress 0.99 beside 1.2.3 (8) completed.

## 2026-12-07 Android 1.2.4 (9): Google Play internal testing (inProgress), queued behind 1.2.3 (8)
- Uploaded 2026-12-07 (about 14:20 PT) to the INTERNAL track only, as an inProgress release at 99% so that 1.2.3 (8) stays completed there. Production was not touched: 1.2.2 (6) inProgress at 50%, 1.2.1 (5) completed. Alpha and beta unchanged (versionCode 1). The release engine stages 1.2.4 (9) after 1.2.3 (8) (queue entry in the release-approvals repository).
- Built from origin/main 2593108ef587f07cee4fc9f55713f423a1ca2691 (#30, squash; tag play/1.2.4-9), clean detached worktree, `LullabyHavenAndroid/`, `:app:testDebugUnitTest :app:bundleRelease`, unminified.
- AAB sha256 453e9eea3fe41ef763568ae9d6b91962ec1749590db1fb79b1ab57eb46457eba, signed with the upload key (jarsigner verified; same certificate as 1.2.3). No manifest, permission, dependency or network change since 1.2.3 (8).
- Content: the sleep timer countdown shows in the sound playback notification (#28); the last sound mix is remembered across restarts and comes back paused (#29). Release note (en-US, sent with the upload): "The sleep timer now shows in the sound notification, and your last mix comes back when you reopen the app."
- Unit tests: 29 tests, 0 failures (`:app:testDebugUnitTest` on main before the version bump).
- Not in this build: #27 (audio render freeze fix), open and held.
- NOT verified: any device run of this build.

## 2026-12-06 Android 1.2.3 (8): Google Play internal testing (completed), queued behind 1.2.2 (6) on production; replaces 1.2.3 (7)
- Uploaded 2026-12-06 (about 11:35 PT) to the INTERNAL track only, completed, replacing 1.2.3 (7) there. Production was not touched: 1.2.2 (6) stays inProgress at 20%, 1.2.1 (5) completed. Alpha and beta unchanged (versionCode 1). Play read back after the commit: internal 1.2.3 (8) completed; production unchanged. The release engine is expected to stage 1.2.3 (8) on production at 20% once 1.2.2 (6) is completed (queue entry in the release-approvals repository; the entry for 1.2.3 (7) was replaced). 1.2.3 (7) was never on production.
- Why (8): 1.2.3 (7) was built before the fix that keeps every language in the bundle (`bundle { language { enableSplit = false } }`, `31b765d`). With language splits on, Play delivers only the phone's languages, so a language picked in the app could show English. 8 carries that fix.
- Built from origin/main 1cf3bb3b6af5c43b0623095751a015121f34ab11 (#17, squash; tag play/1.2.3-8), clean detached checkout, `LullabyHavenAndroid/`, `:app:testDebugUnitTest :app:bundleRelease`, unminified. The built tree equals origin/main for the shipped paths (later commits touch docs only). The bundle config reads read back as language splitting off.
- AAB sha256 f4ea47824a45cf837e7bdc443273d9de93b1f9aa2e6c5d2ae9cda2498edcbacd, signed with the upload key (jarsigner verified; certificate SHA-256 ED:D1:37:83:69:02:CD:88:8B:BF:97:4D:E4:BC:68:11:58:73:BC:A7:DB:F6:66:A3:CF:4D:86:AB:C8:75:52:F7, same as 1.2.1). Manifest 1.2.3 (8). Merged permissions as in 7 and 1.2.2: INTERNET, ACCESS_NETWORK_STATE, FOREGROUND_SERVICE, FOREGROUND_SERVICE_MEDIA_PLAYBACK, POST_NOTIFICATIONS, WAKE_LOCK, plus the androidx dynamic-receiver permission (no READ_MEDIA_*).
- Content: 47 more app languages, all machine translated and without native-speaker review; every language kept in the bundle; locale-config test fix. English source strings, stories and narration are unchanged. Release note (en-US, sent with the upload): "More languages: the app now also supports 47 more languages." No store listing text was changed.
- Unit tests: 24 tests, 0 failures (`:app:testDebugUnitTest` on the merged commit).
- NOT verified: any device run of this build, the size effect of shipping all languages, and the quality of the new translations.
- Rollback: this is internal only; production users are unaffected. If it reaches production later, halt that rollout; 1.2.2 (6) or 1.2.1 (5) stays completed for everyone else.

## 2026-12-06 Android 1.2.3 (7): Google Play internal testing (completed), queued behind 1.2.2 (6) on production; superseded by 1.2.3 (8) the same day, never on production
- Uploaded 2026-12-06 (about 11:10 PT) to the INTERNAL track only, completed. Production was not touched: 1.2.2 (6) stays inProgress at 20%, 1.2.1 (5) completed. Internal was 1.0.0 (1) completed; it now holds 1.2.3 (7). Alpha and beta unchanged (versionCode 1). The release engine is expected to stage 1.2.3 (7) on production at 20% once 1.2.2 (6) is completed (queue entry in the release-approvals repository).
- Built from origin/main 9f0e590b1ba1e723accb6abadd1d780003864daf (#15, squash; tag play/1.2.3-7), clean detached checkout, `LullabyHavenAndroid/`, `:app:testDebugUnitTest :app:bundleRelease`, unminified. The built tree equals origin/main for the shipped paths (later commits touch docs only).
- AAB sha256 af248b8caa4c654158a4c3bd1d171840de6491b1c28accf0a1699e16857ed265, signed with the upload key (jarsigner verified; certificate SHA-256 ED:D1:37:83:69:02:CD:88:8B:BF:97:4D:E4:BC:68:11:58:73:BC:A7:DB:F6:66:A3:CF:4D:86:AB:C8:75:52:F7, same as 1.2.1). Manifest 1.2.3 (7). Merged permissions: INTERNET, ACCESS_NETWORK_STATE, FOREGROUND_SERVICE, FOREGROUND_SERVICE_MEDIA_PLAYBACK, POST_NOTIFICATIONS, WAKE_LOCK, plus the androidx dynamic-receiver permission (no READ_MEDIA_*).
- Content: 47 more app languages (strings and the per-app language list), all machine translated and without native-speaker review. English source strings, stories and narration are unchanged (stories and narration stay English). Fixed the locale-config test so the legacy Hebrew folder values-iw counts as he.
- Release note (en-US, sent with the upload): "More languages: the app now also supports 47 more languages." No store listing text was changed.
- Unit tests: 24 tests, 0 failures (`:app:testDebugUnitTest`, on the branch and again on the merged commit). The resource compile and bundle build passed.
- NOT verified: any device run of this build (no emulator or phone check), and the quality of the new translations.
- Rollback: this is internal only. Production users are unaffected; a fix ships as a higher versionCode. If it reaches production later, halt the rollout in Play Console (or API status `halted`); 1.2.2 (6) or 1.2.1 (5) stays completed for everyone else.

## 2026-12-03 Android 1.2.2 (6): production staged rollout at 20%
- Uploaded and staged on 2026-12-03 (10:49 PT). Built from origin/main 04b1bde744d63d7535b5f9ecbf1dedffefa40c86 (#13; tag play/1.2.2-6), `LullabyHavenAndroid/`, `:app:testDebugUnitTest :app:bundleRelease`, unminified, jarsigner verified with the upload key (same certificate as 1.2.1).
- AAB sha256 e70927eb3187c1e19be083bc16c0c60a59d8bc4d6d319d90742f3606dfc730f9. Merged permissions: INTERNET, ACCESS_NETWORK_STATE, FOREGROUND_SERVICE, FOREGROUND_SERVICE_MEDIA_PLAYBACK, POST_NOTIFICATIONS, WAKE_LOCK (no READ_MEDIA_*).
- Content: the in-app review ask (RatingKit was linked but never initialised). Shared RatingKit (master c7509a0), default thresholds (2 successes, 2 days since first open, 3 asks, 60/120 days). Success = a story heard to the end or a sleep timer fading out something playing; asked on Tonight, only 07:00-18:59 with nothing playing or timed. Review events go to the device log (`adb logcat -s RatingEvents`); the app has no analytics service.
- Unit tests: 24 tests, 0 failures.
- Emulator (Android 14, no Play Store, debug build): story end gave rating_moment (twice), a 15-minute sleep timer gave a third; with the first-open date aged 3 days, Tonight at 03:32 gave rating_blocked ask_gate, and at 10:33 rating_eligible then rating_request_failed (no Play Store on the image). 0 FATAL.
- Pixel 9 Pro: this AAB, re-signed with the debug key by bundletool, installed in place over 1.2.1 (5) (data kept): cold start, Stories, a story played to its end gave rating_moment, Tonight gave rating_blocked too_early (first day). 0 FATAL or ANR. The review card itself was not seen anywhere.
- No release notes were sent with this version. Track after commit (read back via the Play API): production 1.2.2 [6] inProgress userFraction 0.2; 1.2.1 [5] completed. Other tracks unchanged.
- Rollback: halt the 20% rollout in Play Console (or API status `halted`); 1.2.1 (5) stays completed for everyone else.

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


| 2026-12-27 | 1.2.20 | 25 | Production completed 100% (edit 07663802769443203001; read back = 25 only; previous 24). Enjoying? waits 3 days after a Yes (was 14; owner 2026-12-27) via RatingKit-Android master be20d12 (#19); no wording change. PR #71; built from a tree identical to main; `:app:testDebugUnitTest :app:bundleRelease` passed, R8 as configured. Release note: "Small fixes and improvements." | 005d0a3a82 | ca0f5d5d284e917e38bcd16350a54694a3237bb20be4cd4f66acc11809ccd412 |
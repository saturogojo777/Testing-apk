# AssetGuard — Play Store release checklist (Phase 5)

Pre-release hardening record for shipping AssetGuard v1.0 as a free,
offline-only Android app. Read with `docs/CI_AND_RELEASE.md` (build/signing
pipeline) and `docs/QA_CHECKLIST.md` (device QA).

## 1. Target API and platform requirements

- `targetSdk 36` / `compileSdk 36`, `minSdk 26` (`app/build.gradle.kts`).
  Targeting API 36 exceeds Google Play's current minimum target-API level
  required for new apps and app updates, so no target-API upgrade is needed
  before submission.
- 64-bit: the release AAB includes `arm64-v8a` native libraries (bundled ML
  Kit on-device models); Play generates per-device splits from the AAB.
- App icon: adaptive icon (API 26+) — emerald shield on dark navy
  (`res/drawable/ic_launcher_foreground.xml` on
  `res/drawable/ic_launcher_background.xml`), declared via
  `@mipmap/ic_launcher` / `@mipmap/ic_launcher_round`, with a monochrome
  themed-icon layer for API 33+. For the store listing, export the 512×512
  Play icon from the same vector artwork.

## 2. Build verification (CI, every push/PR)

`.github/workflows/android-ci.yml` `android` job runs, in order:
`lintDebug` → `testDebugUnitTest` → `compileDebugAndroidTestKotlin` →
`assembleDebug` → `assembleRelease` + `bundleRelease` (R8). The release
build uses `isMinifyEnabled = true` + `isShrinkResources = true` with
`app/proguard-rules.pro` (Room, ML Kit, CameraX, WorkManager keeps).

Per run, CI uploads:

- `assetguard-debug-apk` — installable QA APK + build metadata (sizes/SHA-256).
- `assetguard-release-unsigned` — unsigned R8 release APK + release AAB.
- `assetguard-release-mapping` — `mapping.txt` (30-day retention) required to
  deobfuscate release stack traces. **Archive each submitted build's
  mapping.txt permanently** (e.g. with the release tag) — after the artifact
  expires it cannot be recovered.

On push, the `release` job publishes `phase5-qa-<full-sha>` GitHub releases
containing the debug APK, unsigned release APK, AAB, and mapping.txt so exact
byte sizes are auditable from the release assets.

## 3. Signing: upload key + Play App Signing

- CI release artifacts are **unsigned** by design. Nothing secret is
  committed to Git (no keystore, no passwords in the repo or CI logs).
- For Play submission:
  1. Generate an **upload key** locally (never commit it):
     `keytool -genkeypair -keystore upload-keystore.jks -alias assetguard-upload -keyalg RSA -keysize 2048 -validity 10000`
  2. Back it up in at least two safe places (password manager + offline
     backup). Lose it and you must request a key reset from Play support.
  3. Sign the AAB locally **or** provide the upload key + passwords as
     GitHub Secrets (`RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`,
     `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`) and let CI sign — never
     echo them, never commit them.
  4. Enrol the app in **Play App Signing**: Google holds the final signing
     key; you sign uploads only with the upload key. This also enables key
     upgrades later.
- The debug keystore used by CI for QA installs is a separate, throwaway
  identity (see `docs/CI_AND_RELEASE.md`) and must never be used for Play.

## 4. Privacy policy (offline-only template)

A hosted privacy-policy URL is required in Play Console. AssetGuard collects
nothing, so the policy is short. Publish the text below (adapt the effective
date and contact) at a public URL and enter that URL in the listing.

> **AssetGuard Privacy Policy** — Effective: ⟨date⟩
>
> AssetGuard is an offline-first app. It has **no network access**: it holds
> no `INTERNET` permission, contains no ads, analytics, crash reporting, or
> accounts, and never transmits your data anywhere.
>
> - **Data on your device.** Assets, documents, photos, and reminders you
>   create or capture are stored only in the app's private storage on your
>   device.
> - **Camera.** The camera is used only when you choose to photograph an
>   item or receipt. Images are processed on-device (including on-device
>   text recognition) and are not uploaded.
> - **Backups.** Backup files are created only when you start an export, to
>   a location you choose through the system file picker. AssetGuard never
>   sends backups anywhere.
> - **Notifications.** Local reminder notifications are scheduled on-device
>   (daily background check). No notification content leaves your device.
>
> **Data collected: none. Data shared: none.**
>
> Deleting the app deletes its on-device data. For questions, contact
> ⟨contact email⟩.

## 5. Play Console Data Safety section

Declare exactly what the app does (it is designed so the answers are "none"):

- **Data collected:** No — the app collects no user data. Camera photos,
  OCR text, assets, and backups never leave the device (no `INTERNET`
  permission; no third-party analytics/ads SDKs).
- **Data shared with third parties:** No.
- **Data encrypted in transit:** Not applicable (no transmission).
- **Data deletion:** All data is on-device; uninstalling removes it.
  User-initiated backup files are under the user's control.
- **Independent security review:** Not claimed.

Symmetry rule: if a future version adds networking, analytics, or accounts,
this section and the privacy policy must be updated **before** release.

## 6. Permissions declarations

| Permission | Why | Notes |
| --- | --- | --- |
| `CAMERA` | Photograph assets/receipts; on-device OCR/barcode | Runtime ("while in use") request, contextual only; `uses-feature camera required=false` (app works camera-less) |
| `POST_NOTIFICATIONS` | Warranty reminder notifications | Requested contextually from Enable buttons (Android 13+), never at cold start |

Deliberately **absent** (verify in the merged manifest before every upload):
`INTERNET` (removed via `tools:node="remove"`), storage permissions
(SAF only), `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` (daily WorkManager
periodic work instead), ads, billing, location, contacts.

## 7. Testing tracks before production

1. **Internal testing** — upload the signed AAB, distribute immediately to
   the developer/team for smoke checks.
2. **Closed testing** — for new developer accounts Play requires **at least
   12 testers opted in for 14 continuous days** before applying for
   production access. Recruit ≥12 testers (use more to cover the 14-day
   window reliably), keep the same build (or a superset) live for the full
   period, and collect/act on feedback.
3. **Production access application** — complete the Play production-access
   questionnaire (account type, other apps, declarations above), then roll
   out gradually (e.g. 10% → 50% → 100%) watching Android vitals and reviews.

## 8. Pre-upload checklist (per release)

- [ ] CI green: `lintDebug`, `testDebugUnitTest`,
      `compileDebugAndroidTestKotlin`, `assembleDebug`,
      `assembleRelease`, `bundleRelease`.
- [ ] Snapshot real-device QA from `docs/QA_CHECKLIST.md` for the exact
      build (status stays *CI Compiled only* until a device pass exists).
- [ ] Bump `versionCode` (monotonic) and `versionName` in
      `app/build.gradle.kts`.
- [ ] Download and archive the run's `mapping.txt` with the release tag.
- [ ] Verify merged manifest: no `INTERNET`, no exact-alarm, no storage
      permissions; `targetSdk 36`.
- [ ] Record exact APK/AAB byte sizes from the CI run / GitHub release
      assets; note the AAB is universal and Play serves smaller per-device
      (arm64-v8a) splits.
- [ ] Sign the AAB with the upload key (local or CI secrets) and enrol/keep
      Play App Signing; never commit keystores or passwords.
- [ ] Privacy-policy URL live; Data Safety answers match §5.
- [ ] Store assets: 512×512 icon (exported from the adaptive-icon artwork),
      feature graphic, ≥2 phone screenshots, English (US) listing text
      describing the offline-only, no-account, free positioning.
- [ ] Content rating questionnaire; target audience (not a child-directed
      app); declarations: no ads, no in-app purchases, no user-generated
      content sharing.

## 9. Honest status wording

Until a build has passed on a physical device, describe it exactly as:
**"CI Compiled only (NOT Device Tested yet)"**. Do not upgrade this wording
based on CI alone.

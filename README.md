# Testing-apk — AssetGuard

Offline-first Android asset passport app (Kotlin, Jetpack Compose + Material 3,
Room, CameraX, bundled ML Kit OCR/barcode). Free v1.0: no account, no ads, no
billing, **no `INTERNET` permission**, SAF-only storage, WorkManager daily
reminder checks (no exact alarms).

**Current state:** Phase 4 code written on PR #4 (open, unmerged) — warranty
reminders (`S-RMD-01/02/03`), local SAF backup/restore (`S-SET-02/03`), PDF +
JSON/CSV export (`S-AST-10`), notifications settings (`S-SET-06`).
**CI Compiled only (NOT Device Tested yet).**

## Build / CI

GitHub Actions is the authoritative Android build/test runner
(`.github/workflows/android-ci.yml`):

```bash
./gradlew lintDebug testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug
```

Pushing to a branch publishes a debug APK to a `phase4-qa-<sha>` GitHub
release from the separate `release` job. Optional fixed debug-keystore setup
via GitHub Secrets is documented in `docs/CI_AND_RELEASE.md` (never commit a
keystore).

## Docs

- `docs/ARCHITECTURE.md` — stack, Room/migration rules, Phase 4 addendum (§10)
- `docs/FEATURE_TRACKER.md` — phase/feature status
- `docs/SCREEN_REGISTRY.md`, `docs/APP_MAP.md`, `docs/QA_CHECKLIST.md`
- `docs/CI_AND_RELEASE.md` — CI jobs, diagnostics artifacts, keystore secrets

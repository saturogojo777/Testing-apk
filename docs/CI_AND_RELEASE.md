# AssetGuard — CI & Release Notes

> Applies to `.github/workflows/android-ci.yml` (Android CI). GitHub Actions is
> the authoritative Android build/test runner for this repository; Arena has no
> Android SDK or emulator, so local/device results are never claimed from CI.

## Workflow layout

| Job | Permissions | Purpose |
|---|---|---|
| `android` | `contents: read` | Checkout, JDK 17, Android 36 SDK, then `lintDebug`, `testDebugUnitTest`, `compileDebugAndroidTestKotlin`, `assembleDebug`, and (Phase 5) R8 `assembleRelease` + `bundleRelease`. Uploads the debug APK artifact, the unsigned release APK/AAB, and the release `mapping.txt` (30-day retention), and — with `if: always()` — lint (`lint-results*.html/.xml`) and unit-test (`test-results/`, `reports/tests/`) diagnostics, so failures can be inspected without temporary diagnostic commits. |
| `release` | `contents: write` | Runs only `needs: android` with `if: success() && github.event_name == 'push'`. Downloads the debug APK, unsigned release APK/AAB, and R8 `mapping.txt` artifacts and publishes them to a GitHub release tagged `phase6-qa-<full-sha>` (created, or updated with `--clobber` on re-runs of the same commit; asset byte sizes are embedded in the release notes). Pull-request runs never publish releases. |

Each push therefore produces a direct APK download at:

```
https://github.com/saturogojo777/Testing-apk/releases/tag/phase6-qa-<commit-sha>
```

(assets: `app-debug.apk`, `app-release-unsigned.apk`, `app-release.aab`,
`mapping.txt`; `build-metadata.txt` with commit SHA, APK/AAB sizes, and
SHA-256 values is in the workflow artifact. See `docs/PLAY_STORE_CHECKLIST.md`
for release signing, Data Safety, and closed-testing steps.)

## Optional fixed debug keystore (GitHub Secrets)

By default every CI run signs the debug APK with the standard, per-runner
Android debug keystore. That means each CI build has a different signature and
cannot be installed as an update over a previous CI build on a phone.

To get a stable signature across CI builds, configure these repository
secrets (**Settings → Secrets and variables → Actions**):

| Secret | Value |
|---|---|
| `DEBUG_KEYSTORE_BASE64` | Base64 of your `.keystore`/`.jks` file (see below) |
| `DEBUG_KEYSTORE_PASSWORD` | Keystore password |
| `DEBUG_KEY_ALIAS` | Key alias inside the keystore |
| `DEBUG_KEY_PASSWORD` | Key password |

When `DEBUG_KEYSTORE_BASE64` is present, the workflow decodes it to
`~/.android/debug.keystore`, exports `DEBUG_KEYSTORE_PATH` (plus the
password/alias secrets) into the job environment, and
`app/build.gradle.kts` applies those values to the `debug` signing config.
When the secret is absent, the step logs
`No DEBUG_KEYSTORE_BASE64 secret configured; using the default Android debug keystore.`
and the build proceeds exactly as before. Blank password/alias secrets fall
back to the standard debug defaults (`android` / `androiddebugkey` / `android`).

### Creating a dedicated QA keystore (once, locally — never commit it)

```bash
# Create a long-lived debug/QA keystore + key
keytool -genkeypair -v \
  -keystore assetguard-debug.keystore \
  -alias androiddebugkey \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass android -keypass android \
  -dname "CN=Android Debug,O=AssetGuard,C=US"
```

Using alias `androiddebugkey` with passwords `android` makes the Gradle
defaults apply; set the matching secrets anyway for explicitness, or choose
stronger passwords and store them in the four secrets above.

### Encoding it for GitHub (performed on your machine, not in this repo)

Linux/macOS:

```bash
base64 -w 0 assetguard-debug.keystore   # copy the single-line output
```

macOS (BSD base64):

```bash
base64 -i assetguard-debug.keystore
```

Windows PowerShell:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("assetguard-debug.keystore"))
```

Paste the output as the `DEBUG_KEYSTORE_BASE64` secret value.

### Safety rules

- **Never commit a real keystore.** `.gitignore` already ignores `*.keystore`,
  `*.jks`, `keystore.properties`, and `debug.keystore`. This repository must
  never contain signing material.
- Treat the base64 secret as sensitive: anyone with it plus the passwords can
  sign updates for QA installs. Prefer a dedicated debug/QA keystore over a
  Play upload key, and rotate it by replacing the secrets if it ever leaks.
- Removing the secrets restores the default per-runner debug keystore with no
  code change.

## Phase 4 verification status

CI compiled only — **not device tested yet**. See `docs/QA_CHECKLIST.md` and
`docs/FEATURE_TRACKER.md` for the Phase 4 evidence rows recorded after the
PR #4 CI runs.

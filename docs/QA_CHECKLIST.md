# AssetGuard — QA Checklist

> **Status:** Phase 1 merged and device QA passed · Phase 2 merged, device QA pending · Phase 3 merged, device QA pending · Phase 4 code written (PR #4 open/unmerged), CI compiled, device QA pending · **Version:** 1.0-phase4-draft
> Used per phase and at final release. A feature is not "done" until every applicable row passes.
>
> **Prototype verification (2027-01-01):** `prototype/test/smoke.test.js` passed **66/66** jsdom journey checks. This covers prototype navigation and simulated data flows only; it does not verify CameraX, ML Kit OCR, Room, WorkManager, native exports, biometrics, or device accessibility. Prototype issues found and fixed include stale overlay timers, dead placeholder actions, missing undo, incomplete delete confirmation, and OCR-to-form state loss.

### Phase 1 evidence (2027-01-01)

| Check | Status | Evidence / limitation |
|---|---|---|
| **Phase 1 Code Written** | ✅ Complete through `ea8bf0e` | Single `:app` Kotlin/Compose project, theme/components, six-route shell, Room layer, warranty utilities/tests, migration scaffold, and CI workflow; PR #1 merged as `55f1346`. |
| **Phase 1 CI Compiled** | ✅ Passed in runs `53108645736` and `53108648821` | `lintDebug`, `testDebugUnitTest`, Android-test Kotlin compilation, and `assembleDebug` passed for commit `ea8bf0e`; APK artifact upload also passed. |
| **Phase 1 Device Tested** | ✅ User-reported real-phone QA passed | The user reported that all six Phase 1 fixes passed at `ea8bf0e`; this is the user’s report, not an assistant device test. |
| **Phase 1 JVM unit tests** | 8 written; CI task passed | Month/year/leap-year and warranty boundary cases are in `WarrantyUtilsTest.kt`; `testDebugUnitTest` passed in run `53108645736`. No local JVM run is claimed. |
| **Phase 1 instrumentation migration test** | Scaffold written; compiled in CI; device not run | v1 creation/validation scaffold is present; Android-test Kotlin compilation passed in CI. Device/emulator execution remains pending. |
| **Phase 2 Code Written** | ✅ Complete through code commit `fc006c6` | Asset CRUD/Passport/timeline, category safe deletion, search/filter/sort, currency/date preferences, Dashboard statistics, and JVM tests are implemented. |
| **Phase 2 CI Compiled** | ✅ Passed in run `53112673064` | `lintDebug`, `testDebugUnitTest` (19 JVM tests), Android-test Kotlin compilation, and `assembleDebug` passed for `fc006c6`; PR #2 checks track later documentation-only updates. |
| **Phase 2 Device Tested** | ⏳ Pending | Phase 2 was merged as `f6495704`; the user will audit the code and test it on a real phone. No Phase 2 install, navigation, persistence, or device result is claimed. |
| **Phase 3 Code Written** | ✅ Complete through code commit `baf96c5` | CameraX capture/import, editable offline OCR review, barcode scanning, document attachments/viewer, Asset Passport integration, and JVM tests are implemented. |
| **Phase 3 CI Compiled** | ✅ Passed in runs `53126567545` and `53126573062` | `lintDebug`, `testDebugUnitTest` (31 JVM tests), Android-test Kotlin compilation, `assembleDebug`, and APK artifact upload passed for the Phase 3 code. |
| **Phase 3 Device Tested** | ⏳ Pending | The user will audit the code and test OCR, Barcode, and Camera on a real phone. No Phase 3 install or device result is claimed. |
| **Phase 3 JVM unit tests** | 31 written; CI task passed | Parser, dashboard statistics, and image-sizing tests passed in CI; no local JVM run is claimed. |
| **Phase 4 Code Written** | ✅ Complete on PR #4 (open, unmerged) | Reminders schedule + daily WorkManager worker + contextual POST_NOTIFICATIONS, SAF ZIP backup/restore with SHA-256 manifest verification before any DB write, PDF/JSON/CSV export, warranty screen, `DocumentStore` UUID fix, split CI release job + always-on diagnostics + optional Secrets debug keystore. Room schema unchanged (v1; no migration). |
| **Phase 4 CI Compiled** | ✅ Passed for code commit `1f21511` (push run `53147582813`, PR run `53147587413`) | `lintDebug`, `testDebugUnitTest` (65 JVM tests: 35 pre-existing + 30 new Phase 4), Android-test Kotlin compilation, `assembleDebug`, APK artifact upload, and the separate `release` job all passed; debug APK published to release `phase4-qa-1f21511696848c30fc1b0563b515fbee90ccce7f`. A later docs-only commit re-ran the same green CI (see PR #4). |
| **Phase 4 Device Tested** | ⏳ Pending | User real-phone audit still required for reminders/notifications, SAF backup/restore round-trip, and PDF/CSV/JSON exports. No Phase 4 device result is claimed. |

---

## 1. Functional

### 1.1 Assets
- [ ] Create asset manually; required-field validation blocks save and shows inline errors.
- [ ] Edit asset; changes persist; timeline records an edit event.
- [ ] Delete asset requires confirmation; undo snackbar works (5s).
- [ ] Rotation / process-death does not lose a draft.
- [ ] Search matches name, brand, model, serial, retailer, tags, notes.
- [ ] Sort (newest, name, value, expiry) and filters produce correct ordering.
- [ ] Warranty status pill colour/icon/text matches true state.

### 1.2 Capture
- [ ] Camera opens, capture saves image before processing.
- [ ] Gallery import works; permission denial shows rationale + settings path.
- [ ] OCR pre-fills fields; every field remains editable.
- [ ] Low-confidence fields are flagged; user can still save.
- [ ] OCR failure falls back to manual entry without losing the image.

### 1.3 Documents
- [ ] Add from camera, gallery and file; thumbnails render.
- [ ] Type badges correct (Receipt/Warranty/Manual/Other).
- [ ] Viewer pinch-zooms; share works for image and PDF.
- [ ] Delete requires confirmation; asset remains.

### 1.4 Warranty & reminders
- [ ] Days-remaining math correct across month/year boundaries and leap years.
- [ ] Expired assets show danger styling; no-warranty shows neutral.
- [ ] Using WorkManager test scheduling, the daily local check posts due reminders within the documented non-exact daily window (allowing OS/battery deferral); never assert an exact alarm.
- [ ] Snooze shifts the due date; Mark done moves it to Done.
- [ ] Reminder rules regenerate pending reminders only.

### 1.5 Export
- [ ] Basic PDF receipt/passport contains correct asset data; Full Claim Packets are post-MVP.
- [ ] JSON export parses and round-trips with valid schema and no data loss.
- [ ] Share sheet opens with the file attached.
- [ ] Export failure shows an error and retry.

### 1.6 Backup & restore
- [ ] Backup creates a valid ZIP with a JSON manifest, referenced files, and SHA-256 checksums.
- [ ] Restore verifies checksums and validates the file before any destructive action.
- [ ] Restore does not duplicate records or files (idempotent re-import using stable IDs).
- [ ] Corrupt backup produces a clear error, not a crash.

### 1.7 Settings & privacy
- [ ] Every settings row navigates somewhere; no dead rows.
- [ ] Theme choice applies immediately and persists.
- [ ] Notification master toggle suppresses all channels.
- [ ] Post-MVP (`S-SEC-01`): app lock gates launch; PIN fallback works; no data visible before unlock.
- [ ] Delete-all requires typed confirmation (post-MVP Data Management scope).

---

## 2. Non-functional

- [ ] Cold start < 1.5s on a mid-tier device.
- [ ] Scrolling lists stay at 60fps with 200+ assets.
- [ ] App works fully offline for all MVP local features; no cloud actions or unapproved pending-state stubs are exposed.
- [ ] No ANRs; disk I/O off the main thread.
- [ ] Database migrations tested (v1→v2 upgrade path).

---

## 3. UI / UX consistency

- [ ] All screens reviewed in light **and** dark themes.
- [ ] Colours/radii/type match `DESIGN_SYSTEM.md` tokens.
- [ ] Bottom navigation shows the correct active item on every screen.
- [ ] Every icon-only control has a content description.
- [ ] Touch targets ≥ 48dp; no overlapping tappable areas.
- [ ] Layouts reflow at 200% font scale and on small (360dp) screens.
- [ ] Contrast ≥ 4.5:1 (text) and ≥ 3:1 (graphics) in both themes.
- [ ] No placeholder functionality is presented as real.

---

## 4. Navigation audit

- [ ] Every clickable element has a defined destination/action (see registry).
- [ ] Back navigation returns to the expected previous screen.
- [ ] Deep links / notification taps open the correct screen.
- [ ] No screen is a dead end.

---

## 5. MVP v1.0 addition checks

### Barcode & QR
- [ ] Offline barcode/QR scanning works for EAN-13/8, UPC-A/E, QR, and Code 128/39 using bundled ML Kit; no network lookup is required.
- [ ] Verify the flashlight toggle and duplicate-scan debounce; repeated scans do not create duplicate field updates.
- [ ] Barcode/QR results populate only `serialNumber`, `sku`, and `model`; no fake product lookup or automatic warranty claim occurs.
- [ ] Camera permission denial offers manual `serialNumber`/`sku`/`model` entry without losing the Add/Edit draft.

### Custom categories
- [ ] Custom category create and rename work and persist across restart.
- [ ] Safe category deletion reassigns every linked asset to **Uncategorized** instead of deleting assets or leaving invalid references.

### Images, memory, and export
- [ ] Saved receipt/asset images are downsampled to a maximum 1600 px long edge at ~80% JPEG quality with ~256 px thumbnails before app-private saving.
- [ ] A budget-device profile completes large-image capture, thumbnail generation, and backup without OOM or ANR; backup ZIP size remains bounded.
- [ ] JSON export parses and round-trips with valid schema and no data loss.
- [ ] CSV export parses with valid headers/rows and round-trips without data loss.

## 6. Test evidence (to be filled during phases)

| Phase | Tests run | Pass | Fail | Notes |
|---|---:|---:|---:|---|
| 0 — prototype | 66 jsdom journey checks | 66 | 0 | Simulated web flows only; native tests pending |
| 1 | 8 JVM unit tests passed in CI; Android-test compilation passed; user real-device QA passed | 8 CI JVM tests | 0 CI JVM failures | Runs `53108645736`/`53108648821`; user verified all six fixes |
| 2 | 19 JVM unit tests passed in CI; Android-test compilation passed; device run pending | 19 CI JVM tests | 0 CI JVM failures | Run `53112673064`; Phase 2 real-device audit pending |
| 3 | 31 JVM unit tests passed in CI; Android-test compilation passed; device run pending | 31 CI JVM tests | 0 CI JVM failures | Runs `53126567545`/`53126573062`; Phase 3 real-device audit pending |
| 4 | PR #4 CI runs `53147582813` (push) + `53147587413` (PR): lintDebug, testDebugUnitTest (65 JVM tests), compileDebugAndroidTestKotlin, assembleDebug — all passed; device run pending | 65 CI JVM tests | 0 CI failures | CI Compiled only (NOT Device Tested yet); diagnostics artifacts (`assetguard-diagnostics-<sha>`) uploaded with `if: always()` |
| 5 | — | — | — | pending |
| 6 | — | — | — | pending |

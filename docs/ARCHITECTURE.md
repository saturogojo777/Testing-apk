# AssetGuard — Native Architecture

> **Status:** G1 approved · Phases 1–3 merged/CI-compiled · Phase 4 code written (PR #4) · device evidence pending for Phases 2–4
> **Scope:** native Phase 1–4 implementation plus the architecture decision record.

## 1. Locked application stack

- **Kotlin**, a **single-activity Jetpack Compose** UI, **Material 3**, and **Navigation Compose**.
- **No XML Views and no XML layout-based screens.** Compose `MaterialTheme`, `ColorScheme`, `Typography`, `Shape`, and modifiers are the UI contract.
- Supporting libraries are CameraX for capture, bundled ML Kit Latin OCR, bundled ML Kit Barcode Scanning, Room for local persistence, WorkManager for local reminder checks, and SAF for user-selected backup locations.
- The barcode dependency is documented as `com.google.mlkit:barcode-scanning:17.3.0`; this documentation pass does not add it to any Gradle file.
- Cloud sync and cloud pending-state stubs are not part of MVP; any future cloud feature requires a separate explicit decision.

## 2. Room data and migration

### Entities and DAOs

The initial logical aggregate uses `Asset`, `Document`, `Reminder`, `Event`, and `Category` entities, with `AssetDao`, `DocumentDao`, `ReminderDao`, `EventDao`, and `CategoryDao`. Asset/document/reminder/event foreign keys and relations are preserved; asset mutations and related timeline events use a transaction.

`Asset` includes purchase, price/currency, warranty start/end, provider/terms, and metadata. `Document` stores app-private content references and metadata. `Reminder` stores the asset link, due date, status, and rule data. `Event` stores basic Notes/Timeline audit facts. Stable IDs are used for backup and restore identity.

### Schema versions and the v1 → v2 test path

The database starts at schema version 1 in Phase 1. The first upgrade must use an explicit `Migration(1, 2)` and must not use destructive fallback for user data. The actual SQL delta for v2 must be recorded with the Phase 1 schema before any v2 implementation; no v2 migration is claimed in Phase 1.

The migration test path is:

1. Create a v1 database fixture containing representative assets, documents, reminders, events, categories, relations, and indexes.
2. Open it with the v2 `Migration(1, 2)`; assert schema version 2 and successful upgrade without data loss.
3. Assert every original row, foreign key, relation, index, and unchanged value remains; assert any newly required fields have their documented defaults/nulls.
4. Run the same path on a low-end emulator/device and test fresh v2 installation separately. Record the SQL and test evidence in Phase 1; jsdom prototype results do not cover this path.

## 3. Offline OCR and barcode/QR decisions

### Latin OCR

MVP uses **ML Kit Text Recognition with the bundled Latin model**, not a network-dependent OCR service. Bundling keeps capture/review offline; dynamic model delivery is not the MVP choice because it undermines the offline-first contract.

**OCR size planning assumption:** approximately **4 MB per recognized script per included ABI**. Latin is the only OCR script bundled initially. Each additional script can add roughly another 4 MB for each ABI included in the APK. The exact APK delta depends on the ML Kit release and ABI selection and must be measured before release; ~4 MB is a planning allowance, not a guaranteed byte count.

`S-AST-05` OCR Review is always an **editable fallback**, not a confirmation-only screen. Every extracted field remains editable, including **Warranty End Date**. Low confidence never blocks saving, and OCR failure retains the image and offers manual entry without losing the draft.

### Barcode & QR Scanner

MVP includes `S-AST-12` using **bundled ML Kit Barcode Scanning**, documented dependency **`com.google.mlkit:barcode-scanning:17.3.0`**, **~2.4 MB**. It works offline alongside bundled Latin OCR.

**Combined offline-first footprint tradeoff:** **~6.4 MB** for the bundled Latin OCR (~4 MB) plus barcode model (~2.4 MB) per included ABI before normal APK/code overhead. This is a planning estimate, not a guaranteed APK byte count; measure the final debug/release APK and account for ABI selection. Adding scripts or ABIs increases the footprint and requires an explicit size decision.

The scanner supports offline EAN-13/EAN-8, UPC-A/UPC-E, QR, Code 128, and Code 39. It has a flashlight toggle, contextual camera-permission fallback with manual entry, and duplicate-scan debounce. **Strict data rule: barcode/QR only populates `serialNumber`/`sku`/`model` — NO online product DB lookup or auto-warranty claim.** A result may fill only those fields in the calling Add/Edit Asset draft. It must never perform an online product database lookup, invent product/warranty data, or make an automatic warranty claim. Scanning alone does not save an Asset or change warranty state.

## 4. Image storage and budget-device ceiling

Before saving receipts or asset photos to app-private storage, downsample and compress them to a **maximum 1600 px long edge at approximately 80% JPEG quality**. Generate an approximately **256 px thumbnail** before saving it as well. Store the compressed image and thumbnail references in Room/app-private storage.

This ceiling is intended to prevent low-end-device OOM and limit backup ZIP growth; it is not a claim that every device is immune to memory pressure. Phase 3/6 tests must exercise large images, repeated captures, thumbnail generation, and backup size on a budget-device profile.

## 5. Reminders decision

MVP uses a **WorkManager periodic daily local check** (approximately every 24 hours) to evaluate due reminders and post local notifications. WorkManager/OS battery behavior can defer or coalesce execution; this is **not an exact alarm** and must not be tested or advertised as one.

On Android 13+, request **`POST_NOTIFICATIONS`** contextually when the user first enables/uses reminders, not in onboarding. Denial does not block manual asset use or in-app reminder records; it only suppresses system notifications. MVP does **not** use exact-alarm permissions or exact-alarm scheduling.

## 6. Storage, backup, and restore

Room data and referenced images/documents live in **app-private storage**. Backup destination selection uses **SAF**; no broad storage permission or automatic cloud upload is required. The image ceiling in section 4 applies before backup files are packaged.

A backup is a **ZIP containing a JSON manifest and referenced payload files**. The manifest records format/schema version, stable record IDs, relative file paths, sizes, and **SHA-256** checksums; a separate checksum entry/file protects the manifest itself without self-hashing. Restore verifies the ZIP structure and checksums **before** any destructive write, then applies a transaction using stable-ID upsert/insert-or-ignore semantics. Repeating the same restore is idempotent and does not duplicate records or files; corrupt or mismatched input aborts with a clear error.

**SQLCipher and passphrase encryption are deferred to an explicit future decision.** MVP documentation must not claim that backups or the database are encrypted.

## 7. Locked SDK, module, and CI baseline

- **`minSdk 26` (Android 8.0+)** and **`targetSdk 36`** are locked for the v1.0 blueprint baseline.
- Use a **single `:app` module** for the Android project.
- **GitHub Actions CI is the authoritative Android build/test runner.** The Phase 1 execution plan is a single `:app` module + Room + Compose + a GitHub Actions **debug APK** build/test run.
- Arena has no Android SDK or emulator: do not assume a local Android build or device test exists. The Phase 1 `Android CI` workflow provides the authoritative Android build/test environment; CI and device evidence remain separately tracked.

## 8. v1.0 monetization and scope boundary

- v1.0 is **100% free and offline**, with **no account, no ads, no artificial core limits, and no Play Billing SDK**. Monetization may be revisited only after post-v1.0 validation and a separate decision.
- v1.0 includes **basic PDF receipt/passport export + JSON/CSV export + basic Notes/Timeline events**.
- **Maintenance & Service Records** and **Full Claim Packets** remain **post-MVP**. They may be designed as later capabilities within existing warranty/export screens, but are not v1.0 features and do not add screen IDs to this inventory.

## 9. G1 boundary

G1 is approved and authorizes Phase 1 native implementation only. Phase 2–4 remain unauthorized until explicit Phase 1 review/device sign-off; CI compilation and device tests are not replaced by this document.

## 10. Phase 4 implementation addendum (PR #4)

Phase 4 ships warranty reminders, SAF backup/restore, and basic export with **no Room schema change**: the database stays at **version 1**, so no v1 → v2 migration is introduced in this phase (the documented migration test path in §2 remains the required route for the first future schema change). Existing `Reminder` rows carry the schedule (`rule` = `WARRANTY_30D`/`WARRANTY_7D`/`WARRANTY_1D`/`WARRANTY_0D`/`WARRANTY_EXPIRED`/`MANUAL`, `status` = `PENDING`/`SNOOZED`/`DONE`); reminder rules and already-notified keys live in app-private preferences.

- **Reminders (S-RMD-01/02/03, S-SET-06):** pure window math in `util/ReminderEngine.kt` — a threshold fires once on the first daily check inside its window (catch-up included), `alreadyNotifiedKeys` makes repeats duplicate-free, expired warranties fire a single after-expiry notice, and the master switch/threshold toggles suppress delivery. `notifications/ReminderWorker.kt` is a WorkManager **daily periodic** `CoroutineWorker` (no exact alarms, no `SCHEDULE_EXACT_ALARM`/`USE_EXACT_ALARM`); it syncs pending auto rows idempotently (regeneration deletes only PENDING rows of disabled thresholds, never DONE/MANUAL) and posts local notifications with `PendingIntent.FLAG_IMMUTABLE` tap intents carrying the asset id. `POST_NOTIFICATIONS` (Android 13+) is requested only from explicit Enable buttons in Reminders/Rules/Notifications — never on cold start or onboarding — and denial keeps the full in-app schedule working.
- **Backup & restore (S-SET-02/03):** `data/backup/BackupService.kt` writes one ZIP via SAF `CreateDocument`: `manifest.json` (format/schema/database versions, counts, per-file SHA-256 + sizes), `manifest.sha256` (checksum of the manifest itself), `data.json` (full Room snapshot with stable ids), and `files/doc-<id>-<name>` payloads for private attachments/thumbnails. Restore copies the picked archive to a temp file and verifies manifest checksum, schema, counts/references, and every payload SHA-256 **before any Room write**; corrupt/invalid archives are rejected cleanly with existing data untouched. Applying a verified restore copies files to deterministic private paths and upserts every row by stable id in one transaction, so re-restoring is idempotent. `allowBackup="false"` is unchanged. Wire formats + validation are pure Kotlin (`util/BackupManifest.kt`, `util/MiniJson.kt`) and JVM tested.
- **Export (S-AST-10, S-AST-09):** passport PDF via framework `PdfDocument` (receipt image embedded when attached), plus assets-list JSON/CSV with RFC 4180 escaping (`util/AssetExport.kt`), all through SAF `CreateDocument`. No third-party PDF/paid/GPL libraries.
- **CI (`docs/CI_AND_RELEASE.md`):** main `android` job is `contents: read`; publishing moved to a separate `release` job (`needs: android`, `contents: write`, push-only); lint/test diagnostics upload unconditionally (`if: always()`); an optional fixed debug keystore can be supplied via GitHub Secrets with clean fallback to the default debug keystore. No keystore is committed (`.gitignore`).

Offline-first invariants are unchanged: no `INTERNET` permission (`tools:node="remove"` retained), no broad storage permissions (SAF only), no exact alarms, no ads/billing/accounts, `minSdk 26` / `targetSdk 36`, single `:app` module, Compose + Material 3.

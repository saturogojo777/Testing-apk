# AssetGuard — Feature & Development Tracker

> **Status:** Phase 1 merged and device QA passed; Phase 2 merged — device QA pending; Phase 3 merged — device QA pending; Phase 4 code written (PR #4, open/unmerged) — CI compiled, device QA pending
> **Current phase:** 4 — Warranty, basic export, reminders & local backup
> **Last updated:** 2027-01-01

**States:** Planned → Designed → Approved → In Development → Implemented → Tested → Blocked; **Deferred** means post-MVP/not currently authorized.

---

## 1. Phase plan (proposed)

### Phase 0 — Blueprint *(this document set)*
- Deliverables: product plan, app map, architecture, screen registry, design system, references, prototype, tracker, QA checklist.
- Prototype: interactive web prototype previously verified; **66/66 jsdom journey checks passed** (prototype only, not native Android tests).
- **Status:** Designed + prototype verified · **Approval:** ✅ G1 approved (2027-01-01)
- The completed G1 sync was documentation-only; its approval subsequently authorized Phase 1 native implementation only.

### Phase 1 — Foundation, Room, theme & CI *(MVP: 5 documented screens + approved Dashboard shell)*
- **Execution plan:** single `:app` module; Kotlin, Jetpack Compose, Material 3, single-activity + Navigation Compose; no XML Views.
- Room entities/DAOs and the explicit v1 → v2 migration test path.
- Theme tokens (light/dark), typography, shape, Compose components.
- **GitHub Actions CI is the authoritative Android build/test runner**, producing a debug APK and running tests. Arena has no Android SDK/emulator; local compilation and device tests are not claimed.
- **Screen reconciliation:** the user approved implementing the five documented foundation screens (`S-SPL-01`, `S-ONB-01/02`, `S-SET-01`, `S-SET-05`) **plus the explicitly requested `S-HOME-01` Dashboard shell**. This is six implemented routes; the audited 5/9/5/8 phase inventory remains unchanged because full Dashboard/assets functionality stays in Phase 2.
- Foundation screens only: no Categories, Barcode/QR, Currency & Units feature screen, CameraX, OCR, Backup, PDF export, or permission wall is implemented in Phase 1.
- **Code Written:** ✅ Phase 1 source, Gradle wrapper/catalog, Room layer, Compose UI, unit tests, migration scaffold, and CI workflow are implemented through commit `ea8bf0e`; PR #1 was merged as `55f1346`.
- **CI Compiled:** ✅ GitHub Actions run `53108645736` and PR run `53108648821` passed `lintDebug`, `testDebugUnitTest` (8 JVM tests), Android-test Kotlin compilation, and `assembleDebug` for commit `ea8bf0e`; the debug APK artifact was uploaded.
- **Device Tested:** ✅ user-reported real-phone QA passed all six Phase 1 fixes at `ea8bf0e` (a user report, not an assistant device test).
- **Depends on:** G1 approval (approved). **Status:** Merged; Phase 2 is the current implementation phase.

### Phase 2 — Assets core, Categories & formatting *(MVP: 9 screens)*
- `S-HOME-01`, `S-AST-01` list, `S-AST-02` passport, `S-AST-03` add, `S-AST-06` edit, `D-02` delete.
- Search/sort/filter: `S-SRCH-01`, `S-SRCH-02`, `D-06`, `D-07`.
- `S-AST-11` Customizable Asset Categories: create/rename and safe deletion; linked assets move to **Uncategorized**, never get deleted.
- `S-SET-07` basic locale/currency/date formatting; no silent currency conversion.
- Empty/loading/error states and draft retention.
- **Code Written:** ✅ Phase 2 asset CRUD, Passport/timeline, category management, search/filter/sort, currency/date preferences, Dashboard statistics, and JVM tests are implemented through code commit `fc006c6`.
- **CI Compiled:** ✅ run `53112673064` passed `lintDebug`, `testDebugUnitTest` (19 JVM tests), Android-test Kotlin compilation, and `assembleDebug` for `fc006c6`; PR #2 checks track subsequent documentation-only updates.
- **Device Tested:** ⏳ pending the user's real-phone Phase 2 audit; no Phase 2 device result is claimed.
- **Depends on:** merged Phase 1. **Status:** Merged as `f6495704`; device audit remains pending.

### Phase 3 — Capture, OCR, Barcode/QR & documents *(MVP: 5 screens)*
- `S-AST-04` camera (CameraX; contextual permission), `S-AST-05` editable OCR review (bundled ML Kit Latin model; includes Warranty End Date), receipt import.
- `S-AST-12` Barcode & QR Scanner using bundled `com.google.mlkit:barcode-scanning:17.3.0`; offline EAN-13/8, UPC-A/E, QR, Code 128/39; flashlight and duplicate debounce; only `serialNumber`/`sku`/`model` are populated, with no online lookup or auto-warranty claim.
- `S-AST-07` documents, `S-AST-08` viewer, `D-09` source sheet.
- Receipt/asset images are downsampled to a 1600 px long edge at ~80% JPEG quality with ~256 px thumbnails before app-private saving.
- **Code Written:** ✅ Phase 3 capture/import, editable OCR review, offline barcode scanning, document attachments/viewer, and JVM tests are implemented through code commit `baf96c5`.
- **CI Compiled:** ✅ push run `53126567545` and PR run `53126573062` passed `lintDebug`, `testDebugUnitTest` (31 JVM tests), Android-test Kotlin compilation, `assembleDebug`, and APK artifact upload.
- **Device Tested:** ⏳ pending the user's real-phone Phase 3 audit; no Phase 3 device result is claimed.
- **Depends on:** merged Phase 2. **Status:** Code Written / CI Compiled — stop after PR #3 CI and the user real-phone audit.

### Phase 4 — Warranty, basic export, reminders & local backup *(MVP: 8 screens)*
- `S-AST-09` basic warranty tracking; `S-AST-10` basic PDF receipt/passport export + JSON/CSV + share.
- **Maintenance & Service Records and Full Claim Packets are post-MVP**, including the full claim-template flow `D-11`; basic Notes/Timeline events remain MVP.
- `S-RMD-01/02/03` basic reminders/rules + WorkManager daily local check; Android 13+ `POST_NOTIFICATIONS` is contextual; no exact alarms.
- `S-SET-02/03` SAF ZIP/JSON manifest backup/restore with SHA-256 checksums and idempotent restore; `S-SET-06` notification settings.
- **Code Written:** ✅ Phase 4 reminders (Room schedule + daily WorkManager worker + contextual permission), SAF backup/restore, PDF/JSON/CSV export, warranty screen, and JVM tests are implemented on PR #4 (open, unmerged). Room schema stays v1 — no migration in this phase (see `ARCHITECTURE.md` §10). Queued fixes also landed: `DocumentStore` UUID suffix, split CI `release` job + always-on diagnostics, optional Secrets-based fixed debug keystore (`docs/CI_AND_RELEASE.md`).
- **CI Compiled:** ✅ PR #4 push run `53147582813` and PR run `53147587413` passed `lintDebug`, `testDebugUnitTest` (65 JVM tests), Android-test Kotlin compilation, `assembleDebug`, artifact upload, and the separate `release` job (APK 83,658,509 bytes, SHA-256 `a576051e…b3596` at code commit `1f21511`).
- **Device Tested:** ⏳ pending the user's real-phone Phase 4 audit; no Phase 4 device result is claimed.
- **Depends on:** Phase 3. **Status:** Code Written — stop after PR #4 CI and the user real-phone audit.

### Phase 5 — Deferred / post-MVP settings & security *(not MVP)*
- Five post-MVP screen IDs: `S-SEC-01`, `S-SET-04`, `S-SET-08`, `S-SET-09`, `S-SET-10`.
- App lock (`S-SEC-01`) is post-MVP. The former `S-ONB-03/04/05` lock-setup, backup-preference, and completion routes are retired from MVP onboarding, not scheduled as permission walls.
- Maintenance & Service Records and Full Claim Packets are also post-MVP capabilities within existing warranty/export screens; they do not add screen IDs to the 35-screen inventory.
- **Depends on:** separate post-MVP approval. **Status:** Deferred

### Phase 6 — Polish & QA
- Accessibility audit, low-end performance/OOM safety, both themes, edge cases, CI/device test suite, docs.
- Applies to the released MVP and to any separately approved post-MVP scope; it does not authorize Phase 2–4 implementation before Phase 1 review.
- **Depends on:** the relevant released phase. **Status:** Planned

### v1.0 scope boundary
- v1.0 is **100% free and offline**, with **no account, no ads, no artificial core limits, and no Play Billing SDK**. Monetization is revisited only after post-v1.0 validation and a separate decision.
- MVP keeps **basic PDF receipt/passport export + JSON/CSV export + basic Notes/Timeline events**. **Maintenance & Service Records** and **Full Claim Packets** are post-MVP capabilities within existing screens, not additional screen IDs.

---

## 2. Feature status matrix

| ID | Feature | Screens | State | Phase | Dependencies | Notes |
|---|---|---|---|---|---|---|
| F01 | App shell & navigation | `S-HOME-01`, bottom nav | Code Written | 1 (shell; full dashboard Phase 2) | G1 | 5-item nav + centre Add; later destinations labelled by phase |
| F02 | Theme system (light/dark) | all | Code Written | 1 | G1 | fixed brand palette; container tokens included |
| F03 | Room data layer | — | Code Written | 1 | G1 | Asset/Document/Reminder/Event/Category + v1 verification/v1→v2 scaffold |
| F04 | Asset CRUD | `S-AST-01/02/03/06`, `D-02` | Code Written | 2 | F01,F03 | validation + draft retention; device audit pending |
| F05 | Search / sort / filter | `S-SRCH-01/02`, `D-06/07` | Code Written | 2 | F04 | full-text-ish matching; device audit pending |
| F06 | Receipt camera capture | `S-AST-04` | Code Written | 3 | F04 | CameraX; contextual permission handling; device audit pending |
| F07 | OCR extraction + review | `S-AST-05` | Code Written | 3 | F06 | bundled ML Kit Latin; every field editable incl. Warranty End Date; device audit pending |
| F08 | Document manager | `S-AST-07/08`, `D-09` | Code Written | 3 | F04 | camera/gallery/file; compressed images + thumbnails; device audit pending |
| F09 | Warranty tracking | `S-AST-09` | Code Written | 4 | F04 | basic coverage/days-remaining math; service records post-MVP; device audit pending |
| F10 | Reminders + notifications | `S-RMD-01/02/03`, `S-SET-06` | Code Written | 4 | F09 | non-exact daily WorkManager check; contextual POST_NOTIFICATIONS; FLAG_IMMUTABLE intents; device audit pending |
| F11 | Basic receipt/passport export | `S-AST-10`, `D-05` | Code Written | 4 | F04,F08,F09 | framework PdfDocument PDF (receipt image when attached) + JSON/CSV via SAF; Full Claim Packets post-MVP; device audit pending |
| F12 | Backup & restore | `S-SET-02/03`, `D-13` | Code Written | 4 | F03 | SAF ZIP + manifest.json/manifest.sha256/data.json, SHA-256 verified before any DB write, stable-id idempotent restore; device audit pending |
| F13 | Privacy / app lock | `S-SET-04`, `S-SEC-01` | Deferred | Post-MVP | separate approval | biometric/PIN; no onboarding setup wall |
| F14 | Settings hub | `S-SET-01/02/03/05/06/07` | Code Written | 1,2,4 | F01 | All MVP rows navigate to real screens (Phase 4 completes Backup/Notifications) |
| F15 | Onboarding | `S-ONB-01/02` | Code Written | 1 | G1 | two lightweight skippable intro slides; no permissions |
| F16 | Accessibility & perf pass | all | Planned | 6 | relevant released phase | AA contrast, TalkBack, low-end OOM safety |
| F17 | Custom Categories CRUD | `S-AST-11` | Code Written | 2 | F03,F04 | create/rename; safe delete reassigns assets to Uncategorized; device audit pending |
| F18 | Home widgets | — | Deferred | Future | F04 | recommended |
| F19 | Cloud sync (Supabase) | — | Deferred | Future | separate approval | **not approved; no MVP stub** |
| F20 | AI categorisation | — | Deferred | Future | separate approval | **not approved** |
| F21 | Barcode & QR Scanner | `S-AST-12` | Code Written | 3 | F04,F06 | bundled ML Kit 17.3.0; offline; only serialNumber/sku/model; no lookup/auto-warranty; device audit pending |
| F22 | Maintenance & Service Records / Full Claim Packets | capabilities within `S-AST-09`/`S-AST-10` and `D-11` | Deferred | Post-MVP | separate approval | no additional screen IDs; basic warranty/export/Notes-Timeline remain MVP |

### Screen scope counts (35-screen audit inventory)

| Scope | Count | Screen IDs |
|---|---:|---|
| MVP Phase 1 | **5** | `S-SPL-01`, `S-ONB-01`, `S-ONB-02`, `S-SET-01`, `S-SET-05` |
| MVP Phase 2 | **9** | `S-HOME-01`, `S-SRCH-01`, `S-SRCH-02`, `S-AST-01`, `S-AST-02`, `S-AST-03`, `S-AST-06`, `S-AST-11`, `S-SET-07` |
| MVP Phase 3 | **5** | `S-AST-04`, `S-AST-05`, `S-AST-07`, `S-AST-08`, `S-AST-12` |
| MVP Phase 4 | **8** | `S-AST-09`, `S-AST-10`, `S-RMD-01`, `S-RMD-02`, `S-RMD-03`, `S-SET-02`, `S-SET-03`, `S-SET-06` |
| **MVP total (Phases 1–4)** | **27** |  |
| **Non-MVP total** | **8** | 5 deferred/post-MVP screens + 3 retired onboarding IDs |
| — Deferred / Post-MVP screens | **5** | `S-SEC-01`, `S-SET-04`, `S-SET-08`, `S-SET-09`, `S-SET-10` |
| — Retired onboarding IDs | **3** | `S-ONB-03`, `S-ONB-04`, `S-ONB-05` |
| **Audited total** | **35** | plus 14 dialogs/bottom sheets/system surfaces |

**Implementation reconciliation (2027-01-01):** the six-route Phase 1 implementation described above is an approved early inclusion of the `S-HOME-01` shell. It does not renumber the audited screen inventory or authorize Phase 2 asset CRUD/search/categories/formatting.

The original 34-screen inventory gained `S-AST-12`; `S-AST-11` moved from Deferred to MVP Phase 2. The three `S-ONB-03/04/05` IDs are retained only to reconcile the original audit inventory. They are retired from MVP onboarding and have no first-run route.

---

## 3. Module dependency graph

```
G1 approval
   │
   ├─▶ F01 shell ──▶ F04 CRUD ──▶ F05 search ──┐
   │                  │                         │
   │                  ├─▶ F06 camera ─▶ F07 OCR  │
   │                  │             └─▶ F21 barcode/QR
   │                  ├─▶ F08 documents ◀────────┤
   │                  └─▶ F09 warranty ─▶ F10 reminders
   │                                            │
   │                                            ▼
   │                                    F11 basic export
   │                                            │
   ├─▶ F02 theme                               │
   ├─▶ F03 data layer ──▶ F12 backup/restore ──┤
   │             │               └──────▶ F14 MVP settings
   │             └──────▶ F17 Categories (MVP Phase 2)
   ├─▶ F15 two-slide onboarding
   └─▶ F16 a11y/perf (final)

F13 privacy/app lock and F22 service records/full claim packets are
post-MVP capabilities, not dependencies of the MVP critical path.
```

---

## 4. Approval & sign-off log

| Date | Gate | Decision | By |
|---|---|---|---|
| 2027-01-01 | G1 | ✅ Approved — docs-only MVP sync; Phase 1 native implementation authorized only | User |
| 2027-01-01 | Phase 1 | ✅ Merged as `55f1346`; user real-device QA passed | User |
| 2027-01-01 | Phase 2 | ✅ Merged as `f6495704`; code written and CI compiled at `fc006c6`; real-device audit pending | Arena / User review pending |
| 2027-01-01 | Phase 3 | Code written at `baf96c5`; CI compiled in runs `53126567545`/`53126573062`; real-device audit pending | Arena / User review pending |
| 2027-01-01 | Phase 4 | Code written on PR #4 (open/unmerged); CI compiled run recorded in QA checklist; real-device audit pending | Arena / User review pending |

---

## 5. Known blockers / risks

| ID | Item | Impact | Mitigation |
|---|---|---|---|
| B01 | ML Kit OCR accuracy on crumpled receipts | Medium | Bundled Latin model; editable review including Warranty End Date; manual fallback and confidence hints |
| B02 | Camera/notification permission denial on some OEMs | Medium | Contextual rationale + settings deep-link; gallery/manual fallback; no onboarding permission wall; barcode manual entry fallback |
| B03 | Backup/image size with many photos | Medium | 1600 px/~80% JPEG ceiling, ~256 px thumbnails, optional exclude-images toggle, ZIP/JSON manifest, SHA-256 and idempotent restore |
| B04 | Reference images have known defects; nine image references remain pending | Low | Ignore logged defects; `S-AST-11`/`S-AST-12` are text-spec only; no placeholders or fabricated PNGs |
| B05 | WorkManager/OS battery delay can move reminder delivery | Medium | Test the documented non-exact daily window; never assert an exact alarm |
| B06 | Barcode false lookup or duplicate scans | Medium | Offline-only decode; only serialNumber/sku/model; duplicate debounce; no online product DB or auto-warranty claim |
| B07 | Phase 2 and Phase 3 real-device evidence is still pending | High for release claims | Phase 1 user QA passed; require explicit user device review for Phases 2 and 3 before release claims |

---

## 6. Definition of Done (per feature)

1. Functionality works end-to-end on device/emulator after approval; GitHub Actions runs the authoritative debug APK build/tests.
2. Data persists across restart; no silent loss.
3. All navigation destinations correct; back stack sane; deferred rows are not dead ends.
4. Empty, loading, error, success states implemented.
5. Works in light **and** dark theme.
6. Automated unit and UI tests pass, including Room v1→v2, barcode/category behavior, image compression/OOM safety, backup restore, and JSON/CSV round-trip tests where applicable.
7. Docs/tracker updated with identical screen counts.
8. No placeholder presented as real functionality, no unapproved cloud stub, no online barcode lookup, and no auto-warranty claim.

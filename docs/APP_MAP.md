# AssetGuard — Application Map & Navigation Architecture

> **Status:** G1 approved · Phase 1 implementation in progress
> **Version:** 1.2-draft  
> **Last updated:** 2027-01-01  
> **Owner:** Product / UX / Android

---

## 1. Product Summary

**AssetGuard** is a privacy-first Android application that turns physical purchases into structured **Asset Passports**: a single, verifiable record containing purchase details, receipt, warranty coverage, manuals, documents, and basic Notes/Timeline events.

### Core value proposition
1. **Never lose a receipt again** — scan once, keep forever, searchable.
2. **Never miss a warranty** — automatic coverage windows, proactive reminders, basic receipt/passport exports.
3. **Prove ownership anywhere** — export a basic PDF receipt/passport plus JSON/CSV for insurance, resale, travel or support.

### Design principles
- **Local-first and offline.** MVP data lives on-device in Room. Cloud is not part of MVP and requires separate approval.
- **Honest UI.** Simulated functionality is labelled. No fake "AI" claims, online product lookup, or unapproved cloud pending-state stubs.
- **One-handed Android.** Primary actions reachable with thumb; bottom navigation + FAB.
- **Accessible by default.** 48dp touch targets, WCAG AA contrast, TalkBack-safe semantics.
- **No dead ends.** Every clickable element has a defined destination or action; deferred screens are hidden until approved.

---

## 2. Information Architecture

### 2.1 Navigation model
- **Bottom navigation bar** with 5 items: `Dashboard`, `Assets`, `Add` (centre action, not a route), `Reminders`, `Settings`.
- **Top app bar** contextual per screen (title, search entry, filter entry, contextual actions).
- **Back stack** follows Android predictive-back; every screen has an explicit back destination documented in `SCREEN_REGISTRY.md`.
- **Modals** are bottom sheets (pickers, filters, destructive confirmations) or dialogs (short confirmations). Full-screen flows are reserved for creation, scanning, barcode/QR capture, document viewing and the two-slide onboarding introduction.

### 2.2 Navigation flowchart

```
Launch / Splash (S-SPL-01)
  ├─ first run → Onboarding (S-ONB-01 ↔ S-ONB-02; 2 skippable intro slides)
  │                  → Dashboard (S-HOME-01)
  └─ returning → Dashboard (S-HOME-01)
       (S-SEC-01 App Lock is post-MVP only, if explicitly enabled later)

Dashboard (S-HOME-01)
  ├─ Search → Search (S-SRCH-01) ↔ Filters (S-SRCH-02 / D-06)
  ├─ Assets (S-AST-01)
  │    ├─ Passport / asset details (S-AST-02)
  │    │    ├─ Edit → Edit Asset (S-AST-06)
  │    │    ├─ Documents → S-AST-07 → Document Viewer (S-AST-08)
  │    │    ├─ Warranty → S-AST-09 → Basic Export (S-AST-10)
  │    │    └─ Add reminder → Reminder Detail (S-RMD-02)
  │    └─ Add / Edit → S-AST-03 / S-AST-06
  │         └─ Serial Number field → Barcode & QR Scanner (S-AST-12)
  ├─ Add (D-01)
  │    ├─ Manual → Add Asset (S-AST-03)
  │    ├─ Scan receipt → S-AST-04 → OCR Review (S-AST-05) → Passport (S-AST-02)
  │    ├─ Scan barcode/QR → S-AST-12 → Add/Edit Asset draft
  │    └─ Restore backup → Restore (S-SET-03)
  ├─ Reminders (S-RMD-01) → Detail (S-RMD-02) / Basic rules (S-RMD-03)
  └─ Settings (S-SET-01)
       ├─ Backup (S-SET-02) ↔ Restore (S-SET-03)
       ├─ Appearance (S-SET-05) / Notifications (S-SET-06)
       ├─ Currency & units (S-SET-07) / Categories (S-AST-11)
       └─ Post-MVP only: Privacy (S-SET-04) → App Lock (S-SEC-01)

Camera permission is requested at S-AST-04 and S-AST-12 when capture is first used.
Notification permission is requested at S-RMD-02/S-SET-06 when reminders are first used.
Neither permission is an onboarding wall.
```

Sheets and dialogs (`D-01`–`D-14`) are modal overlays; they dismiss without applying changes unless the user confirms. Deferred destinations and the post-MVP full-claim template are not presented as dead rows in the MVP UI.

### 2.3 Screen counts and release scope

The original 34-screen audit inventory is now **35 full-screen IDs** after adding `S-AST-12`, plus **14 dialogs/bottom sheets/system surfaces**. `S-AST-11` is promoted into MVP; the three former onboarding setup IDs remain retired for traceability.

| Phase / scope | Screens | Count | Screen IDs |
|---|---|---:|---|
| Phase 1 — foundation, shell & CI | Splash, 2 intro slides, Settings shell, Appearance; foundation/Room/theme/CI only | **5** | `S-SPL-01`, `S-ONB-01`, `S-ONB-02`, `S-SET-01`, `S-SET-05` |
| Phase 2 — assets core, categories & formatting | Dashboard, search/filter, asset list/passport/add/edit, Categories, Currency & units | **9** | `S-HOME-01`, `S-SRCH-01`, `S-SRCH-02`, `S-AST-01`, `S-AST-02`, `S-AST-03`, `S-AST-06`, `S-AST-11`, `S-SET-07` |
| Phase 3 — capture, OCR, barcode & documents | Scan, OCR review, Documents, Viewer, Barcode & QR Scanner | **5** | `S-AST-04`, `S-AST-05`, `S-AST-07`, `S-AST-08`, `S-AST-12` |
| Phase 4 — warranty, basic export, reminders & backup | Warranty, basic PDF/JSON/CSV export, reminders/rules, backup/restore, notifications | **8** | `S-AST-09`, `S-AST-10`, `S-RMD-01`, `S-RMD-02`, `S-RMD-03`, `S-SET-02`, `S-SET-03`, `S-SET-06` |
| **MVP total (Phases 1–4)** |  | **27** |  |
| **Non-MVP total** | 5 deferred/post-MVP screens + 3 retired onboarding IDs | **8** |  |
| — Deferred / Post-MVP screens | App Lock, Privacy/Security, Data Management, About, Help & Feedback | **5** | `S-SEC-01`, `S-SET-04`, `S-SET-08`, `S-SET-09`, `S-SET-10` |
| — Retired onboarding IDs | Former lock setup, backup preference, and completion; no first-run route | **3** | `S-ONB-03`, `S-ONB-04`, `S-ONB-05` |
| **Audited total** |  | **35** | plus 14 dialogs/bottom sheets/system surfaces |

**Phase 1 implementation reconciliation (2027-01-01):** the user approved six implemented routes: the five foundation screens above plus the `S-HOME-01` Dashboard shell requested for Phase 1. The audited phase counts remain 5/9/5/8; the full Dashboard, asset list, CRUD, search, and related features remain Phase 2. Later destinations in the shell are labelled “Coming in Phase X” and contain no simulated data.

**Onboarding resolution:** only `S-ONB-01` and `S-ONB-02` are MVP intro slides. `S-ONB-03` (former lock setup), `S-ONB-04` (former backup preference), and `S-ONB-05` (former completion) are removed from MVP onboarding and are not routed from first run. Backup lives in Settings; app lock is post-MVP `S-SEC-01`; completion is handled by the second intro slide.

**Category and scanner resolution:** `S-AST-11` is MVP Phase 2. Category deletion reassigns linked assets to **Uncategorized** and never deletes an Asset. `S-AST-12` is MVP Phase 3 and is reachable from Add/Edit Asset and the Add sheet; it only fills `serialNumber`, `sku`, and `model` after an offline scan.

---

## 3. Bottom Navigation

| Index | Item | Screen | Badge |
|---|---|---|---|
| 1 | Dashboard | `S-HOME-01` | — |
| 2 | Assets | `S-AST-01` | asset count (optional) |
| 3 | **Add** | opens `D-01` Add sheet | — |
| 4 | Reminders | `S-RMD-01` | active reminder count |
| 5 | Settings | `S-SET-01` | — |

The centre **Add** item is a prominent FAB-style action, not a destination screen. It opens the Add bottom sheet (`D-01`).

---

## 4. Primary User Journeys

### J1 — First-run introduction
`Splash → Onboarding slide 1 → Onboarding slide 2 → Dashboard (empty state) → Add sheet → Manual add → Passport`

Both intro slides are skippable and request no permissions.

### J2 — Scan a receipt
`Dashboard → Add sheet → Scan receipt (contextual camera permission) → Camera capture → OCR review (auto-filled, fully editable including Warranty End Date) → Edit/confirm → Passport → reminder scheduled by the non-exact daily WorkManager check`

### J3 — Basic export
`Asset detail → Warranty → Basic export → PDF receipt/passport or JSON/CSV → share/save`; Full Claim Packets are post-MVP.

### J4 — Find an asset
`Any tab → Search icon → query + filters → Asset detail`

### J5 — Backup & restore
`Settings → Backup → choose SAF destination → export ZIP/JSON manifest with SHA-256 checksums → Restore → validate → confirm overwrite; repeated restore is idempotent`

### J6 — Renew/expire awareness
`Reminders → Reminder detail → Snooze / Mark done / Open asset; daily WorkManager delivery allows OS/battery delay`

### J7 — Barcode & QR capture
`Add/Edit Asset → Serial Number field (or Add sheet) → S-AST-12 → offline decode → only serialNumber/sku/model populated → review/save`; camera fallback and duplicate debounce apply; no online lookup or auto-warranty claim.

### J8 — Custom categories
`Settings → Categories (S-AST-11) → create/rename/delete`; safe deletion reassigns linked assets to **Uncategorized** without deleting assets.

---

## 5. Feature Prioritisation

### 5.1 Essential for MVP (Phases 1–4)
- Native Kotlin + Jetpack Compose + Material 3 + Navigation Compose shell; no XML Views; single `:app` module and GitHub Actions CI baseline.
- Local persistence (Room) with asset, document, warranty, reminder, event and category data.
- Manual asset create/edit/delete with validation; asset list, search, sort and filter.
- Customizable Asset Categories (`S-AST-11`) with create/rename and safe deletion to **Uncategorized**.
- Asset passport detail with basic Notes/Timeline events.
- Receipt camera capture + bundled offline ML Kit OCR + fully editable OCR review, including Warranty End Date.
- Offline Barcode & QR Scanner (`S-AST-12`) using bundled ML Kit; only `serialNumber`/`sku`/`model` are populated, with camera fallback and duplicate debounce.
- Document attachments (camera / file / gallery) with thumbnail grid and viewer; receipt/asset images are downsampled/compressed with a ~256 px thumbnail before app-private saving.
- Warranty tracking with automatic coverage computation.
- Basic reminders with a WorkManager daily local check and contextual Android 13+ notification permission; no exact alarms.
- Basic PDF receipt/passport export + JSON/CSV export + Android share sheet.
- MVP Settings: theme (light/dark/system), basic currency/locale formatting, notifications, Categories, and SAF backup/restore.
- App-private storage, ZIP/JSON manifest backup with SHA-256 checksums and idempotent restore.
- Empty, loading, error, success states everywhere.

### 5.2 Deferred / post-MVP
- Biometric / PIN app lock (`S-SEC-01`) and the associated privacy/setup flow (`S-SET-04`).
- Tags/rooms/locations and the former onboarding setup routes.
- Advanced warranty rule engine beyond the MVP basic daily check and default rules.
- Multi-currency conversion/display beyond locale-aware basic formatting.
- CSV / JSON batch import, home-screen widgets, statistics enhancements, and document drag-and-drop reorder.
- Data Management (`S-SET-08`), About (`S-SET-09`), and Help & Feedback (`S-SET-10`) until separately approved.
- **Maintenance & Service Records** and **Full Claim Packets**, including the full claim-template flow (`D-11`), remain post-MVP even when hosted within existing warranty/export screens.

### 5.3 Future features
- End-to-end encrypted cloud sync (Supabase / user-owned bucket), household sharing with roles, AI categorisation and depreciation estimates, resale/donation handoff, and smart-home integration. None has an unapproved MVP stub. Online product database lookup and automatic warranty claims are not part of barcode/QR behavior.

### 5.4 Unnecessary / low-value (explicitly rejected)
- Social feed, follower graphs, gamification, leaderboards.
- Advertising or affiliate product placements.
- AR/3D asset visualisation, crypto/token features.
- Redundant "AI chat" that adds no data value.

### 5.5 v1.0 monetization and scope boundary

v1.0 is **100% free, offline, with no account, no ads, no artificial core limits, and no Play Billing SDK**. Monetization is revisited only after post-v1.0 validation and a separate decision. v1.0 keeps **basic PDF receipt/passport export + JSON/CSV export + basic Notes/Timeline events**; **Maintenance & Service Records** and **Full Claim Packets** are post-MVP.

**Why these matter:** the MVP scope covers the coherent "capture → organise → remind → prove" loop without upfront security/backup/permission walls or monetization/account barriers. Deferred capabilities remain visible in the audit inventory but are not silently implemented.

---

## 6. Data Model (logical)

```
Asset
  id, name, brand, model, categoryId, serialNumber, sku
  purchaseDate, purchasePrice, currency, retailer, quantity
  warrantyStart, warrantyEnd, warrantyProvider, warrantyTerms
  notes, tags[], room, rating, createdAt, updatedAt
  ├─ Document[]   id, assetId, type(RECEIPT/MANUAL/WARRANTY/OTHER), uri, label, createdAt
  ├─ Reminder[]   id, assetId, title, dueAt, rule, status(PENDING/DONE/SNOOZED), channel
  └─ Event[]      id, assetId, type, message, createdAt   (basic Notes/Timeline)
```

Persistence: **Room** (SQLite). Images/documents use app-private storage after downsampling/compression and thumbnail generation; the database stores references and metadata. Barcode/QR results only populate `serialNumber`, `sku`, and `model`; they never trigger an online lookup or automatic warranty claim. Deleting a category reassigns linked assets to **Uncategorized**. See `ARCHITECTURE.md` for entities/DAOs, migration testing, offline OCR/barcode decisions, image ceilings, reminders, SAF backup/checksums/idempotent restore, SDK/CI baseline, and the v1.0 scope boundary. Prices retain an ISO currency code and locale-aware display formatting; no silent currency conversion or hardcoded PKR/Daraz sample is required.

---

## 7. Approval Gates

| Gate | artefact | Required to proceed |
|---|---|---|
| G1 | Product plan, app map, architecture, screen map, design system, references | Explicit user approval; no native code yet |
| G2 | Phase plan approval (MVP Phases 1–4) | Phase 1 code |
| G3 | Post-phase QA sign-off per module | Next phase |

**Next step:** G1 is approved and the six-route Phase 1 implementation is code-written. Wait for CI review and explicit device test/sign-off before starting Phase 2.

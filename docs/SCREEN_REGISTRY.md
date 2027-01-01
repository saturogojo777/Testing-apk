# AssetGuard — Screen Registry

> **Status:** G1 approved · Phase 1 code written · CI compiled · device QA pending · **Version:** 1.1-draft
> **Inventory:** 35 audited full-screen IDs (27 MVP + 8 non-MVP: 5 deferred/post-MVP + 3 retired onboarding IDs) + 14 dialogs/bottom sheets/system surfaces.  
> **Phase counts:** MVP Phase 1 = 5; Phase 2 = 9; Phase 3 = 5; Phase 4 = 8.  
> Deferred IDs are retained for traceability and are not MVP routes; three former onboarding setup IDs are retired from first run. Every active entry lists purpose, entry points, components, actions and destinations, back behavior, data, states, related screens, and acceptance criteria.

## Navigation and state conventions

- **Full-screen routes** use the Android back stack. Back returns to the documented entry screen and preserves the relevant draft, query, tab, or filter.
- **Bottom sheets and dialogs** dismiss on Cancel, backdrop, or system Back without applying changes. A destructive confirmation never executes its primary action on dismissal.
- **Bottom-tab roots** (`S-HOME-01`, `S-AST-01`, `S-RMD-01`, `S-SET-01`) return to the previous tab or exit the app when there is no previous tab; they do not create an ever-growing tab back stack.
- **Simulated prototype actions** are labelled. Native camera, OCR, notifications, files, biometrics, and sharing remain unimplemented until their approved phase.
- **Data rule:** a screen never silently discards a dirty form, selected document, query, or filter. Validation errors stay inline and focus the first invalid field.

---

**Phase 1 implementation note (2027-01-01):** `S-SPL-01`, `S-ONB-01/02`, `S-SET-01`, and `S-SET-05` are implemented, along with the explicitly approved `S-HOME-01` Dashboard shell. The shell is an early implementation exception; the full Dashboard/assets feature set remains Phase 2. Phase 2–4 destinations are explicit “Coming in Phase X” notices, not simulated functionality.

## Group A — System & Onboarding

### S-SPL-01 — Splash / Launch
- **Type / purpose:** Full-screen transition; brand moment and route decision.
- **Entry points:** App icon cold start or process restore.
- **UI components:** Logo, wordmark, loading indicator.
- **Actions / destinations:** No user action; auto-advance to `S-ONB-01` on first run, otherwise `S-HOME-01`. A post-MVP lock may route to `S-SEC-01` only when explicitly enabled later.
- **Back:** Not applicable; the transition cannot be interrupted.
- **Data displayed:** Persistence-ready flag only.
- **Data created / modified:** None.
- **States:** Loading; persistence error shows a retry action rather than a blank screen.
- **Related screens:** `S-ONB-01`, `S-SEC-01` (post-MVP), `S-HOME-01`.
- **Acceptance criteria:** Never shown twice in one session; cold start below 1.5s on a mid-tier device; no asset data flashes before an enabled post-MVP unlock.

### S-ONB-01 — Welcome (MVP Phase 1; intro 1/2)
- **Type / purpose:** Lightweight first-run introduction, slide 1 of 2; explain the product value without requesting permissions.
- **Entry points:** First run from `S-SPL-01`.
- **UI components:** Original illustration, headline, value bullets, progress `1/2`, Get started, Skip.
- **Actions / destinations:** Get started → `S-ONB-02`; Skip → `S-HOME-01` with defaults.
- **Back:** Exit onboarding to the system launcher; no asset data is created.
- **Data displayed:** Static product introduction only; no permission-status controls.
- **Data created / modified:** Onboarding-seen flag only after Skip or completion; no permission preference flags.
- **States:** Loading illustration; no error state required.
- **Related screens:** `S-ONB-02`, `S-HOME-01`.
- **Acceptance criteria:** Progress is `1/2`; both actions have a destination; Skip does not request camera or notification permission.

### S-ONB-02 — Local-first introduction (MVP Phase 1; intro 2/2)
- **Type / purpose:** Lightweight second and final intro slide; explain local-first storage and defer backup until Settings.
- **Entry points:** `S-ONB-01` Get started.
- **UI components:** Original illustration/privacy note, headline, two short value bullets, progress `2/2`, Open dashboard, Skip.
- **Actions / destinations:** Open dashboard or Skip → `S-HOME-01`; no camera or notification permission request.
- **Back:** `S-ONB-01` before completion; after completion, normal app back behavior applies.
- **Data displayed:** Local-storage explanation only; no upfront permission wall.
- **Data created / modified:** Onboarding-complete flag only after Open dashboard or Skip; no asset or permission data.
- **States:** Success only; persistence failure shows Retry.
- **Related screens:** `S-ONB-01`, `S-HOME-01`, `S-SET-02` (backup later in Settings).
- **Acceptance criteria:** Exactly two lightweight skippable intro slides; entering the dashboard marks onboarding complete exactly once; manual workflows remain available without permissions.

### Deferred / retired onboarding IDs (not MVP routes)
| ID | Disposition |
|---|---|
| `S-ONB-03` | Former App lock setup — retired from MVP onboarding; app lock is post-MVP `S-SEC-01`. |
| `S-ONB-04` | Former Backup preference — retired from MVP onboarding; backup is `S-SET-02` in Settings. |
| `S-ONB-05` | Former Completion — retired from MVP onboarding; completion is handled by `S-ONB-02`. |

These IDs remain in the original 34-screen audit inventory (now 35 IDs after adding S-AST-12) only for traceability. They have no first-run route and are not MVP implementation work.

### S-SEC-01 — App Lock (Deferred / Post-MVP)
- **Type / purpose:** Post-MVP security gate; not part of MVP or onboarding.
- **Entry points:** Post-MVP launch/resume only when a lock is explicitly enabled; no first-run entry.
- **UI components:** Future logo, biometric button, PIN pad, Use PIN fallback, and error message.
- **Actions / destinations:** Future successful unlock → previous destination; Use PIN → PIN entry on this screen; failure → stay and retry with backoff. No MVP destination.
- **Back:** Does not bypass an enabled post-MVP lock; exits the app or remains locked. Preview mode returns to `S-SET-04` only after that scope is approved.
- **Data displayed:** Lock status only in the post-MVP flow; no asset data before unlock.
- **Data created / modified:** Future failed-attempt counter and lock timestamp; raw PIN is never stored.
- **States:** Future biometric unavailable, incorrect PIN, too many attempts, and process-death-while-locked states.
- **Related screens:** `S-SPL-01`, `S-SET-04` (both post-MVP).
- **Acceptance criteria:** Deferred/post-MVP only; when later approved, no data is visible before unlock, PIN fallback works, and attempts are rate-limited.

---

## Group B — Dashboard & Search

### S-HOME-01 — Dashboard
- **Type / purpose:** Full-screen tab root; at-a-glance asset and warranty health.
- **Entry points:** Bottom tab Dashboard, `S-ONB-02` completion, or an enabled post-MVP app unlock.
- **UI components:** Greeting, asset/value/coverage stats, expiring-soon list, coverage ring, recent assets, Add asset CTA.
- **Actions / destinations:** Search → `S-SRCH-01`; Reminders/bell/expiring card → `S-RMD-01`; recent or expiring asset → `S-AST-02`; Add asset → `D-01`; View all assets → `S-AST-01`.
- **Back:** Previous tab or exit app; it is a tab root.
- **Data displayed:** Asset count, total value, coverage percentage, upcoming/expired warranties, recent assets.
- **Data created / modified:** None directly; aggregates Room data.
- **States:** Loading skeleton; first-run empty state with one Add CTA; persistence error with Retry.
- **Related screens:** `S-AST-01`, `S-AST-02`, `S-RMD-01`, `S-SRCH-01`, `D-01`.
- **Acceptance criteria:** Every card has a destination; empty state has exactly one primary CTA; aggregates update after CRUD.

### S-SRCH-01 — Search
- **Type / purpose:** Full-screen search and result discovery.
- **Entry points:** Dashboard/Assets search icon, category browse, notification deep link.
- **UI components:** Search field, recent-search chips, category chips, result list, Filters and Sort actions.
- **Actions / destinations:** Query input updates results; recent chip sets query; category chip → `S-AST-01` with category filter; result → `S-AST-02`; Filters → `D-06`; Sort → `D-07`; no-results Create asset → `D-01`; Clear query → recent state.
- **Back:** Previous tab or entry screen, preserving query and filters.
- **Data displayed:** Matching assets across name, brand, model, serial, retailer, tags, and notes.
- **Data created / modified:** Recent-query preference only; no asset changes.
- **States:** Empty initial state, loading, no results with Create CTA, persistence error with Retry.
- **Related screens:** `S-AST-01`, `S-AST-02`, `S-SRCH-02`, `D-06`, `D-07`, `D-01`.
- **Acceptance criteria:** Query updates results below 200ms in the prototype target; keyboard search works; no-results CTA is not a dead end.

### S-SRCH-02 — Filters (dedicated)
- **Type / purpose:** Full-screen advanced facet filtering.
- **Entry points:** `D-06` See all filters; Assets filter entry.
- **UI components:** Category, warranty status, date range, price range, tags, room, Reset, Apply.
- **Actions / destinations:** Facet controls update a draft; Apply → return to `S-SRCH-01` or `S-AST-01` with the filter payload; Reset clears the draft.
- **Back:** Return to the invoking sheet/list without applying the draft.
- **Data displayed:** Current filter draft and result count preview.
- **Data created / modified:** Filter preference only after Apply.
- **States:** Invalid range shows inline error; empty result preview offers Clear filters.
- **Related screens:** `S-SRCH-01`, `S-AST-01`, `D-06`.
- **Acceptance criteria:** Applied filters appear as removable chips; Reset never applies accidentally; Back discards the draft.

---

## Group C — Assets

### S-AST-01 — Assets (Library)
- **Type / purpose:** Full-screen tab root; browse, sort, filter, and manage assets.
- **Entry points:** Bottom tab Assets, dashboard View all, search category.
- **UI components:** List/grid toggle, search field, filter chips, sort menu, asset cards, Add FAB.
- **Actions / destinations:** Asset card → `S-AST-02`; Add FAB → `D-01`; Search → `S-SRCH-01`; Filter → `D-06`; Sort → `D-07`; grid/list toggle changes layout in place; long-press selection → `D-02`.
- **Back:** Previous tab or exit app; it is a tab root.
- **Data displayed:** All assets with category, warranty status, value, and thumbnail.
- **Data created / modified:** Sort/filter/layout preferences only.
- **States:** Loading skeleton; empty state with Add CTA; no-results state with Clear filters; error with Retry; pull-to-refresh reloads Room.
- **Related screens:** `S-AST-02`, `S-AST-03`, `S-SRCH-01`, `S-SRCH-02`, `D-01`, `D-02`, `D-06`, `D-07`.
- **Acceptance criteria:** Warranty pills are correct; selection mode exits cleanly; every visible control has an action.

### S-AST-02 — Asset Passport (Detail / asset details)
- **Type / purpose:** Full-screen single source of truth for one asset.
- **Entry points:** `S-AST-01`, dashboard recent/expiring card, search result, reminder.
- **UI components:** Hero image/name/status, quick stats, Edit/Documents/Warranty/Export actions, Overview/Documents/Warranty/Timeline tabs, overflow menu.
- **Actions / destinations:** Edit → `S-AST-06`; Documents tab or Docs action → `S-AST-07`; document tap → `S-AST-08`; Warranty tab → `S-AST-09`; Export → `S-AST-10`; Share → `D-08`; Delete → `D-02`; Add reminder → `S-RMD-02` in create mode.
- **Back:** Previous list/detail entry, preserving the selected tab.
- **Data displayed:** Full asset record plus related documents, reminders, and events.
- **Data created / modified:** None directly; child screens modify related records.
- **States:** Loading; deleted/not-found state returns to Assets; error with Retry.
- **Related screens:** `S-AST-06`, `S-AST-07`, `S-AST-08`, `S-AST-09`, `S-AST-10`, `S-RMD-02`, `D-02`, `D-08`.
- **Acceptance criteria:** Primary actions are reachable within two taps; timeline records creation, edits, documents, and warranty events.

### S-AST-03 — Add Asset (Manual)
- **Type / purpose:** Full-screen validated asset creation form.
- **Entry points:** `D-01` Add manually; Assets Add FAB; OCR Edit manually for a new asset.
- **UI components:** Name, category, brand/model, serialNumber/sku/model with Scan barcode/QR, purchase date, price/currency, retailer, warranty dates/provider/terms, tags, room, notes, photo, Save/Cancel.
- **Actions / destinations:** Save after validation → `S-AST-02`; Cancel → `D-02` if dirty, otherwise previous screen; Category → `D-03`; dates → `D-04`; tags → `D-10`; Scan receipt → `S-AST-04`; Serial Number scan → `S-AST-12`; Autofill from receipt → `S-AST-05`; photo picker stays on the draft.
- **Back:** Previous entry; dirty draft triggers `D-02` rather than silent loss.
- **Data displayed:** Draft values and inline validation.
- **Data created / modified:** New Asset, optional photo URI, and optional warranty Reminder only after Save.
- **States:** Required-name error, invalid price/date error, loading save, draft retained across rotation/process death.
- **Related screens:** `S-AST-02`, `S-AST-04`, `S-AST-05`, `S-AST-12`, `D-02`, `D-03`, `D-04`, `D-10`.
- **Acceptance criteria:** Name is required; end date is not before start; price is numeric; no duplicate asset is created on repeated Save; barcode/QR only fills serialNumber/sku/model and never triggers an online lookup or auto-warranty claim.

### S-AST-04 — Scan Receipt
- **Type / purpose:** Full-screen camera/gallery capture flow.
- **Entry points:** `D-01` Scan receipt; Add form Scan receipt; Retake from OCR.
- **UI components:** Camera preview, receipt guidance frame, Capture, Gallery, Torch, Close, simulated badge in prototype.
- **Actions / destinations:** Capture → process image → `S-AST-05`; Retake stays on capture; Gallery → system picker → `S-AST-05` or error; Torch toggles camera state; Close → previous entry.
- **Back:** Previous entry; captured temporary image is discarded only after confirmation if unprocessed.
- **Data displayed:** Camera preview and processing status.
- **Data created / modified:** Temporary image URI; no Asset until OCR review is confirmed.
- **States:** Permission denied with rationale/settings path, processing spinner, capture error with Retry, gallery fallback.
- **Related screens:** `S-AST-05`, `D-01`, `S-AST-03`.
- **Acceptance criteria:** Image is downsampled/compressed to a 1600 px long edge at ~80% JPEG quality with a ~256 px thumbnail and persisted before OCR; permission denial never blocks manual entry; prototype labels capture as simulated.

### S-AST-05 — OCR Review
- **Type / purpose:** Full-screen editable review of extracted receipt fields.
- **Entry points:** `S-AST-04` capture/gallery; Add form Autofill from receipt.
- **UI components:** Receipt thumbnail/text, editable extracted fields including **Warranty End Date**, consistent confidence hints, Confirm, Edit manually, Retake.
- **Actions / destinations:** Confirm → save new Asset and → `S-AST-02`, or return to `S-AST-06` when editing an existing Asset; Edit manually → `S-AST-03` for new or `S-AST-06` for existing with the same draft; Retake → `S-AST-04`.
- **Back:** `S-AST-04`, preserving the OCR draft.
- **Data displayed:** Extracted values, confidence, and receipt image.
- **Data created / modified:** Staged draft only until Confirm; confirmed Asset and receipt Document are then persisted.
- **States:** Low-confidence warning, OCR failure with Manual entry fallback, processing/error retry.
- **Related screens:** `S-AST-03`, `S-AST-04`, `S-AST-06`, `S-AST-02`.
- **Acceptance criteria:** Every field, including Warranty End Date, remains editable; confidence presentation is consistent and never blocks saving; manual edit preserves extracted values.

### S-AST-06 — Edit Asset
- **Type / purpose:** Full-screen validated form for an existing asset.
- **Entry points:** `S-AST-02` Edit; OCR Confirm/Edit manually for an existing asset; Warranty edit.
- **UI components:** Same form as `S-AST-03`, prefilled, Save changes, Discard.
- **Actions / destinations:** Save → `S-AST-02`; Discard → `D-02` then `S-AST-02`; Category/date/tag controls → `D-03`/`D-04`/`D-10`; Serial Number scan → `S-AST-12`.
- **Back:** `S-AST-02`; dirty changes trigger discard confirmation.
- **Data displayed:** Existing Asset values and validation errors.
- **Data created / modified:** Updated Asset and an audit Event; no duplicate Asset.
- **States:** Loading, validation error, save error with Retry, draft retention.
- **Related screens:** `S-AST-02`, `S-AST-03`, `S-AST-05`, `S-AST-09`, `S-AST-12`, `D-02`.
- **Acceptance criteria:** `updatedAt` changes; basic Notes/Timeline records the edit; repeated Save does not duplicate data; barcode/QR only fills serialNumber/sku/model and never triggers an online lookup or auto-warranty claim.

### S-AST-07 — Documents
- **Type / purpose:** Full-screen document manager for one asset.
- **Entry points:** `S-AST-02` Documents tab or Docs action.
- **UI components:** Compressed ~256 px thumbnail grid, type badges, Add document tile, sort, empty state.
- **Actions / destinations:** Add → `D-09`; document tap → `S-AST-08`; long-press Delete → `D-02`; Rename → inline editor on this screen; Sort changes order in place.
- **Back:** `S-AST-02` with Documents tab selected.
- **Data displayed:** Document metadata and thumbnails for the Asset.
- **Data created / modified:** Document records only after a source is chosen and capture/import completes.
- **States:** Empty state with Add CTA, loading, decode/upload error with Retry.
- **Related screens:** `S-AST-02`, `S-AST-08`, `D-02`, `D-09`.
- **Acceptance criteria:** Type badges are correct; delete requires confirmation; the Asset remains after document deletion.

### S-AST-08 — Document Viewer
- **Type / purpose:** Full-screen zoomable image/PDF viewer.
- **Entry points:** `S-AST-07` or document tap in `S-AST-02`.
- **UI components:** Zoomable document, label/type/date, Share, Rename, Delete.
- **Actions / destinations:** Share → `D-08`; Rename → inline editor on this screen; Delete → `D-02` then `S-AST-07`; zoom/pan stays on this screen.
- **Back:** `S-AST-07`.
- **Data displayed:** Document metadata and file content.
- **Data created / modified:** Rename/delete changes the Document record; sharing creates no database record.
- **States:** Missing-file and decode-error states with Back to Documents; loading indicator.
- **Related screens:** `S-AST-07`, `S-AST-02`, `D-02`, `D-08`.
- **Acceptance criteria:** Pinch zoom works; image/PDF share uses the system share sheet; deletion returns to a valid document list.

### S-AST-09 — Warranty (MVP Phase 4; service records post-MVP)
- **Type / purpose:** Full-screen basic coverage details and warranty actions; Maintenance & Service Records are post-MVP.
- **Entry points:** `S-AST-02` Warranty tab; reminder asset link.
- **UI components:** Coverage ring/days remaining, provider, terms, start/end dates, linked reminder, Basic export. Service history is post-MVP and hidden in MVP.
- **Actions / destinations:** Edit warranty → `S-AST-06`; Basic export → `S-AST-10`; Add reminder → `S-RMD-02`; Maintenance & Service Records → post-MVP only (hidden in MVP); Back → `S-AST-02` Warranty tab.
- **Back:** `S-AST-02` Warranty tab.
- **Data displayed:** Warranty dates, coverage state, provider/terms, related reminder. Service events are post-MVP.
- **Data created / modified:** None directly; edit/reminder screens modify related records.
- **States:** No-warranty empty state with Add warranty details → `S-AST-06`; expired state; date-calculation error with Retry.
- **Related screens:** `S-AST-02`, `S-AST-06`, `S-AST-10`, `S-RMD-02`.
- **Acceptance criteria:** Days-remaining math handles month/year boundaries and leap years; expired styling is not colour-only; basic export works; Maintenance & Service Records and Full Claim Packets are not presented in MVP.

### S-AST-10 — Basic Export (MVP Phase 4; Full Claim Packets post-MVP)
- **Type / purpose:** Full-screen basic PDF receipt/passport + JSON/CSV export; Full Claim Packets are post-MVP.
- **Entry points:** `S-AST-02` Export; `S-AST-09` Basic export.
- **UI components:** Basic receipt/passport section toggles, PDF/JSON/CSV format picker, preview, Export and Share. Full claim template is post-MVP and hidden in MVP.
- **Actions / destinations:** Toggles update selection; format → `D-05`; Preview changes the inline preview; Export generates the selected basic file then opens `D-08`; Share → `D-08`; Full claim template → `D-11` (post-MVP only); Cancel → previous screen.
- **Back:** `S-AST-09` or `S-AST-02`, preserving the export draft.
- **Data displayed:** Asset data and selected basic sections/formats.
- **Data created / modified:** Export file only after explicit Export; no database change.
- **States:** Generating spinner, success with file/share action, failure with Retry; prototype labels file generation as simulated.
- **Related screens:** `S-AST-02`, `S-AST-09`, `D-05`, `D-08`; `D-11` is post-MVP.
- **Acceptance criteria:** Basic PDF receipt/passport and JSON/CSV contain correct Asset data and round-trip validly; failure never reports false success; Full Claim Packets are not presented in MVP.

### S-AST-11 — Customizable Asset Categories (MVP Phase 2)
- **Type / purpose:** Full-screen customizable category management.
- **Entry points:** Settings → Categories; `D-03` Manage (MVP).
- **UI components:** Category list, Add/Rename sheet, Delete confirmation, asset counts, and Uncategorized fallback.
- **Actions / destinations:** Select → return category payload to `S-AST-03`/`S-AST-06`; Add/Rename → inline sheet on this screen; Delete → `D-02`, then reassign linked Assets to **Uncategorized** without deleting Assets.
- **Back:** Previous Settings or form entry, preserving the form draft.
- **Data displayed:** Categories and asset counts.
- **Data created / modified:** Category records and Asset category references after explicit changes; deletion transaction reassigns linked Assets to Uncategorized.
- **States:** Empty category list with Add CTA; delete error with Retry; no invalid category references after deletion.
- **Related screens:** `S-SET-01`, `S-AST-03`, `S-AST-06`, `D-02`, `D-03`.
- **Acceptance criteria:** Create and rename work; deleting a category reassigns linked assets to **Uncategorized** instead of deleting assets; no asset is deleted and no invalid category reference remains.

### S-AST-12 — Barcode & QR Scanner (MVP Phase 3)
- **Type / purpose:** Full-screen offline barcode/QR capture for Add/Edit Asset; no online product lookup.
- **Entry points:** `S-AST-03`/`S-AST-06` Serial Number field with the existing draft; `D-01` Scan barcode/QR with a new Add Asset draft.
- **UI components:** Camera preview, flashlight toggle, decoded-value/status row, duplicate-scan message, manual serialNumber/sku/model entry fallback, Cancel.
- **Actions / destinations:** Scan/capture → offline decode and return only `serialNumber`, `sku`, and `model` to the calling draft; duplicate scans inside the debounce window are ignored with feedback; flashlight toggles; permission denial → rationale/settings path plus manual entry; Close/Back → calling form with draft preserved.
- **Back:** `S-AST-03` or `S-AST-06`, preserving the dirty draft and prior values.
- **Data displayed:** Decoded value/format and scan status only; no online product or warranty data.
- **Data created / modified:** Staged draft fields only until the calling form is saved; scanning alone creates no Asset and changes no warranty state.
- **States:** Camera permission denied, camera error, no code detected, unsupported format, duplicate debounce, offline/manual fallback.
- **Related screens:** `S-AST-03`, `S-AST-06`, `D-01`.
- **Acceptance criteria:** Bundled ML Kit works offline for EAN-13/8, UPC-A/E, QR, Code 128/39; flashlight and debounce work; only serialNumber/sku/model are populated; no online product DB lookup or automatic warranty claim; camera denial never blocks manual entry.

---

## Group D — Reminders

### S-RMD-01 — Reminders
- **Type / purpose:** Full-screen tab root for upcoming, done, and expired reminders.
- **Entry points:** Bottom tab Reminders; dashboard bell/expiring card.
- **UI components:** Upcoming/Done/Expired segmented control, reminder rows, Add reminder FAB, rules settings action.
- **Actions / destinations:** Row → `S-RMD-02`; asset name → `S-AST-02`; Add reminder → `S-RMD-02` create mode; settings → `S-RMD-03`; segmented control filters in place.
- **Back:** Previous tab or exit app; it is a tab root.
- **Data displayed:** Reminder title, Asset, due date, status, and badge count.
- **Data created / modified:** None directly; detail/rules screens modify reminders.
- **States:** Empty state per segment with New reminder CTA; error with Retry; overdue highlighting with text/icon.
- **Related screens:** `S-RMD-02`, `S-RMD-03`, `S-AST-02`, `S-HOME-01`.
- **Acceptance criteria:** Badge count matches active reminders; snoozed reminders appear under Upcoming, not Expired.

### S-RMD-02 — Reminder Detail / Edit
- **Type / purpose:** Full-screen reminder detail and editing.
- **Entry points:** `S-RMD-01` row or Add reminder FAB.
- **UI components:** Title, Asset link, due date, repeat/notes, Mark done, Snooze 7 days, Delete.
- **Actions / destinations:** Asset link → `S-AST-02`; due date → `D-04`; Mark done updates status and returns to `S-RMD-01`; Snooze updates due date/status and stays or returns to list; Delete → `D-02` then `S-RMD-01`; Save edits inline.
- **Back:** `S-RMD-01`; dirty edits are discarded only after confirmation.
- **Data displayed:** Reminder fields and linked Asset.
- **Data created / modified:** New or updated Reminder; completion/snooze/delete status changes.
- **States:** Missing reminder returns to list; validation error for missing title/date; notification permission error with Settings path.
- **Related screens:** `S-RMD-01`, `S-AST-02`, `D-02`, `D-04`.
- **Acceptance criteria:** Completing hides the item from Upcoming; snooze pushes the due date; delete requires confirmation.

### S-RMD-03 — Reminder Rules
- **Type / purpose:** Full-screen automatic warranty reminder configuration.
- **Entry points:** `S-RMD-01` settings; Settings → Reminder rules.
- **UI components:** MVP basic 30/7/1-day and expiry defaults, quiet-hours editor, timezone display; advanced custom rule editing is post-MVP.
- **Actions / destinations:** Toggles update rules and regenerate pending reminders only; quiet-hours editor updates settings in place; Back returns to the invoking screen.
- **Back:** `S-RMD-01` or `S-SET-01`, according to entry point.
- **Data displayed:** Rule states, quiet hours, timezone.
- **Data created / modified:** Reminder rule settings and pending Reminder rows; done reminders remain untouched.
- **States:** Invalid quiet-hours range shows inline error; regeneration failure shows Retry.
- **Related screens:** `S-RMD-01`, `S-RMD-02`, `S-SET-06`.
- **Acceptance criteria:** Changing rules does not alter completed reminders; notification master switch still suppresses delivery; the daily WorkManager check is non-exact and uses no exact-alarm permission in MVP.

---

## Group E — Settings

### S-SET-01 — Settings root
- **Type / purpose:** Full-screen tab root and configuration hub.
- **Entry points:** Bottom tab Settings.
- **UI components:** MVP rows for Backup, Appearance, Notifications, Currency & units, and Categories. Deferred rows (Privacy, Data, About, Help) are hidden until approved.
- **Actions / destinations:** MVP rows → `S-SET-02`, `S-SET-05`, `S-SET-06`, `S-SET-07`, `S-AST-11`; deferred rows are not rendered in MVP; version footer is read-only.
- **Back:** Previous tab or exit app; it is a tab root.
- **Data displayed:** Current setting summaries and app version.
- **Data created / modified:** None directly.
- **States:** Loading not required for local settings; persistence error shows Retry.
- **Related screens:** MVP destinations `S-SET-02`, `S-SET-05`, `S-SET-06`, `S-SET-07`, `S-AST-11`; deferred destinations are hidden.
- **Acceptance criteria:** Every visible MVP row has a valid destination; no dead rows or unexplained chevrons; deferred rows are hidden until approved.

### S-SET-02 — Backup
- **Type / purpose:** Full-screen local backup configuration and creation.
- **Entry points:** `S-SET-01`; Restore screen Back.
- **UI components:** Last-backup summary, destination picker, include-images toggle, Back up now, Restore entry.
- **Actions / destinations:** Destination → system folder/file picker (`D-12`); include-images toggle updates setting; Back up now → picker → success/failure on this screen; Restore → `S-SET-03`.
- **Back:** `S-SET-01`.
- **Data displayed:** Last backup timestamp, Asset/document counts, include-images choice.
- **Data created / modified:** Backup preference and backup archive after explicit creation.
- **States:** In-progress, success with timestamp, failure with Retry; offline local backup remains available.
- **Related screens:** `S-SET-01`, `S-SET-03`, `D-12`.
- **Acceptance criteria:** Backup works offline; ZIP/JSON manifest includes referenced files and SHA-256 checksums; restore is idempotent; no automatic cloud upload.

### S-SET-03 — Restore
- **Type / purpose:** Full-screen backup validation and restore flow.
- **Entry points:** `S-SET-02` Restore; Add sheet Restore backup.
- **UI components:** File picker, archive contents/counts, validation result, warning, Review restore.
- **Actions / destinations:** Browse → system file picker and preview on this screen; Review restore → `D-13`; Cancel/Back → `S-SET-02`.
- **Back:** `S-SET-02`; invalid file never opens destructive confirmation.
- **Data displayed:** Selected archive name, validation status, Asset/document counts.
- **Data created / modified:** Restore draft only; current data changes only after `D-13` confirmation.
- **States:** Invalid/corrupt file error, merge/overwrite choice, progress, safety-backup prompt.
- **Related screens:** `S-SET-02`, `D-13`.
- **Acceptance criteria:** Verify checksums before destructive action; restore is idempotent; corrupt files produce a clear error.

### S-SET-04 — Privacy & Security (Deferred / Post-MVP)
- **Type / purpose:** Post-MVP privacy and app-lock controls; not part of MVP.
- **Entry points:** Post-MVP Settings only; no MVP or onboarding route.
- **UI components:** Future privacy/app-lock controls; no upfront Lock Setup screen.
- **Actions / destinations:** Future app-lock setup requires a separately approved flow; Lock preview → `S-SEC-01` only in the post-MVP flow.
- **Back:** `S-SET-01` after post-MVP approval.
- **Data displayed / created:** Future privacy flags and lock status; raw PIN is never stored.
- **States:** Future biometric unavailable, PIN fallback, and persistence error states.
- **Related screens:** `S-SET-01`, `S-SEC-01` (both post-MVP).
- **Acceptance criteria:** Deferred; no MVP implementation or data exposure. Any future lock must remain optional and must not be mandatory for MVP.

### S-SET-05 — Appearance
- **Type / purpose:** Full-screen theme selection.
- **Entry points:** `S-SET-01`.
- **UI components:** Light, Dark, System cards; fixed-brand explanation.
- **Actions / destinations:** Each card applies and persists the theme immediately; no dynamic-colour or accent-picker control is presented in MVP.
- **Back:** `S-SET-01` with the selected theme applied.
- **Data displayed:** Current theme choice.
- **Data created / modified:** Theme preference only.
- **States:** Contrast/accessibility warning if a custom theme is ever introduced; not applicable to the fixed MVP palette.
- **Related screens:** `S-SET-01`, all screens through shared theme tokens.
- **Acceptance criteria:** Light and dark themes meet AA contrast; choice persists across restart.

### S-SET-06 — Notifications
- **Type / purpose:** Full-screen notification channel configuration.
- **Entry points:** `S-SET-01`.
- **UI components:** Master toggle, warranty/service channel toggles, quiet hours, Test notification.
- **Actions / destinations:** Toggles update settings in place; quiet hours opens an inline editor; Test notification → system notification in native build or labelled simulation in prototype.
- **Back:** `S-SET-01`.
- **Data displayed:** Channel/master/quiet-hour states.
- **Data created / modified:** Notification preferences; test notification creates no Asset data.
- **States:** Permission denied with Settings path; master-off suppresses all channels.
- **Related screens:** `S-SET-01`, `S-RMD-03`, `S-RMD-01`.
- **Acceptance criteria:** Master toggle suppresses every channel; Android 13+ `POST_NOTIFICATIONS` is requested contextually, not in onboarding; test action has a truthful simulated/native label.

### S-SET-07 — Currency & Units
- **Type / purpose:** Full-screen default formatting preferences.
- **Entry points:** `S-SET-01`.
- **UI components:** Searchable default currency, date format, units.
- **Actions / destinations:** Each selector updates the default in place; no navigation required.
- **Back:** `S-SET-01`.
- **Data displayed:** Current defaults.
- **Data created / modified:** Default preferences only; existing Asset values remain unchanged.
- **States:** Invalid/unsupported currency shows inline error; persistence error with Retry.
- **Related screens:** `S-SET-01`, `S-AST-03`, `S-AST-06`.
- **Acceptance criteria:** New Assets use the selected default; dates/currency use locale-aware formats for USA/UK/EU/CA/AU without hardcoded PKR/Daraz; existing values are not silently converted; multi-currency conversion is post-MVP.

### S-SET-08 — Data Management (Deferred / Post-MVP)
- **Type / purpose:** Full-screen data export and destructive data management.
- **Entry points:** Post-MVP Settings only; hidden in MVP; future CSV import entry only when separately approved.
- **UI components:** Storage/Asset/document counts, Export all JSON, Delete all data.
- **Actions / destinations:** Export all → file picker → `D-08`; Delete all data → `D-14`; storage usage is read-only.
- **Back:** `S-SET-01`.
- **Data displayed:** Local storage usage and record counts.
- **Data created / modified:** Export file after explicit action; all Asset/document/reminder data only after `D-14` typed confirmation.
- **States:** Export progress/success/failure; delete validation and irreversible-action warning.
- **Related screens:** `S-SET-01`, `S-SET-02`, `D-08`, `D-14`.
- **Acceptance criteria:** Delete requires typed confirmation; export contains valid JSON; no silent data loss.

### S-SET-09 — About (Deferred / Post-MVP)
- **Type / purpose:** Full-screen version, licences, privacy, and credits information.
- **Entry points:** Post-MVP Settings About row only; hidden in MVP.
- **UI components:** Version/build, expandable Open-source licences, Privacy policy, Credits rows.
- **Actions / destinations:** Each information row expands/collapses its inline content on this screen; no external or dead link is implied.
- **Back:** `S-SET-01`.
- **Data displayed:** Version, build, licence/privacy/credit text.
- **Data created / modified:** None.
- **States:** Version persistence error shows Retry; information rows work offline.
- **Related screens:** `S-SET-01`, `S-SET-10`.
- **Acceptance criteria:** Version matches the build; every expandable row has visible content and a working toggle.

### S-SET-10 — Help & Feedback (Deferred / Post-MVP)
- **Type / purpose:** Full-screen FAQ, feedback, and diagnostics.
- **Entry points:** Post-MVP Settings/About only; hidden in MVP.
- **UI components:** FAQ accordion, Send feedback, Export diagnostics.
- **Actions / destinations:** FAQ row expands/collapses inline; Send feedback → system email intent; Export diagnostics → file picker/share (`D-08`) or labelled prototype simulation.
- **Back:** `S-SET-01` or `S-SET-09`, according to entry point.
- **Data displayed:** FAQ and diagnostic summary.
- **Data created / modified:** Diagnostic file only after explicit export; feedback creates no local Asset data.
- **States:** Empty FAQ not applicable; email/file error shows Retry; diagnostics contain no secrets.
- **Related screens:** `S-SET-01`, `S-SET-09`, `D-08`.
- **Acceptance criteria:** Feedback uses an email intent; diagnostics export is truthful and contains no credentials.

---

## Group F — Dialogs & Bottom Sheets

| ID | Name / type | Trigger and contents | Actions and destinations | Back / dismiss | Data and states | Related screens / acceptance |
|---|---|---|---|---|---|---|
| D-01 | Add sheet / SHEET | Centre nav or FAB: Scan receipt, Scan barcode/QR, Add manually, Restore backup. | Scan receipt → `S-AST-04`; Scan barcode/QR → `S-AST-12`; Manual → `S-AST-03`; Restore → `S-SET-03`; Cancel/backdrop dismisses. | Dismiss without creating data. | No data until a destination completes; loading/error states belong to destination. | `S-AST-03`, `S-AST-04`, `S-AST-12`, `S-SET-03`; every option has a destination. |
| D-02 | Discard/Delete confirm / DIALOG | Dirty forms, Asset/document/category/reminder deletion. | Cancel stays; Confirm executes the context-specific delete/discard and returns to the documented parent. | Dismiss never deletes. | Dirty draft or deletion error remains visible; no silent loss. | `S-AST-01`, `S-AST-02`, `S-AST-03`, `S-AST-06`, `S-AST-07`, `S-RMD-02`; destructive action requires explicit confirmation. |
| D-03 | Category picker / SHEET | Category field in Add/Edit. | Category row returns selection to the form; Manage → `S-AST-11` (MVP Phase 2); Cancel dismisses. | Dismiss preserves form draft. | Selected category or validation error. | `S-AST-03`, `S-AST-06`, `S-AST-11`; selection returns to the calling form. |
| D-04 | Date picker / DIALOG | Purchase, warranty, or reminder date field. | Date selection returns the date to the calling form; Cancel dismisses. | Dismiss preserves previous date. | Invalid range is shown inline by the calling form. | `S-AST-03`, `S-AST-06`, `S-RMD-02`; date is returned exactly once. |
| D-05 | Export format / SHEET | `S-AST-10` format picker. | Basic PDF receipt/passport, JSON, or CSV returns the selected format to `S-AST-10`; Cancel dismisses. | Dismiss preserves prior format. | Format selection or generation error. | `S-AST-10`; only approved basic PDF/JSON/CSV formats are offered in MVP; Full Claim Packets are post-MVP. |
| D-06 | Filter sheet / SHEET | Assets/Search filter action. | Quick facets apply to the list; See all filters → `S-SRCH-02`; Reset clears; Cancel dismisses. | Dismiss does not apply unconfirmed changes. | Filter draft and no-results state. | `S-AST-01`, `S-SRCH-01`, `S-SRCH-02`; applied filters appear as removable chips. |
| D-07 | Sort sheet / SHEET | Sort menu on Assets/Search. | Newest/name/value/expiry applies sort; All filters → `D-06`; Done dismisses. | Dismiss preserves prior sort. | Sort preference or error. | `S-AST-01`, `S-SRCH-01`, `D-06`; selected ordering is correct. |
| D-08 | Share sheet / SYSTEM | Passport, document, export, diagnostics, or data export Share. | Android system Sharesheet receives the generated file/text; Cancel dismisses. | System dismissal creates no data. | Share success/failure is reported truthfully. | `S-AST-02`, `S-AST-08`, `S-AST-10`, `S-SET-08`, `S-SET-10`; prototype labels sharing as simulated. |
| D-09 | Document source / SHEET | Add document in `S-AST-07`. | Camera → capture flow; Gallery → image picker; File → PDF/image picker; each returns to `S-AST-08` or shows an error; Cancel dismisses. | Dismiss creates no Document. | Source permission/progress/error states. | `S-AST-07`, `S-AST-08`, `S-AST-04`; all three sources have defined outcomes. |
| D-10 | Tag editor / SHEET | Tags field in Add/Edit. | Add/remove chips update the draft; Done returns tags to the form; Cancel dismisses. | Dismiss preserves prior tags. | Tag validation or duplicate-tag hint. | `S-AST-03`, `S-AST-06`; tags return to the correct draft. |
| D-11 | Claim template / SHEET (Deferred / Post-MVP; hidden in MVP) | Post-MVP `S-AST-10` full claim packet action. | Future Insurance/Resale/Support presets set section toggles; Apply returns to `S-AST-10`; Cancel dismisses. | Dismiss preserves prior selection. | Template selection or validation error. | `S-AST-10`; Full Claim Packets are post-MVP and never exported in MVP. |
| D-12 | Local backup destination / SHEET | `S-SET-02` destination picker. | Choose folder or Choose file opens the system SAF picker and returns to `S-SET-02`; Cancel dismisses. | Dismiss preserves prior destination. | Destination permission/error state; no cloud provider in MVP. | `S-SET-02`; local destination is explicit and offline-capable. |
| D-13 | Restore confirm / DIALOG | `S-SET-03` Review restore. | Cancel stays on Restore; Confirm executes validated restore and returns to `S-SET-02` or dashboard. | Dismiss never restores. | Overwrite warning, validation result, restore error. | `S-SET-03`, `S-SET-02`; validation precedes destructive action. |
| D-14 | Delete all confirm / DIALOG (Deferred / Post-MVP; hidden in MVP) | `S-SET-08` Delete all data. | Cancel stays; typed `DELETE` + Confirm wipes Asset/document/reminder data and returns to dashboard. | Dismiss never wipes data. | Typed-confirmation error and irreversible-action warning. | `S-SET-08`, `S-HOME-01`; no deletion without exact typed confirmation. |

---

## Empty / Error / Loading Standards

- **Loading:** Skeleton mirrors the final layout; never a blank white screen.
- **Empty:** Illustration, one-line explanation, and one primary CTA.
- **Error:** Human-readable message plus Retry; permission errors may add Open settings.
- **Success:** Snackbar with Undo only when Undo actually restores the previous state.
- **Offline:** Core Asset, document, warranty, and local-backup features work offline; no unapproved cloud actions or pending-state stubs are exposed.

## Accessibility Requirements

1. Touch targets are at least 48×48dp.
2. Text contrast is at least 4.5:1 and graphic contrast at least 3:1 in both themes.
3. Every icon-only control has a content description.
4. Form fields have visible labels and announced errors.
5. Status is never communicated by colour alone.
6. Layouts respect font scaling up to 200% and small 360dp screens.
7. TalkBack traversal order matches visual order; custom rows expose button/switch semantics.

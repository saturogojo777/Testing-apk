# AssetGuard — UI Reference Registry

> **Status:** G1 approved · visual references remain directional · **Version:** 1.0-draft
> Every generated image maps to a screen ID in `SCREEN_REGISTRY.md`; light and dark references may share a screen ID.

**Generation note (2027-01-01):** 8 of 17 references exist. Nine references remain pending: `07-product-passport`, `10-reminders`, `11-claim-export`, `12-settings`, `13-dashboard-dark`, `14-search`, `15-filters`, `16-backup`, and `17-restore`. Their prompts are preserved below. This docs-only cleanup generated no images; `S-AST-11` and `S-AST-12` are text-spec only and are not counted as image references. No reference is treated as an approved implementation spec — they are visual direction only.

---

## Registry

| Ref file | Screen ID | Screen name | Theme | Status |
|---|---|---|---|---|
| `01-app-icon.png` | `S-SPL-01` | Brand / app icon (splash) | both | ✅ generated |
| `02-onboarding.png` | `S-ONB-01` | Onboarding welcome | light | ✅ generated |
| `03-dashboard-light.png` | `S-HOME-01` | Dashboard | light | ✅ generated |
| `04-add-product.png` | `S-AST-03` | Add asset (manual) | light | ✅ generated |
| `05-receipt-scanner.png` | `S-AST-04` | Scan receipt | camera/dark | ✅ generated |
| `06-ocr-review.png` | `S-AST-05` | OCR review | light | ✅ generated |
| `07-product-passport.png` | `S-AST-02` | Asset passport detail | light | ⏳ prompt ready |
| `08-document-manager.png` | `S-AST-07` | Documents | light | ✅ generated |
| `09-warranty-tracking.png` | `S-AST-09` | Warranty | light | ✅ generated |
| `10-reminders.png` | `S-RMD-01` | Reminders | light | ⏳ prompt ready |
| `11-claim-export.png` | `S-AST-10` | Full Claim Packets (post-MVP reference) | light | ⏳ prompt ready — post-MVP only |
| `12-settings.png` | `S-SET-01` | Settings root | light | ⏳ prompt ready |
| `13-dashboard-dark.png` | `S-HOME-01` | Dashboard | dark | ⏳ prompt ready |
| `14-search.png` | `S-SRCH-01` | Search | light | ⏳ prompt ready |
| `15-filters.png` | `S-SRCH-02` | Filters | light | ⏳ prompt ready |
| `16-backup.png` | `S-SET-02` | Backup | light | ⏳ prompt ready |
| `17-restore.png` | `S-SET-03` | Restore | light | ⏳ prompt ready |

---

## Text-spec-only screens (no PNGs)

| Screen ID | Screen | Implementation status |
|---|---|---|
| `S-AST-11` | Customizable Asset Categories | MVP Phase 2; text specification only — no PNG generated |
| `S-AST-12` | Barcode & QR Scanner | MVP Phase 3; text specification only — no PNG generated |

These IDs are not additional image references and do not change the 8-of-17 image count.

---

## Implementation defect log — ignore these reference defects

- **`03-dashboard-light.png`:** ignore the `19/24` math = `79%` annotation as a reference defect/approximation; calculate coverage from actual records and define the rounding rule. Also ignore the `"warrentiegs"` typo, the `45d` amber pill, and the iOS status bar. Use the correct Warranty label, an Android status bar, and calculate days/thresholds from data (the design system uses amber for expiry ≤30 days).
- **`06-ocr-review.png`:** ignore the inconsistent Low-confidence banner versus Medium pills; use one consistent confidence presentation. The image omits **Warranty End Date**; the implementation review must include that field as editable.
- **`02-onboarding.png`:** use only as a visual direction reference; MVP onboarding is two skippable intro slides with no upfront permission wall.
- **`11-claim-export.png`:** post-MVP Full Claim Packet reference only; v1.0 uses basic PDF receipt/passport + JSON/CSV export and does not implement the full claim template.
- **`09-warranty-tracking.png`:** any service-history visual is post-MVP; Maintenance & Service Records are not v1.0 requirements.
- Existing images may contain PKR/Rs/Daraz or other market-specific sample data. Treat that data as non-normative illustration, not implementation guidance.

## Sample locale, currency, and date guidance

Implementation and future reference prompts must use locale-aware sample data rather than hardcoding PKR or Daraz. Store a decimal amount plus an ISO 4217 currency code and format it with the user's locale; do not silently convert currencies.

| Target market | Locale/example | Currency display | Date guidance |
|---|---|---|---|
| USA | `en-US` | USD, e.g. `$249,999.00` | `MMM d, yyyy`, e.g. `Jan 12, 2026` |
| UK | `en-GB` | GBP, e.g. `£249,999.00` | `d MMM yyyy`, e.g. `12 Jan 2026` |
| EU | Use each locale, e.g. `de-DE` / `fr-FR` | EUR with locale formatting, e.g. `249.999,00 €` / `249 999,00 €` | Use the locale's ICU format; examples `dd.MM.yyyy` (`12.01.2026`) and `dd/MM/yyyy` (`12/01/2026`) |
| Canada | `en-CA` / `fr-CA` | CAD, explicitly labelled `CA$` when needed to avoid US-dollar ambiguity | Use the locale/ICU format; use unambiguous ISO `yyyy-MM-dd` for interoperable exports |
| Australia | `en-AU` | AUD, e.g. `A$249,999.00` | `d/MM/yyyy`, e.g. `12/01/2026` |

Multi-currency conversion/display beyond basic locale-aware formatting is post-MVP. Existing values must not be silently converted when the default locale or currency changes.

---

## Ready-to-run prompts for pending references

### 07-product-passport.png → `S-AST-02`
> Premium Android mobile app asset passport detail screen for "AssetGuard". Light theme off-white #F6F7F9. Hero header: large rounded product photo of a black smartphone, name "Samsung Galaxy S24", subtitle "Samsung · Model SM-S921B", teal-green "Under warranty" banner with shield icon "214 days left". Row of three quick stats: "USD 249,999", "Jan 12, 2026", "Example Retailer" (en-US sample). Row of four circular action buttons: Edit, Documents, Warranty, Export. Tab row Overview, Documents, Warranty, Timeline with Overview active in teal. Content: info rows Purchase date, Retailer, Serial, Category, Tags chips; a mini timeline with three events. Bottom navigation bar 5 items with Assets active teal. Material 3, clean, realistic, 9:19.5 phone aspect.

### 10-reminders.png → `S-RMD-01`
> Premium Android mobile app reminders screen for "AssetGuard". Light theme off-white #F6F7F9. Top app bar title "Reminders" with settings gear icon. Segmented control Upcoming, Done, Expired with Upcoming active teal-green #0E7C66. List of reminder rows in white rounded cards: "Galaxy S24 warranty expires" due "22 Jan 2027" with teal pill "214d left"; "MacBook Pro warranty expires" with amber pill "21d left"; "Washing machine service" with grey pill "Snoozed"; each row shows small product thumbnail and chevron. Floating action button bottom-right teal with plus icon. Bottom navigation bar 5 items with Reminders active teal and badge 3. Material 3, realistic, 9:19.5 phone aspect.

### 11-claim-export.png → `S-AST-10` (post-MVP Full Claim Packets reference)
> Premium Android mobile app claim export screen for "AssetGuard". Light theme off-white #F6F7F9. Top app bar back, title "Export claim". Card "Include in export" with checklist rows and teal-green checkboxes: Passport summary, Receipt, Documents, Warranty details, Timeline. Card "Format" with two selectable option tiles: PDF selected with teal border, JSON unselected. Preview card showing a miniature A4 document with AssetGuard header and structured asset data. Bottom sticky two buttons: outlined "Preview" and solid teal-green #0E7C66 "Export and share". Material 3, clean, realistic, 9:19.5 phone aspect.

### 12-settings.png → `S-SET-01`
> Premium Android mobile app settings screen for "AssetGuard". Light theme off-white #F6F7F9. Top app bar title "Settings" (tab root, no back arrow). Grouped white rounded cards show MVP rows only: Backup and restore, Appearance, Notifications, Currency and units, and Categories. Deferred Privacy, Data management, Help, and About rows are not shown. Each row has a leading outlined icon in a soft mint circle, label, subtitle, chevron. Version footer "AssetGuard v1.0.0". Material 3, clean, consistent, 9:19.5 phone aspect.

### 13-dashboard-dark.png → `S-HOME-01` (dark)
> Premium Android mobile app dark dashboard screen for "AssetGuard", warranty and asset passport tracker. Dark theme, deep navy background #0B1220, dark cards #131C2E with rounded 16dp corners, bright emerald primary #34D399. Top app bar title "Dashboard", search and bell icons. Greeting "Good evening, Ahmed". Stat cards: "Assets 24", "Total value USD 1.2M", donut "78% covered" (en-US sample). "Expiring soon" horizontal cards with amber pills. "Recent assets" list rows with thumbnails, names, warranty pills, values. Bottom navigation 5 items, Dashboard active emerald, centre circular emerald add button, Reminders badge. Material 3 dark, elegant, high contrast, realistic data, 9:19.5 phone aspect.

### 14-search.png → `S-SRCH-01`
> Premium Android mobile app search screen for "AssetGuard". Light theme off-white #F6F7F9. Top app bar with back arrow and title "Search assets". Large rounded search field with magnifying glass and query "Galaxy"; clear button and 48dp touch targets. Below: Recent searches chips, suggested categories, and two realistic asset result cards with product thumbnails, name, brand/model, serial or retailer subtitle, warranty status pill, and chevron. Empty-search illustration is not shown because the query has results. Bottom navigation bar 5 items with Assets active teal and centre Add FAB. Material 3, original layout, realistic sample data, accessible contrast, 9:19.5 phone aspect.

### 15-filters.png → `S-SRCH-02`
> Premium Android mobile app asset filter screen for "AssetGuard". Light theme off-white #F6F7F9. Top app bar with close icon and title "Filters". Scrollable grouped card containing Warranty status (Under warranty, Expiring soon, Expired, No warranty) as selectable rows with teal checks; Category chips; Warranty expiry range; Price range; and Sort by options. Sticky bottom actions: outlined Reset and solid teal Apply filters. Realistic labels and plausible values, clear hierarchy, generous spacing, no clutter, 48dp touch targets, Material 3, 9:19.5 phone aspect.

### 16-backup.png → `S-SET-02`
> Premium Android mobile app backup screen for "AssetGuard". Light theme off-white #F6F7F9. Top app bar with back arrow and title "Backup & restore". Hero card with shield icon, "Your assets stay on your device", and privacy reassurance. Backup summary card showing asset and document counts, last backup date, and a toggle "Include images". Destination row with Android file picker icon and "Choose local folder or file". Primary teal button "Create backup" and secondary row "Restore from file" with chevron. Small note that a ZIP contains a JSON manifest, referenced files, and SHA-256 checksums. Material 3, clean, realistic data, accessible contrast, 9:19.5 phone aspect.

### 17-restore.png → `S-SET-03`
> Premium Android mobile app restore screen for "AssetGuard". Light theme off-white #F6F7F9. Top app bar with back arrow and title "Restore". Card with file selection row "assetguard-backup.zip", green validation checks for readable JSON manifest, matching image references, and SHA-256 checksums, and counts of assets and documents found. Amber warning card "Restoring replaces current data" with a clear explanation. Buttons: outlined Cancel and solid teal "Review restore"; a separate destructive confirmation is not shown. Realistic sample data, clear hierarchy, no clutter, Material 3, 9:19.5 phone aspect.

---

## Prompt template (for any additional screen)

```
Premium Android mobile app <screen purpose> screen for "AssetGuard", a warranty and
asset passport tracker. <theme tokens>. <specific layout, components, sample data>.
Material 3, clean, realistic sample data, generous spacing, no clutter, consistent
typography, accessible contrast, 9:19.5 phone aspect.
```

## Consistency rules for all references
1. Same status-pill colour semantics (success/warning/danger/neutral) across screens.
2. Same bottom navigation component and centre Add action on every tab screen.
3. Same app bar pattern (back/close + title + ≤2 actions).
4. Same card radius (16dp), screen padding (16dp), primary teal `#0E7C66` / dark emerald `#34D399`.
5. Realistic, plausible sample data; no lorem ipsum.
6. No competitor UI mimicry; original layout.

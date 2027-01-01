# AssetGuard — Design System

> **Status:** G1 approved · Phase 1 native tokens implemented · device/theme QA pending · **Version:** 1.0-draft
> Applies to the interactive web prototype and the native Android implementation.

---

## 1. Brand

**Name:** AssetGuard
**Tagline:** *Every asset. Every warranty. One passport.*
**Personality:** calm, precise, trustworthy, modern. Not playful, not corporate-stiff.
**Metaphor:** a passport / dossier — structured, verifiable, portable.

---

## 2. Colour

### Light theme
| Token | Value | Usage |
|---|---|---|
| `bg` | `#F6F7F9` | screen background |
| `surface` | `#FFFFFF` | cards, sheets |
| `surfaceVariant` | `#EEF1F5` | chips, inputs, skeletons |
| `outline` | `#D8DEE7` | dividers, borders |
| `textPrimary` | `#101828` | headings, body |
| `textSecondary` | `#5A6474` | captions, meta |
| `primary` | `#0E7C66` | primary actions, active nav |
| `primaryContainer` | `#D7F0E8` | selected chips, tints |
| `onPrimary` | `#FFFFFF` | text on primary |
| `secondary` | `#1D4ED8` | links, info accents |
| `accent` | `#F59E0B` | highlights, badges |
| `success` | `#15803D` | under warranty |
| `successContainer` | `#DCFCE7` | success status background |
| `warning` | `#B45309` | expiring soon |
| `warningContainer` | `#FEF3C7` | warning status background |
| `danger` | `#DC2626` | expired, destructive |
| `dangerContainer` | `#FFF5F5` | danger status background |
| `info` | `#0369A1` | neutral info |

### Dark theme
| Token | Value |
|---|---|
| `bg` | `#0B1220` |
| `surface` | `#131C2E` |
| `surfaceVariant` | `#1C2740` |
| `outline` | `#2A3650` |
| `textPrimary` | `#F1F5F9` |
| `textSecondary` | `#9AA6B8` |
| `primary` | `#34D399` |
| `primaryContainer` | `#0B3B32` |
| `onPrimary` | `#04231B` |
| `secondary` | `#7EA6FF` |
| `accent` | `#FBBF24` |
| `success` | `#4ADE80` |
| `successContainer` | `#14532D` |
| `warning` | `#F59E0B` |
| `warningContainer` | `#451A03` |
| `danger` | `#F87171` |
| `dangerContainer` | `#450A0A` |
| `info` | `#38BDF8` |

**Contrast checks (computed WCAG ratios):** light textPrimary/bg ≈ 16.56:1 · textSecondary/bg ≈ 5.58:1 · onPrimary/primary ≈ 5.13:1 · textPrimary/primaryContainer ≈ 14.80:1. Dark textPrimary/bg ≈ 17.09:1 · onPrimary/primary ≈ 8.66:1 · textSecondary/bg ≈ 7.60:1. Status containers: light success/successContainer ≈ 4.57:1 · warning/warningContainer ≈ 4.51:1 · danger/dangerContainer ≈ 4.51:1; dark success/successContainer ≈ 5.23:1 · warning/warningContainer ≈ 6.97:1 · danger/dangerContainer ≈ 5.84:1. All listed pairs exceed WCAG AA for normal text; final device/theme QA remains pending.

---

## 3. Typography

Native Android uses **Roboto** (with **Google Sans** where available); the web prototype uses **Inter** as a close metric match.

| Style | Size / line | Weight | Tracking |
|---|---|---|---|
| Display | 28 / 34 | 700 | −0.5 |
| Headline | 22 / 28 | 700 | −0.25 |
| Title | 17 / 24 | 600 | 0 |
| Body | 15 / 22 | 400 | 0.1 |
| Label | 13 / 18 | 500 | 0.2 |
| Caption | 12 / 16 | 400 | 0.3 |
| Mono (values) | 14 / 20 | 600 | 0 |

Numbers in stats use tabular figures.

---

## 4. Shape, Elevation, Spacing

- **Radii:** input 12 · card 16 · sheet 24 (top) · pill 999 · button 14.
- **Elevation:** card 0–1 · sheet 3 · dialog 6 · FAB 4.
- **Spacing scale (dp):** 4, 8, 12, 16, 20, 24, 32, 40, 56.
- **Screen padding:** 16dp horizontal, 12dp vertical; content max width 640dp centred on tablets.

---

## 5. Iconography

- **Set:** Material Symbols Rounded, outlined by default, filled for active nav.
- **Sizes:** 20 (inline), 24 (standard), 32 (empty states).
- **Colour:** `textSecondary` default, `primary` active.

---

## 6. Components

### Bottom navigation
5 items; centre Add is a 56dp FAB elevated above the bar. Active item: filled icon + primary label + 3dp indicator pill. Badge on Reminders (count ≤ 99+).

### App bar
56dp, title `Title`, navigation icon (back/close), 1–2 actions max (search, filter, overflow).

### Asset card
- Thumbnail 56dp rounded 12 (image or category glyph).
- Name (Title, 1 line ellipsis), brand · model (Body secondary, 1 line).
- Footer: warranty pill (status + days) left, value right (Label, tabular).
- Press: subtle scale 0.98 + ripple.

### Status pills
| State | BG | Text | Icon |
|---|---|---|---|
| Under warranty | successContainer | success | check_shield |
| Expiring ≤ 30d | warningContainer | warning | warning |
| Expired | dangerContainer | danger | error |
| No warranty | surfaceVariant | textSecondary | help |

### Buttons
- **Primary:** filled, 48dp height, 14 radius, label 15/600.
- **Secondary:** tonal `primaryContainer`, text primary.
- **Tertiary:** text button, primary label.
- **Destructive:** danger filled / text.
- **Disabled:** 40% opacity, no ripple.

### Forms
Label above field (Label), input 52dp with 12 radius, helper/error text below, focus ring primary 2dp. Date/category fields show trailing icon and open sheets/dialogs.

### Bottom sheet
24dp top radius, drag handle 32×4, title row, content, sticky footer buttons. Peek height ≈ 50%.

### Empty state
Centred: 64dp icon in `surfaceVariant` circle, headline, one-line body, one primary button. Optional secondary text action.

### Skeleton
`surfaceVariant` blocks with 1.4s shimmer, matching final layout.

---

## 7. Motion

- Element transitions 200ms `easeOutCubic`; emphasis 300ms.
- Screen enter: fade + 8dp rise; exit: fade.
- FAB → sheet: shared-axis (vertical) 250ms.
- Respect `Settings → Accessibility → Remove animations` (reduces to instant).
- No motion on first frame; no parallax loops.

---

## 8. Theming behaviour

- Default follows system. User can pin Light/Dark.
- Accent colour is fixed (brand) — no dynamic colour in v1 to keep identity consistent; dynamic colour toggle is a **recommended** (not MVP) item.
- Both themes are first-class; every screen must be reviewed in both.

---

## 9. Native Android mapping (Compose / Material 3 implementation notes)

| Web token | Jetpack Compose / Material 3 |
|---|---|
| `surface` | `Surface` / `Card` with `CardDefaults.cardColors` |
| `primary` | `MaterialTheme.colorScheme.primary` |
| Bottom nav | `NavigationBar` + `NavigationBarItem`; centre Add uses `FloatingActionButton` |
| Sheet | `ModalBottomSheet` |
| Form | `OutlinedTextField` / `TextField` with `label`, `supportingText`, and `isError` |
| Pill | `Surface`/`Card` with a rounded `Shape` and semantic container/content colors |
| Skeleton | custom Compose `Box`/`Brush` shimmer or equivalent Compose animation |
| Dark | `lightColorScheme` / `darkColorScheme` supplied through `MaterialTheme` |

Material 3 (Material You) with a **fixed brand palette**, dynamic colour off by default. **No XML Views, XML layout mapping, or XML theme mapping is used.**

---

## 10. Prototype fidelity contract

The interactive prototype uses the core token set (CSS custom properties) as a visual reference. Native implementation must use the full semantic token set in this document through Compose `MaterialTheme`/`ColorScheme`/`Typography`/`Shape` and modifiers; the three status-container tokens are required even if a prototype reference does not render them. Any deviation between the prototype reference and native build is a defect.

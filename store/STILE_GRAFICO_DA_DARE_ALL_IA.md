# MyBalance - Style & UX Guide (for another AI / developer)

Goal: build a new Android app that looks and feels like **MyBalance** (a minimal personal-wallet / balance tracker).
This file collects every style decision the owner asked for or approved. Follow it unless the new app's owner says otherwise.

## 1. Stack
- Kotlin + Jetpack Compose, Material 3 (BOM 2024.12.01), single Activity, no XML layouts.
- AGP 8.9.1, Gradle 8.11.1, Kotlin 2.0.21, minSdk 26, compileSdk/targetSdk 36.
- State in a ViewModel, data local (SharedPreferences + JSON). No server, no ads, no analytics (privacy-first).
- The owner builds with GitHub Actions (no Android Studio) and uploads files from a PC: always deliver changed files as a ZIP with the real folder paths, plus step-by-step instructions on where to put them.

## 2. Overall look: "minimal, calm, rounded"
- Flat design: no shadows/elevation, no gradients inside the app (gradients only in store graphics). Large rounded shapes, lots of breathing room.
- Only **line icons** drawn by hand (round caps/joins, ~2 dp stroke on a 24-unit grid). **No colored emoji, ever.** No stock icon packs required.
- One accent colour (teal) + semantic green/red. Everything else is neutral blue-grey.
- Light theme is the default; dark theme is selectable in Settings. Language follows the system, selectable (Italian / English).
- All UI text exists in two languages through a tiny helper `l("English", "Italiano")`.

## 3. Colour palette (copy exactly)
```kotlin
data class Palette(
    val dark: Boolean,
    val bg: Color,
    val surface: Color,
    val text: Color,
    val muted: Color,
    val track: Color,
    val outline: Color,
    val accent: Color,
    val onAccent: Color,
    val positive: Color,
    val negative: Color,
    val bar: Color,
    val onBar: Color
)

val LightPalette = Palette(
    dark = false,
    bg = Color(0xFFFFFFFF),
    surface = Color(0xFFF2F5FA),
    text = Color(0xFF0F172A),
    muted = Color(0xFF64748B),
    track = Color(0xFFE6ECF5),
    outline = Color(0xFFCBD5E1),
    accent = Color(0xFF0E8F83),
    onAccent = Color(0xFFFFFFFF),
    positive = Color(0xFF15803D),
    negative = Color(0xFFDC2626),
    bar = Color(0xFF1B2538),
    onBar = Color(0xFFFFFFFF)
)

val DarkPalette = Palette(
    dark = true,
    bg = Color(0xFF0B1220),
    surface = Color(0xFF151F33),
    text = Color(0xFFE8EDF7),
    muted = Color(0xFF94A3B8),
    track = Color(0xFF223049),
    outline = Color(0xFF3B4A63),
    accent = Color(0xFF2DD4BF),
    onAccent = Color(0xFF04201C),
    positive = Color(0xFF4ADE80),
    negative = Color(0xFFF87171),
    bar = Color(0xFF1C2940),
    onBar = Color(0xFFFFFFFF)
)

/** Colore di evidenza per la voce selezionata sulla barra scura in basso. */
val BarAccent = Color(0xFF2DD4BF)

```
Semantic rules:
- **Income / positive = green** (`positive`), **expense / negative = red** (`negative`). Use them everywhere money direction matters: chips, banner, buttons, amounts, icons (income arrow down, expense arrow up).
- The accent (`accent`, teal) is for primary actions, selected chips, sliders, highlights.
- Bottom navigation bar is a dark floating pill in both themes (`bar`), selected item highlighted with `BarAccent` (#2DD4BF).
- Alerts (below a floor, errors): `negative`.

## 4. Typography
- Default Material 3 / system sans (Roboto). No custom fonts. The intro and the credits line use the same font.
- Screen title: 28 sp Bold. Section title: 18 sp Bold. Body/rows: 15-16 sp. Secondary text: 13-14 sp in `muted`. Section label: 13 sp SemiBold `muted`.
- Buttons: 16 sp SemiBold. Chips: 14 sp (SemiBold when selected). Nav labels: 10 sp SemiBold.
- Big balance number in the gauge: very large (about 40-56 sp, Bold), centred.

## 5. Shapes & spacing
- Cards (`SurfaceCard`): `surface` fill, **22 dp** corners, 16 dp padding, no border.
- Primary button: full width, **54 dp** high, **28 dp** corners (pill), SemiBold. Disabled = `track` fill + `muted` text. Outline button ("Discard"): same size, transparent fill, 1.5 dp `outline` border, `text` colour.
- Text fields: outlined, **14 dp** corners, accent focus colour, error border = `negative`.
- Chips: **22 dp** pill, selected = filled accent (or green/red when they mean income/expense, white text), unselected = `surface` fill + 1 dp `outline`.
- List rows: `surface` fill, **18 dp** corners, 14 dp horizontal padding.
- Screen padding: 20 dp horizontal, 16 dp vertical; 10-14 dp between items; sections separated by ~12 dp.
- Respect system bars (safe drawing padding); hide the bottom nav when the keyboard is open.

## 6. Screens & navigation
- **Bottom bar, 5 items, centre one is the main page and slightly bigger:** Income/Expense (arrows icon), History (clock), **Balance (gauge, centre, default tab)**, Cash funds (wallet), Account (user).
- The nav bar is a floating rounded pill (32 dp corners), 12 dp side margin. Only the **selected** item shows its label; it widens (weight 2.2 vs 1) and a translucent pill (white 10%) **slides** under it with a springy motion; its icon scales up ~1.12 with a small bounce.
- Balance screen: big round **gauge** (open at the bottom, 270 degrees, thick 20 dp rounded stroke, tick marks, min/max labels), large balance number in the centre, short caption, below it the recent transactions.
- Income/Expense screen: only the entry form. A coloured banner says what you are recording ("You are recording an income" green / "...an expense" red), type chips tinted green/red, primary button tinted the same colour. As soon as name or amount has text, the **Add** and **Discard** buttons become a fixed bar at the bottom and the nav bar hides.
- History: search box (by name) + funnel-icon button opening a collapsible filter panel (type chips All/Income/Expense, amount "from/up to" chips + exact text field + slider, reset). Lists: Recurring, then Transactions (last 30 days) with cancel/restore for recurring occurrences. **Tapping a row opens a bottom sheet with every detail as a label/value list.**
- Cash funds: summary card (Not allocated / Total), "New fund" button, one row per fund (icon, name, Limited / Can go negative, balance, pencil, X). Fund form: name, icon dropdown, "Limited fund" checkbox, amount with slider + exact text box + quick buttons 10/25/50/75/100 %.
- Multi-fund split: one single segmented bar (coloured sections, draggable white handles, moving a handle only affects its two neighbours) with a text box per fund below.
- Account/Settings: cards of `SettingRow`s (icon + title + optional value), theme chips, language chips, Pro / "Buy me a coffee", CSV export/import, logout, delete account (triple confirmation). Footer: "An app made by TheRealMG" and "(c) 2026 TheRealMG" in small muted text.
- Dialogs: standard M3 AlertDialog, confirm text in accent (or `negative` when destructive), cancel in `muted`.

## 7. Animation language ("smooth, springy, never slow")
- **Intro splash on every cold start:** pure black screen, small "An app by" (14 sp, letter-spaced, 75% white) fades in, then the big developer name (44 sp Bold) fades in with a slight scale 0.92 to 1; hold, fade out; about 2.7 s total; tap to skip. The real app is only composed **after** the intro ends so that its animations (gauge growth etc.) start then, with a 400 ms fade-in. Intro state lives in the ViewModel so rotation does not cancel it.
- **Tab change "swoosh":** new page slides in from the side of travel by full width with easing `CubicBezier(0.2, 0.9, 0.2, 1)` over 430 ms plus fade-in 240 ms; old page slides out 1/3 of the width and fades out 200 ms.
- **Gauge:** arc grows from 0 to the value in 1100 ms with `FastOutSlowInEasing` each time the page appears.
- **Staggered entrance** of list rows: fade + 24 dp rise, 380 ms, 50 ms delay per index (max 8).
- Reordering/removing list items: `Modifier.animateItem()`.
- Expand/collapse panels (custom repeat options, filter panel, split editor): `AnimatedVisibility`.
- Colour changes (income <-> expense tone): `animateColorAsState` 300 ms.
- Bottom action bar: slides up 300 ms with fade.
- Bottom sheet: Material 3 `ModalBottomSheet`.

## 8. Icon set (hand-drawn, stroke only)
Swap arrows, gauge, user, pencil, lock, theme, globe, logout, trash, arrow up/down, chevrons, plus, back, check, close, funnel, history clock, bank, wallet, card, coin, safe, bag, home, star. Stroke ~2 dp, round caps and joins, drawn on a 24x24 grid in a Compose `Canvas` (`AppIcon(ic, tint, iconSize)`). Fund icons offered in a dropdown (icon + name).

## 9. Behaviour rules the owner cares about
- Money is stored as integer cents. EUR default, USD selectable. Show amounts with currency symbol and two decimals.
- Text fields for amounts are paired with sliders and quick-percentage buttons wherever a quantity is chosen.
- Destructive actions ask for confirmation; account deletion asks three times.
- Show clear tone: green/red details so it is obvious whether something is income or expense.
- Keep the app fully usable offline and without an online account; "login" is local (hashed password, PBKDF2 with salt).
- Free version limited to 3 funds; "Pro" (one-time purchase, 2 EUR) unlocks unlimited; small tip-jar products of 1/2/3/5 EUR ("Buy me a coffee"). No ads (a single bottom banner is the only ad format the owner would consider later).
- Credits: intro with developer name, settings footer, copyright line.

## 10. Don'ts
- No colored emoji, no stock illustrations, no heavy shadows, no gradients in the UI, no full-screen interstitial ads, no ads on exit.
- Do not put secrets (keystore passwords) in the repository.
- Do not assume Android Studio is available; give GitHub-web instructions.

## 11. Delivery style the owner expects from the assistant
- Reply in Italian, short and direct. After every change: a ZIP of only the changed files (paths already like `app/src/main/java/com/mybalance/app/...`) and numbered steps: extract, open the folder on GitHub, Add file -> Upload files, Commit changes, wait for the green check in Actions, download the new `MyBalance-apk` artifact and install over the old one (same signing key, no uninstall).
- If the build fails, ask for the `e: file:///...` lines from the Gradle log and fix them.

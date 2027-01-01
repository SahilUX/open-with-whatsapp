# App design system

This app follows the shared brand system in sahilsaleem.com's design doc:

- [Section 1e, page rules](https://github.com/SahilUX/sahilsaleem.com/blob/main/docs/redesign/design.md#1e-page-rules-hierarchy-lists-actions-sahil-2026-12-10): one CTA, one hero, lists, actions by kind, no "Use system colors".
- [Section 1f, standard components](https://github.com/SahilUX/sahilsaleem.com/blob/main/docs/redesign/design.md#1f-standard-components-sahil-2026-12-11): sizes, type, states and how each component is built. The clickable reference is [components.html](https://github.com/SahilUX/sahilsaleem.com/blob/main/docs/redesign/components.html).

When this file and design.md disagree, design.md wins and this file is fixed. [redesign-2026.md](redesign-2026.md) records the earlier exploration. Before and after screenshots of the move to 1e and 1f are in [redesign-2026/screens-design-fix](redesign-2026/screens-design-fix/index.html).

## What varies for this app

- **Accent:** lime `#C6E33A`, with `#111111` on it in both themes. It fills the preview block (the home hero) and the icon tile. Lime on white is too light for a text-sized tint (1.45 to 1), so the native top bar's icons and the text caret are `ink`, as 1f.3 specifies for Compose, and lime never carries text or an edge on white.
- **Glyph:** the dial arc, two dots and the arrow, with the "S." from the approved icon, unchanged.
- **Brand colours only.** No dynamic colour, no "Use system colors". The app follows the device's light or dark setting, always in the brand palette. It has no Appearance control.
- **Support link:** "Support my work" (Ziina) on About, after GitHub. Sahil asked for it on 2026-12-11 when he reviewed v2.0.1, which overrides the "no support link" line in redesign-2026.md.
- **Legal line:** "Not made by or connected to WhatsApp."

## Components

The app is built with Android Views. `BrandUi.kt` holds one builder per 1f component, and every page uses them:

| 1f | In `BrandUi` | Notes |
| --- | --- | --- |
| 1f.0 tokens and type | `colors.xml` (light and night), `Type` | Archivo is bundled: the 62% width weight 900 cut for titles, 100% width at 400, 600 and 700 for the rest |
| 1f.3 top bar | `page()` | Material 3 `MaterialToolbar`, `ground` fill, Bar title style, back arrow on every page but Home, one action at most. The bar title on Settings and About fades in once the large title scrolls under the bar |
| 1f.4 large title | `largeTitle()` | 44 condensed, two lines at most |
| 1f.5 pinned CTA | `dockCta()`, `cta()` | Above the navigation bar and keyboard. Disabled is 40% with the reason in the line above |
| 1f.6 text action | `textAction()` | |
| 1f.8 list row | `row()` | 72 tall, name over one detail line, chevron or ↗, `surface` press fill inset 8 |
| 1f.9 section heading | `sectionHeading()` | 15 bold, `muted` |
| 1f.11 sheet | `sheet()` | `raised`, top corners 28, grabber, Sheet title, scrolling content, its primary, then Done or Cancel centred. Drag, scrim tap or Back closes it |
| 1f.12 text field | `field()` | Label above, `surface` fill, radius 12, no outline, 3 focus ring 2 outside |
| 1f.15 About | `AboutActivity` | The fixed order |
| 1f.16 icon tile | `brand_icon.xml`, launcher layers | See below |

The app has no tab bar, sidebar, switch, segmented control, status chip, list to add to, or destructive action. If one is added, it is built to 1f.7 (alone at the bottom, red, confirm) and the others as written there.

## Pages

| Page | Large title and hero | Action |
| --- | --- | --- |
| Home (top level) | "Tap a number. Open the chat.", then the preview block as the hero, which shows what a typed number opens | No pinned CTA. The Settings icon in the top bar; "Try an example" row; "Local numbers get +971" text action to Settings |
| Try an example (sheet) | Sheet title, one row per number with what it opens | Tap a row to preview it; Done |
| Settings | "Settings". Local numbers: the country code field. Help and info: Help and About rows | Pinned "Save country code", enabled only when the code changes |
| Help (sheet) | Sheet title, three topics under section headings | "Open Android settings", then Done |
| About | Icon tile at 96, app name, version, one sentence, the standard rows | None; rows open links |
| Open-source licences (sheet) | One row per licence; Archivo's text and the library list open in their own sheets | Done |
| Redirect error (sheet) | The specific error as the Sheet title, the reason, then a muted line | "Call instead" when a dialler exists, then Cancel; Done otherwise |

The successful redirect stays invisible. Android owns the chooser and the launcher masks.

## Icon

1f.16's light variant everywhere: a lime tile with the glyph and "S." in `#111111`. In the app the tile is the same in light and dark, so it never disappears on a dark ground. The adaptive launcher icon has a lime background, and the foreground is the whole 88 grid artwork scaled to 0.52 about the centre of the 108 canvas (`translate(54 54) scale(0.52) translate(-44 -44)`), so the "S." stays in its original place on the artwork and clears the 66 safe circle by about 3% of the icon's width, the fleet minimum. The pre-Android 8 icon (`mipmap/ic_launcher.xml`) keeps the full-bleed tile and scales the same artwork to 0.64 about the centre of its 88 grid, the size it appears inside an adaptive icon's visible 72. The monochrome layer is the same artwork without the tile. The website's own copy of this app's icon (`public/icons/apps/open-with-whatsapp.svg`) still has the earlier black tile.

## Behaviour retained

The package name, the launcher component (`.SettingsActivity`, now an alias of `HomeActivity`), the preference key and the default country code are unchanged. The country code field takes up to five digits, enough for `00` and a three-digit code. Leading zeros are dropped on save, and an empty code saves as 971. No call permission is requested. Call instead uses `ACTION_DIAL` with an explicit dialler target and never places a call.

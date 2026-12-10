# App design system

This app follows [sahilsaleem.com design rules, section 1e](https://github.com/SahilUX/sahilsaleem.com/blob/main/docs/redesign/design.md#1e-page-rules-hierarchy-lists-actions-sahil-2026-12-10). The redesign proposal in [redesign-2026.md](redesign-2026.md) records the earlier exploration. This document describes the shipped choices.

## Brand

White and #111111 grounds follow Android's light and dark appearance. Colours always come from the brand palette. There is no dynamic-colour setting. Lime #C6E33A carries the number preview with #111111 text. Amber marks invalid input. Secondary text is #555555 in light mode and #BDBDBD in dark mode.

Archivo is bundled for offline use. Headings use the font's 62% width, weight 900 static instance. Body text uses 100% width, weight 500. Both use sp. The approved dial arc and arrow artwork supplies the icon. The adaptive foreground fits inside Android's safe area.

## Page rules

- Forms have one filled primary action pinned above the system navigation bar and keyboard. Settings has Save country code, enabled when its effective value changes.
- Each page has a large title and one hero. Settings leads with “Tap a number. Open the chat.” Its live result is the primary information below the form. Secondary help and links are smaller and muted.
- Lists have one roomy row per item. Tapping a row opens its detail sheet or selects its example. No inline action clusters. A list that creates items would use a plus at the top right. This app has no editable list.
- Edit actions belong beside the value being edited. The country code is directly editable in its labelled field.
- Neutral actions are plain text. Destructive actions would sit alone at the bottom as a filled red button with a trash icon and a confirmation. This app has no destructive action.
- Filled colour containers are reserved for fields, results, alerts and sheets. Spacing groups the rest.
- Details open in scrollable bottom sheets. Their primary action, when present, stays outside the scroll area. Close is plain text. Android Back dismisses the current sheet.

## Page audit

| Page | Hero and hierarchy | Action |
| --- | --- | --- |
| Settings | Large condensed headline, status in muted text, smaller section titles, lime preview | One pinned Save country code |
| Examples | Large title, muted instruction, roomy number rows | Tap a row to fill preview; no creation action |
| Help | Large title, three subordinate topics | One pinned Open Android settings |
| About | Large app title and icon, muted version, plain link rows | Informational; Close only |
| Privacy | Opens the app-specific policy on sahilsaleem.com | External browser link |
| Licences | Large title, one row per dependency or tool | Open licence detail; Close only |
| Archivo licence | Large title, scrollable licence text | Informational; Close only |
| Redirect errors | Large specific error, reason, smaller recovery explanation | One pinned Call instead when a dialler exists; Close otherwise |

The successful redirect remains invisible. Android owns the chooser, launcher masks and destination app UI.

## Behaviour retained

The package name, preference key, default country code, four-digit input limit and normalisation rules are unchanged. The preview uses the typed code. An empty code saves as 971. No call permission is requested. Call instead uses ACTION_DIAL with an explicit dialler target and never places a call.

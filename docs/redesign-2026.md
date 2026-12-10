# Open in WhatsApp redesign, 2026

Status: implemented for the 2.0 release. The historical proposal below records the exploration. [The shipped design system](design-system.md) supersedes it, including section 1e page rules and brand colours only. The prototype remains a design reference, not the installed app.

**This is a steer for the lead, not a spec.** Take the recommended default on each decision tag, and polish beyond the prototype where it helps. Nothing here is a hard rule. (Sahil, 2026-12-05.)

This proposal brings Open in WhatsApp into Sahil's personal brand (direction H, the same system as sahilsaleem.com). It is design only. This PR adds this document and a clickable prototype. It changes no app code, builds nothing and uploads nothing to a store.

Implementation was authorized after design review. The app keeps one Settings entry point and uses no dynamic colours.

- Prototype: `docs/prototype/index.html`. One file, no build step. Open it on a phone. It works at 390 px wide.
- Screen exports: `docs/prototype/screens/*.png`, each screen in light and dark. Home, the launcher and one saved state also have a system-colours version (`-system-`).
- Numbered decisions for Sahil: [Decisions](#decisions). Each is tagged D1, D2 and so on on the screen it affects.

## What the app is today

Read from the source on `main` (`cbbd90e`). Not screenshotted or run on a device: this machine has no Android SDK.

| Piece | What it does now |
| --- | --- |
| Chooser entry | `RedirectActivity` is registered for `tel:` with `ACTION_VIEW` and `ACTION_DIAL`. Not `ACTION_CALL`. The app appears in Android's "Open with" list as **Open in WhatsApp**, with the launcher icon. |
| Redirect | `RedirectActivity` draws nothing (a transparent theme). It rewrites the number with `PhoneNumberNormalizer`, then starts `https://wa.me/<digits>`, preferring WhatsApp, then WhatsApp Business, then any browser. |
| Errors | A long `Toast`: "No phone number in that link", "Can't open %1$s in WhatsApp", "WhatsApp isn't installed" (shown only if nothing can open the link). |
| Screen | `SettingsActivity` is the only screen. Top to bottom: a paragraph on how it works, a country code field (4 digits, default `971`) with help text and a **Save** button, then **Try a number** with a **Preview** button and a result line (`Opens wa.me/971501234567` or `Won't open: ...`). |
| Theme | `Theme.AppCompat.DayNight.DarkActionBar`. Follows the system light and dark setting. No dynamic colour. |
| Icon | A WhatsApp-green (`#25D366`) tile with a white handset. |
| Release | `versionName` 1.0. Signed APK on GitHub Releases. `minSdk` 24, `targetSdk` 34. |

Three things the README tells people that the app never does: choose **Just once**, not **Always**; how to undo **Always**; and what happens with two WhatsApps. They live only in the README. This redesign moves them into the app.

## What stays the same

These are promises to people who already installed it.

- Package name `com.sahil.openwithwhatsapp`, so an update replaces the old app.
- `PhoneNumberNormalizer` and every rule in the README table. A number that already has a country code is never changed. The default code is added only when the number is clearly local.
- `tel:` with `ACTION_VIEW` and `ACTION_DIAL`. No `ACTION_CALL`, no `CALL_PHONE`.
- The stored country code, the 4 digit limit, and the empty-falls-back-to-971 behaviour.
- A successful tap stays invisible: no screen, no animation.
- Preview runs the real rules against the code you typed, not the saved one.
- The app name in the chooser, unless Sahil decides otherwise (D4).

## Brand rules applied

### One accent: lime

The approved app icon for Open in WhatsApp already exists on sahilsaleem.com (`public/icons/apps/open-with-whatsapp.svg`): a black tile, a white dial arc, a **lime** arrow and the small "S.". The app uses that file as it is. So the accent is lime `#C6E33A`, because it is the only colour in the approved icon.

Why this is safe, and where it is a risk:

- Lime is the closest brand colour to WhatsApp's green. It is yellower and the app never uses a bubble, a handset badge or WhatsApp's green, so it should not read as WhatsApp's own. This is a judgement, not a test. D2 says what to do if it reads too close.
- Lime on white is **1.45 to 1**. It never carries text on white, and it never makes a button edge on white. It is used as a filled block with black text (12.99 to 1) and as the arrow in the icon. Text on lime or amber is always `#111`, never white.

### Colour tokens

Pure white `#FFFFFF` ground in light, `#111111` in dark. Never off-white or cream.

| Token | Light | Dark | Use |
| --- | --- | --- | --- |
| Ground | `#FFFFFF` | `#111111` | Every screen |
| Ink | `#111111` | `#FFFFFF` | Text, field underline |
| Muted | `#555555` | `#BDBDBD` | Help text |
| Accent | `#C6E33A` | `#C6E33A` | The result block, status marks, the icon arrow |
| Accent tint | `#F1F8CF` | `#3A4210` | Fields, chips, the "WhatsApp found" check |
| Amber tint | `#FFF0C2` | `#4A3500` | Warning and error blocks |
| Danger | `#C8102E` | `#FF6B7D` | The error mark |
| Button | `#111111`, white text | `#FFFFFF`, `#111111` text | The primary button, ink with ink-on-fill text (D3) |
| Focus | `#1F35C9` (cobalt) | `#C6E33A` | Keyboard and switch focus |
| Hand-drawn mark | `#1F35C9` | `#C6E33A` | The one underline stroke on "Just once" |

Contrast, computed with the WCAG formula, rounded for display:

| Pair | Ratio | Decision |
| --- | --- | --- |
| Ink on white | 18.88 | Body and headings |
| Black on lime | 12.99 | The result block |
| Lime on black | 12.99 | Dark focus ring |
| `#111` on white (dark button) | 18.88 | Dark-mode primary button |
| Black on lime tint | 17.15 | Text on tinted fields |
| Muted `#555` on white | 7.46 | Help text |
| `#BDBDBD` on `#111` | 10.05 | Dark help text |
| White on dark tint `#3A4210` | 10.68 | Dark fields |
| Cobalt on white | 8.71 | Light focus ring, links |
| Danger on white | 5.88 | Error mark |
| Lime on white | 1.45 | Never used for text or an edge |
| White on lime | 1.45 | Never used |

These pairs are proven. The whole UI is not: recheck on a device, including disabled states and system tinting.

### Type

- Headings: Archivo at width 62%, weight 900. Set the font's width axis, not a squeeze on the glyphs.
- Body and UI: Archivo, width 100%, weight 500, 700 for buttons and labels.
- No handwriting typeface for words. Hand-drawn marks are SVG strokes: the prototype has one, a wobbly underline under "Just once" in step 2. The only Gochi Hand left is the "S." inside the approved icon, which is part of that artwork.
- No eyebrow labels (the small, often uppercase tag above a heading). The result block no longer has an "Opens" label above the address.
- Sizes in sp, so they scale with the user's text size. At 150% text nothing is cut (screen: Home, large text).
- The prototype loads Archivo from Google Fonts. The real app must bundle it, with no runtime download (D13).

### Cards, blocks and boxes

Sahil's rule, updated 2026-12-03: no panel, fill or outline where spacing and type can do the grouping.

- **Default: no container.** The country code, Try a number, the steps, the help items and the example rows sit straight on the ground. Space and a heading group them.
- **Filled colour block, only where a group needs a surface:** the result (the primary stat), an alert (a warning or an error) and a sheet.
- **Never:** a coloured bar down the left edge, or a 1px outline on a rounded box.
- **Option C, for a big moment only:** a white card with a 2px `#111` outline and the hard `8px 8px 0 #111` shadow. The first review screen shows the same content all three ways (D1).
- Controls such as fields and chips are filled, not outlined. A field has a filled container and a 2px underline, as in Material 3.
- This app has no images, so the "image is the tile" rule has nothing to apply to.

### Buttons and where they sit

- The forward or primary action (Save, Call instead, Open Android settings) is pinned to the bottom. Save is pinned to the bottom of the screen. A sheet's primary action is pinned to the bottom of the sheet, above a plain **Close** text button. Both stay in the same place whatever is above them.
- **Back** is never in a bottom row. It is at the top left, as a chevron and the word, or the platform's own back control (the system gesture, or the sheet's dimmed area). Only the Licences sheet has an in-app Back.
- One primary action per screen, ink fill with ink-on-fill text. A secondary action (Close) is a plain text button, visibly weaker. No two filled buttons side by side. The only pair of equal buttons in the prototype is **Just once** and **Always** in Android's own chooser, which is the system's and not ours.
- Labels fit on one line. The primary takes the full width.
- Primary button: ink fill, white text in light; white fill, `#111` text in dark (D3). No pink or lime fill behind text. Pill shape, 52 dp high.
- Save is disabled until the code changes, so it is clear when there is something to save.

### Platform wins

- The chooser, the toast on Android 12 and the back gesture are Android's. The prototype draws the chooser in the system's look, not the brand's.
- Details open in a bottom sheet over the current screen, never a new page. Help, About, Examples and every error use a Material bottom sheet. System back or a tap on the dimmed area closes it.
- Material 3 components (fields, chips, switch, snackbar, bottom sheet). Gestures, ripples and focus follow the platform.
- There is no reordering in this app, so no drag handle is needed.

### Design-system rules in force

From Sahil's reviews, applied to every screen here:

- No eyebrow text. No handwritten typeface for words, only hand-drawn SVG marks.
- Never white text on amber or lime. Text on them is `#111`.
- Primary buttons are ink. Pink is for marks and small accents, never a fill behind text. This app uses no pink.
- No bar down the left edge of a card or row. No thin outline on a rounded box.
- Flow buttons pinned to the bottom. Details in a bottom sheet. Reordering by drag handle (nothing here reorders).
- Every app has the same About screen (screen 22).
- Back at the top left, never at the bottom. One primary action per screen. Labels on one line.

## Screens, one by one

IDs match the prototype's index.

### The tap

1. **A number in another app** (`messages`). A sample messages app, not ours. Tapping a blue number is the start of the real flow. Three numbers lead to the three outcomes.
2. **The "Open with" chooser** (`chooser`). Android draws it. We only supply the icon and the name (D4). The right pick is **Just once**. **Always** would send every phone number here.
3. **Hand-off** (`handoff`). WhatsApp opens the chat. The app draws nothing. The grey block is a stand-in for WhatsApp's own screen, which is not designed here and is not WhatsApp's real UI.

### The app screen

4. **Home** (`home`). The only screen the app has, in the same order. Top row: the icon, the name, Help and About buttons. A condensed heading, "Tap a number. Open the chat." A status line that says which app will open (D9). **How it works** as three short steps. Step 2 reads "Choose Just once, not Always." with a hand-drawn underline under "Just once". **Country code for local numbers**: a field with a `+` prefix, the same help text, tightened. **Try a number**: a field, five tappable examples and the result (D7, D8). A "Use system colours" switch (D12). A row for "Picked Always by mistake?". An **About** row (D11). **Save** is pinned at the bottom.
5. **Home, scrolled to the cards** (`home-lower`). The lower half, with a number that shows the bracket-zero rule.
6. **Code changed, Save ready** (`home-edit`). Save is active. The preview uses the new code and says it is not saved yet.
7. **Saved** (`home-saved`). A snackbar says "Saved: +966", replacing the toast. Same words as today.
8. **Code left empty** (`home-empty`). The helper reads "Empty uses 971." That is what Save already does today, now said before you tap it.
9. **WhatsApp Business only** (`home-biz`) and **WhatsApp not installed** (`home-nowa`). The status line names the app that will open. With none, it warns in an amber block that links open `wa.me` in the browser.
10. **Large text, 150%** (`home-large`). Everything wraps and Save stays pinned.
11. **System colours on** (`home-system`). Android 12 and up. See "Dynamic colour".

### Number conversion

The prototype runs a line-for-line port of `PhoneNumberNormalizer.kt`, so these are the real results, not drawn ones. Fake numbers only: `050 123 4567` and `+971 4 222 3333` are the README's placeholders, and `+44 7700 900123` is in the range Ofcom reserves for drama use.

12. **Local number** (`try-local`): `050 123 4567` opens `wa.me/971501234567`. A note says why: "Swapped the leading 0 for +971."
13. **With a country code** (`try-intl`): `+44 7700 900123` is kept as typed.
14. **Extension dropped** (`try-ext`): `+971 4 222 3333,,101` opens `wa.me/97142223333`.
15. **Too short** (`try-short`) and **Not a number** (`try-symbol`): `999` and `*100#` do not open. An amber block says why in plain words.
16. **All examples** (`examples`, a sheet). The README table, in the app. Tap a row to put it in the field. Rows for `0044 ...`, `+971 (0) 50 ...` and a bare `501234567` are here too.

### Errors

Today an error is a toast for about three and a half seconds. It cannot be read slowly or acted on. If someone picked **Always**, a tap on `999` goes to this app, fails, and there is no way to dial. That is a dead end for an emergency number. The proposal (D6): an error opens a bottom sheet over the calling app, with the same words as the toast as its title, one plain reason, and **Call instead**.

17. **Number too short** (`err-short`). Title "Can't open 999 in WhatsApp". Reason: "That is too short for a mobile number." **Call instead** opens the dialler with the number, it does not place a call.
18. **No number in the link** (`err-nonumber`). Title "No phone number in that link". Close only.
19. **Nothing can open the chat** (`err-nowa`). Title "WhatsApp isn't installed". **Call instead** is offered, because the number itself is fine.
20. **The toast, as it is now** (`err-toast`). Shown so the two can be compared. This is option A in D6.

Success stays invisible. Only an error draws a sheet, so the common path is unchanged.

### Sheets

21. **Help** (`help`). Three items, all from the README: Picked Always by mistake; Two WhatsApps (they share one package name, so the app cannot choose for you); A number that will not open (short codes). **Open Android settings** is pinned at the bottom (D10).
22. **About** (`about`). The standard About every one of Sahil's apps gets, in this order: the icon and name; "Version 1.0 (build 1)", which are the `versionName` and `versionCode` in `build.gradle.kts`; one plain sentence, "Tap a phone number and it opens as a WhatsApp chat."; "Made by Sahil Saleem", a link to https://sahilsaleem.com; Privacy policy; Send feedback, an email address, never a phone number; Open-source licences; and the GitHub mark with a "go out" arrow for the public repo. A small line after that says the app is not made by or connected to WhatsApp. There is **no Ziina or support link**: that is for Suede Cam and Meterkat only, and never in an iOS build. It opens from the info button in the top row, or from the **About** row on Home, which is this app's Settings. It is a tall bottom sheet over Home, not a new page (D11).
23. **Open-source licences** (`licences`). Opened from About, replacing its content. **Back** (a chevron and the word) is at the top left. A plain **Close** text button is at the bottom. Lists the app's own GPL-3.0, then Archivo (SIL OFL 1.1), Material Components (Apache-2.0), AndroidX (Apache-2.0) and the Gradle wrapper (Apache-2.0). The list is a draft: it must be regenerated from the real dependencies at build time.

Two addresses in About are not decided here. The approved feedback address is `support@sahilsaleem.com`. Privacy links to `https://sahilsaleem.com/apps/open-with-whatsapp/privacy`. The following text records the earlier proposal. The app collects nothing and makes no network calls of its own (it hands a `wa.me` link to WhatsApp or a browser), so the page can be short, but it has to exist first. Neither is proven.

### Identity

24. **Card style, three ways** (`cards`). See D1.
25. **App icon** (`icon`). The approved icon, as it is, beside the current green one. Then round, squircle and square masks, the Android adaptive version with the S. moved in (D5), and a themed icon.
26. **Launcher** (`launcher`). The icon among sample icons, with the label cut to two lines. With system colours on, the tile becomes a themed icon in the wallpaper colour.

## Icon

Use `open-with-whatsapp.svg` from sahilsaleem.com exactly. It is Style 2: a bold glyph on the accent tile, no letters as the main mark, the small "S." in the corner. The prototype inlines the same shapes and colours. The file embeds the Gochi Hand font so the S. renders when loaded as an image; the page uses its own loaded font for the same letter.

For Android there are four files to make, all from that artwork:

- Adaptive icon background: `#111111`. Foreground: the arc, the two dots and the lime arrow, inside the 66 dp safe zone.
- A monochrome layer for Android 13 themed icons: the same glyph in one colour, no tile.
- A 512 px version for a store listing, if one is ever made.
- The launcher PNG fallbacks for older Android.

The approved tile has its S. in the bottom-right corner. A round launcher mask cuts a corner off, so the S. is clipped. The adaptive foreground therefore moves the S. inward (D5). Everywhere else the S. stays where the approved file puts it.

On a dark ground the black tile loses its edge. The site's rule is a 3px outline in the surface's foreground colour on such surfaces. The launcher draws icons on a wallpaper, so this matters only where the app draws its own icon: the top row, About and the chooser row. In dark mode those sit on `#111111` and `#1E1E1E`. Unproven; check on a device.

## Dynamic colour

The app does not support dynamic colour today. D12 proposes an opt-in.

- Android 12 and up only. The row is hidden on older versions.
- Off by default. The brand colours stay the default, so the app looks the same on every phone.
- On: the system supplies the ground, text, button and block colours from the wallpaper. The ground is the system's, so it is not pure white. This is the one place the pure white rule gives way, and it gives way to the platform on purpose.
- The accent block becomes the system's primary container. The icon becomes a themed icon.
- The prototype shows an example wallpaper in blue-violet. Real phones will vary.
- Light and dark both work in each mode.

## Accessibility

- Touch targets 48 dp or more. The prototype's controls are 40 to 56 px, with chips at 40 and checked by eye, not measured on a device.
- Text uses sp. Checked at 150% in the prototype, not at 200%.
- Each status or result has text as well as colour. The error mark is a shape and a heading, not only red.
- The result block is announced when it changes.
- Focus ring: 3px, cobalt on light, lime on dark.
- Back closes a sheet. Predictive back is not used by this app today.
- Reduced motion: the only motion is the Save snackbar and the switch thumb. Both can be instant.
- Not tested with TalkBack. Unproven until run.

## How a later build would go

Design only now. For when Sahil says go. None of this has been run.

- **Theme.** Move from `Theme.AppCompat.DayNight` to a Material 3 theme (D14). Keep the XML views. No Compose rewrite.
- **Dependency.** One: Material Components. Nothing else new.
- **Fonts.** Bundle Archivo as a font resource (D13). Size unproven until measured. If it matters, use static instances for the two Archivo styles used instead of the variable file.
- **Normalizer.** A "why" list (D8) needs the result type to carry notes. Keep the rules exactly as they are. Add the notes with tests for each case, and keep every existing test passing. The "never change a number that has a country code" rule must not move.
- **Error sheet.** `RedirectActivity` stays transparent and invisible on success. For an error it shows a bottom sheet over the calling app and then finishes when closed. This is a change to how the activity works and needs a device test.
- **Call instead.** Open the dialler with the number using `ACTION_DIAL`, aimed at the default dialler package. A plain `ACTION_DIAL` would come back to this app. Whether that targeting works on Sahil's phone and on cloned apps is unproven.
- **Open Android settings.** The default apps screen opens with a standard settings action. Phones differ, so the Help text does not give a menu path.
- **Edge to edge.** Android 15 forces it for apps that target 35. The app targets 34 now. Draw behind the system bars from the start so a later bump is cheap.
- **Tests.** The existing `PhoneNumberNormalizerTest` and a case per new "why" note. Building and running the tests needs a machine with the Android SDK. Not run on this machine.
- **Docs.** The README table gets a row only when what a user sees changes.

## Not drawn

- Tablet and landscape layouts. The screen is one column and would simply be capped in width.
- A way to choose WhatsApp Business over WhatsApp when both are installed. The code prefers WhatsApp. This is a new feature, not a restyle.
- A country picker or country names next to the code. It needs a data table and is a new feature.
- A first-run walkthrough. The three steps and the Help sheet cover it with less to build.
- Notifications, widgets, a share target. None exists today.
- A donation or support link. There is none and the brief says there must not be.

## Decisions

Recommendations first. Each is tagged on the screen it affects in the prototype.

1. **Card style.** Choose A, no container; B, a filled block; or C, a white card with a 2px `#111` outline and the hard shadow. *Recommend A.* Spacing and type do the grouping, and a filled block is kept for the result, alerts and sheets. If B, fields and the steps get a tint. If C, only a big moment such as a share card uses it.
2. **One accent: lime.** It follows the approved icon. *Recommend lime.* If it reads too close to WhatsApp's green on a real phone, keep the icon as it is and move controls to cobalt `#1F35C9` with white text.
3. **Primary button colour.** *Recommend ink fill with ink-on-fill text:* `#111` with white text in light, white with `#111` text in dark. No pink or lime fill behind text. Lime on white has no edge (1.45 to 1). Lime stays for the result block, with `#111` text.
4. **Name in the chooser and launcher.** The app says "Open in WhatsApp". The site and the repo say "Open with WhatsApp". *Recommend keeping "Open in WhatsApp"*: it reads right under the chooser's "Open with". The site's name then needs to change. If the app renames, "Open with Open with WhatsApp" must be avoided.
5. **S. on Android's adaptive icon.** *Recommend moving the S. inside the circle mask.* The only change to the approved artwork, and only for the launcher. The other choice is to keep the corner and let round masks clip it.
6. **Errors: toast or sheet.** *Recommend the bottom sheet with Call instead.* The toast stays only as the fallback if the sheet cannot be shown. Costs a change to `RedirectActivity` and a device test.
7. **Live preview and examples.** *Recommend yes.* The Preview button goes. The result updates as you type, and a tap on an example fills the field.
8. **Say what changed.** *Recommend yes.* "Added +971" or "Dropped the extension" under the result. Needs a small, tested addition to the number code.
9. **Show which app opens.** *Recommend yes.* A line on Home that says WhatsApp, WhatsApp Business or the browser. The code already knows.
10. **Help sheet.** *Recommend yes.* Moves three README notes into the app and adds **Open Android settings**.
11. **About screen.** The standard contents are fixed (see screen 22). The call is placement. *Recommend a tall bottom sheet over Home, opened from an About row and the info button*, in line with "details open in a sheet". The other choice is a separate full screen. Privacy policy address and feedback address need confirming.
12. **System colours option.** *Recommend yes, off by default.* Android 12 and up.
13. **Bundle the font.** *Recommend yes.* Archivo inside the app. No handwriting font ships, because no words use one. The size is unproven until built. The alternative is the system font, which loses the brand heading.
14. **Move to Material 3 components.** *Recommend yes, keep Views.* One new dependency.

## What was checked

- The prototype loads with no console errors and no horizontal scroll at 390 px and at 1280 px.
- The tap flow, error flow, live preview, Save and the system colours switch were clicked through in a headless browser.
- The prototype's number rules are a port of `PhoneNumberNormalizer.kt`. The nine README rows (plus `+971 050 123 4567`) give the README's results, checked by running the port in Node. It was not diffed against the Kotlin, and the app's unit tests were not run.
- The screen PNGs were exported from the prototype with Playwright.
- Not done: no Android build, no device or emulator run, no TalkBack pass, no check of how the chooser looks on a real phone. The chooser, toast and launcher in the prototype are drawn from Android's usual look, not captured from one.

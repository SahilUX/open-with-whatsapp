# Redesign validation

## Build

JDK 17, Android SDK platform 34 and build tools 34.0.0:

```sh
./gradlew test assembleRelease --no-daemon --max-workers=2
```

Passed. Eleven unit tests pass in both debug and release variants. The original nine number-rule tests remain unchanged. Two additional tests cover conversion explanations and the edited country code. Release lint also passes. The local APK uses debug signing; the tag workflow produces the signed distribution APK.

## Android checks

Captured on a leased Pixel 9 running Android 37.2. [Screenshot comparisons](screens/index.html) pair the published v1.0 baseline with v2.0. New sheets have no old equivalent, so their before column shows the former Settings screen. Every after capture was visually inspected.

- Settings in light and dark, initial preview, edited country code, empty code fallback, saved state and large text.
- Live preview changes from +971 to +966 before Save. Save persists the code and disables itself. Saving an empty field restores 971.
- Example selection fills the field and previews the international digits without opening a chat.
- Help, About, the external privacy-policy link, licences, bundled font licence and generated runtime library inventory. Back closes nested sheets. Long content scrolls while Close stays visible.
- Help opens Android's app information screen, then Back returns to Help.
- A `tel:999` error presents Call instead. It opens Google Dialler with 999 ready and makes no call. An empty `tel:` has Close only.
- Text at Android's accessibility-medium size wraps and scrolls. Save remains above the navigation bar at the top and bottom of the page.

## Code review

Reviewed normaliser changes against the original rules: only explanation metadata was added. Reviewed the manifest: the existing VIEW and DIAL filters remain; only dialler package visibility was added. No CALL action or call permission. Dialler recovery explicitly excludes this package, so it cannot route back to this app when Always was selected. A subsequent intent replaces an existing error sheet. Package name, preference name and country-code key are unchanged.

Version 2.0.1 uses versionCode 3. The first v2.0 workflow was cancelled before publication to fold in the previously recorded About-link decision. Release signing configuration and the release workflow are unchanged. Fonts are static instances of Archivo at width 62, weight 900 and width 100, weight 500. The build generates its runtime dependency inventory for the licences sheet.

## Remaining device checks

Real WhatsApp hand-off, Business preference and cloned-app selection need a phone with those apps. TalkBack reading order and manufacturer-specific default clearing also need a manual device pass. These are not claimed as proven by the emulator screenshots.

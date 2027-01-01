# Open in WhatsApp

An Android app (Kotlin, one module) that appears in the "Open with" list for a tapped phone number and opens that number as a WhatsApp chat instead of dialling it. `README.md` has the behaviour, the install steps and a table of example numbers; read it first.

## Layout

- `app/src/main/java/com/sahil/openwithwhatsapp/PhoneNumberNormalizer.kt`: all number rewriting, with each country's rules from Google's libphonenumber. No Android types, unit tested.
- `RedirectActivity.kt`: invisible activity registered for `tel:` links (`ACTION_VIEW` and `ACTION_DIAL`, not `ACTION_CALL`).
- `WhatsApp.kt`: builds the `wa.me` intent and prefers the WhatsApp app over a browser.
- `Settings.kt`: the stored default country code (`971`).
- `HomeActivity.kt` (home and live preview; the launcher entry is the `.SettingsActivity` alias, kept so pinned icons survive updates), `AppSettingsActivity.kt` (country code, Help, About rows), `AboutActivity.kt`.
- `BrandUi.kt`: the standard components every page uses. `docs/design-system.md` maps them to `design.md` 1e and 1f in `SahilUX/sahil-design`; build new UI from them, not by hand.
- `app/src/test/java/com/sahil/openwithwhatsapp/PhoneNumberNormalizerTest.kt`: the unit tests (JUnit 4).
- `.github/workflows/release.yml`: pushing a `v*` tag builds a signed release APK and attaches it to a GitHub Release. The signing key lives in repository secrets; it is never in the repo.

## Build and test

Needs JDK 17 and the Android SDK (platform 36, build tools 36.0.0). Gradle is 9.9.4 through the wrapper and the Android Gradle plugin is 9.5.3, which compiles Kotlin itself with its default Kotlin 2.2.10, so there is no separate Kotlin plugin. `compileSdk` and `targetSdk` are 36. Android 15 and later ignore the status bar colour, and the navigation bar colour with gesture navigation, so pages and sheets draw behind the bars (`values-v35/themes.xml` for sheets). `README.md` lists the Homebrew setup commands.

```sh
export JAVA_HOME=<a JDK 17>
./gradlew test              # PhoneNumberNormalizerTest
./gradlew assembleRelease   # app/build/outputs/apk/release/app-release.apk
```

Without `KEYSTORE_PATH` set, `assembleRelease` signs with the debug key, so a local APK can't update one built by the release workflow.

Verified with JDK 17 and Android SDK 36: `./gradlew test assembleRelease --no-daemon --max-workers=2`. The unit tests run on the debug variant and cover normalisation and preview explanations. Local release builds use debug signing unless release signing variables are supplied.

## Conventions

- Keep the number logic in `PhoneNumberNormalizer.kt`, free of Android classes, so it stays unit testable. A change to how a number is rewritten comes with a test case, and a row in the README's table when it changes what a user sees.
- A number that already has a country code keeps it, and loses at most a stray 0 after the code; the default code is added only when the number is clearly local. Don't weaken that.
- Don't register for `ACTION_CALL` or ask for `CALL_PHONE`.
- `versionCode` and `versionName` in `app/build.gradle.kts` are edited by hand when releasing.
- The project is GPL-3.0; the Gradle wrapper files keep their own Apache-2.0 licence.
- Never commit a keystore, its passwords or `local.properties`.

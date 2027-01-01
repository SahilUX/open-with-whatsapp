# Open in WhatsApp

An Android app that shows up in the "Open with" list when you tap a phone
number, and opens that number as a WhatsApp chat instead of dialling it.

Tapping `050 123 4567` opens a chat with `+971 50 123 4567`.

## Why

WhatsApp needs numbers in international format. UAE numbers are written locally
as `050 123 4567`, so tapping one anywhere on the phone dials it instead of
opening WhatsApp. This app does the conversion and the hand-off.

## What it does to a number

A number that already has a country code keeps it. Only a stray 0 after the code is
removed. The default country code is only added when the number reads as local.

| Tapped | Opens |
| --- | --- |
| `050 123 4567` | `wa.me/971501234567` |
| `501234567` | `wa.me/971501234567` |
| `+44 7911 123456` | `wa.me/447911123456` |
| `0044 7911 123456` | `wa.me/447911123456` |
| `+971 (0) 50 123 4567` | `wa.me/971501234567` |
| `+971 4 222 3333,,101` | `wa.me/97142223333` |
| `06 1234 5678`, with the code set to `39` | `wa.me/390612345678` |
| `8 912 123 4567`, with the code set to `7` | `wa.me/79121234567` |
| `138 1234 5678`, with the code set to `86` | `wa.me/8613812345678` |
| `999`, `*100#` | An error sheet with Call instead |

Each country's rules come from Google's
[libphonenumber](https://github.com/google/libphonenumber), which is part of the app and
works offline. In Italy, for example, the 0 of a landline is part of the number, so it stays.

Some numbers of 11 digits or more are valid both as a local number and as a foreign number
without its `+`. The app then reads the number as foreign. With the code set to `86`,
`131 0555 1234` opens the US number `+1 310 555 1234`. Write such a number with its `+86`
to open the right chat. This mostly affects mobiles in China, Brazil and Germany, and
Russian landlines written with an 8. A landline of 11 digits or more also needs its leading
0 or its country code.

The app's home screen has a live preview for checking a number before you trust it,
with examples to try. The country code defaults to `971` and is changed in Settings
(the gear at the top right), which also holds Help and About. While you edit the code,
Settings shows what a local number will open, before you save.
About links to the app's privacy page and sends feedback to support@sahilsaleem.com.
The app uses its brand palette in light and dark mode, with bundled offline fonts.

## Install

Download `app-release.apk` from the [latest release](https://github.com/SahilUX/open-with-whatsapp/releases/latest)
and open it. Android will ask you to allow installs from that source the
first time — that's expected for any app outside the Play Store.

Then tap any phone number and pick **Open in WhatsApp**.

## Build from source

Only needed if you want to modify the app yourself. Needs JDK 17 and the
Android SDK.

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk@17
./gradlew test              # normalizer unit tests
./gradlew assembleRelease   # APK, signed with the debug key
```

On a fresh machine:

```sh
brew install openjdk@17
brew install --cask android-commandlinetools
yes | sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-36" "build-tools;36.0.0"
echo "sdk.dir=/opt/homebrew/share/android-commandlinetools" > local.properties
```

## Notes

- Registers for `ACTION_VIEW` and `ACTION_DIAL` on `tel:`, but deliberately not
  `ACTION_CALL` — that would need the `CALL_PHONE` permission and make the app
  look like a dialer replacement.
- Pick "Just once" in the chooser, not "Always", or every phone number tap goes
  to this app. Help opens Android settings so you can clear its defaults.
  On an error, **Call instead** opens your dialler with the number ready. It never places a call.
- If you have a cloned WhatsApp, Android will ask which copy to use. Both clones
  share the package name `com.whatsapp` and only differ by user profile, so no
  app can make that choice for you.

## Layout

| File | Role |
| --- | --- |
| `PhoneNumberNormalizer.kt` | All the number rewriting, using libphonenumber. No Android types, unit tested. |
| `RedirectActivity.kt` | Invisible activity registered for `tel:` links. |
| `WhatsApp.kt` | Builds the `wa.me` intent, prefers the app over a browser. |
| `HomeActivity.kt` | Home: the live preview and examples. Launched through the `.SettingsActivity` alias. |
| `AppSettingsActivity.kt` | Settings: the country code with a pinned Save, Help and About rows. |
| `AboutActivity.kt` | The standard About page and the licences. |
| `BrandUi.kt` | The standard components: top bar, titles, fields, rows, buttons and sheets. |

## License

Copyright (c) 2026 Sahil Saleem. Licensed under GPL-3.0: you may reuse, change and sell it, but anything you distribute that includes it must stay GPL-3.0 with source. See [LICENSE](LICENSE). The Gradle wrapper files keep their own Apache-2.0 licence.

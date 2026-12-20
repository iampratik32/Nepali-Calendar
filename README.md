# Patro

A lightweight Nepali calendar for Android and iOS: Bikram Sambat (BS) + Gregorian (AD) dates, Nepal
holidays, your calendar events, and home-screen widgets. No ads, no tracking, no network except when
you tap **Sync**.

Kotlin Multiplatform: the logic and view models are shared, with Jetpack Compose on Android and
SwiftUI on iOS.

| | Android | iOS |
|---|---|---|
| Minimum version | 12 (API 31) | 17 |
| App ID | `com.axiluxtech.patro` | `com.axiluxtech.patro` |
| Events from | Calendar Provider (Google Calendar syncs it) | EventKit (every account added in iOS Settings) |
| Widgets | Day 1×1, Date 2×2, Date 4×1, Date + next 4×2 | Day (Small and Lock Screen), Date, Date (horizontal), Date + next |

## Getting the Android APK

Every push builds a release APK on GitHub Actions (`.github/workflows/build.yml`):
**Actions → Build → latest run → Artifacts → `patro-release-apk`**. Unzip it and install on the
phone (allow "Install unknown apps" for your browser or file manager).

### Signing (do this once, or updates won't install)

Without signing secrets, CI signs with a throwaway debug key that changes every run, so each new
build would need an uninstall first (losing settings). Create your own key once:

```sh
keytool -genkeypair -v -keystore patro.jks -alias patro -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 patro.jks > patro.jks.b64     # macOS: base64 -i patro.jks -o patro.jks.b64
```

Then in the GitHub repo → Settings → Secrets and variables → Actions, add:

| Secret | Value |
|---|---|
| `PATRO_KEYSTORE_BASE64` | contents of `patro.jks.b64` |
| `PATRO_KEYSTORE_PASSWORD` | keystore password |
| `PATRO_KEY_ALIAS` | `patro` |
| `PATRO_KEY_PASSWORD` | key password |

Keep `patro.jks` somewhere safe (not in the repo — `*.jks` is git-ignored). Locally, Android Studio
builds use `keystore.properties` in the repo root (`storeFile=…`, `storePassword=…`, `keyAlias=…`,
`keyPassword=…`) if present, otherwise the debug key.

### Building locally

- **Android:** open the repo in Android Studio and run `androidApp`, or `./gradlew :androidApp:assembleRelease`.
- **iOS:** open `iosApp/iosApp.xcodeproj` in Xcode and run `iosApp`; it builds the shared Kotlin
  framework itself. The simulator needs nothing else. For a real iPhone, put your Apple team id in
  `iosApp/Configuration/Config.xcconfig` (`TEAM_ID=`). The app and its widgets share data through the app
  group `group.com.axiluxtech.patro`.
- **Tests:** `./gradlew :shared:testDebugUnitTest :shared:iosSimulatorArm64Test`.

## One-time phone setup (Android)

- Keep the **Google Calendar** app installed and enabled (it does the syncing and the reminders).
- Google Calendar → Settings → General → **Share Google Calendar data with other apps**: on.
- In Patro, tap **Allow calendar access** (month view header or Settings). The app works without
  it, but then shows only the holidays in Patro's own data files.
- If you have Google's **Holidays in Nepal** calendar turned on in Google Calendar, Patro shows its
  entries as red holidays (not as event dots). Check Settings → Calendars: it should say "Shown as
  holidays"; if not, tap **Holidays** next to it.
- Add the widgets: long-press the home screen → Widgets → Patro.

On iOS: tap **Allow calendar access**, and add your Google account under iOS Settings → Apps → Calendar
to see its events.

## Project structure

```
shared/      Kotlin shared by both apps
  features/<name>/
    di/              Koin module for the feature
    domain/          entities, interfaces, useCase
    repositories/    implementations of the interfaces
    viewModel/       state + view model used by both UIs
  data/              API client, Koin start-up, date helpers, DataUpdateBus
  presentation/      strings, colours, feature flags, dot-matrix font
androidApp/  Compose UI: screens, components, navigation, widgets
iosApp/      SwiftUI app (iosApp), widget extension (PatroWidget), code used by both (Common)
data/        What Sync downloads (see data/README.md)
```

Features: `calendar` (BS ⇄ AD, months), `day`, `events`, `holidays`, `settings`, `widget`.

### Dot-matrix font

The app uses the system font. The dot-matrix digits are still in `presentation/dotmatrix/`; set
`FeatureFlags.DOT_MATRIX_DIGITS` to `true` to bring them back on both platforms.

## Decisions that differ slightly from the plan

- **Calendar table is compiled in** (`BsData.kt`), so widgets and tests can convert dates without reading
  files. A `calendar.json` from Sync still overrides it. Regenerate with `python3 scripts/gen_data.py`
  after editing anything in `data/`.
- **Data lives in `data/` of this repo** rather than a separate one. `raw.githubusercontent.com` only
  serves **public** repos, so Sync fails while the repo is private.
- **"Today" follows the phone's time zone**, not a hard-coded Asia/Kathmandu, so the date stays right
  when travelling. On a phone set to Nepal time they're identical. The widget rolls over at local midnight.
- **AD-first month view** shows Gregorian months (big AD digit, small BS digit in the corner) rather
  than BS months with swapped digits.
- **Second-library cross-check** uses 60 fixtures generated once from
  `io.github.shivathapaa:nepali-date-picker-core-jvm:3.3.0` (`shared/src/androidUnitTest/resources/crosscheck.txt`)
  instead of a test dependency (that library pulls in Compose Desktop and a newer Kotlin).

## Open items

- [ ] **Fill in `data/holidays/2083.json` from the MoHA gazette.** This sandbox couldn't reach the
  gazette or the pradhanlaw.com summary, and I didn't want to type holiday dates from memory. The file
  only has Bhai Tika (2083-07-25 = 2026-11-11, from the plan). Send the PDF (or the list) and I'll
  transcribe it; `DataFilesTest` checks every `bs`/`ad` pair against the converter. Until then,
  holidays like Dashain come from Google's "Holidays in Nepal" calendar on the phone (if it's on),
  and **Sync won't add any** — the data folder has nothing more to download yet.
- [ ] **Google holiday calendar: public holiday vs observance.** Google's event text for this isn't
  documented anywhere I could check, so Patro guesses: entries whose description mentions
  "observance" get a red dot (festival), everything else is a red day off. Check a few dates on the
  phone (day sheet says "from Google Calendar").
- [ ] **2083-12-31 vs the dataset.** The plan's test "2083-12-31 ↔ 2027-04-13" comes from the MoHA
  notice, but the sonill dataset gives Chaitra 2083 only **30** days (its last day of 2083 is
  2083-12-30 = 2027-04-13). Both agree the year ends on 2027-04-13 and 2084 starts on 2027-04-14.
  If the gazette really prints a Chaitra 31, one of 2083's months in the dataset is a day off — worth
  checking against a printed patro before Falgun/Chaitra.
- [ ] Projected years differ between datasets: 4 of 60 cross-check dates (all BS 2088–2090) disagree by
  a day, so the cross-check only covers BS ≤ 2087.
- [ ] Widgets use plain system text (the dot-matrix attempt wasn't readable on the phone). Sizes may
  need tuning: 22sp / 19sp for the two date lines, 15sp for the rest (`androidApp/src/androidMain/res/layout/widget_text.xml`).
- [ ] Confirm the `major: true` festival list.
- [ ] Install on the CMF Phone 2 Pro, then check: widget rollover after midnight, calendar sync to
  calendar.google.com, scrolling smoothness.
- Stretch, not started: Quick Settings tile.

## Licences

BS month data: [sonill/nepali-dates](https://github.com/sonill/nepali-dates), MIT — full text ships in
the app (`data/licences.txt`, Settings → About → Licences). Dot-matrix glyphs are drawn for this app;
Nothing's Ndot/NType fonts are not used.

# قبلة المسلمين – Qibla Muslims

Native Android app (Kotlin, Jetpack Compose, Material 3, MVVM) for Qibla direction and prayer times in Syria.
It works fully offline: no account, no ads, no internet permission.

## Build

```bash
./gradlew testDebugUnitTest assembleDebug
```

Requires JDK 17 and Android SDK 36. The APK is written to `app/build/outputs/apk/debug/`.
`.github/workflows/build.yml` does the same on GitHub Actions and uploads the APK.

`debug.keystore` is used only for debug builds and must be in the repository for the build to work.
For store publishing, create a private release key and do not commit it.

## Structure

| Folder | Content |
|---|---|
| `domain/` | Pure prayer-time, sun position and Qibla calculations (unit tested) |
| `data/` | Syrian cities, adhkar, DataStore settings, compass and location |
| `alarm/` | Exact alarms, boot restore, tone playback service |
| `viewmodel/`, `ui/` | State and Compose screens |

## Calculation

* Default: Muslim World League (Fajr 18°, Isha 17°), which the Syrian Ministry of Awqaf announced adopting in March 2025.
* The Ministry's printed calendar may include precautionary minutes; use the per-prayer corrections to match it.
* Syria time is fixed at UTC+3.
* Hijri dates follow Umm al-Qura with a ±2 day correction.
* Tests compare against reference values from the AlAdhan API (±1 minute).

## Licences

Tajawal and Amiri fonts: SIL Open Font License (see `licenses/`). The app chime is an original synthesized sound.

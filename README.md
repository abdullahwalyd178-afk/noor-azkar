# نور الأذكار / Noor Azkar

Offline Android app (Java, no libraries): azkar with counters and sources, 82 hadith entries (42 Nawawi + 39 Qudsi + 1 Nabawi) and 77 azkar items in 14 categories with scholar grades, tasbeeh, reminders, widget, prayer times, search, favorites.

## Layout
- `app/` Android source (`src`, `res`, `assets`, `AndroidManifest.xml`).
- `app/assets/hadith_v2.json`, `azkar_v2.json`: content database (see data notes below).
- `data/` scripts that built the database (Dorar API matching, Quran check).
- `tests/` data tests, unit tests of the pure-Java logic and the prayer-time test.
- `build.sh VERSION_CODE VERSION_NAME`: build with plain SDK tools (see Build).
- `app/build.gradle`, `settings.gradle`, `build.gradle`: Gradle build over the same sources.
- `.github/workflows/ci.yml`: CI (tests + debug APK build, APK uploaded as artifact).

## Build
Requirements: JDK 17, Android SDK platform 34 and build-tools 34.0.0, `zip`, `unzip`.
- `ANDROID_SDK_ROOT=... JAVA_HOME=... ./build.sh 12 12.0` builds a debug-signed APK in `build/` (throw-away debug key).
- `BUILD_MODE=release KEYSTORE=/path/key.jks KS_PASS=... KEY_ALIAS=... ./build.sh 12 12.0` signs with YOUR key. The script never creates a release key. To update an installed copy you must sign with the original key, which is not in this repo.
- Gradle: `gradle :app:assembleDebug` (needs `local.properties` with `sdk.dir`).
- The app uses the network only for optional extras (Quran audio, place name, updates); see `docs/ONLINE_FEATURES.md`.

## Updates
Each version is published as a GitHub Release with its signed APK attached; the app checks the newest release, downloads the APK and opens the Android installer (see `docs/UPDATES.md`).

## Data honesty
- Hadith text: fawazahmed0/hadith-api (ara-nawawi, ara-qudsi). Grades: dorar.net API, matched automatically by the first words of the text; a matched grade may belong to another wording or route.
- Azkar text was typed from memory. Counts come from the known hadith wording and are NOT machine-verified. Items without a matched source show as unverified.
- Quran verses: checked against api.alquran.cloud.
- Topic tags are keyword-based guesses.
- Not tested on a device.

## Tests
`bash tests/run_all.sh` (works from any directory; needs Python 3 and a JDK on JAVA_HOME or PATH). It runs (details in `docs/BUILD_AND_TESTING.md`):
- `tests/test_religious_data.py` and `data/verify_quran.py`: all 82 hadith, 77 azkar and 20 Quran records (consistency and traceability, not proof of authenticity).
- `tests/test_data.py`: data files load, structure, counts, assets in sync (including loader behaviour on missing/corrupt files).
- `tests/test_structure.py`: Manifest classes exist and are declared, no INTERNET, SDK levels, build script and .gitignore checks, Gradle source sets, CI file present.
- `tests/test_prayer.sh`: the real `PrayerCalc.java` against aladhan.org reference values, DST, polar, validation and next-prayer cases.
These are static/unit checks. UI, services, notifications, widget and sharing have not been run on a device or emulator.

## Needs human review before relying on it (unverified)
- Every azkar count (e.g. 7, 10, 100) and the azkar texts themselves: written from memory, counts not checked against a source. A second AI review (Gemini) was inconclusive and changed nothing.
- Azkar and hadith grades: shown as returned by Dorar for text that begins the same way. They can belong to a different wording or chain. 20 azkar and 18 hadith carry a warning because some scholar weakened some wording.
- Hadith that failed matching: Nawawi 32, Qudsi 26 and 27 show as unverified.
- `ReaderActivity` is declared but not referenced by other code, and `Adhkar.java` is unused; both were left in place (not proven safe to delete).
- Qudsi 20 is a prophetic (not qudsi) hadith; Qudsi 13 and 14 may be misclassified.
- Topic tags are keyword guesses; hadith terminology definitions are brief and self-written.
- Not included: hadith explanation (sharh), audio. Prayer times are computed offline (Egyptian Authority method) and may differ from the official table by a minute or two.

## الصلاة على النبي ﷺ (Salawat counter)
Three formulas, all checked against the Arabic text of Sahih al-Bukhari (3370, 6357, 3369) from hadith-api (fawazahmed0), plus Quran 33:56 (api.alquran.cloud) and the hadith of Abu Hurayra (Jami at-Tirmidhi 485, "whoever sends one salat upon me..."). No other fadl is claimed. Counter is offline, daily/7-day/total stats are stored locally. Not tested on a device.

## Documentation
`docs/` has the religious data audit, hadith/azkar/Quran verification tables, prayer calculation methods, build and testing notes and the repair changelog. Hadith/azkar records now carry a `status` (`verified | needs_review | disputed | unverified`); no hadith is marked verified without a named human reviewer.

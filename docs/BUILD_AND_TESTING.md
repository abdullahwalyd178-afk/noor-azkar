# Build and testing

## Requirements
JDK 17, Android SDK (platform 34, build-tools 34.0.0), `zip`/`unzip`, Python 3.

## Build
- Plain tools: `ANDROID_SDK_ROOT=... JAVA_HOME=... bash build.sh 13 13.0` (debug key, in `build/`). Compiler failures stop the build; every source file must produce its class; the APK is verified (zip, signature, `aapt2` badging) and the build fails if INTERNET is requested. Logs: `build/logs/`.
- Release signing (your own key, never committed): `BUILD_MODE=release KEYSTORE=... KS_PASS=... KEY_ALIAS=... bash build.sh 13 13.0`. The script never creates a release key.
- Gradle: `bash gradlew :app:assembleDebug :app:lintDebug` (wrapper 8.4, AGP 8.1.4, same source folders). Needs `local.properties` with `sdk.dir` outside CI.

## Tests (`bash tests/run_all.sh`, works from any directory)
| Suite | What it covers |
|---|---|
| `tests/test_data.py` (16) | data files load, structure, counts, assets in sync, loader behaviour on missing/corrupt files |
| `tests/test_religious_data.py` (26) | 82 hadith, 77 azkar, Quran records, flags vs grades, statuses, counts, evening variants, wording unchanged vs backup, corrupted-text detection |
| `python3 data/verify_quran.py` | 20 Quran records vs cached mushaf text |
| `tests/test_structure.py` | Manifest/classes, SDK levels, no INTERNET, build script, Gradle/CI/wrapper, docs, prayer core, widget/CI regression, azkar expansion integration, dynamic view IDs |
| `tests/test_prayer.sh` (previously reported 303 assertions; rerun required) | compiles the real `PrayerCalc.java`: reference comparisons, DST, polar, invalid coordinate/date/timezone validation, next-prayer logic |
| `tests/test_azkar_expansion.sh` | compiles and runs the same pure-Java expansion helper used by `Store.expanded`; covers null/empty, disabled, malformed/blank text, order and repetition bounds |

Counts are from the last local run (see REPAIR_CHANGELOG.md for the dated result and CI link). Nothing is skipped; anything not run is listed below.

## Static analysis
`javac -Xlint:all` and Android lint (`:app:lintDebug`) run in CI; reports are uploaded as artifacts. Gradle now sets `lint.abortOnError true`. The five previously reported `ResourceType` findings were traced to hardcoded IDs passed to `View.setId` in HadithActivity and SettingsActivity; those IDs now use `View.generateViewId()`, and the search EditText is held by a field instead of looked up by a magic number. A fresh lint run is still required to confirm the findings are gone and reveal any additional issues.

## Not tested
UI, services, notifications, widget and share on a real device or emulator; Android 8/9 share fallback; the boot receiver; overlay permission paths. No instrumentation tests exist.


## Latest verification status (30 Nov 2026)
The branch has received further CI, prayer validation and azkar expansion changes since the historical counts above. Those historical test counts are not evidence for the current HEAD. The latest commit has not yet been confirmed by a completed Actions run in this audit; rerun all listed commands and record actual outputs before calling the branch buildable or green.


## Product upgrade implementation
The current repair branch additionally includes five-tab navigation, a live prayer countdown with lifecycle cleanup, saved azkar in the unified saved-content screen, stronger Arabic search normalization, and local versioned JSON backup/restore. The backup is bounded to 5 MiB, validates app/schema, requires confirmation before replacement, and excludes the user's custom background image. These changes are source-level and CI-tested; real-device interaction still needs manual validation.

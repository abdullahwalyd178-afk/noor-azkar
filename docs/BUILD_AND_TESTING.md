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
| `tests/test_structure.py` (18) | Manifest/classes, SDK levels, no INTERNET, build script, Gradle/CI/wrapper, docs, prayer core |
| `tests/test_prayer.sh` (303 assertions) | compiles the real `PrayerCalc.java`: 6 cities x 7 dates + London vs aladhan reference, DST, polar, validation (NaN/infinity/range), next-prayer logic |

Counts are from the last local run (see REPAIR_CHANGELOG.md for the dated result and CI link). Nothing is skipped; anything not run is listed below.

## Static analysis
`javac -Xlint:all` (warnings only) and Android lint (`:app:lintDebug`) run in CI; reports are uploaded as artifacts. Lint on this branch: 5 errors, all `ResourceType` (literal ids passed to `setId`, in HadithActivity and SettingsActivity: a lint false positive for this code style, not changed), plus warnings (OldTargetApi: targetSdk 33 kept on purpose; SetTextI18n; one RtlHardcoded in WatchService).

## Not tested
UI, services, notifications, widget and share on a real device or emulator; Android 8/9 share fallback; the boot receiver; overlay permission paths. No instrumentation tests exist.

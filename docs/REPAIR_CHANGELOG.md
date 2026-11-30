# Repair changelog (branch `repair/comprehensive-quality-pass`)

Base: `main` at be1c3eb (which contains the Salawat counter and the latency commits). The branch also contains the earlier code-repair work (branch `abdullahwalyd178-afk-patch-1`, commit 0c8ed49-equivalent content, CI run 7 green). The originally reviewed commit 06dc900 is an ancestor of main. Nothing was merged into main.

## Code
- Prayer times: `PrayerCalc.java` (pure Java): per-city time zone and DST-aware offset, methods (Egyptian, Umm al-Qura, MWL), high-latitude angle-based adjustment, NaN for impossible values instead of clamping, input validation, next-prayer logic (never sunrise; after Isha = tomorrow's Fajr). `PrayerTimes`, `PrayerActivity`, `MainActivity` use it. Method selector added (new key `pmethod`). Manual coordinates accept -90..90 and reject NaN/infinity.
- Search: matches the evening wording and opens the evening page for such results; previous work: exact record opens, Nabawi label.
- Hadith/azkar screens: show status, route notes (q30), grade scope, and "count not verified".
- Earlier in this branch lineage: build.sh rewrite, WatchService, Settings image copy, Ui (tint, scroll, share), Deeds, Reminders/Boot receiver, Gradle project, CI.
- Home-screen widget now selects from the user's enabled/custom adhkar (`Store.expanded`) rather than the built-in-only `Store.DEF`; custom-list edits, enable toggles, count edits on focus loss, and theme changes refresh it. Empty lists show an explicit prompt.
- CI now fails on javac errors and SDK license-install errors; javac uses `pipefail`, and the SDK step checks sdkmanager's own exit status.
- Gradle wrapper 8.4 added; CI runs all tests, lint, build.sh and Gradle.

## Data (no wording, grade or classification changed)
See RELIGIOUS_DATA_AUDIT.md. New files: `data/audit.py`, `data/verify_quran.py`, `data/curation.json`, `data/cache/quran_simple_subset.json`, `data/reports/*.json`, `data/backup_pre_repair/*`.

## Removed
`tests/PrayerTimes_core.java` (a stale copy of the prayer code; the real class is now tested directly).

## Unresolved
See RELIGIOUS_DATA_AUDIT.md ("Not done"), BUILD_AND_TESTING.md ("Not tested"), and: widget shows the built-in list (`Store.DEF`, protected content) with the selected theme; the app has no custom-adhkar feature for it to reflect. ReaderActivity and Adhkar.java are unused but kept. targetSdk stays 33 (raising it needs approval and device testing).

# Repair changelog (branch `repair/comprehensive-quality-pass`)

Base: `main` at be1c3eb (which contains the Salawat counter and the latency commits). The branch also contains the earlier code-repair work (branch `abdullahwalyd178-afk-patch-1`, commit 0c8ed49-equivalent content, CI run 7 green). The originally reviewed commit 06dc900 is an ancestor of main. Nothing was merged into main.

## Code
- Prayer times: `PrayerCalc.java` (pure Java): per-city time zone and DST-aware offset, methods (Egyptian, Umm al-Qura, MWL), high-latitude angle-based adjustment, NaN for impossible values instead of clamping, input validation, next-prayer logic (never sunrise; after Isha = tomorrow's Fajr). `PrayerTimes`, `PrayerActivity`, `MainActivity` use it. Method selector added (new key `pmethod`). Manual coordinates accept -90..90 and reject NaN/infinity.
- Search: matches the evening wording and opens the evening page for such results; previous work: exact record opens, Nabawi label.
- Hadith/azkar screens: show status, route notes (q30), grade scope, and "count not verified".
- Earlier in this branch lineage: build.sh rewrite, WatchService, Settings image copy, Ui (tint, scroll, share), Deeds, Reminders/Boot receiver, Gradle project, CI.
- Home-screen widget now selects from the user's enabled/custom adhkar (`Store.expanded`) rather than the built-in-only `Store.DEF`; custom-list edits, enable toggles, count edits on focus loss, and theme changes refresh it. Empty lists show an explicit prompt.
- CI now uses an explicit Bash strict-mode SDK setup; it captures both pipeline statuses, tolerates only `yes` SIGPIPE (141), and fails on sdkmanager or unexpected pipeline errors. javac uses `pipefail`.
- Five known `ResourceType` lint errors from magic-number view IDs were addressed: dynamic radio controls use `View.generateViewId()`, and HadithActivity retains its search EditText reference rather than looking it up by a literal ID. A fresh lint run is still pending.
- Gradle lint now has `abortOnError true`; CI is intended to fail on Android lint errors rather than silently pass them.
- Prayer core now rejects impossible Gregorian dates (e.g. 30 February) and unknown/empty IANA timezone IDs rather than silently falling back to GMT. Regression cases were added.
- Custom azkar expansion was extracted to pure Java `AzkarExpansion`, used by `Store.expanded`, and covered by executable tests for null/empty lists, disabled entries, null/blank text, order, repeat counts and count bounds. CI runs `tests/test_azkar_expansion.sh`.
- Gradle wrapper 8.4 added; CI runs all tests, lint, build.sh and Gradle.

## Data (no wording, grade or classification changed)
See RELIGIOUS_DATA_AUDIT.md. New files: `data/audit.py`, `data/verify_quran.py`, `data/curation.json`, `data/cache/quran_simple_subset.json`, `data/reports/*.json`, `data/backup_pre_repair/*`.

## Removed
`tests/PrayerTimes_core.java` (a stale copy of the prayer code; the real class is now tested directly).

## Unresolved
See RELIGIOUS_DATA_AUDIT.md ("Not done") and BUILD_AND_TESTING.md ("Not tested"). ReaderActivity and Adhkar.java are unused but kept. targetSdk stays 33 (raising it needs approval and device testing).


## Latest repair pass (30 Nov 2026)
Commits on this branch after the previous reported state:
- `2a67e671d1eae4bc8d953f44f1131e65d07e9c4b` — harden Android SDK license setup in CI.
- `e3777193f1a45c87572fc4d92241a3c852fb997c` — make Android lint errors fail the build.
- `d80777364a1e72fcf707ad05dd631038ae8b3150` — reject invalid prayer dates and timezone IDs.
- `90080a176dddc84e2c5663bb55b4b1861115d1ba` — add prayer date/timezone regression cases.
- `2b0538c25f341a7c02b8610bcf5aedf34cc9214b` — document strict prayer validation.
- `875b6b05ee3a771475890a2fc32da9e365c364d9` — skip empty custom azkar text.
- `ad4b71bdb61bb1ebd2e75e28632117fef9d64c3c` — extract pure-Java azkar expansion.
- `45a4ac0214dd4428670ddca87c75758985739bc7` — integrate tested expansion helper into Store.
- `6f2f6529227bcee931d5e1ceb20df334c318bbc6` — add runtime tests for azkar expansion.
- `a710855f968a87e86ffc1453b62e07ef8b5d0c20` — add standalone azkar expansion test runner.
- `e64cda9cb13061dbb234ea8b2a7985daf2338e8a` — run azkar expansion tests in CI.
- `e79c78cb494ac913b9c6af87ed8931ba410ecbcf` — guard the test integration in structure tests.

These changes have been pushed only to `repair/comprehensive-quality-pass`. CI/build/test results for the new HEAD must be read from a completed GitHub Actions run; no success is claimed here.

- `382bef3b4fceb0b74ca98475d64df880fc032759` — remove HadithActivity's magic-number search view ID.
- `8688d136f9a3446853e3f7122a846b4e86fc76f3` — replace SettingsActivity radio IDs with generated view IDs.
- `a9f3c380e5ce7438f54eaa4fc578e530bfbccb64` — add regression checks for dynamic view IDs.
- `3640e648f5abf258679fb02c13f0e447bf4d8bb3` — document the lint ID remediation.
- `abe6fa39302579e6d99eacb8599525dd30a76e89` — update the repair changelog for the lint fixes.
- `df541df7ebce25af0ff45aa78e4301867fb2516f` — correct the generated-ID test matcher.
- `1f5cc2ebb62b451ba0ec8e6dfa00fa28272fe623` — include azkar expansion tests in the full test runner.


## Product upgrade pass (30 Nov 2026)
- Added a five-destination bottom navigation: Home, Azkar, Prayer, Saved, and More. Deeds remains reachable from Home and is not forced into the primary navigation.
- Prayer screen now presents a live next-prayer countdown that is refreshed every second only while the activity is resumed; the handler is detached in onPause.
- Azkar can be saved independently of hadith favourites using a namespaced preference ID. The unified saved screen displays saved hadith and azkar, and supports filtering.
- Arabic search normalization is centralized and handles common alef/hamza variants, ta marbuta, alef maqsura, tashkeel, tatweel and invisible directional/zero-width marks.
- Added local, versioned JSON backup/restore for SharedPreferences data (including custom azkar, favourites, prayer settings, reminders and progress). Restore validates app/schema, caps files at 5 MiB, stages typed values before commit, and requires explicit confirmation. Personal background image files are explicitly excluded.
- First-install theme default is now the calm green palette; existing saved theme choices remain unchanged.
- Automated structure regressions cover navigation, backup safety, saved azkar, prayer countdown lifecycle and Arabic normalization.

Not included in this pass: cloud sync, audio, account login, full redesign of every legacy screen, or human religious-content certification. No wording, hadith grade, or religious classification was changed.

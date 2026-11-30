# Noor Alazkar — Phase 0 Repository Baseline

Audit date: 2026-11-30
Repository: https://github.com/abdullahwalyd178-afk/noor-azkar
Default branch: `main`
Baseline commit: `573fef708497cb462b23f319be2ae3be369dac07`
Baseline tree: `573fef708497cb462b23f319be2ae3be369dac07`
Work branch: `audit/phase-0-baseline`

## 1. Safety and scope

- This phase is inventory and baseline documentation only.
- No source code, religious text, assets, release files, or existing branches were changed.
- No PR was merged, closed, retargeted, or modified.
- The work branch was created from the exact `main` baseline SHA above.
- This report distinguishes repository/CI evidence from checks that still require a local checkout or Android device.

## 2. Repository metadata

- Visibility: private.
- Default branch: `main`.
- Repository size reported by GitHub: 78,327 KB.
- Main head: `573fef708497cb462b23f319be2ae3be369dac07`.
- Main head commit date: 2026-11-30 17:07:57 UTC.
- Latest commit message: `Add files via upload`.
- Latest commit adds `zadapp/src/com/abdullah/zadriad/ClipMap.java` (622 lines; commit diff reports 715 additions and 61 deletions overall).

## 3. Structural inventory

The recursive Git tree was complete (`truncated=false`): 204 entries total, comprising 175 files and 29 directories.

| Area | Files | Bytes (Git tree reported) | Notes |
|---|---:|---:|---|
| .github | 2 | 6,373 | CI and release workflows |
| app | 74 | 3,261,403 | Main Android application, assets and resources |
| data | 23 | 1,145,508 | Source/build/audit scripts, caches, backups and reports |
| docs | 15 | 71,332 | Product, build, data and verification documentation |
| gradle | 2 | 63,971 | Wrapper files |
| releases | 10 | 3,513,518 | Five APKs and five release notes (tree sizes include APKs) |
| tests | 27 | 99,207 | Python, shell and Java tests |
| zadapp | 13 | 125,442 | Separate Android app source and resources |
| root | 9 | 28,975 | README, Gradle/build scripts and configuration |

### Main bundled content

| File | Size |
|---|---:|
| app/assets/quran_uthmani.txt | 1,442,085 bytes |
| app/assets/riyad_v1.json | 997,548 bytes |
| app/assets/hadith_v2.json | 202,314 bytes |
| app/assets/azkar_v2.json | 92,676 bytes |
| app/assets/nawawi.json | 43,802 bytes |
| app/assets/qudsi.json | 49,978 bytes |
| app/assets/topics.json | 327 bytes |

The tree also contains matching-sized copies of `data/azkar_v2.json` and `data/hadith_v2.json`, plus historical copies under `data/backup_pre_repair/`. Matching sizes are evidence of likely duplication, not proof of byte identity; Phase 1 must compare hashes and content before proposing a canonical source.

### Main application and modules

- Main app: Java Android application, package `com.abdullah.unlockpic`, min SDK 26, target SDK 33, compile SDK 34.
- Gradle: Android Gradle Plugin 8.1.4; wrapper configured in the repository.
- Main app source is under `app/src`, resources under `app/res`, assets under `app/assets`.
- `zadapp` is a separate Android application/package (`com.abdullah.zadriad`), with its own manifest, source, resources and `build_zad.sh`.
- `zadapp/README.md` explicitly says its SQLite and Tajweed audio/text assets are not committed; the build machine must provide `zadapp/assets/riad.sqlite`, `zadapp/assets/tj/mem/` and `zadapp/assets/tj/course/`.
- Therefore, the repository contains the Tajweed application code and clip mapping, but not the actual audio/text payloads required for a complete reproducible build of that separate app.

## 4. Pull request state

Observed PRs:

| PR | Title | State | Merge status |
|---:|---|---|---|
| #1 | Stability, prayer UX, saved azkar and local backup | Closed | Merged |
| #2 | First UI redesign pass | Closed | Not merged |
| #3 | Calm Islamic UI redesign | Open, draft | Not merged |
| #4 | Full calm Islamic UI redesign | Open, draft | Not merged |
| #5 | v17 official fatwa search links | Closed | Merged |
| #6 | v18 in-app updates | Closed | Merged |
| #7 | v19 Riyad as-Salihin reader | Closed | Merged |
| #8 | v20 PDF reader and Riyad reading screen | Closed | Merged |
| #9 | v21 settings and hadith screen | Closed | Merged |

### Important PR dependency warning

PR #3 and PR #4 are not current integration candidates as-is:
- Both are based on old commit `b1a97890398ab729cd3ee7ad20a686a9bf43f19d`.
- Comparing each head against current main reports a diverged history, 84 commits behind main.
- PR #3 is 5 commits ahead and changes MainActivity, Ui and one structure test.
- PR #4 is 13 commits ahead and changes AzkarActivity, HadithActivity, MainActivity, PrayerActivity, SearchActivity, SettingsActivity, TasbeehActivity, ThemeActivity, Ui, ZekrActivity and one structure test.
- Neither PR has submitted review records in the queried review list.
- Do not merge either PR without rebasing/rebuilding its changes on current main, conflict review, regression tests and visual QA. Their original PR descriptions are not evidence that they pass on current main.

## 5. CI and build baseline

Latest main CI run for baseline SHA:
- Run: https://github.com/abdullahwalyd178-afk/noor-azkar/actions/runs/46469824841
- Commit: `573fef708497cb462b23f319be2ae3be369dac07`
- Status: completed
- Conclusion: success
- Job: `build`, completed successfully.

The observed successful job completed these steps:
1. Checkout and Java setup.
2. Android SDK package installation.
3. Data tests.
4. Religious-data tests.
5. Quran verification report.
6. Quran wird tests.
7. Wird unit tests.
8. Release/update unit tests.
9. Riyad asset and search tests.
10. PDF reader tests.
11. Structure tests.
12. Prayer-time tests.
13. Azkar expansion runtime tests.
14. `javac -Xlint:all` static analysis.
15. Plain-SDK debug APK build.
16. Gradle `:app:assembleDebug` and `:app:lintDebug`.
17. APK and build-log artifact uploads.

Interpretation: CI is green for this exact main SHA. This is not proof of real-device behavior, accessibility quality, production signing, or religious authenticity. No local build was run as part of this connector-based inventory.

## 6. Existing religious-data verification disclosures

### Azkar
The current `docs/AZKAR_VERIFICATION.md` reports 77 records:
- 15 `verified` (the documentation clarifies this status is reserved for Quran records whose wording is compared with the Quran text; it is not a general hadith-authenticity approval).
- 37 `needs_review`.
- 24 `disputed`.
- 1 `unverified`.
- No repetition count is source-verified according to the document.
- Only 5 of 23 morning/evening records have a separate `ev` wording; the others need scholarly confirmation if treated as identical for both times.

### Hadith
The current `docs/HADITH_VERIFICATION.md` reports 82 records:
- 42 Nawawi, 39 Qudsi, and 1 additional Nabawi record.
- 0 hadith records are signed off by a named human reviewer as `verified`.
- 26 `disputed`, 53 `needs_review`, 3 `unverified`.
- Some grades were automatically matched using opening words; the documentation warns they may refer to another wording or route.
- The documented classification/route concerns include q13, q14, q20, q30, n1 and n32 (and further records listed in the audit).

### Quran
The current `docs/QURAN_VERIFICATION.md` reports 20 checked Quran-linked records and 0 mismatches for that subset. It explicitly says this does not cover every Quran quotation embedded in hadith text or the whole mushaf.

### Riyad as-Salihin
The current `docs/RIYAD.md` reports 1,896 hadiths in 20 books. It states that no grades are supplied by the app because the upstream source's grade field is unreliable, and that the digitisation provenance/licensing chain has a caveat. No scholarly review of the dataset is claimed.

### Tajweed
The current `zadapp/README.md` states the content/audio assets are not committed. The latest `ClipMap.java` contains a large hard-coded map of clip paths, lesson keys, example text and a confirmed/approximate flag. The latest Tajweed UI groups clips by those keys. Actual file existence, mapping accuracy and text/audio correspondence cannot be established from the code-only repository snapshot because the audio payload is absent.

## 7. Baseline risks and work items carried into Phase 1

1. Establish one canonical source for azkar and hadith data after hash/content comparison; avoid deleting historical snapshots.
2. Reconcile `nawawi.json`, `qudsi.json`, `hadith_v2.json` and Riyad as distinct collections without accidental duplicate display.
3. Expand Quran validation beyond the current 20 linked records, with explicit scope and source provenance.
4. Keep automated matching separate from scholarly verification.
5. Review all azkar counts, morning/evening variants, sources and disputed grades.
6. Review all hadith texts, narrator/route association, takhrij, grading attribution and collection classification.
7. Determine whether Tajweed assets can be legitimately supplied and redistributed; do not copy third-party audio/text without a documented permission/licence basis.
8. Validate every ClipMap path and lesson mapping against the original data source; approximate mappings must remain visibly approximate.
9. Decide whether zadapp remains a companion app or becomes an integrated feature; this is an architecture decision, not an assumption.
10. Re-evaluate PR #3/#4 changes against current main instead of merging stale branches.
11. Review the five APKs stored under `releases/` and decide whether keeping all binaries in Git is intentional; no deletion is proposed in Phase 0.
12. Review INTERNET and location/install permissions by feature and explain their necessity in user-facing privacy documentation.

## 8. Not verified in Phase 0

- No physical Android device or emulator interaction test was performed.
- No independent scholarly authentication of hadith or azkar was performed.
- No audio payload was available to validate playback or clip correspondence.
- No local checkout/build was performed by this audit; build evidence comes from the recorded GitHub Actions run for the exact baseline SHA.
- No full manual source-code review of every Java class was completed; this phase establishes the complete tree inventory and reviews the key build, manifest, CI and content-verification documents. Detailed module/code review remains part of the following audit stages.

## 9. Phase 0 exit criteria

- [x] Repository metadata and default branch identified.
- [x] Exact main baseline SHA recorded.
- [x] Complete recursive tree inventory recorded (175 files, 29 directories).
- [x] PRs #1–#9 classified.
- [x] Stale UI PR dependency risk identified.
- [x] CI result for exact baseline SHA verified as successful, including all job steps.
- [x] Religious-data verification disclosures captured from current documentation.
- [x] Separate Tajweed app and missing asset dependencies identified.
- [x] Dedicated work branch created from the exact baseline SHA.
- [x] No changes to main/release and no merges performed.

Phase 0 establishes a trustworthy starting point. Phase 1 must now perform record-level and file-level content auditing; it must not silently treat this baseline inventory as a substitute for that detailed audit.


## Phase 1 cross-branch discovery (2026-11-30)

A wider branch sweep found two unmerged data-import branches not present in the main tree:
- `data/tajweedmate-import`: 19 commits ahead / 3 behind main; contains 612 audio clips (53,008,470 bytes), a 612-row inventory and lesson map, course text/answers/explanations, translations, images, a PDF and a 15.2 MB TFLite model. All 612 rows were compared with main's ClipMap and matched in filename, lesson, text and confidence flag. 399 are marked certain and 213 inferred; 146 remain LessonXXX. The branch documentation says the original app is commercial/closed-source and the Dart evaluation code is a clean-room recreation not yet tested; model preprocessing and label map require calibration. Redistribution rights are not established.
- `data/salatuk-import`: 13 commits ahead / 0 behind main; contains data extracted from a third-party commercial prayer app, including a compressed SQLite database, 42 adhan/reminder audio files, fonts and staged images. Its README expressly flags the third-party ownership and says publishing the data is the owner's decision. Static prayer-time rows are historical (2014–2019). No assets from this branch were copied into main.

These are candidate data sources for later review, not approved integrations. Neither branch was merged or modified during Phase 1.

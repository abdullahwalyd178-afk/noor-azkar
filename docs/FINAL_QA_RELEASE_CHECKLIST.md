# Final QA and release-readiness checklist

This checklist is the final gate after all stacked implementation PRs. Passing CI is necessary, not sufficient for a public religious-content release.

## Automated CI gates

- [x] All Python data, schema, source, Quran-reference, structure, and regression tests pass.
- [x] All pure-Java policy, normalization, classification, prayer, release-security, and contrast tests pass.
- [x] Canonical authoring assets and packaged Android mirrors pass byte-for-byte parity.
- [x] Quran text integrity and every Tajweed example reference pass against the bundled Tanzil asset.
- [x] Full plain-SDK debug APK build succeeds.
- [x] Gradle `:app:assembleDebug` succeeds.
- [x] Android Lint `:app:lintDebug` succeeds.
- [x] APK badging matches package `com.abdullah.unlockpic` and the expected version.
- [x] Debug APK signature verifies; no release signing key is generated or committed.

## Manual Android device tests

- [ ] Install on Android 8 (API 26), Android 10/11, Android 12/13, and a current Android version.
- [ ] Test small, standard, and large screens; portrait and landscape.
- [ ] Test Arabic RTL layout, text selection, font scaling, and TalkBack navigation.
- [ ] Inspect all nine themes in light and dark mode, including buttons, gradients, warnings, cards, and generated share images.
- [ ] Verify morning/evening Azkar display policy, repetition counters, duplicate handling, favorites, and persisted daily progress.
- [ ] Verify Hadith collection labels, route-specific grading notes, multi-part records, and Riyad's ungraded status.
- [ ] Verify Quran page/surah navigation, bookmark restoration, ayah audio, and offline text display with network disabled.
- [ ] Verify Tajweed example links open the exact surah/ayah and lesson progress persists.
- [ ] Verify Hifz ranges, per-ayah state changes, review counts, and backup/restore persistence.
- [ ] Test reminders with notification permission granted and denied, battery optimization enabled, exact-alarm access unavailable, reboot, time change, and timezone change.
- [ ] Test Qibla and prayer-time manual/automatic location flows without network.
- [ ] Test backup export/import, malformed backup rejection, wrong-package rejection, and alarm rescheduling after restore.
- [ ] Test updater with a valid GitHub release asset, invalid host, invalid redirect, oversized file, truncated APK, and Android installer signature rejection.

## Human religious-content review — mandatory

- [ ] A named qualified reviewer checks every Azkar wording, occasion, morning/evening variant, repetition count, and source.
- [ ] A named qualified Hadith reviewer checks all 82 records against the exact wording, narrator/route, source edition, and each scholar's grade.
- [ ] Disputed and weak reports remain clearly labelled; no machine-generated or inferred grade is presented as authentication.
- [ ] A qualified Tajweed teacher reviews every lesson definition, rule classification, example, and stated count for the selected riwaya/ṭarīq.
- [ ] Any disagreement is recorded with the reviewer, source, date, and written rationale; unresolved items remain pending.

## Release and repository safety

- [ ] The owner confirms all stacked PRs and approves their merge order.
- [ ] Do not merge directly to `main` or `release` before explicit approval.
- [ ] Do not generate, replace, or commit a production keystore.
- [ ] Do not publish an APK as a release until the owner signs it with the owner's own key.
- [ ] Keep the TajweedMate audio/model/course assets out unless redistribution rights are documented.
- [ ] Preserve audit reports, schema versions, source snapshots, and test artifacts with the release.

## Current status

CI run #628 passed the complete host regression suite, plain-SDK debug APK build, Gradle assembleDebug, Android Lint, and artifact upload. Human religious review and real-device testing are still open and are not claimed complete by CI.

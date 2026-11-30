# Phase 8 — Offline-first features, progress, backup, and reliability

## Existing local/offline behavior audited

- Azkar, Hadith v2, Riyad, Tajweed lesson notes, and the Tanzil Uthmani Quran are bundled assets.
- Prayer-time calculations are local astronomical calculations using the selected city or manual coordinates; the selected calculation method and timezone are explicit.
- Reminders are scheduled on-device. The app warns that Doze/battery restrictions can delay ordinary reminders.
- Quran recitation audio is streamed from the configured CDN; it is not an offline audio pack.
- GitHub access is used for release checking and optional app updates. The app does not upload backup files or reading progress.

## Changes in this phase

1. **Progress history**
   - The weekly log now includes daily Quran-wird parts and ayah counts in addition to Azkar and Tasbeeh.
   - It reports local Hifz states (in progress, self-marked memorized, review) and Tajweed lessons marked as reviewed.
   - The UI explicitly says that Hifz states are self-reported and do not constitute an automated recitation or memorization assessment.

2. **Backup and restore reliability**
   - Restore now reschedules alarms and reminders after preferences are committed.
   - It refreshes the home-screen widget and overlay service state.
   - If the restored preferences request the overlay service but Android overlay permission is absent, the service is stopped and the enabled flag is safely reset.
   - The existing backup remains local JSON via Android's document picker, size-limited to 5 MiB, package-bound, schema-versioned, and type-checked before the preference editor commits.

3. **Updater transport hardening**
   - APK URLs must be HTTPS GitHub release-download URLs.
   - Redirects are followed manually, limited to five hops, and restricted to HTTPS GitHub/GitHubusercontent hosts.
   - APK downloads are capped at 100 MiB, content length is checked when available, the first bytes must match the ZIP/APK signature, and network/file streams are closed on failure and success.
   - Android's package installer still performs the final signature/package validation and requires the user to confirm installation.

## Tests wired into CI

- `tests/test_progress_backup.py`: local progress summary and backup/restore scheduling contract.
- `tests/ReleaseInfoSecurityTest.java` / `tests/test_release_security.sh`: release URL and CDN redirect allowlist.
- `tests/test_update_security.py`: bounded redirects, maximum size, and cleanup contract.
- The pure-Java `ReleaseInfo` helper remains in the lint compilation.

## Privacy and reliability limits

- No analytics, advertising SDK, or cloud backup was added.
- Backups stay in the user-selected local document location; the app does not upload them.
- Exact alarm availability and notification permissions remain controlled by Android. The app can fall back to inexact alarms and disclose when notifications are disabled.
- A downloaded APK is not silently installed; the Android installer is opened and the user must approve it.

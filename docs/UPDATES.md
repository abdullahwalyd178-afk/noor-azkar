# Updates: GitHub Releases, in-app download, Android installer

Every new version of نور الأذكار is published as a **GitHub Release** on
`https://github.com/abdullahwalyd178-afk/noor-azkar/releases`, with the signed APK attached to it.
The app reads that page's public API, so it no longer depends on a link that expires or on the
`main` branch of the repository.

## What the app does

1. **Check.** `Update.check()` reads
   `https://api.github.com/repos/abdullahwalyd178-afk/noor-azkar/releases/latest` (public, no account,
   no key) and takes the release tag (`v18`) and the download link of its `.apk` asset.
   `ReleaseInfo` turns the tag into a number and compares it with the installed `versionCode`.
   A release only counts as an update when its number is **strictly higher**, so a missing or broken
   tag can never push a downgrade.
2. **Ask.** The check runs by itself when the app opens, at most once every 12 hours, and asks only
   once per new version ("نزّل وثبّت" / "لاحقًا"). The same thing can be started by hand from
   الإعدادات ← التحديث.
3. **Download.** `Update.download()` streams the APK into the app's own folder
   (`getExternalFilesDir("update")`), shows progress, and deletes any older download first. It refuses
   a file that is not a real APK (a zip header is checked) and a file whose size differs from what the
   server announced.
4. **Install.** `Update.install()` opens the Android package installer on the file through
   `ApkProvider`, a small read-only `ContentProvider` that is **not exported** and can only serve a
   `.apk` file name inside that one folder, with a temporary read grant for the installer.
   Android then shows its own install screen; the user taps "تثبيت".

## Permissions

| Permission | Why |
|---|---|
| `INTERNET` | the release check and the download (already used for the optional online features) |
| `REQUEST_INSTALL_PACKAGES` | lets the app hand an APK to the installer. It does **not** install anything silently |
| `ACCESS_NETWORK_STATE` | already declared; used by the existing online features |

The first time, Android asks the user to allow this app to install apps
(الإعدادات ← التطبيقات ← نور الأذكار ← تثبيت تطبيقات غير معروفة). `Update.askInstallPermission()`
opens that screen directly.

## Signing

An update only installs over the existing app when it is signed with the **same key** (`k.jks`,
alias `a`). The key is never in the repository and is never regenerated. If a build were signed with a
different key, Android would refuse to install it and the user's data would not carry over.
The installer also enforces this: a tampered APK that is not signed with the same key cannot replace
the app.

## Publishing a release

1. Build: `BUILD_MODE=release KEYSTORE=... KS_PASS=... KEY_ALIAS=a ./build.sh 18 18.0`.
2. Check `aapt2 dump badging` shows `versionCode='18'`.
3. Copy the APK to `releases/NoorAzkar-release-v18.apk` and write `releases/v18-notes.md`.
   Both are committed: the repository carries the signed APK on purpose, because CI cannot sign it
   (the key is not in the repository).
4. Run the **Release** workflow (Actions → Release → Run workflow) with tag `v18`. It checks that the tag,
   the APK file name and `versionCode` in `app/build.gradle` agree, that the file is a real APK, and then
   creates the release (or attaches the APK to it) with `gh release create/upload` and `GITHUB_TOKEN`.

`versionCode` in `app/build.gradle`, the `build.sh 18 18.0` line in CI and the tag must match;
`tests/test_structure.py` checks that they agree and that `releases/` has an APK for the current version.

## Limits (honest)

* **Not tested on a device or emulator.** The download, the installer hand-off, the permission screen
  and the progress dialog are compile-checked and their pure logic (`ReleaseInfo`) is unit-tested;
  the Android steps themselves have never run on a real phone.
* The install step is a **mandatory Android confirmation**. No app can install itself without the user
  tapping "تثبيت", and the first time also allowing installs from the app.
* The app does not verify the APK's signature or a published checksum itself. Android's installer does
  reject an APK signed with a different key, which is what protects the existing installation.
* The GitHub API allows 60 unauthenticated requests per hour per IP; the check is limited to once every
  12 hours and reports a clear message if GitHub refuses.
* Nothing about the device, the user or the version is sent anywhere: the request is an ordinary GET of
  a public page.

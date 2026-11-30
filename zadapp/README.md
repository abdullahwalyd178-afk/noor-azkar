# رياض الصالحين — نسخة خاصة (private build)

A second, personal Android app built from this repository's tooling: the Riyad as-Salihin
reader plus the tajweed section, with its own package id (`com.abdullah.zadriad`), so it
installs next to Noor Azkar.

- Source: `zadapp/src` (Java, no libraries), `zadapp/AndroidManifest.xml`, `zadapp/res`.
- Build: `JAVA_HOME=... ANDROID_SDK_ROOT=... BUILD_MODE=release KEYSTORE=... KS_PASS=... KEY_ALIAS=... bash build_zad.sh <versionCode> <versionName>`
- Content assets are **not** in this repository: they are third-party publisher/app content.
  On the build machine put:
  - `zadapp/assets/riad.sqlite` (the Riyad database), and
  - `zadapp/assets/tj/mem/` and `zadapp/assets/tj/course/` (the tajweed audio and texts).
  Nothing under `zadapp/assets/` is committed, and no build with those assets is ever
  attached to a Release.
- Screens: the twenty books list; one hadith at a time with five tabs (المتن، الشرح، التخريج،
  الراوي، الآية), swipe or buttons, font size, jump to a hadith number, saved position per
  book; and التجويد with الحفظ (surah text plus its recitation when bundled) and المقاطع
  الصوتية (lesson clips grouped by their original lesson code).
- The app is offline only: it requests no INTERNET permission.

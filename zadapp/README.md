# رياض الصالحين — نسخة خاصة (private build)

A second, personal Android app built from this repository's tooling: the Riyad as-Salihin
reader with its own package id (`com.abdullah.zadriad`), so it installs next to Noor Azkar.

- Source: `zadapp/src` (Java, no libraries), `zadapp/AndroidManifest.xml`, `zadapp/res`.
- Build: `JAVA_HOME=... ANDROID_SDK_ROOT=... BUILD_MODE=release KEYSTORE=... KS_PASS=... KEY_ALIAS=... bash build_zad.sh <versionCode> <versionName>`
- The content database is **not** in this repository (it is third-party publisher content).
  Put it at `zadapp/assets/riad.sqlite` on the build machine before building; `.gitignore`
  keeps it out of git.
- Screens: one hadith at a time, five tabs (المتن، الشرح، التخريج، الراوي، الآية), swipe or the
  previous/next buttons, font size, jump to a hadith number, and a saved position per book.
- This app is offline only: it requests no INTERNET permission.

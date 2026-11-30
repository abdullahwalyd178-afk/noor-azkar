package com.abdullah.unlockpic;

/** Unit tests for reading a GitHub release: tag -> version, APK asset, never a downgrade, real-APK check. */
public final class ReleaseTest {
  static int passed, failed;
  static void ok(String n, boolean c) { if (c) passed++; else { failed++; System.err.println("FAIL " + n); } }
  static void eqs(String n, String got, String want) { if (want.equals(got)) passed++; else { failed++; System.err.println("FAIL " + n + " got [" + got + "] want [" + want + "]"); } }
  static void eqi(String n, int got, int want) { if (got == want) passed++; else { failed++; System.err.println("FAIL " + n + " got [" + got + "] want [" + want + "]"); } }

  // The shape of /repos/<owner>/<repo>/releases/latest (only the fields the app reads, in place).
  static final String JSON = "{"
      + "\"url\":\"https://api.github.com/repos/abdullahwalyd178-afk/noor-azkar/releases/1\","
      + "\"assets_url\":\"https://api.github.com/repos/abdullahwalyd178-afk/noor-azkar/releases/1/assets\","
      + "\"html_url\":\"https://github.com/abdullahwalyd178-afk/noor-azkar/releases/tag/v18\","
      + "\"tag_name\":\"v18\","
      + "\"target_commitish\":\"main\","
      + "\"name\":\"v18\","
      + "\"draft\":false,\"prerelease\":false,"
      + "\"assets\":[{\"url\":\"https://api.github.com/assets/9\",\"name\":\"noorazkar-release-v18.apk\","
      + "\"content_type\":\"application/vnd.android.package-archive\",\"size\":8123456,"
      + "\"browser_download_url\":\"https://github.com/abdullahwalyd178-afk/noor-azkar/releases/download/v18/noorazkar-release-v18.apk\"}],"
      + "\"body\":\"نسخة 18: التحديث بقى من جوه التطبيق.\""
      + "}";

  public static void main(String[] args) {
    eqs("tag", ReleaseInfo.tag(JSON), "v18");
    eqi("version from v18", ReleaseInfo.versionFromTag(ReleaseInfo.tag(JSON)), 18);
    eqi("version from 19.0", ReleaseInfo.versionFromTag("19.0"), 19);
    eqi("version from release-20", ReleaseInfo.versionFromTag("release-20"), 20);
    eqi("version from V21", ReleaseInfo.versionFromTag("V21"), 21);
    eqi("no number", ReleaseInfo.versionFromTag("latest"), -1);
    eqi("null tag", ReleaseInfo.versionFromTag(null), -1);
    eqi("empty tag", ReleaseInfo.versionFromTag(""), -1);

    eqs("apk url", ReleaseInfo.apkUrl(JSON),
        "https://github.com/abdullahwalyd178-afk/noor-azkar/releases/download/v18/noorazkar-release-v18.apk");
    eqs("apk name", ReleaseInfo.apkName(JSON), "noorazkar-release-v18.apk");
    eqs("no apk asset", ReleaseInfo.apkUrl("{\"tag_name\":\"v9\",\"assets\":[]}"), "");
    eqs("no tag", ReleaseInfo.tag("{}"), "");
    eqs("no json", ReleaseInfo.apkUrl(null), "");

    // A release with an unrelated asset before the APK still finds the APK.
    String mixed = "{\"tag_name\":\"v18\",\"assets\":["
        + "{\"name\":\"checksums.txt\",\"browser_download_url\":\"https://example.invalid/checksums.txt\"},"
        + "{\"name\":\"noorazkar-release-v18.apk\",\"browser_download_url\":\"https://example.invalid/app.apk\"}]}";
    eqs("mixed assets", ReleaseInfo.apkUrl(mixed), "https://example.invalid/app.apk");

    ok("18 newer than 17", ReleaseInfo.isNewer(18, 17));
    ok("18 not newer than 18", !ReleaseInfo.isNewer(18, 18));
    ok("17 not newer than 18", !ReleaseInfo.isNewer(17, 18));
    ok("unknown remote never newer", !ReleaseInfo.isNewer(-1, 17));
    ok("zero remote never newer", !ReleaseInfo.isNewer(0, 0));

    eqs("download name", ReleaseInfo.downloadName(18), "noorazkar-release-v18.apk");

    byte[] zip = {0x50, 0x4B, 0x03, 0x04, 0x14, 0x00};
    byte[] html = {'<', '!', 'D', 'O'};
    ok("zip header is an apk", ReleaseInfo.looksLikeApk(zip, 6));
    ok("html is not an apk", !ReleaseInfo.looksLikeApk(html, 4));
    ok("short head is not an apk", !ReleaseInfo.looksLikeApk(new byte[] {'P', 'K'}, 2));
    ok("null head is not an apk", !ReleaseInfo.looksLikeApk(null, 0));

    System.out.println(passed + " passed, " + failed + " failed");
    if (failed > 0) System.exit(1);
  }
}

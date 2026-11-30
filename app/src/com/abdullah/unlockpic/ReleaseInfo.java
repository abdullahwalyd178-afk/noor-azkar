package com.abdullah.unlockpic;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parsing of the GitHub "latest release" answer. Pure Java (no Android types) so the desktop
 * tests can run it: the only thing it reads is the public JSON of one release.
 */
public final class ReleaseInfo {
  private ReleaseInfo() {}

  static final Pattern TAG = Pattern.compile("\"tag_name\"\\s*:\\s*\"([^\"]*)\"");
  static final Pattern APK_URL =
      Pattern.compile("\"browser_download_url\"\\s*:\\s*\"([^\"]*\\.apk)\"", Pattern.CASE_INSENSITIVE);
  static final Pattern APK_NAME =
      Pattern.compile("\"name\"\\s*:\\s*\"([^\"]*\\.apk)\"", Pattern.CASE_INSENSITIVE);
  static final Pattern FIRST_NUMBER = Pattern.compile("(\\d+)");

  /** Release tag, e.g. "v18". Empty string when the answer has none. */
  public static String tag(String json) {
    if (json == null) return "";
    Matcher m = TAG.matcher(json);
    return m.find() ? m.group(1) : "";
  }

  /** Version number carried by a tag: "v18" -> 18, "18.0" -> 18, "release-19" -> 19. -1 when there is no number. */
  public static int versionFromTag(String tag) {
    if (tag == null) return -1;
    Matcher m = FIRST_NUMBER.matcher(tag);
    if (!m.find()) return -1;
    try {
      return Integer.parseInt(m.group(1));
    } catch (NumberFormatException e) {
      return -1;
    }
  }

  /** Direct download link of the first APK asset in the answer. Empty string when there is none. */
  public static String apkUrl(String json) {
    if (json == null) return "";
    Matcher m = APK_URL.matcher(json);
    return m.find() ? m.group(1) : "";
  }

  /** File name of the first APK asset, e.g. "noorazkar-release-v18.apk". */
  public static String apkName(String json) {
    if (json == null) return "";
    Matcher m = APK_NAME.matcher(json);
    return m.find() ? m.group(1) : "";
  }

  /** A release only counts as an update when it is strictly newer than what is installed. */
  public static boolean isNewer(int remote, int local) {
    return remote > 0 && remote > local;
  }

  /** Name the APK is stored under while it waits for the installer. */
  public static String downloadName(int version) {
    return "noorazkar-release-v" + version + ".apk";
  }

  /** A real APK starts like a zip ("PK\3\4"). This rejects an HTML error page saved as .apk. */
  public static boolean looksLikeApk(byte[] head, int len) {
    if (head == null || len < 4) return false;
    return head[0] == 'P' && head[1] == 'K' && head[2] == 3 && head[3] == 4;
  }
}

package com.abdullah.unlockpic;

import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parsing of the GitHub "latest release" answer. Pure Java (no Android types) so the desktop
 * tests can run it: the only thing it reads is the public JSON of one release.
 */
public final class ReleaseInfo {
  private ReleaseInfo() {}

  public static final long MAX_APK_BYTES = 100L * 1024L * 1024L;

  /** Only HTTPS GitHub release assets from the expected release-download path are install candidates. */
  public static boolean isAllowedApkUrl(String value) {
    if (value == null || value.trim().isEmpty()) return false;
    try {
      URI uri = new URI(value);
      String host = uri.getHost();
      String path = uri.getPath();
      return "https".equalsIgnoreCase(uri.getScheme())
          && "github.com".equalsIgnoreCase(host)
          && (uri.getPort() == -1 || uri.getPort() == 443)
          && uri.getUserInfo() == null
          && path != null
          && path.contains("/releases/download/")
          && path.toLowerCase(java.util.Locale.ROOT).endsWith(".apk")
          && uri.getFragment() == null;
    } catch (Exception e) {
      return false;
    }
  }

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


  static final Pattern TAG_PATH = Pattern.compile("/releases/tag/([^/?#\"]+)");

  /**
   * Tag from the redirect of the plain /releases/latest page, e.g.
   * "https://github.com/o/r/releases/tag/v33" -> "v33". Empty when there is none.
   */
  public static String tagFromLocation(String location) {
    if (location == null) return "";
    Matcher m = TAG_PATH.matcher(location);
    return m.find() ? m.group(1) : "";
  }

  static final Pattern ASSET_HREF =
      Pattern.compile("href=\"(/[^\"]*/releases/download/[^\"]*\\.apk)\"", Pattern.CASE_INSENSITIVE);

  /**
   * Absolute APK link taken from the plain release file-list page (the one GitHub shows under a
   * release), e.g. href="/o/r/releases/download/v33/App.apk" -> https://github.com/o/r/...
   * Empty when the page lists no APK.
   */
  public static String apkUrlFromAssetsPage(String html) {
    if (html == null) return "";
    Matcher m = ASSET_HREF.matcher(html);
    if (!m.find()) return "";
    String path = m.group(1);
    if (!path.startsWith("/")) return "";
    return "https://github.com" + path;
  }

  /** HTTPS hosts permitted only after GitHub redirects a release asset to its CDN. */
  public static boolean isAllowedRedirectUrl(String value) {
    if (value == null || value.trim().isEmpty()) return false;
    try {
      URI uri = new URI(value);
      String host = uri.getHost();
      return "https".equalsIgnoreCase(uri.getScheme())
          && host != null
          && ("github.com".equalsIgnoreCase(host)
              || host.toLowerCase(java.util.Locale.ROOT).endsWith(".githubusercontent.com"))
          && (uri.getPort() == -1 || uri.getPort() == 443)
          && uri.getUserInfo() == null
          && uri.getFragment() == null;
    } catch (Exception e) {
      return false;
    }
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

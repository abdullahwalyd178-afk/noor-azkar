package com.abdullah.unlockpic;

public final class ReleaseInfoSecurityTest {
  private static void check(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
  }

  public static void main(String[] args) {
    String valid = "https://github.com/abdullahwalyd178-afk/noor-azkar/releases/download/v21/noorazkar.apk";
    check(ReleaseInfo.isAllowedApkUrl(valid), "valid GitHub release URL");
    check(ReleaseInfo.isAllowedApkUrl(valid.replace(".apk", ".APK")), "case-insensitive APK extension");
    check(!ReleaseInfo.isAllowedApkUrl("http://github.com/owner/repo/releases/download/v1/app.apk"), "reject HTTP");
    check(!ReleaseInfo.isAllowedApkUrl("https://github.com.evil.test/owner/repo/releases/download/v1/app.apk"), "reject lookalike host");
    check(!ReleaseInfo.isAllowedApkUrl("https://evil.test/github.com/owner/repo/releases/download/v1/app.apk"), "reject foreign host");
    check(!ReleaseInfo.isAllowedApkUrl("https://github.com@evil.test/owner/repo/releases/download/v1/app.apk"), "reject user-info host confusion");
    check(!ReleaseInfo.isAllowedApkUrl("https://github.com/owner/repo/archive/v1/app.apk"), "reject non-release path");
    check(!ReleaseInfo.isAllowedApkUrl("https://github.com/owner/repo/releases/download/v1/app.zip"), "reject non-APK asset");
    check(!ReleaseInfo.isAllowedApkUrl("https://github.com:444/owner/repo/releases/download/v1/app.apk"), "reject nonstandard port");
    check(!ReleaseInfo.isAllowedApkUrl(valid + "#fragment"), "reject fragments");
    check(!ReleaseInfo.isAllowedApkUrl(null), "reject null");
    check(ReleaseInfo.isAllowedRedirectUrl("https://release-assets.githubusercontent.com/assets/file"), "allow GitHub release CDN");
    check(ReleaseInfo.isAllowedRedirectUrl("https://objects.githubusercontent.com/github-production-release-asset/file"), "allow GitHub objects CDN");
    check(!ReleaseInfo.isAllowedRedirectUrl("http://release-assets.githubusercontent.com/file"), "redirect must remain HTTPS");
    check(!ReleaseInfo.isAllowedRedirectUrl("https://release-assets.githubusercontent.com.evil.test/file"), "reject lookalike CDN host");
    check(!ReleaseInfo.isAllowedRedirectUrl("https://evil.test/file"), "reject arbitrary redirect host");
    check(ReleaseInfo.MAX_APK_BYTES == 104857600L, "100 MiB download cap");
    // The API-free fallback reads the same facts from GitHub's plain pages.
    check("v33".equals(ReleaseInfo.tagFromLocation("https://github.com/abdullahwalyd178-afk/noor-azkar/releases/tag/v33")), "tag from latest redirect");
    check(ReleaseInfo.tagFromLocation("https://github.com/o/r/releases/latest").isEmpty(), "no tag in a latest URL");
    check(ReleaseInfo.tagFromLocation(null).isEmpty(), "null location");
    String page = "<a href=\"/abdullahwalyd178-afk/noor-azkar/releases/download/v33/NoorAzkar-release-v33.apk\" rel=\"nofollow\">";
    String fromPage = ReleaseInfo.apkUrlFromAssetsPage(page);
    check("https://github.com/abdullahwalyd178-afk/noor-azkar/releases/download/v33/NoorAzkar-release-v33.apk".equals(fromPage), "apk url from the plain assets page");
    check(ReleaseInfo.isAllowedApkUrl(fromPage), "the fallback link passes the same URL check");
    check(ReleaseInfo.apkUrlFromAssetsPage("<a href=\"/o/r/releases/download/v1/app.zip\">").isEmpty(), "ignore non-APK assets");
    check(ReleaseInfo.apkUrlFromAssetsPage("https://evil.test/o/r/releases/download/v1/app.apk").isEmpty(), "ignore a bare foreign URL");
    System.out.println("RELEASE URL SECURITY OK");
  }
}

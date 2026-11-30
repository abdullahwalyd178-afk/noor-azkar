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
    System.out.println("RELEASE URL SECURITY OK");
  }
}

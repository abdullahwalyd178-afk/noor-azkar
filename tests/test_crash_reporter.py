#!/usr/bin/env python3
"""The crash reporter must be installed before any screen, must never crash itself, and must
never hand a file:// URI to another app (FileUriExposedException on Android 7+)."""
import os
import unittest
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic")


def read(name):
    with open(os.path.join(SRC, name), encoding="utf-8") as stream:
        return stream.read()


class CrashReporterTests(unittest.TestCase):
    def test_the_application_class_installs_the_handler_first(self):
        manifest = ET.parse(os.path.join(ROOT, "app", "AndroidManifest.xml")).getroot()
        self.assertEqual(manifest.find("application").get("{http://schemas.android.com/apk/res/android}name"), ".App")
        app = read("App.java")
        self.assertIn("CrashLog.install(this)", app)
        self.assertLess(app.index("super.onCreate()"), app.index("CrashLog.install(this)"))

    def test_the_report_carries_device_version_and_the_last_screens(self):
        code = read("CrashLog.java")
        for needle in ("versionCode:", "versionName:", "device:", "android:", "last screen:",
                       "--- stack trace ---", "FILE = \"crash-last.txt\""):
            self.assertIn(needle, code)
        self.assertIn("getFilesDir()", code)
        self.assertIn("Thread.setDefaultUncaughtExceptionHandler", code)
        self.assertIn("previous.uncaughtException", code, "the platform handler still runs")

    def test_the_reporter_cannot_hide_the_original_crash(self):
        code = read("CrashLog.java")
        self.assertIn("try {\n          write(app, thread, error);\n        } catch (Throwable ignored)", code)
        self.assertIn("if (previous != null)", code)

    def test_the_share_never_uses_a_file_uri(self):
        code = read("CrashLog.java")
        self.assertIn("Intent.ACTION_SEND", code)
        self.assertIn("EXTRA_TEXT", code)
        self.assertNotIn("Uri.fromFile", code)
        self.assertIn("Intent.FLAG_GRANT_READ_URI_PERMISSION", code)
        self.assertIn("Intent.EXTRA_STREAM", code)

    def test_the_home_screen_offers_the_report_on_next_launch(self):
        main = read("MainActivity.java")
        self.assertIn("CrashLog.has(this)", main)
        self.assertIn("CrashLog.share(this)", main)
        self.assertIn("CrashLog.clear(this)", main)

    def test_the_trail_is_recorded_on_the_screens_that_changed(self):
        for name, needle in (("MushafActivity.java", "المصحف: صفحة "),
                             ("QuranReaderActivity.java", "القارئ النصي: صفحة "),
                             ("WordSheet.java", "ورقة الكلمة")):
            self.assertIn(needle, read(name), name)
        self.assertIn("TRAIL_MAX", read("CrashLog.java"))

    def test_the_highlight_loop_stops_when_the_screen_goes_away(self):
        activity = read("MushafActivity.java")
        self.assertIn("protected void onStop()", activity)
        self.assertLess(activity.index("protected void onStop()"), activity.index("protected void onDestroy()"))
        self.assertIn("isFinishing()", activity)

    def test_the_timings_file_is_read_off_the_ui_thread(self):
        activity = read("MushafActivity.java")
        start = activity.index("new Thread(new Runnable()")
        self.assertIn("AyahTimings.forAyah", activity[start:activity.index("runOnUiThread", start)])

    def test_a_bad_tajweed_span_falls_back_to_plain_text(self):
        reader = read("QuranReaderActivity.java")
        self.assertIn("pageText = colouredPage(from, to);", reader)
        self.assertIn("pageText = index.render(from, to);", reader)
        self.assertIn("tajweed = false;", reader)

    def test_the_word_sheet_never_takes_the_app_down(self):
        sheet = read("WordSheet.java")
        self.assertIn("showSheet(a, g, pageFace, page, qi, nav);", sheet)
        self.assertIn("تعذّر فتح ورقة الكلمة", sheet)


class BigAssetSharingTests(unittest.TestCase):
    """The 7.8 MB sharh and the other large JSON files are read once and shared, not per screen."""

    def test_every_reader_of_the_big_assets_goes_through_the_shared_cache(self):
        names = ("hadith_sharh.json", "hadith_v2.json", "riyad_v1.json",
                 "mutashabih_v1.json", "ayah_fawaid_v1.json", "word_meanings_v1.json")
        src = os.path.join(SRC, "*.java")
        import glob
        for path in glob.glob(src):
            body = open(path, encoding="utf-8").read()
            for name in names:
                for ctx in ("this", "a", "host", "c"):
                    self.assertNotIn('Store.asset(%s, "%s")' % (ctx, name), body, path)

    def test_the_cache_is_shared_and_never_keeps_an_empty_read(self):
        code = read("Assets.java")
        self.assertIn("private static final HashMap<String, String> CACHE", code)
        self.assertIn('!"[]".equals(read)', code)
        self.assertIn("synchronized (CACHE)", code)


if __name__ == "__main__":
    unittest.main(verbosity=2)

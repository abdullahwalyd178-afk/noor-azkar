"""Static checks for the private PDF reader (no device needed).

The reader must stay private: a PDF the owner picks is kept as a content URI with a persisted read
grant and drawn with the platform PdfRenderer, never sent anywhere. A PDF that ships inside the
private build (the tajweed book) is read straight from assets and copied only into the app's own
cache directory. The owner asked for the book to ship, so data/tajweed/kk.pdf is the one tracked
PDF; nothing else may be committed.
"""
import glob
import os
import re
import subprocess
import unittest
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic")
MANIFEST = os.path.join(ROOT, "app", "AndroidManifest.xml")
ASSETS = os.path.join(ROOT, "app", "assets")
ANDROID = "{http://schemas.android.com/apk/res/android}"


def read(name):
    with open(os.path.join(SRC, name), encoding="utf-8") as f:
        return f.read()


class PdfReader(unittest.TestCase):
    def setUp(self):
        self.pdf = read("PdfActivity.java")
        self.paging = read("PdfPaging.java")

    def test_uses_platform_renderer(self):
        self.assertIn("PdfRenderer", self.pdf)
        self.assertIn("RENDER_MODE_FOR_DISPLAY", self.pdf)

    def test_file_is_picked_not_bundled(self):
        self.assertIn("ACTION_OPEN_DOCUMENT", self.pdf)
        self.assertIn("takePersistableUriPermission", self.pdf)
        self.assertIn('openFileDescriptor', self.pdf)

    def test_nothing_is_sent(self):
        for bad in ("http://", "https://", "URLConnection", "HttpClient", "getExternalFilesDir", "getExternalCacheDir"):
            self.assertNotIn(bad, self.pdf, "the PDF reader must not send or publish the file: " + bad)

    def test_bundled_pdf_is_read_from_assets_into_private_cache(self):
        # The only copy the reader may make is the bundled mushaf: assets -> the app's own cache.
        if "FileOutputStream" in self.pdf:
            self.assertIn("new File(getCacheDir(),", self.pdf)
            self.assertIn("getAssets().open(", self.pdf)
        tracked = subprocess.run(["git", "ls-files", "*.pdf"], cwd=ROOT,
                                 capture_output=True, text=True).stdout.split()
        self.assertEqual(sorted(tracked), ["data/tajweed/kk.pdf"],
                         "the tajweed book is the only PDF the repository ships; no other may be committed")

    def test_rendering_runs_off_the_ui_thread(self):
        # PdfRenderer is not thread safe, and copying the 12 MB book out of the APK froze the screen
        # when it ran in onCreate. Everything touching the renderer goes through one worker thread.
        self.assertIn("newSingleThreadExecutor", self.pdf)
        self.assertIn("runOnUiThread", self.pdf)
        bundled = self.pdf.split("private void openBundled", 1)[1].split("private void adoptBundled", 1)[0]
        for part in ("getAssets().open(", "new PdfRenderer(p)", "runOnUiThread", "post(() ->"):
            self.assertIn(part, bundled, part)
        self.assertNotIn("onCreate", bundled)
        render = self.pdf.split("private void render()", 1)[1].split("private void go(", 1)[0]
        self.assertIn("post(() ->", render)
        self.assertIn("runOnUiThread", render)

    def test_the_book_screen_asks_for_the_asset_the_build_stages(self):
        # Tajweed/TajweedHome open PdfActivity with the asset name "tj/kk.pdf"; build.sh stages
        # data/tajweed/kk.pdf to app/assets/tj/kk.pdf, which aapt2 packs as assets/tj/kk.pdf.
        # A rename on either side used to be silent, so tie them together here.
        for name in ("Tajweed.java", "TajweedHome.java"):
            self.assertIn('"tj/kk.pdf"', read(name), name)
        build = open(os.path.join(ROOT, "build.sh"), encoding="utf-8").read()
        self.assertIn('cp -f "$TJ/kk.pdf" "$ROOT/app/assets/tj/kk.pdf"', build)
        self.assertTrue(os.path.isfile(os.path.join(ROOT, "data", "tajweed", "kk.pdf")))

    def test_page_memory_and_controls(self):
        for part in ("pdf_page|", "انتقل لصفحة", "تكبير", "تصغير", "PdfPaging.progressLabel"):
            self.assertIn(part, self.pdf, part)

    def test_paging_rules_are_pure_java(self):
        self.assertNotIn("android.", self.paging, "PdfPaging must stay free of Android so it can be unit-tested")
        for fn in ("clampPage", "nextPage", "prevPage", "parsePage", "clampZoom", "renderScale", "maxScroll"):
            self.assertIn(fn, self.paging, fn)


class Wiring(unittest.TestCase):
    def test_activities_declared_private(self):
        root = ET.parse(MANIFEST).getroot()
        found = {e.get(ANDROID + "name"): e.get(ANDROID + "exported") for e in root.iter("activity")}
        self.assertEqual(found.get(".PdfActivity"), "false")
        self.assertEqual(found.get(".RiyadReadActivity"), "false")

    def test_main_screen_opens_the_reader(self):
        main = read("MainActivity.java")
        self.assertIn("PdfActivity.class", main)
        self.assertIn("قارئ PDF", main)

    def test_riyad_reader_screen_is_wired(self):
        idx = read("RiyadActivity.java")
        self.assertIn("RiyadReadActivity.class", idx)
        self.assertIn("متابعة القراءة", idx)
        one = read("RiyadReadActivity.java")
        for part in ("ry_last", "ry_fs", "ry_fav", "onFling"):
            self.assertIn(part, one, part)

    def test_version_is_at_least_the_pdf_release(self):
        # The PDF reader shipped in versionCode 20; later releases only move it forward.
        with open(os.path.join(ROOT, "app", "build.gradle"), encoding="utf-8") as f:
            gradle = f.read()
        m = re.search(r"versionCode\s+(\d+)", gradle)
        self.assertIsNotNone(m, "build.gradle has no versionCode")
        self.assertGreaterEqual(int(m.group(1)), 20)
        self.assertRegex(gradle, r"versionName '\d+\.\d+'")

    def test_ci_runs_the_pdf_tests(self):
        with open(os.path.join(ROOT, ".github", "workflows", "ci.yml"), encoding="utf-8") as f:
            ci = f.read()
        self.assertIn("tests/test_pdf.py", ci)
        self.assertIn("tests/test_pdf.sh", ci)


if __name__ == "__main__":
    unittest.main(verbosity=2)

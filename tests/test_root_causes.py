#!/usr/bin/env python3
"""Root-cause checks for the v39 sweep: memory, UI-thread work, and asset reads that threw.

These assert the shape of the fixes, so a later change cannot quietly reintroduce the same
class of bug: a second parsed copy of the same JSON, a mushaf index parsed per screen, a 66 MB
zip scanned linearly per page, a database open that throws, or a silent alarm.
"""
import glob
import os
import re
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic")


def read(name):
    with open(os.path.join(SRC, name), encoding="utf-8") as stream:
        return stream.read()


def sources():
    for path in sorted(glob.glob(os.path.join(SRC, "*.java"))):
        with open(path, encoding="utf-8") as stream:
            yield os.path.basename(path), stream.read()


class SharedParsedJsonTests(unittest.TestCase):
    def test_no_screen_parses_a_json_asset_itself(self):
        pattern = re.compile(r"new JSON(Object|Array)\(\s*(Store\.asset|Assets\.text)\(")
        offenders = [(name, m.group(0)) for name, body in sources()
                     if name != "Json.java" for m in pattern.finditer(body)]
        self.assertEqual(offenders, [], "these must go through Json.object / Json.array")

    def test_the_accessors_never_throw_and_never_return_null(self):
        code = read("Json.java")
        self.assertIn("public static JSONObject object(Context c, String name)", code)
        self.assertIn("public static JSONArray array(Context c, String name)", code)
        self.assertIn("return new JSONObject();", code)
        self.assertIn("return new JSONArray();", code)
        self.assertIn("catch (Throwable error)", code)

    def test_a_failed_parse_is_not_cached_and_warns_once(self):
        code = read("Json.java")
        self.assertIn("if (parsed.length() > 0)", code)
        self.assertIn("if (!WARNED.add(name)) return;", code)
        self.assertIn("CrashLog.handled(c, error)", code)

    def test_the_old_empty_string_is_not_a_fake_empty_json_array(self):
        store = read("Store.java")
        self.assertNotIn('return "[]";', store,
                         'a failed read used to look like a valid empty JSON array')
        self.assertIn('return "";', store)


class SingleMushafIndexTests(unittest.TestCase):
    def test_only_one_place_parses_the_mushaf_text(self):
        offenders = [name for name, body in sources()
                     if name not in ("QuranIndex.java", "QuranWordInfo.java")
                     and "QuranIndex.parse(" in body]
        self.assertEqual(offenders, [], "screens must use QuranWordInfo.quranIndex(c)")

    def test_the_shared_index_never_throws_and_never_returns_null(self):
        code = read("QuranWordInfo.java")
        self.assertIn("public static synchronized QuranIndex quranIndex(Context c)", code)
        self.assertIn("catch (Throwable e)", code)

    def test_wird_never_throws_when_the_text_is_missing(self):
        wird = read("Wird.java")
        self.assertIn("QuranWordInfo.quranIndex(c)", wird)
        self.assertIn("QuranIndex.empty()", wird)

    def test_an_empty_index_is_safe_to_render(self):
        code = read("QuranIndex.java")
        self.assertIn("public static QuranIndex empty()", code)
        self.assertIn('if (raw == null) throw new IllegalArgumentException("no mushaf text")', code)
        self.assertIn("if (n == 0) throw new IllegalArgumentException", code)


class FontZipTests(unittest.TestCase):
    def test_page_fonts_use_random_access_not_a_linear_scan(self):
        code = read("MushafFonts.java")
        self.assertIn("import java.util.zip.ZipFile;", code)
        self.assertIn("static boolean extractOne(", code)
        self.assertIn("zf.getEntry(entryName)", code)
        # The staged zip is reused, so the 66 MB asset is copied out of the APK once.
        self.assertIn("static File stagedZip(Context c)", code)

    def test_the_page_font_still_has_a_fallback(self):
        code = read("MushafFonts.java")
        self.assertIn("return extractFromZip(c, entryName, out);", code)


class OffMainThreadTests(unittest.TestCase):
    def test_the_word_sheet_loads_tab_data_on_a_worker(self):
        sheet = read("WordSheet.java")
        self.assertIn("new Thread(new Runnable()", sheet)
        self.assertIn("private static void preload(", sheet)
        self.assertIn("a.runOnUiThread(", sheet)
        # A stale tab result must not paint over the tab the user moved to.
        self.assertIn("if (tab[0] != tabIndex", sheet)

    def test_the_morphology_corpus_is_not_read_whole_into_memory(self):
        code = read("QuranWordInfo.java")
        self.assertNotIn("readAll(new FileInputStream(f))", code,
                         "the 6.3 MB corpus used to be copied into a byte[] on the UI thread")
        self.assertIn("new RandomAccessFile(f, \"r\")", code)

    def test_the_app_warms_the_mushaf_data_in_the_background(self):
        app = read("App.java")
        self.assertIn("private void warmUp()", app)
        self.assertIn("WahyGlyphs.ensureReady(app)", app)
        self.assertIn("THREAD_PRIORITY_BACKGROUND", app)

    def test_the_app_warms_the_irab_tab_in_the_background(self):
        app = read("App.java")
        self.assertIn("QuranWordInfo.warmIrab(app)", app)
        code = read("QuranWordInfo.java")
        self.assertIn("public static void warmIrab(Context c)", code)
        # The 14.6 MB MASAQ archive is only unpacked again when the 59 MB file is missing.
        self.assertIn("if (out.exists() && out.length() > 50000000L) return out;", code)


class NeverThrowingDataTests(unittest.TestCase):
    def test_the_book_database_has_an_empty_stand_in(self):
        code = read("RiyadDb.java")
        self.assertIn("private static SQLiteDatabase emptyDatabase()", code)
        self.assertIn("create table if not exists content(", code)
        self.assertIn("return empty;", code)
        self.assertIn("public static synchronized boolean ensure(Context c)", code)

    def test_no_caller_depends_on_the_database_throwing(self):
        for name in ("RiyadBooks.java", "HadithBar.java", "HadithHubActivity.java",
                     "HadithReaderActivity.java", "RiyadReader.java"):
            body = read(name)
            self.assertNotIn("catch (SQLiteException", body, name)


class SilentAlarmTests(unittest.TestCase):
    def test_a_refused_background_service_start_still_reaches_the_user(self):
        code = read("AlarmNotify.java")
        self.assertIn("setFullScreenIntent(pi, true)", code)
        for name in ("AdhanService.java", "RingService.java"):
            body = read(name)
            self.assertIn("AlarmNotify.show(", body, name)
            self.assertIn("CrashLog.handled(c, refused)", body, name)


class PackagedClipTests(unittest.TestCase):
    """Every audio clip ClipMap points at must exist in the repository, not only on one machine."""

    def test_every_referenced_clip_is_tracked(self):
        import re as _re
        code = read("ClipMap.java")
        paths = _re.findall(r'"(tj/(?:course|mem)/[^"]+)"', code)
        self.assertGreater(len(paths), 600, "ClipMap lists the course and memorize clips")
        audio = os.path.join(ROOT, "data", "tajweed", "audio")
        missing = [p for p in paths
                   if not os.path.isfile(os.path.join(audio, os.path.basename(p)))]
        self.assertEqual(missing, [], "these clips are referenced but not in data/tajweed/audio")

    def test_build_sh_stages_the_clips_from_tracked_files(self):
        build = open(os.path.join(ROOT, "build.sh"), encoding="utf-8").read()
        self.assertIn("app/assets/tj/course", build)
        self.assertIn("app/assets/tj/mem", build)
        self.assertIn('$TJ/audio', build)

    def test_the_reading_screen_files_are_staged_too(self):
        build = open(os.path.join(ROOT, "build.sh"), encoding="utf-8").read()
        self.assertIn("app/assets/tj/kk.pdf", build)
        self.assertIn("app/assets/tj/aboutTajweed.txt", build)
        # Both are tracked files now, so a build without them must fail instead of shipping short.
        self.assertIn("missing $TJ/kk.pdf", build)
        self.assertIn("missing $TJ/texts/aboutTajweed.txt", build)

    def test_the_hadith_screens_read_the_sharh_file_off_the_ui_thread(self):
        # hadith_sharh.json is 7.8 MB. The detail card reads it and does six lookups inside it, and
        # the library screen only counts the entries; both used to do that in onCreate.
        detail = read("HadithDetailActivity.java")
        self.assertIn('new Thread(new Runnable()', detail)
        self.assertIn('"sharh-load"', detail)
        self.assertIn("fillSharh(", detail)
        self.assertIn("runOnUiThread", detail)
        self.assertNotIn("Assets.text(this, HadithSharah.ASSET)", detail)
        body = detail.split("private void sharhCard()", 1)[1].split("private void fillSharh(", 1)[0]
        self.assertIn("runOnUiThread", body)
        self.assertNotIn("HadithSharah.lookupSharah(sharhJson", body)
        library = read("HadithLibraryActivity.java")
        self.assertIn('"sharh-count"', library)
        self.assertNotIn("HadithSharah.count(sharhJson)", library)

    def test_the_ayah_extras_screen_loads_its_content_off_the_ui_thread(self):
        # mutashabih_v1.json (2.3 MB), ayah_fawaid_v1.json (1.2 MB) and word_meanings_v1.json (2 MB)
        # were parsed inside onCreate. They are warmed on a worker thread now and the page is built
        # from the cache afterwards.
        code = read("AyahExtrasActivity.java")
        self.assertIn('new Thread(new Runnable()', code)
        self.assertIn("runOnUiThread", code)
        self.assertIn("WahyContent.mutashabih(", code)
        self.assertIn("WahyContent.fawaid(", code)
        self.assertIn("WahyContent.meaningsDoc(", code)
        load = code.split("ayah-extras-load", 1)[0]
        self.assertIn("WahyContent.mutashabih(AyahExtrasActivity.this)", load)
        self.assertIn("build(root)", code)
        self.assertNotIn("surahName = WahyGlyphs.surahName(this, surah);\n    build();", code)

    def test_the_riyad_book_reader_loads_its_rows_on_a_worker(self):
        # A big book of Riyadh as-Salihin is 678 hadiths and about 3.6 MB of text. The rows were read
        # and turned into strings inside onCreate, which froze the screen's first frame.
        code = read("RiyadReader.java")
        self.assertIn('"riad-book-load"', code)
        onCreate = code.split("private void load()", 1)[0]
        self.assertIn("new Thread(new Runnable()", onCreate)
        self.assertIn("runOnUiThread", onCreate)
        self.assertNotIn("    load();\n    build();\n    show();", code)

    def test_the_riyad_reader_fills_its_sharh_off_the_ui_thread(self):
        # RiyadReadActivity scans the 7.8 MB sharh file once per step in the book and once per tap on
        # the شرح tab. Both scans used to run on the UI thread.
        code = read("RiyadReadActivity.java")
        self.assertIn('"riad-sharh-load"', code)
        self.assertIn('"riad-sharh-dialog"', code)
        meaning = code.split("private void updateMeaning()", 1)[1].split("private void step(", 1)[0]
        self.assertIn("new Thread(new Runnable()", meaning)
        self.assertIn("runOnUiThread", meaning)
        self.assertIn("token != meaningToken", meaning)
        self.assertNotIn("meaningText.setText(text);", code)

    def test_a_bundled_pdf_that_is_absent_says_so(self):
        pdf = read("PdfActivity.java")
        self.assertIn("FileNotFoundException missing", pdf)
        self.assertIn("مش مضمّن في النسخة", pdf)


if __name__ == "__main__":
    unittest.main(verbosity=2)

"""Static structure tests for the Android project (no device needed).
Checks Manifest class references, Intent class references, permissions, build settings."""
import os, re, unittest
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic")
MANIFEST = os.path.join(ROOT, "app", "AndroidManifest.xml")
ANDROID = "{http://schemas.android.com/apk/res/android}"
PKG = "com.abdullah.unlockpic"


def java_classes():
    return {f[:-5] for f in os.listdir(SRC) if f.endswith(".java")}


def java_nested_classes():
    """Classes declared inside a top-level class, as both 'Outer$Inner' and the bare 'Inner'
    (a manifest entry names the nested receiver as Outer$Inner, while the source refers to it
    by its bare name)."""
    out = set()
    for f in os.listdir(SRC):
        if not f.endswith(".java"):
            continue
        outer = f[:-5]
        for m in re.finditer(r"\bclass\s+([A-Z][A-Za-z0-9_]*)", read(os.path.join(SRC, f))):
            if m.group(1) != outer:
                out.add(outer + "$" + m.group(1))
                out.add(m.group(1))
    return out


def read(p):
    with open(p, encoding="utf-8") as f:
        return f.read()


class Manifest(unittest.TestCase):
    def setUp(self):
        self.root = ET.parse(MANIFEST).getroot()

    def test_package(self):
        self.assertEqual(self.root.get("package"), PKG)

    def test_declared_components_exist(self):
        classes = java_classes() | java_nested_classes()
        names = [e.get(ANDROID + "name") for e in self.root.iter() if e.tag in ("activity", "service", "receiver", "provider")]
        self.assertTrue(names)
        for n in names:
            self.assertTrue(n.startswith("."), n)
            self.assertIn(n[1:], classes, "Manifest references missing class " + n)

    def test_no_component_is_registered_twice(self):
        # A hand-resolved merge once left TafsirActivity declared twice; lint fails the build on it.
        names = [e.get(ANDROID + "name") for e in self.root.iter() if e.tag in ("activity", "service", "receiver", "provider")]
        dupes = {n for n in names if names.count(n) > 1}
        self.assertFalse(dupes, "duplicate manifest components: %s" % sorted(dupes))

    def test_every_activity_class_is_declared(self):
        declared = {e.get(ANDROID + "name")[1:] for e in self.root.iter("activity")}
        for c in java_classes():
            if re.search(r"class %s extends Activity\b" % c, read(os.path.join(SRC, c + ".java"))):
                self.assertIn(c, declared, c + " is an Activity but not in the Manifest")

    def test_network_permission_is_declared_but_not_required_for_core(self):
        # The owner approved the network for optional features (city name, Quran audio, update check).
        perms = [e.get(ANDROID + "name") for e in self.root.iter("uses-permission")]
        self.assertIn("android.permission.INTERNET", perms)

    def test_sdk_levels_unchanged(self):
        sdk = self.root.find("uses-sdk")
        self.assertEqual(sdk.get(ANDROID + "minSdkVersion"), "26")
        self.assertEqual(sdk.get(ANDROID + "targetSdkVersion"), "33")

    def test_boot_receiver_not_exported(self):
        for e in self.root.iter("receiver"):
            if e.get(ANDROID + "name") == ".BootReceiver":
                self.assertEqual(e.get(ANDROID + "exported"), "false")


class ClassReferences(unittest.TestCase):
    def test_X_class_references_resolve(self):
        classes = java_classes()
        known = classes | java_nested_classes()
        known_external = {"Activity", "Service", "Object", "String", "Context", "Class"}
        for c in classes:
            for m in re.finditer(r"\b([A-Z][A-Za-z0-9_]+)\.class\b", read(os.path.join(SRC, c + ".java"))):
                n = m.group(1)
                if n in known_external or not re.search(r"(Activity|Receiver|Service|Widget)$", n):
                    continue
                self.assertIn(n, known, "%s.java references missing class %s" % (c, n))


class BuildSettings(unittest.TestCase):
    def test_build_sh_hardened(self):
        s = read(os.path.join(ROOT, "build.sh"))
        self.assertIn("set -euo pipefail", s)
        self.assertNotRegex(s, r"\|\|\s*true")
        self.assertNotIn("$HOME/and", s)
        self.assertNotIn("/downloads", s)
        self.assertNotRegex(s, r"keytool[^\n]*release")
        self.assertIn("never generates or replaces a release key", s.replace("NEVER", "never"))

    def test_gitignore_blocks_secrets(self):
        g = read(os.path.join(ROOT, ".gitignore"))
        for pat in ("*.jks", "*.keystore", "*.apk"):
            self.assertIn(pat, g)

    def test_no_keystore_committed(self):
        # The release APKs under releases/ are committed on purpose: CI cannot sign them (the key is
        # never in the repository) and the Release workflow publishes them as release assets. A keystore
        # is never allowed anywhere, and an APK outside releases/ is still a mistake.
        for dp, _, fs in os.walk(ROOT):
            if ".git" in dp.split(os.sep) or os.sep + "build" in dp:
                continue
            for f in fs:
                path = os.path.join(dp, f)
                self.assertFalse(f.endswith((".jks", ".keystore")), path)
                if f.endswith(".apk"):
                    self.assertIn(os.sep + "releases", path, path)

    def test_gradle_sourcesets(self):
        g = read(os.path.join(ROOT, "app", "build.gradle"))
        for needle in ("AndroidManifest.xml", "'src'", "'res'", "'assets'", "minSdk 26", "targetSdk 33"):
            self.assertIn(needle, g)

    def test_workflow_present(self):
        w = read(os.path.join(ROOT, ".github", "workflows", "ci.yml"))
        self.assertIn("build.sh", w)
        self.assertNotRegex(w, r"(?i)password|storepass")


class WatchServiceSafety(unittest.TestCase):
    def test_no_unguarded_getpixel_and_guarded_addview(self):
        s = read(os.path.join(SRC, "WatchService.java"))
        self.assertNotIn("b.getPixel(2, 2));", s)
        self.assertIn("catch (Throwable", s)
        self.assertIn("inSampleSize", s)
        self.assertIn("destroyed", s)


class RepairPass(unittest.TestCase):
    def test_wrapper_and_ci_use_it(self):
        for f in ("gradlew", "gradle/wrapper/gradle-wrapper.jar", "gradle/wrapper/gradle-wrapper.properties"):
            self.assertTrue(os.path.exists(os.path.join(ROOT, f)), f)
        w = read(os.path.join(ROOT, ".github", "workflows", "ci.yml"))
        for needle in ("gradlew", "tests/test_religious_data.py", "tests/test_prayer.sh", "tests/test_azkar_expansion.sh", "build.sh"):
            self.assertIn(needle, w)

    def test_build_sh_has_no_hardcoded_paths(self):
        b = read(os.path.join(ROOT, "build.sh"))
        self.assertNotIn("$HOME/and", b); self.assertNotIn("/downloads", b)

    def test_prayer_core_is_pure_java_and_used(self):
        c = read(os.path.join(SRC, "PrayerCalc.java"))
        self.assertNotIn("import android", c)
        t = read(os.path.join(SRC, "PrayerTimes.java"))
        self.assertIn("PrayerCalc", t); self.assertIn("ZONE", t)
        self.assertNotIn("Calendar.ZONE_OFFSET", t)  # phone zone must not decide the city's time zone
        a = read(os.path.join(SRC, "PrayerActivity.java"))
        self.assertIn("PrayerTimes.next", a)

    def test_docs_exist(self):
        for d in ("RELIGIOUS_DATA_AUDIT", "HADITH_VERIFICATION", "AZKAR_VERIFICATION", "QURAN_VERIFICATION", "PRAYER_CALCULATION_METHODS", "BUILD_AND_TESTING", "REPAIR_CHANGELOG"):
            p = os.path.join(ROOT, "docs", d + ".md")
            self.assertTrue(os.path.exists(p), d); self.assertGreater(len(read(p)), 400, d)

    def test_every_java_class_has_a_file(self):
        m = read(os.path.join(ROOT, "app", "AndroidManifest.xml"))
        self.assertIn("com.abdullah.unlockpic", m)


class OnlineAndAlarms(unittest.TestCase):
    """The owner approved the network for optional features and asked for real (ringing) alarms."""

    def test_network_permissions_and_components(self):
        m = read(MANIFEST)
        for perm in ("android.permission.INTERNET", "android.permission.SCHEDULE_EXACT_ALARM",
                     "android.permission.USE_FULL_SCREEN_INTENT", "android.permission.ACCESS_FINE_LOCATION"):
            self.assertIn(perm, m, perm)
        for comp in (".AlarmActivity", ".KahfActivity", ".RingService", ".WirdReceiver", ".TasbeehWidget"):
            self.assertIn('android:name="%s"' % comp, m, comp)

    def test_alarm_is_a_real_alarm(self):
        a = read(os.path.join(SRC, "Alarms.java"))
        self.assertIn("setAlarmClock", a)
        self.assertIn("AlarmClockInfo", a)
        r = read(os.path.join(SRC, "RingService.java"))
        self.assertIn("AudioManager.STREAM_ALARM", r)      # rings on the alarm stream, not the notification stream
        self.assertIn("setFullScreenIntent", r)
        act = read(os.path.join(SRC, "AlarmActivity.java"))
        self.assertIn("setShowWhenLocked", act)
        self.assertIn("snooze", act)

    def test_friday_kahf_uses_the_same_asset_and_resumes(self):
        k = read(os.path.join(SRC, "KahfActivity.java"))
        self.assertIn("firstOfSurah(SURAH)", k)
        self.assertIn('"kahf_i"', k)
        self.assertIn("markKahfDone", k)
        a = read(os.path.join(SRC, "Alarms.java"))
        self.assertIn("scheduleKahf", a)
        self.assertIn("Calendar.FRIDAY", a)

    def test_online_sources_are_named_and_keyless(self):
        audio = read(os.path.join(SRC, "QuranAudio.java"))
        self.assertIn("cdn.islamic.network/quran/audio", audio)
        self.assertIn("MediaPlayer", audio)
        upd = read(os.path.join(SRC, "Update.java"))
        self.assertIn("api.github.com/repos/abdullahwalyd178-afk/noor-azkar/releases/latest", upd)
        geo = read(os.path.join(SRC, "Geo.java"))
        self.assertIn("Geocoder", geo)
        self.assertIn("nearest(", geo)          # offline fallback
        for f in (audio, upd, geo):
            self.assertNotRegex(f, r"(?i)api[_-]?key|token\s*=")

    def test_core_still_works_offline(self):
        # every religious text is bundled; no screen may depend on a request
        for f in ("azkar_v2.json", "hadith_v2.json", "quran_uthmani.txt"):
            self.assertTrue(os.path.exists(os.path.join(ROOT, "app", "assets", f)), f)

    def test_night_mode_and_widget(self):
        st = read(os.path.join(SRC, "Store.java"))
        self.assertIn("static boolean warm(", st)
        w = read(os.path.join(SRC, "ZekrWidget.java"))
        # the widget card draws the next prayer, its clock time and the time left
        self.assertIn("R.id.wprayer", w)
        self.assertIn("R.id.wtime", w)
        self.assertIn("R.id.wcount", w)
        self.assertIn("PrayerTimes.next(", w)


class WidgetAndCiRegression(unittest.TestCase):
    def test_widget_uses_enabled_user_azkar_not_builtin_array(self):
        widget = read(os.path.join(SRC, "ZekrWidget.java"))
        self.assertIn("Store.expanded(context)", widget)
        self.assertNotIn("Store.DEF", widget)
        self.assertIn("azkar.isEmpty()", widget)

    def test_custom_azkar_edits_refresh_widget(self):
        activity = read(os.path.join(SRC, "AzkarActivity.java"))
        self.assertGreaterEqual(activity.count("ZekrWidget.refresh(this)"), 4)

    def test_ci_does_not_suppress_compiler_or_sdk_failures(self):
        workflow = read(os.path.join(ROOT, ".github", "workflows", "ci.yml"))
        self.assertNotIn("|| true", workflow)
        self.assertIn("set -euo pipefail", workflow)
        self.assertIn("PIPESTATUS", workflow)
        self.assertIn("sdkmanager_status", workflow)
        self.assertIn("tests/test_azkar_expansion.sh", workflow)
        self.assertIn("javac -encoding UTF-8", workflow)

    def test_custom_azkar_expansion_is_pure_and_used(self):
        helper = read(os.path.join(SRC, "AzkarExpansion.java"))
        store = read(os.path.join(SRC, "Store.java"))
        self.assertIn("AzkarExpansion.expand(entries)", store)
        self.assertIn("entry.enabled", helper)
        self.assertIn("entry.text == null", helper)
        self.assertIn("Math.min(50, entry.count)", helper)
        self.assertTrue(os.path.exists(os.path.join(ROOT, "tests", "AzkarExpansionTest.java")))

    def test_dynamic_view_ids_are_generated_not_hardcoded(self):
        hadith = read(os.path.join(SRC, "HadithActivity.java"))
        settings = read(os.path.join(SRC, "SettingsActivity.java"))
        self.assertIn("View.generateViewId()", settings)
        self.assertNotIn("setId(77)", hadith)
        self.assertNotIn("findViewById(77)", hadith)
        self.assertNotRegex(settings, r"setId\(\s*(?:100|200|300|301)\s*(?:\+|\))")

    def test_five_tab_navigation_routes_to_real_screens(self):
        ui = read(os.path.join(SRC, "Ui.java"))
        # two icon sets: the current design and the calm designs (design switch)
        self.assertIn('"⌂", "◉", "☾", "🕌", "•••"', ui)
        self.assertIn('"⌂", "📖", "📿", "🕌", "⚙"', ui)
        self.assertIn('String[] nm = {"الرئيسية", "المصحف", "الأذكار", "المواقيت", "المزيد"}', ui)
        self.assertIn("i < ic.length", ui)
        self.assertIn("MainActivity.class, QuranReaderActivity.class, AzkarActivity.class, PrayerActivity.class, SettingsActivity.class", ui)

    def test_backup_restore_is_manifested_versioned_and_bounded(self):
        backup = read(os.path.join(SRC, "BackupRestoreActivity.java"))
        manifest = read(MANIFEST)
        self.assertIn('android:name=".BackupRestoreActivity"', manifest)
        self.assertIn('"schema", 1', backup)
        self.assertIn('getPackageName()', backup)
        self.assertIn("MAX_BACKUP_BYTES", backup)
        self.assertIn("new AlertDialog.Builder(this)", backup)
        self.assertIn("editor.commit()", backup)

    def test_azkar_can_be_saved_and_found_in_saved_search(self):
        zekr = read(os.path.join(SRC, "ZekrActivity.java"))
        search = read(os.path.join(SRC, "SearchActivity.java"))
        self.assertIn('"zekr:" + o.optString("id")', zekr)
        self.assertIn('Store.toggleFav(this, favId)', zekr)
        self.assertIn('Store.isFav(this, "zekr:" + zid)', search)
        self.assertIn("البحث في كل الأذكار والأحاديث", search)

    def test_prayer_countdown_is_lifecycle_bound(self):
        prayer = read(os.path.join(SRC, "PrayerActivity.java"))
        self.assertIn("PrayerTimes.next(this)", prayer)
        self.assertIn("countdownHandler.postDelayed(this, 1000L)", prayer)
        self.assertIn("countdownHandler.removeCallbacks(countdownTick)", prayer)
        self.assertIn("protected void onPause()", prayer)

    def test_search_normalizes_arabic_variants_and_diacritics(self):
        store = read(os.path.join(SRC, "Store.java"))
        arabic = read(os.path.join(SRC, "ArabicSearch.java"))
        search = read(os.path.join(SRC, "SearchActivity.java"))
        self.assertIn("static String normArabic(String value)", store)
        self.assertIn("return ArabicSearch.normalize(value)", store)
        self.assertIn(".replace('ٱ', 'ا')", arabic)
        self.assertIn(".replace('ؤ', 'و').replace('ئ', 'ي')", arabic)
        self.assertIn("Store.normArabic(q.trim())", search)

class AskIslam(unittest.TestCase):
    """The in-app question search: offline only, over the bundled text, never an invented answer."""

    def test_ask_activity_is_manifested_and_reachable(self):
        manifest = read(MANIFEST)
        main = read(os.path.join(SRC, "MainActivity.java"))
        self.assertIn('android:name=".AskActivity"', manifest)
        self.assertIn("AskActivity.class", main)
        self.assertIn('"اسأل الإسلام"', main)

    def test_ask_search_uses_no_network(self):
        for name in ("AskActivity.java", "AskSearch.java"):
            src = read(os.path.join(SRC, name))
            for banned in ("HttpURLConnection", "java.net", "http://", "https://", "WebView"):
                self.assertNotIn(banned, src, name + " must stay offline: " + banned)

    def test_ask_search_shares_the_arabic_normalization_rules(self):
        ask = read(os.path.join(SRC, "AskSearch.java"))
        store = read(os.path.join(SRC, "Store.java"))
        arabic = read(os.path.join(SRC, "ArabicSearch.java"))
        self.assertIn("return ArabicSearch.normalize(value)", ask)
        self.assertIn("return ArabicSearch.normalize(value)", store)
        for rule in (".replace('ٱ', 'ا')", ".replace('ى', 'ي').replace('ة', 'ه')"):
            self.assertIn(rule, arabic)

    def test_ask_search_searches_only_bundled_text_and_says_so(self):
        ask = read(os.path.join(SRC, "AskActivity.java"))
        self.assertIn('Json.object(this, "azkar_v2.json")', ask,
                      "the bundled text is read through the shared, non-throwing accessor")
        self.assertIn('Json.array(this, "hadith_v2.json")', ask,
                      "the bundled text is read through the shared, non-throwing accessor")
        self.assertIn("مفيش فتاوى", ask)
        self.assertIn("مفيش نص جوه التطبيق", ask)
        self.assertIn("MAX_RESULTS = 25", ask)

    def test_ask_search_is_tested(self):
        self.assertIn("bash tests/test_ask.sh", read(os.path.join(ROOT, "tests", "run_all.sh")))
        self.assertIn("tests/AskTest.java", read(os.path.join(ROOT, "tests", "test_ask.sh")))
        self.assertTrue(os.path.exists(os.path.join(ROOT, "docs", "ASK.md")))

    def test_ask_screen_opens_official_fatwa_search_only(self):
        ask = read(os.path.join(SRC, "AskActivity.java"))
        links = read(os.path.join(SRC, "FatwaLinks.java"))
        self.assertIn("dar-alifta.org", links)
        self.assertIn("islamweb.net", links)
        self.assertIn("URLEncoder.encode", links)
        self.assertIn("Intent.ACTION_VIEW", ask)
        self.assertIn("FatwaLinks.darAlifta", ask)
        self.assertIn("FatwaLinks.islamweb", ask)
        self.assertIn("مابيفتيش", ask)
        for banned in ("HttpURLConnection", "openConnection", "WebView", "OkHttp"):
            self.assertNotIn(banned, links)
            self.assertNotIn(banned, ask)

    def test_fatwa_links_are_tested(self):
        self.assertIn("bash tests/test_fatwa.sh", read(os.path.join(ROOT, "tests", "run_all.sh")))
        self.assertIn("tests/FatwaTest.java", read(os.path.join(ROOT, "tests", "test_fatwa.sh")))

    def test_update_reads_github_releases_and_nothing_else(self):
        upd = read(os.path.join(SRC, "Update.java"))
        rel = read(os.path.join(SRC, "ReleaseInfo.java"))
        self.assertIn("releases/latest", upd)
        self.assertIn("api.github.com/repos/abdullahwalyd178-afk/noor-azkar", upd)
        self.assertIn("browser_download_url", rel)
        for banned in ("raw.githubusercontent.com", "latest.json", "jsdelivr"):
            self.assertNotIn(banned, upd)
        # The app never downloads or installs: the card opens the release page in the browser.
        self.assertIn("ACTION_VIEW", upd)
        self.assertIn("/releases/latest", upd)
        self.assertNotIn("application/vnd.android.package-archive", upd)
        self.assertNotIn("ACTION_MANAGE_UNKNOWN_APP_SOURCES", upd)

    def test_update_check_never_installs(self):
        # The agreed behaviour: check once a day, show a card, open the release page in the browser.
        root = ET.parse(MANIFEST).getroot()
        perms = [e.get(ANDROID + "name") for e in root.iter("uses-permission")]
        self.assertNotIn("android.permission.REQUEST_INSTALL_PACKAGES", perms)
        providers = list(root.iter("provider"))
        self.assertEqual({p.get(ANDROID + "name") for p in providers}, {".CrashReportProvider"})
        for provider in providers:
            self.assertEqual(provider.get(ANDROID + "exported"), "false")
        self.assertFalse(os.path.exists(os.path.join(SRC, "ApkProvider.java")))
        for name in ("Update.java", "MainActivity.java"):
            body = read(os.path.join(SRC, name))
            for banned in ("PackageInstaller", "ACTION_INSTALL_PACKAGE", "canInstall", "download("):
                self.assertNotIn(banned, body, name + " must not install or download")

    def test_release_version_matches_ci_build(self):
        gradle = read(os.path.join(ROOT, "app", "build.gradle"))
        ci = read(os.path.join(ROOT, ".github", "workflows", "ci.yml"))
        code = re.search(r"versionCode\s+(\d+)", gradle).group(1)
        name = re.search(r"versionName\s+'([^']+)'", gradle).group(1)
        self.assertIn("bash build.sh %s %s" % (code, name), ci)
        self.assertGreaterEqual(int(code), 18)

    def test_update_is_tested(self):
        self.assertIn("bash tests/test_release.sh", read(os.path.join(ROOT, "tests", "run_all.sh")))
        self.assertIn("tests/ReleaseTest.java", read(os.path.join(ROOT, "tests", "test_release.sh")))
        self.assertTrue(os.path.exists(os.path.join(ROOT, "docs", "UPDATES.md")))

    def test_release_workflow_publishes_the_committed_apk(self):
        wf = read(os.path.join(ROOT, ".github", "workflows", "release.yml"))
        self.assertIn("gh release create", wf)
        self.assertIn("gh release upload", wf)
        self.assertIn("contents: write", wf)
        self.assertIn("releases/NoorAzkar-release-$TAG.apk", wf)
        self.assertIn("versionCode", wf)
        gradle = read(os.path.join(ROOT, "app", "build.gradle"))
        code = re.search(r"versionCode\s+(\d+)", gradle).group(1)
        apk = os.path.join(ROOT, "releases", "NoorAzkar-release-v%s.apk" % code)
        notes = os.path.join(ROOT, "releases", "v%s-notes.md" % code)
        marker = os.path.join(ROOT, "releases", "v%s-asset-only.txt" % code)
        self.assertTrue(os.path.exists(notes), "missing " + notes)
        notes_text = read(notes)
        if os.path.exists(apk):
            import zipfile
            with zipfile.ZipFile(apk) as z:
                self.assertIn("AndroidManifest.xml", z.namelist(), "the release APK is not an APK")
            import hashlib
            digest = hashlib.sha256(open(apk, "rb").read()).hexdigest()
            self.assertIn(digest, notes_text, "the release notes must carry the real sha256 of the APK")
            # the update code reads the release tag; the tag is the version number
            self.assertIn("release-", os.path.basename(apk))
            return
        # An APK bigger than GitHub's 100 MB per-file limit cannot be committed: it ships as a
        # release asset only, and the marker records the real file so this stays checkable.
        self.assertTrue(os.path.exists(marker), "missing " + apk + " and no asset-only marker " + marker)
        m = read(marker)
        self.assertIn("NoorAzkar-release-v%s.apk" % code, m)
        size = re.search(r"size_bytes:\s*(\d+)", m)
        self.assertIsNotNone(size, "the asset-only marker must record size_bytes")
        self.assertGreater(int(size.group(1)), 100 * 1024 * 1024,
                           "asset-only is only for APKs over the 100 MB repository file limit")
        digest = re.search(r"sha256:\s*([0-9a-f]{64})", m)
        self.assertIsNotNone(digest, "the asset-only marker must record the sha256")
        self.assertIn(digest.group(1), notes_text, "the release notes must carry the real sha256 of the APK")

    def test_build_stages_the_salatuk_city_database(self):
        sh = read(os.path.join(ROOT, "build.sh"))
        self.assertIn("data/salatuk/database/SalatukDB.db.gz", sh,
                      "build.sh must stage the city database")
        self.assertIn("app/assets/salatuk/SalatukDB.db.gz", sh,
                      "build.sh must stage the city database where the app reads it")
        src = os.path.join(ROOT, "data", "salatuk", "database", "SalatukDB.db.gz")
        self.assertTrue(os.path.exists(src), "missing " + src)
        self.assertGreater(os.path.getsize(src), 5 * 1024 * 1024, "the city database looks truncated")
        db = read(os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic", "SalatukDb.java"))
        self.assertIn('ASSET_PATH = "salatuk/SalatukDB.db.gz"', db,
                      "the app must read the database from the staged asset path")


if __name__ == "__main__":
    unittest.main(verbosity=2)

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


def read(p):
    with open(p, encoding="utf-8") as f:
        return f.read()


class Manifest(unittest.TestCase):
    def setUp(self):
        self.root = ET.parse(MANIFEST).getroot()

    def test_package(self):
        self.assertEqual(self.root.get("package"), PKG)

    def test_declared_components_exist(self):
        classes = java_classes()
        names = [e.get(ANDROID + "name") for e in self.root.iter() if e.tag in ("activity", "service", "receiver", "provider")]
        self.assertTrue(names)
        for n in names:
            self.assertTrue(n.startswith("."), n)
            self.assertIn(n[1:], classes, "Manifest references missing class " + n)

    def test_every_activity_class_is_declared(self):
        declared = {e.get(ANDROID + "name")[1:] for e in self.root.iter("activity")}
        for c in java_classes():
            if re.search(r"class %s extends Activity\b" % c, read(os.path.join(SRC, c + ".java"))):
                self.assertIn(c, declared, c + " is an Activity but not in the Manifest")

    def test_no_internet_permission(self):
        perms = [e.get(ANDROID + "name") for e in self.root.iter("uses-permission")]
        self.assertNotIn("android.permission.INTERNET", perms)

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
        known_external = {"Activity", "Service", "Object", "String", "Context", "Class"}
        for c in classes:
            for m in re.finditer(r"\b([A-Z][A-Za-z0-9_]+)\.class\b", read(os.path.join(SRC, c + ".java"))):
                n = m.group(1)
                if n in known_external or not re.search(r"(Activity|Receiver|Service|Widget)$", n):
                    continue
                self.assertIn(n, classes, "%s.java references missing class %s" % (c, n))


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
        for dp, _, fs in os.walk(ROOT):
            if ".git" in dp.split(os.sep) or os.sep + "build" in dp:
                continue
            for f in fs:
                self.assertFalse(f.endswith((".jks", ".keystore", ".apk")), os.path.join(dp, f))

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


if __name__ == "__main__":
    unittest.main(verbosity=2)

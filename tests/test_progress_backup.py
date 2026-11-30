#!/usr/bin/env python3
"""Regression checks for local progress reporting and backup restoration."""
import os
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic")


def read(name):
    with open(os.path.join(SRC, name), encoding="utf-8") as stream:
        return stream.read()


class ProgressAndBackupTests(unittest.TestCase):
    def test_progress_log_includes_local_quran_hifz_and_tajweed_state(self):
        log = read("LogActivity.java")
        self.assertIn('Wird.dayFor(this, date)', log)
        self.assertIn('WirdProgress.READ', log)
        self.assertIn('key.startsWith("hifz|")', log)
        self.assertIn('key.startsWith("tajweed_done_")', log)
        self.assertIn("ليست اختبارًا آليًا", log)
        self.assertIn("corrupt historical day", log)

    def test_backup_exports_all_preference_types_and_is_bounded(self):
        backup = read("BackupRestoreActivity.java")
        self.assertIn("Store.p(this).getAll()", backup)
        self.assertIn("MAX_BACKUP_BYTES = 5 * 1024 * 1024", backup)
        for kind in ('"string"', '"boolean"', '"int"', '"long"', '"float"', '"string_set"'):
            self.assertIn(kind, backup)
        self.assertIn("backup.optInt(\"schema\", -1) != 1", backup)
        self.assertIn("!getPackageName().equals(backup.optString(\"app\"))", backup)
        self.assertIn("editor.commit()", backup)

    def test_restore_rebuilds_scheduled_work_and_service_state(self):
        backup = read("BackupRestoreActivity.java")
        self.assertIn("Alarms.scheduleAll(this)", backup)
        self.assertIn("Remind.schedule(this)", backup)
        self.assertIn("ZekrWidget.refresh(this)", backup)
        self.assertIn("WatchService.refresh()", backup)
        self.assertIn("Settings.canDrawOverlays(this)", backup)

    def test_backup_is_local_and_does_not_upload_to_network(self):
        backup = read("BackupRestoreActivity.java")
        for banned in ("HttpURLConnection", "java.net", "WebView", "https://"):
            self.assertNotIn(banned, backup)


if __name__ == "__main__":
    unittest.main(verbosity=2)

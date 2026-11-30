#!/usr/bin/env python3
"""Check shared RTL, touch-target, and theme contrast design contracts."""
import os
import re
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic")


def read(name):
    with open(os.path.join(SRC, name), encoding="utf-8") as stream:
        return stream.read()


def luminance(color):
    channels = [(color >> 16 & 255) / 255.0, (color >> 8 & 255) / 255.0, (color & 255) / 255.0]
    linear = [v / 12.92 if v <= 0.04045 else ((v + 0.055) / 1.055) ** 2.4 for v in channels]
    return 0.2126 * linear[0] + 0.7152 * linear[1] + 0.0722 * linear[2]


def contrast(a, b):
    x, y = sorted((luminance(a), luminance(b)), reverse=True)
    return (x + 0.05) / (y + 0.05)


class DesignSystemTests(unittest.TestCase):
    def test_every_theme_header_accent_meets_aa_on_header_background(self):
        store = read("Store.java")
        block = store.split("static final int[][] THEMES = {", 1)[1].split("};", 1)[0]
        palettes = re.findall(r"\{(0xFF[0-9A-Fa-f]{6}),\s*(0xFF[0-9A-Fa-f]{6}),\s*(0xFF[0-9A-Fa-f]{6})\}", block)
        self.assertEqual(len(palettes), 9)
        for index, palette in enumerate(palettes):
            background, _secondary, accent = (int(x, 16) for x in palette)
            self.assertGreaterEqual(contrast(accent, background), 4.5, "theme %d header" % index)

    def test_shared_components_enforce_contrast_and_rtl(self):
        ui = read("Ui.java")
        self.assertIn("ColorContrast.ensureContrast(fg, bg, bg)", ui)
        self.assertIn("h.setBackgroundColor(T[0])", ui)
        self.assertIn("setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG)", ui)
        self.assertIn("setLayoutDirection(View.LAYOUT_DIRECTION_RTL)", ui)
        self.assertIn("Store.dp(c, 48)", ui)
        self.assertIn("ColorContrast.readableForeground(T[0], T[1])", ui)

    def test_home_tiles_and_theme_previews_use_safe_foregrounds(self):
        home = read("MainActivity.java")
        theme = read("ThemeActivity.java")
        self.assertIn("ColorContrast.ensureContrast(tc, c1, c2)", home)
        self.assertIn("ColorContrast.readableForeground(T[0], T[1])", theme)
        self.assertIn("setContentDescription(lb)", home)

    def test_gray_secondary_text_uses_the_accessible_theme_token(self):
        ui = read("Ui.java")
        self.assertIn("if (color == Color.GRAY) color = Store.tx2(c);", ui)


if __name__ == "__main__":
    unittest.main(verbosity=2)

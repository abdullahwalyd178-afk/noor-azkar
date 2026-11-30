# Phase 7 — Unified design system and accessibility

## Shared components

The app's custom Android UI is built through shared `Ui` helpers:

- `Ui.page`: RTL page layout, title area, scroll container, and optional bottom navigation.
- `Ui.card`: consistent surface, border, radius, elevation, and spacing.
- `Ui.tv`: first-strong text direction, app font scaling, and shared text colors.
- `Ui.btn`: minimum 48dp control height, consistent typography, padding, and surface treatment.
- `MainActivity.addTile`: home shortcut tiles with explicit content descriptions.

## Changes in this phase

1. **Contrast-safe theme rendering**
   - Added pure-Java `ColorContrast` implementing WCAG relative luminance and contrast ratio.
   - Buttons replace an unsafe preferred foreground with black or white when the selected foreground would fall below 4.5:1.
   - Page headers use the primary theme color as a solid background; the accent title color is tested against it for all nine palettes.
   - Theme previews and home shortcut gradients choose a foreground that meets 4.5:1 against both gradient endpoints.
   - Shared gray secondary text now uses the app's accessible secondary-text token.
   - Generated share images choose a foreground with sufficient contrast against both gradient stops.

2. **Consistent interaction and layout**
   - Existing RTL page direction, first-strong text direction, 48dp button targets, shared card spacing, and scalable type remain centralized.
   - Home shortcut tiles now use their declared palette colors and a contrast-safe label instead of silently ignoring the supplied colors.
   - Tile labels retain explicit accessibility content descriptions.

## Tests wired into CI

- `tests/test_design_system.py` checks all nine theme header contrast ratios and verifies shared UI contracts.
- `tests/test_color_contrast.sh` compiles and runs the actual pure-Java contrast helper.
- The helper is included in the Java lint compilation.

## Remaining device-level checks

Automated contrast and structural checks passed in CI on PR #15. They do not replace TalkBack testing, large-font testing, landscape/small-screen testing, RTL visual inspection on real devices, or screenshots across all nine palettes. Those checks remain part of the final release gate.

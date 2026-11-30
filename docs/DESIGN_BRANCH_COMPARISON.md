# Design branch comparison (2026-11-30, base main b1a9789)

| Branch | Files | Tests | Build | CI | Data files | INTERNET | Scope |
|---|---|---|---|---|---|---|---|
| design/calm-islamic-ui-refresh | 2 (Main, Ui) | 1 failure in test_structure | javac fails | failure | unchanged | none | home + shared UI only |
| design/full-calm-islamic-redesign | 3 | all pass | ok | success | unchanged | none | home + shared UI |
| design/full-calm-islamic-redesign-v2 | 11 | all pass | ok | success | unchanged | none | polish across 9 screens (shared cards, buttons, bottom bar, tasbeeh, search, hadith, azkar) |
| feature/ui-redesign-popup-controls | 16 | all pass (+23 new) | ok | success | unchanged | none | popup size/position controls, category toggles, Qibla, themes, mockup-style home |

Choice: v2 as base (widest, tested UI polish) merged with the feature branch. Home screen = feature branch version (matches the mockup: next-prayer card with live countdown, wird progress). Shared Ui keeps both v2 styling and the slider helper.

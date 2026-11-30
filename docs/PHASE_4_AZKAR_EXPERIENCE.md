# Phase 4 — Azkar experience: implementation and acceptance notes

## Existing user-facing flow confirmed

The current Android app already provides these core Azkar experiences:

- Separate morning and evening entry points and a category-based reader.
- Per-item repetition counter with daily progress persistence.
- Morning/evening policy warnings and explicit treatment of morning-only, daily-general, pending, and variant-review records.
- Expandable source/grade candidates and Quran references in the reader.
- Favorites and a combined Azkar/Hadith search screen.
- Arabic normalization for search.
- Home-screen morning/evening progress and daily-wird entry points.
- A separate Quran wird planner with progress, reminders, bookmarks, and audio controls.

These existing flows were retained; this phase does not replace the navigation or rewrite religious text.

## Changes in this phase

1. **Search coverage**
   - Hadith search now indexes text, narrator, takhrij, editorial note, topics, grade/source fields, multi-part narrator/source metadata, and route-scope notes.
   - Azkar search now indexes both morning/evening wording, category label, Quran reference/check metadata, and recorded source/grade candidates.
   - Duplicate Azkar entries are hidden from ordinary search results while still remaining retrievable from Favorites if a user had saved one previously.

2. **Shared Arabic search normalization**
   - Extracted the normalization logic into the Android-independent `ArabicSearch` class.
   - `Store.normArabic` delegates to the shared implementation, so existing callers retain the same normalization behavior.
   - Added executable Java regression tests for diacritics, hamza forms, ta marbuta, tatweel, whitespace, partial matching, empty queries, and unrelated terms.

3. **Morning/evening policy isolation**
   - Extracted the audited policy into `AzkarDisplayPolicy`.
   - Tests cover shared wording, evening variants, pending/variant-review cautions, morning-only, daily-general, and non-morning/evening categories.
   - Existing policy behavior from `docs/audit/MORNING_EVENING_DISPLAY_POLICY.md` is preserved.

4. **Reader error handling**
   - Invalid or missing category intents now exit with a clear message instead of risking a null dereference.
   - The evening flag is honored only for the morning/evening category.
   - Missing, malformed, or unreadable Azkar assets now produce an explicit error screen instead of silently showing an empty 0-of-0 progress list.

## Tests wired into CI

- `tests/test_arabic_search.sh` compiles and executes the real `ArabicSearch.java` helper.
- `tests/test_azkar_display_policy.sh` compiles and executes the real `AzkarDisplayPolicy.java` helper.
- Both helpers are included in the platform-independent `javac -Xlint:all` step.
- The Android Gradle build and Android Lint remain the final compile/UI checks.

## Safety and limitations

- No Arabic religious wording, attribution, source citation, grade, narrator, or repetition count was changed.
- Searchability of a source claim does not mean the claim is authenticated.
- The reader continues to show source candidates with the existing warning that prefix matching can join different wordings/routes.
- The full Android build, device interaction, TalkBack/accessibility behavior, and real-device counter persistence still require successful CI/device validation before this phase can be marked fully accepted.

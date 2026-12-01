# Phase 6 — Quran reading and Tajweed learning

## Existing Quran foundation retained

- The bundled Uthmani Quran text is Tanzil (CC BY 3.0), pinned and verified by `tests/test_quran_wird.py`.
- `QuranIndex` indexes 114 surahs, 6,236 ayat, 604 mushaf pages and 30 juz, with page/surah/ayah references.
- `WirdActivity` already provides a daily reading plan, progress states, bookmarks, reminders, and streamed ayah recitation through `QuranAudio`.
- The recitation is streamed from the configured CDN; it is not an offline audio pack.

## Implemented in this phase

1. **Full Quran reader**
   - New `QuranReaderActivity` displays the existing Uthmani text page by page.
   - Navigate by page number or surah, move to previous/next page, and save a reading bookmark.
   - Open a precise surah/ayah reference from a Tajweed example.
   - Play the selected ayah or the first ayah on the displayed page using the existing streamed recitation service.
   - Rejects a missing/incomplete Quran asset instead of presenting partial text as a complete mushaf.

2. **Introductory Tajweed lessons**
   - Added original, concise learning notes for noon sakinah/tanween, meem sakinah, ghunnah, qalqalah, natural madd, and solar/lunar lam.
   - Every example stores an exact surah/ayah reference and a short excerpt.
   - The lesson screen opens the referenced ayah in the Quran reader.
   - Learners can mark a lesson as reviewed; this is a progress marker, not a claim of mastery.
   - Lesson metadata explicitly states the content is an educational draft requiring qualified teacher review.

3. **Example integrity**
   - `tests/test_tajweed_lessons.py` reads the bundled Tanzil asset and checks that every lesson excerpt exists in the exact referenced ayah after orthographic normalization.
   - CI runs this check after the Quran asset verification.


4. **Memorization and revision tracker**
   - Added a local per-ayah tracker for a selected surah and a range of up to 50 ayat.
   - Each ayah can be marked as in progress, memorized, or needing revision; status is self-reported and stored in app preferences.
   - Each ayah can be played from the existing recitation CDN and opened in the Quran reader.
   - The existing backup/restore serializes all app preferences, so the new progress keys are included automatically.
   - No voice recognition or automated memorization scoring is claimed.

## TajweedMate assets deliberately not imported

The existing audit documents a separate `zadapp` application and a divergent `data/tajweedmate-import` branch with 612 audio files, 213 inferred links, 146 generic `LessonXXX` mappings, and a model requiring on-device calibration. The reviewed paths do not establish redistribution rights for the audio, model, or all course assets.

Therefore this phase does **not** copy those recordings, model, lesson database, images, or PDFs into Noor Alazkar. The new lessons are original concise explanations, and Quran excerpts are linked to the already licensed bundled Quran text. Audio in the reader continues to use the existing configured streaming provider.

## Educational references

- Qalami, *Tajweed Rules Chart*: https://www.qalami.net/quran-tools/tajweed-rules-chart/
- Quran.com, verse text and references: https://quran.com/
- Quran Lessons Online, *Meem Sakinah Rules*: https://quranlessonsonline.uk/meem-sakinah-rules/

These are reference material for the introductory explanations, not a substitute for a qualified teacher's review or oral instruction.

## Safety and acceptance limits

- No Quran source text or existing audio asset was modified.
- No TajweedMate proprietary or unclear-license assets were copied.
- No model-based pronunciation scoring was added.
- The app does not claim to judge recitation accuracy.
- The full plain-SDK debug build, Gradle assembleDebug, and Android Lint passed in CI on PR #15. UI/device testing, audio network behavior, and qualified teacher review remain required before this phase is considered fully accepted.

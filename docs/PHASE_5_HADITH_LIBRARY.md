# Phase 5 — Hadith library: implementation and acceptance notes

## Confirmed library structure

- The detailed Hadith v2 asset contains 82 records: 42 Nawawi, 39 Qudsi, and 1 Nabawi record.
- The Qudsi collection view includes the Nabawi record because it is present in the source collection data, but that record must remain explicitly classified as Nabawi.
- The separate Riyad as-Salihin library uses `riyad_v1.json`, contains 1,896 numbered entries across 20 books, records its source/licence, and deliberately carries no authenticity grades. It remains a separate collection and data contract.
- The legacy `nawawi.json` and `qudsi.json` assets remain untouched pending the complete consumer inventory and a proven migration.

## Changes in this phase

1. **Classification-safe collection presentation**
   - The Qudsi view is titled `مجموعة الأحاديث القدسية`, not `الأربعون القدسية`.
   - It calculates and explains the actual counts from the loaded dataset.
   - The appended Nabawi record is explicitly labelled as Nabawi and not Qudsi in the collection, detail, and global-search screens.
   - A pure Java presentation helper centralizes these labels and has executable regression tests.

2. **More complete Hadith search**
   - The Nawawi/Qudsi collection search now uses the shared Arabic normalization.
   - Search covers text, takhrij, narrator, editorial note, topics, all grade/source fields, multi-part narrator/source metadata, and route-scope notes.
   - Search remains local and does not infer or alter a grade.

3. **Detail and provenance presentation**
   - Existing detail views retain the full text, takhrij, individual grading candidates, and per-grade scope notes where recorded.
   - Multi-part records remain visibly separated by their source-provided part metadata.
   - Riyad remains explicitly ungraded and separate from the Hadith v2 grading workflow.

## Tests wired into CI

- `tests/test_hadith_classification.sh` compiles and runs the actual classification presentation helper.
- `tests/test_content_schema.py` asserts the 42/39/1 classification counts.
- `tests/test_canonical_preview.py` ensures multi-part and route-scoped evidence is preserved through the lossless preview.
- Android Gradle build and Android Lint remain necessary to validate the activities.

## Safety boundaries

- No Hadith matn, narrator, takhrij, source citation, grade, or route assignment was changed.
- The collection a record belongs to is not treated as its religious classification.
- A displayed source candidate or grade is not a human authentication decision.
- No legacy asset was removed and no Riyad grade was invented.

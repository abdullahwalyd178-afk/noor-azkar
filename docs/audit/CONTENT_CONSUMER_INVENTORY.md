# Content consumer inventory — Phase 3

## Scope and confidence

This inventory records direct references confirmed by reading files on branch `schema/phase-3-canonical-content-model`. It is not a claim that every dynamic or indirect reference in the repository has been exhaustively discovered. No asset is removed or renamed in this phase.

## Confirmed runtime consumers

| Consumer | Asset | Confirmed use | Migration constraint |
|---|---|---|---|
| `Store.asset(Context, String)` | Any packaged asset | Generic UTF-8 asset loader; returns `[]` on read failure | A missing asset can look like an empty JSON array; future work should improve error visibility without breaking callers |
| `MainActivity.java` | `azkar_v2.json` | Reads `items`; builds category/day progress and totals | Preserve IDs, categories, counts, duplicate handling, and daily progress keys |
| `MainActivity.java` | `hadith_v2.json` | Reads array and selects a daily Hadith | Preserve array ordering and fields used for selection/display |
| `ZekrActivity.java` | `azkar_v2.json` | Reads `cats` and `items`; renders text, status, and grades | Preserve category map and display/status fields |
| `HadithActivity.java` | `hadith_v2.json` | Reads records, filters by kind/topic, displays grades | Preserve `kind`, `topics`, text, grade structure, and ordering |
| `HadithActivity.java` | `topics.json` | Loads topic metadata | Separate schema/inventory required |
| `RiyadActivity.java` | `riyad_v1.json` | Loads the independent Riyad collection | Keep separate from Hadith v2; its provenance/licence and no-grading rules are independently tested |

## Confirmed build, authoring, and test consumers

- `data/build_review_queue.py` reads `app/assets/hadith_v2.json`, `app/assets/azkar_v2.json`, the audit report, and Quran verification report.
- `tests/test_data.py` checks `data/hadith_v2.json`, `data/azkar_v2.json`, packaged mirrors, and that legacy `nawawi.json` / `qudsi.json` parse.
- `tests/test_religious_data.py` checks content statuses, source/audit consistency, Quran references, review queue behavior, and Azkar morning/evening policies.
- `tests/test_content_schema.py` validates the v2 datasets against the new checked-in schema contracts and asserts that multi-part / route-scoped fields remain present.
- `tests/test_riyad.py` independently checks `riyad_v1.json`, its pinned provenance, numbering, and reader constraints.

## Data duplication and legacy collections

- `data/hadith_v2.json` and `app/assets/hadith_v2.json` currently resolve to the same Git blob SHA.
- `data/azkar_v2.json` and `app/assets/azkar_v2.json` currently resolve to the same Git blob SHA.
- `app/assets/nawawi.json` has 42 legacy `{n,t}` records.
- `app/assets/qudsi.json` has 40 legacy `{n,t}` records.
- The detailed Hadith v2 dataset has 82 records: 42 `nawawi`, 39 `qudsi`, and 1 `nabawi`. In particular, the legacy Qudsi collection count must not be used as a proxy for the current classification of every detailed record.
- The legacy files remain in place. No replacement or deletion is safe until all references, historical uses, and content equivalence have been verified.

## Next required inventory pass

1. Search every source, resource, build script, documentation generator, and workflow for literal and dynamically assembled asset names.
2. Check the separate `zadapp` module and any non-Android app entry points.
3. Inspect Android navigation, notifications, widgets, search, backup/restore, and user progress persistence for implicit dependence on IDs or ordering.
4. Record each reader's exact field access, fallback behavior, and user-visible effect.
5. Add contract tests for each consumer before introducing a compatibility adapter.

## Safety boundary

Structural validation does not establish religious authenticity. A `verified` UI state, a scholar's grade, a source citation, a narrator, and a route are distinct data. Do not infer or copy one from another. Pending evidence stays pending. No religious text, grade, source claim, or repetition count was modified as part of this inventory.

## Phase 3 migration-preview tooling

- `data/canonical_content_preview.py` reads the two canonical v2 data files and emits a deterministic lossless envelope; it does not edit either input.
- `tests/test_content_schema.py` validates both v2 contracts and confirms packaged copies remain identical.
- `tests/test_canonical_preview.py` verifies all 159 source records, original payloads, hashes, collection membership, and route/multi-part fields survive conversion.
- CI runs both tests. The generated preview is a build artifact, not an app runtime asset.

## Canonical content authoring and packaging

The authoring source of truth is `data/hadith_v2.json` and `data/azkar_v2.json`. The matching `app/assets/` files are generated/package mirrors. Run `python3 data/sync_content_assets.py --check` to verify exact parity; use `--write` only to intentionally regenerate the mirrors. The review queue now reads from `data/` directly. CI enforces parity.

## Phase 6 Quran/Tajweed consumers

- `TajweedActivity.java` reads `app/assets/tajweed_lessons_v1.json` for lesson cards, rule notes, Quran references, and review progress.
- `QuranReaderActivity.java` and `HifzActivity.java` read the Tanzil Uthmani Quran through `Wird.q(Context)` / `QuranIndex`; the source text is unchanged.
- `QuranAudio.java` streams one ayah at a time from the configured Islamic Network CDN; no recitation audio pack is bundled.
- `data/tajweed_lessons_v1.json` is the canonical authoring file and the packaged asset is generated/checked through `data/sync_content_assets.py`.

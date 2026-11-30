# Phase 3 — Canonical content schema migration plan

## Status and scope

This document starts Phase 3 from the verified Phase 2 review-governance head. It is an architecture inventory and migration contract only.

- Base commit: `05cf7cf0c8ae1a7d320abb18cfd60e011c1a94ea`
- Phase 2 branch: `content/phase-2-verification-governance`
- Phase 3 branch: `schema/phase-3-canonical-content-model`
- No application data, religious wording, grading, narrator, repetition count, source claim, or verification status is changed by this document.
- No source asset is deleted or renamed in this initial slice.

## Observed data shapes

The following facts were read directly from the Phase 2 branch:

| Asset | Records | Current top-level shape / fields |
|---|---:|---|
| `app/assets/hadith_v2.json` | 82 | JSON array; `id, kind, num, text, takhrij, narrator, grades, matched, disputed, note, weak, topics, status, audit` |
| `app/assets/nawawi.json` | 42 | JSON array; legacy records use `n, t` |
| `app/assets/qudsi.json` | 40 | JSON array; legacy records use `n, t` |
| `data/azkar_v2.json` | 77 | JSON object with `cats` and `items` |
| `app/assets/azkar_v2.json` | 77 | Byte-identical to `data/azkar_v2.json` at the audited branch head |

The two Azkar paths returned the same Git blob SHA at the time of inspection. This is a useful parity check, but it does not by itself establish which path should be the long-term authoring source.

The review-queue generator currently reads `app/assets/hadith_v2.json`, `app/assets/azkar_v2.json`, and audit/Quran reports. Any migration must preserve this workflow or replace it with an equally deterministic and tested workflow.

A direct lookup of `app/assets/riyad.json` returned 404. This only establishes that this exact path is absent; it does not establish that Riyad content is absent elsewhere in the repository or in the separate `zadapp` module.

## Problems to resolve before migration

1. **Overlapping Hadith collections:** the 42 Nawawi and 40 Qudsi legacy records overlap conceptually with the 82-record detailed Hadith collection. Exact record identity and wording variants must be mapped before replacing any reader.
2. **Lossy legacy representation:** `n/t` does not carry the detailed record's narrator, takhrij, source candidates, route-specific grading, classification, review state, or audit provenance.
3. **Collection membership vs. record identity:** a narration may belong to more than one collection, or have multiple source-specific wordings. Collection membership must not force duplicate editable copies.
4. **Route-scoped evidence:** a grade or source reference must remain attached to the exact wording and narrator/route it evaluates. It must never be copied across similar narrations automatically.
5. **Mirrored Azkar assets:** the data and app copies must have one documented generation path and a parity test to prevent silent drift.
6. **Review provenance:** pending, disputed, and approved states must remain distinct. No schema default may silently promote a record to verified or authenticated.
7. **Reader compatibility:** every Android and auxiliary reader must be inventoried before a field is renamed, removed, or made mandatory.

## Target conceptual model (not yet implemented)

The target model should separate these concepts:

- **Canonical narration:** stable internal ID and canonical identity metadata.
- **Textual variant:** exact Arabic matn, source edition/reference, narrator/route, and attribution boundaries.
- **Source claim:** scholar/source/reference/recorded grade, linked to the exact variant or route; carries its own review state.
- **Collection membership:** collection ID, display order/number, and canonical narration/variant reference.
- **Editorial metadata:** topics, occasion, tags, and explanatory notes, clearly distinguished from source evidence.
- **Review decision:** named reviewer, timestamp, evidence reference, decision, and rationale. Missing review data remains pending.
- **Quran quotation reference:** surah/ayah range, exact-vs-partial scope, source text asset/version, and normalization method.

For Azkar, preserve the separate dimensions of wording, occasion, morning/evening policy, repetition count, Quran reference, source claims, and review status. Do not collapse them into a single generic verification flag.

## Required migration sequence

1. Inventory every reader, parser, search index, widget, notification, progress counter, and build script that consumes each current asset.
2. Record current record IDs, collection memberships, exact text hashes, and all field-level values in a deterministic baseline manifest.
3. Define and version a machine-readable schema (JSON Schema or equivalent) with explicit required/optional fields and enumerated states.
4. Build a read-only converter that emits the proposed canonical representation without replacing any current asset.
5. Compare old and converted representations for exact record coverage, text hashes, source-claim counts, narrator/route associations, collection order, and review states.
6. Add regression tests for duplicate identity, variant preservation, attribution boundaries, route-scoped grades, pending-state preservation, and deterministic output.
7. Migrate one consumer at a time behind compatibility adapters; test Android behavior and search/display behavior after each consumer.
8. Generate packaged assets from the canonical authoring source and enforce byte/hash parity in CI.
9. Remove legacy assets only in a separate, reviewed change after proving no remaining consumer references them.

## Explicit non-goals and safety gates

- No automatic religious authentication or synthesized grading.
- No edits to Arabic matn, narrator, takhrij, repetition counts, or source references during structural conversion.
- No automatic merging of records based only on similar text or a shared collection number.
- No removal of `nawawi.json`, `qudsi.json`, or mirrored Azkar assets until consumer inventory and parity tests pass.
- No use of third-party TajweedMate or Salatuk assets as part of this schema migration.
- No merge to `main` or `release`.

## Exit criteria for Phase 3

Phase 3 is complete only when the canonical schema is documented and machine-validated, the consumer inventory is complete, conversion is deterministic and lossless against the baseline, all readers have compatibility coverage, and CI passes on the final branch head. A successful JSON parse alone is not sufficient.

## Implemented Phase 3 migration-preview slice

The branch now includes:

- `schemas/hadith-v2.schema.json` and `schemas/azkar-v2.schema.json`: explicit structural contracts for the current records.
- `schemas/canonical-content-preview-v1.schema.json`: contract for a lossless envelope around each current record.
- `data/canonical_content_preview.py`: deterministic, read-only converter that wraps all 82 Hadith and 77 Azkar records with source path, source index, collection membership, text hash, payload hash, and the complete original payload.
- `tests/test_content_schema.py`: dependency-free validation of source data, packaged mirror parity, collection counts, and invalid-schema cases.
- `tests/test_canonical_preview.py`: checks all 159 records are preserved, stable identity/hash generation, multi-part Hadith and route-scoped grading preservation, and Azkar duplicate/evening-policy preservation.
- CI executes both new test files.

Generate a local preview (the output is intentionally not committed and is not consumed by the app):

```bash
python3 data/canonical_content_preview.py --output build/canonical-content-preview-v1.json
```

This is deliberately a lossless compatibility envelope, not the final normalized authoring database. It makes source provenance and identity explicit without guessing that two similar texts are the same narration or that a stored grade belongs to a different route. It must pass CI before any consumer is migrated.

## Canonical authoring source and asset generation

Phase 3 now designates `data/hadith_v2.json` and `data/azkar_v2.json` as the canonical authoring inputs. Their Android copies under `app/assets/` are packaged mirrors, not independent edit targets.

- `data/sync_content_assets.py --check` is read-only and fails when either packaged asset is missing or differs byte-for-byte.
- `data/sync_content_assets.py --write` explicitly regenerates the packaged copies from `data/`.
- CI runs the synchronization unit tests and the read-only parity check.
- `data/build_review_queue.py` now reads the canonical `data/` sources, preventing the review workflow from depending on a potentially stale packaged copy.

The source JSON files themselves were not rewritten in this step.

The same authoring/mirror rule now also applies to the original Tajweed lesson catalogue: `data/tajweed_lessons_v1.json` is canonical and `app/assets/tajweed_lessons_v1.json` is its packaged mirror. The asset sync tool and CI parity check include this third pair. Tajweed lesson content has its own schema and exact Quran-reference test.

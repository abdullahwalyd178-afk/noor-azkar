# Religious content source-review workflow

## Purpose

This is a human-review workflow for the 82 Hadith and 77 Azkar records currently bundled in the app. It does not itself authenticate a narration, certify a scholar's grade, or approve a religious text.

## Generate the queue

Run:

```bash
python3 data/build_review_queue.py
```

The command deterministically regenerates `data/reports/content_review_queue.json`. Every record is included once and every existing grade is represented as a separate candidate source-check.

## Mandatory review rules

1. Match the full Arabic wording, not only a prefix or search-result similarity.
2. Confirm the exact source edition, book, hadith number/page and narrator.
3. A grade belongs to a specific wording and route. Never attach a judgment to another narrator's route by inference.
4. Preserve differences between scholars; do not collapse multiple opinions into one synthesized grade.
5. For Qudsi classification, verify the actual attribution and classify separately from authenticity.
6. For Azkar, verify wording, occasion, repetition count and morning/evening variants independently.
7. For Quran quotations, distinguish full-ayah matches, orthographic-only matches and partial excerpts. A partial match is never labelled fully verified.
8. An item can move from `pending` only when a named reviewer, date, exact source reference and written decision are recorded.
9. If reliable evidence is unavailable or conflicting, keep the item in `pending` or mark it `needs_second_review`; do not invent missing details.

## Queue fields

- `record_review_status`: `pending`, `needs_second_review`, `approved`, or `rejected`.
- `reviewer` and `reviewed_at`: mandatory for any final decision.
- `source_checks[]`: each previously stored grading/source claim, with an independent verification status and exact URL/reference.
- `text_sha256`: detects whether the text changed after review. A changed hash invalidates prior wording approval and requires a new review.
- `audit_findings`: machine-detected warnings, not scholarly conclusions.

## What this phase changes

- Partial Quran excerpts are no longer labelled `verified`; they remain `needs_review`.
- No Arabic wording, hadith grade, narrator, repetition count or source claim has been silently changed.
- All 159 records and their existing grade candidates now have an explicit review queue.

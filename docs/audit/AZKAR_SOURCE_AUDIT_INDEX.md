# Azkar and Quran source-audit index

**Coverage:** 77/77 records — 71 Azkar records (`z0–z70`) plus 6 Quran selections (`q100–q105`).

**Review level:** source-index, primary-text, and normalized Quran-text comparisons. This is not scholarly authentication or human approval. All 77 records remain pending; no religious content was changed.

## Batch reports

| Batch | Records | Coverage | Report |
|---|---:|---|---|
| 01 | 16 | z0–z15 | [JSON](../../data/reports/azkar_source_audit_batch_01.json) · [Findings](AZKAR_SOURCE_CHECK_BATCH_01.md) |
| 02 | 15 | z16–z30 | [JSON](../../data/reports/azkar_source_audit_batch_02.json) · [Findings](AZKAR_SOURCE_CHECK_BATCH_02.md) |
| 03 | 15 | z31–z45 | [JSON](../../data/reports/azkar_source_audit_batch_03.json) · [Findings](AZKAR_SOURCE_CHECK_BATCH_03.md) |
| 04 | 15 | z46–z60 | [JSON](../../data/reports/azkar_source_audit_batch_04.json) · [Findings](AZKAR_SOURCE_CHECK_BATCH_04.md) |
| 05 | 16 | z61–z70, q100–q105 | [JSON](../../data/reports/azkar_quran_text_audit_batch_05.json) · [Findings](AZKAR_QURAN_TEXT_CHECK_BATCH_05.md) |

## Canonical source groups to model

- **z1–z3:** one combined Abu Dawud 5082 narration, displayed as three surahs.
- **z9–z10–z60:** one composite Abu Dawud 5090 report from Abu Bakrah; separate phrases and contexts, shared canonical source event.
- **z22–z46:** duplicate wording tied to Muslim 2708a; travel/stopping-place context belongs to z46, not a fixed morning/evening count.
- **z23–z29:** paired bedtime and waking formulas in Bukhari 6312/6325 routes.
- **z35–z36:** one Muslim 713a mosque-entry/exit report; narrator uncertainty must be preserved.
- **z38–z39:** one Muslim 591 post-prayer report.

## Highest-priority findings

1. **z5 — likely morning/evening inversion.** Mishkat 2389 has morning ending «وإليك المصير» and evening ending «وإليك النشور»; the app stores these endings in the opposite pairing.
2. **z11 — attribution and grading.** Abu Dawud 5081 is a mawquf statement from Abu al-Darda, and Al-Albani grades it fabricated.
3. **z6 — source numbering.** Sayyid al-Istighfar is indexed as Bukhari 6306; the app's stored candidate includes 6323.
4. **z14 — route-specific disagreement.** Ahmad 15596 is morning-only; Ahmad 15599 includes morning/evening. The stored grading criticism must remain attached to its route.
5. **z22/z46 — duplicate and context mismatch.** Muslim 2708 supports the place/stopping context, not the count-three morning/evening schedule in z22.
6. **z19, z27, z28, z32 — counts and route variants.** Keep counts and wording tied to the exact route that carries them.
7. **z34 and z58 — weak/disputed reports.** Do not present as unqualifiedly established.
8. **z50, z54, z55, z56, z57 — occasion metadata.** Laylat al-Qadr, prostration, after Fajr, after every prayer, and inside prayer after tashahhud are distinct contexts.
9. **z61 — constructed dua.** Inspired by Ibrahim 14:27, but not the Quranic verse verbatim and no hadith source is recorded.
10. **z63 — Quran excerpt boundary.** The prayer phrase omits «قال» from 20:25; label it as an excerpt, not the complete 20:25–26 passage.

## Quran text comparison

The full selections q100–q105 match the bundled Uthmani asset at normalized lexical level. The cited excerpts z62–z70 also match their corresponding verse text at normalized lexical level. This does not claim byte-for-byte identity of every Unicode combining mark or stop sign. z61 is treated separately as a constructed dua.

## Morning/evening display policy

The reader now consumes explicit source-aware display metadata for all 23 records formerly in the morning/evening group. See [MORNING_EVENING_DISPLAY_POLICY.md](MORNING_EVENING_DISPLAY_POLICY.md) for the exact behavior and safety boundaries.

## Review gate

- All 77 records are pending.
- Human reviewer approvals: 0.
- No text, narrator, grading, count, attribution, or verification status was modified.
- Any eventual content edit requires exact route/source matching and a named qualified reviewer.

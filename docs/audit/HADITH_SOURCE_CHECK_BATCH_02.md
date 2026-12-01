# Hadith source cross-check — batch 02

**Scope:** Nawawi records n5–n8 in `app/assets/hadith_v2.json`.
**Review level:** source-index cross-check only; not a scholarly authentication or human approval. All four records remain pending.

| Record | Source cross-check | Data-quality finding | Safe action |
|---|---|---|---|
| n5 — من أحدث في أمرنا هذا | Dorar confirms Aisha as narrator, al-Bukhari 2697, and Muslim 1718; the Muslim wording is «من أحدث في أمرنا هذا ما ليس منه فهو رد». | The app's wording matches the well-known Muslim wording, while Bukhari's version is reported with a small wording difference («ما ليس فيه»). The source candidates include Muslim 1718, consistent with the record. | Preserve the source-specific wording; do not claim identical verbatim wording in both books. |
| n6 — الحلال بيّن والحرام بيّن | Dorar confirms al-Bukhari 52 and Muslim 1599, from al-Nu'man ibn Bashir, with the main matn matching the app. | The current grade-candidate list should explicitly include these canonical references, rather than relying only on secondary cross-references. The source text has minor variant phrasing across the two books. | Add Bukhari 52 and Muslim 1599 as primary-source references in a later reviewed data migration; retain exact source variants. |
| n7 — الدين النصيحة | Dorar confirms Muslim 55, narrator Tamim al-Dari, and reports Abu Dawud 4944 and al-Nasa'i 4197 as parallel sources. | The app's core wording and Muslim reference are consistent. A separate candidate attributed to Abu Hurayrah is a different narrator route and must not be conflated with Tamim's Muslim route. | Keep Muslim 55 attached to Tamim; isolate other narrator routes. |
| n8 — أُمرت أن أقاتل الناس | Dorar confirms Abdullah ibn Umar as narrator, al-Bukhari 25 and Muslim 22. | The queue's candidates include Muslim 21 with Abu Hurayrah and other references with Abu Hurayrah/Aws ibn Abi Aws. These do not identify the exact Ibn Umar route represented by the app. This is a high-priority candidate-matching defect. | Preserve the displayed Ibn Umar matn; add Bukhari 25 and Muslim 22 as exact route references only after the normal human review. Mark the unrelated candidate routes as non-matching, not as grades for this record. |

## Evidence links

- n5: https://dorar.net/h/n7SCiQRh/osoul and https://dorar.net/h/JBC48qIa
- n6: https://dorar.net/h/3ItFLlck?osoul=1 and https://dorar.net/h/kbZKWXl6?osoul=1
- n7: https://dorar.net/h/EsvPuuoh?osoul=1
- n8: https://dorar.net/h/7rExYKiW?osoul=1 and https://dorar.net/h/iXInQQSI/osoul

## Required next verification

1. Inspect source editions and confirm page/numbering conventions used by the app.
2. Separate exact narrator routes from parallel narrations, even when the matn is similar.
3. Preserve wording differences between Bukhari and Muslim.
4. Do not change statuses or grades until a named human reviewer records the decision.

**No religious text, existing grade, or record status was changed by this batch.**

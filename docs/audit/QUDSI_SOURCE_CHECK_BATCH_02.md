# Qudsi collection source cross-check — batch 02

**Scope:** Qudsi collection records q9–q16 in `app/assets/hadith_v2.json`.
**Review level:** source-index and primary-text comparison. Not a scholarly authentication or human approval. All records remain pending.

| Record | Source cross-check | Finding / risk | Safe action |
|---|---|---|---|
| q9 — أول ما يحاسب به العبد صلاته | Tirmidhi 413, Abu Hurayrah; the report includes the explicit phrase «قال الرب عز وجل». | The app's reference to Tirmidhi is correct but the exact number should be shown. The report is described by al-Tirmidhi as hasan gharīb from this route. | Retain Qudsi classification for the quoted divine statement; preserve the rest as Prophetic narration and scope the grade to its route. |
| q10 — الصوم لي وأنا أجزي به | Bukhari 7492 and Muslim 1151, Abu Hurayrah. | Core attribution and sources match. Some grade candidates attributed to Wathilah and Ali are separate narrations/routes, not the Abu Hurayrah route. | Keep the Abu Hurayrah route; isolate other Companion routes. |
| q11 — أنفق يا ابن آدم أنفق عليك | Bukhari 5352 and Muslim 993, Abu Hurayrah. | Source and narrator match, but takhrij field is empty despite exact primary references in the grades. Muslim has an expanded continuation about the right hand being full. | Add exact references after review and preserve the source-specific extent. |
| q12 — حوسب رجل ممن كان قبلكم | Muslim 1561, Abu Mas'ud al-Ansari. | Core narrator/source match. Existing Ibn Hibban candidate naming Abu Hurayrah appears to be a different route or record and should not be transferred to Abu Mas'ud's Muslim chain. | Keep Muslim/Abu Mas'ud route; separate Abu Hurayrah candidate pending exact route matching. |
| q13 — كنت عند رسول الله فجاءه رجلان | Bukhari 1413, Adi ibn Hatim. | **Not a hadith qudsi as currently worded.** It is a Prophetic report about future events and a person's standing before Allah; it contains no quoted divine speech. It is currently stored among Qudsi records. | Propose reclassification to Prophetic/Nabawi after human approval. High-priority taxonomy defect alongside q6. |
| q14 — إن لله ملائكة سيارة | Muslim 2689 and Bukhari 6408, Abu Hurayrah. | Source and narrator match. The dialogue includes Allah's questions and replies, so the automated `classification_doubtful` flag appears to be a false positive from a narrow phrase detector. | Keep Qudsi classification; clear the automated doubt only after human review of the quoted speech structure. |
| q15 — أنا عند ظن عبدي بي | Bukhari 7405 and Muslim 2675, Abu Hurayrah. | Sources match. Bukhari has the longer wording; Muslim 2675 has a shorter wording («وأنا معه إذا دعاني» in one route) while another route/wording includes «إذا ذكرني». | Preserve source-specific variants and avoid implying identical wording in both collections. |
| q16 — إن الله كتب الحسنات والسيئات | Bukhari 6491 and Muslim 131, Ibn Abbas. | Main narrator and sources match. Candidate grading entries from Abu Hurayrah and Jundub are different routes and should not be merged into Ibn Abbas's chain. | Keep Ibn Abbas route and isolate other narrator candidates. |

## Evidence links

- q9: https://dorar.net/h/HnaDYjNF?osoul=1 and https://dorar.net/h/X8OIJCvq?osoul=1
- q10: https://dorar.net/hadith/sharh/1609
- q11: https://dorar.net/h/kne6khdV?osoul=1 and https://dorar.net/h/2HbxFfly/osoul
- q12: https://dorar.net/h/vf6ExN92/osoul
- q13: https://dorar.net/h/OSbaHp4i/osoul and https://sunnah.com/bukhari:1413
- q14: https://dorar.net/h/vgLc7Z6G?osoul=1 and https://dorar.net/h/Ud6DarDb/osoul
- q15: https://dorar.net/h/oyQ21kVg/osoul and https://dorar.net/h/9gStU5Cp/osoul
- q16: https://dorar.net/h/C8FCYQQv/osoul

## Required next verification

1. Reclassify q13 only after human approval; it is not Qudsi on the cited wording.
2. Keep q9's Prophetic framing distinct from the quoted divine sentence.
3. Fill q11 takhrij with verified exact references.
4. Keep candidate narrator routes separate (q10, q12, q16).
5. Review q14's automated classification flag against the actual speech structure.
6. Require named human review before changing text, classification, narrator, grade, or status.

**No hadith text, narrator, grade, classification, or status was changed in this batch.**

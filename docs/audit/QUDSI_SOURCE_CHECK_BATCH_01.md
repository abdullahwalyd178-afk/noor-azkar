# Qudsi collection source cross-check — batch 01

**Scope:** Qudsi collection records q1–q8 in `app/assets/hadith_v2.json`.
**Review level:** source-index and primary-text comparison. Not a scholarly authentication or human approval. All records remain pending.

| Record | Source cross-check | Finding / risk | Safe action |
|---|---|---|---|
| q1 — إن رحمتي تغلب غضبي | Bukhari 7404 and Muslim 2751, Abu Hurayrah. Muslim preserves multiple routes/wordings. | Root `narrator` field is empty although the text and grades identify Abu Hurayrah. The displayed wording corresponds to one Muslim variant («لما قضى الله الخلق... على نفسه... موضوع عنده»), while other routes say «لما خلق الله الخلق... فهو عنده فوق العرش». | Populate narrator only after review; preserve the distinct Muslim/Bukhari wordings as variants, not one composite quotation. |
| q2 — كذبني ابن آدم | Bukhari 4974/4975 and related versions; the Abu Hurayrah route appears in Bukhari 4974, while Bukhari 4482 is an Ibn Abbas route with different wording. | Existing candidate Bukhari 4482 names Ibn Abbas, not the displayed Abu Hurayrah route. The app text appears closer to Bukhari 4974, and its current takhrij omits exact numbers. | Keep Abu Hurayrah route and map Bukhari 4974/4975 variants separately; do not transfer Ibn Abbas route's wording/grade automatically. |
| q3 — أصبح من عبادي مؤمن بي وكافر | Muslim 71 and Bukhari 846 (with other Bukhari numbering/locations), Zayd ibn Khalid al-Juhani. | Primary source/narrator match. The wording differs slightly across sources. | Preserve exact source wording and references separately. |
| q4 — يسب بنو آدم الدهر وأنا الدهر | Bukhari 6181 and Muslim 2246, Abu Hurayrah. | Source and narrator match. The app's concise text is a recognized wording; interpretation must not turn «وأنا الدهر» into a literal claim that Allah is time. | Retain source wording; keep any explanation in commentary, not as a textual paraphrase. |
| q5 — أنا أغنى الشركاء عن الشرك | Muslim 2985, Abu Hurayrah; Muslim's text says «من عمل عملا أشرك فيه معي غيري». | Core source and narrator match. The app has minor punctuation/spacing artifacts; parallel source references must be labelled as variants. | Retain Muslim 2985; compare exact matn and avoid importing wording from parallel narrations. |
| q6 — أول الناس يقضى يوم القيامة | Muslim 1905, Abu Hurayrah. | **This is a Prophetic hadith, not a hadith qudsi.** Its matn narrates three people judged on the Day of Resurrection and does not contain divine speech quoted by the Prophet. It is currently stored in the Qudsi collection and flagged only because an attribution phrase is absent. | Move out of the Qudsi collection after human approval; reclassify as Prophetic/Nabawi and update counts/IDs/tests carefully. High-priority taxonomy defect. |
| q7 — يعجب ربك من راعي غنم | Abu Dawud 1203, Nasa'i 666, Ahmad 17442; narrator Uqbah ibn Amir. | Source claim «رواه النسائي» is correct but incomplete; Abu Dawud 1203 is also a primary source. The report contains divine speech, but the opening is a Prophetic narration describing Allah's saying. | Keep as Qudsi only if the app's taxonomy includes this form of divine-speech report; list source references and preserve exact variants. |
| q8 — قسمت الصلاة بيني وبين عبدي | Muslim 395, Abu Hurayrah. | The record combines the Prophet's introductory statement about recitation in prayer with the Qudsi dialogue «قسمت الصلاة...». These are connected in the Muslim narration, but only the quoted divine dialogue is the Qudsi speech. One grade candidate attributed to Aisha is another route. | Keep one source record if needed, but segment the Prophetic introduction and divine dialogue in the UI/data; isolate Aisha's parallel route. |

## Evidence links

- q1: https://dorar.net/h/LIFmoYhe/osoul and https://sunnah.com/muslim/50
- q2: https://dorar.net/h/pTa6Bc0U/osoul and https://diwanalsunnah.com/ar/hadith/bukhari/4122
- q3: https://dorar.net/h/lLZxeSVF and https://dorar.net/h/zOZLRC01?osoul=1
- q4: https://dorar.net/h/EXEawjP8/osoul
- q5: https://dorar.net/h/dLPSHdZN?osoul=1
- q6: https://dorar.net/h/G2S9ZvrT/osoul
- q7: https://dorar.net/h/H9LoX0xK/osoul and https://dorar.net/h/BxcmjIlZ/osoul
- q8: https://dorar.net/h/X4jAG4O3/osoul

## Required next verification

1. Correct q1 narrator metadata and separate its source variants.
2. Keep q2's Abu Hurayrah and Ibn Abbas routes separate.
3. Reclassify q6 only after human approval; it is not Qudsi based on the cited Muslim report.
4. Segment q8's Prophetic introduction from the divine quotation.
5. Require named human review before any classification, text, narrator, grade, or status change.

**No hadith text, narrator, grade, classification, or status was changed in this batch.**

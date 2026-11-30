# Hadith source cross-check — batch 06

**Scope:** Nawawi records n33–n40 in `app/assets/hadith_v2.json`.
**Review level:** source-index and primary-text comparison. Not a scholarly authentication or human approval. All records remain pending.

| Record | Source cross-check | Finding / risk | Safe action |
|---|---|---|---|
| n33 — لو يعطى الناس بدعواهم | The well-known wording is attributed to Ibn Abbas and is reported by al-Bayhaqi; the phrase is not all verbatim in both Sahihs. | Existing notes correctly signal that only part of the material is in the Sahihayn. Ibn Hajar's note says the additional wording is not in the Sahihayn and its chain is hasan. | Keep the full wording attributed to its own source; do not label the entire text as Bukhari/Muslim. |
| n34 — من رأى منكم منكرا | Muslim 49, Abu Sa'id al-Khudri. | Source and narrator match. The hadith has parallel reports about changing wrong; don't mix their chains into this specific Muslim text. | Retain Muslim 49 and exact wording. |
| n35 — لا تحاسدوا ولا تناجشوا | Muslim 2564, Abu Hurayrah; Bukhari 6066 contains a related wording. | App attributes the whole extended matn to Muslim, which is correct for the cited wording. Bukhari 6066 is a related but not identical text; preserve the distinction. | Keep Muslim 2564 as primary; label Bukhari 6066 as a variant/parallel, not identical wording. |
| n36 — من نفس عن مؤمن كربة | Muslim 2699, Abu Hurayrah. | Primary source and narrator match; the app's «بهذا اللفظ» should be tied to Muslim's specific wording. | Retain Muslim 2699; compare full text against selected edition. |
| n37 — إن الله كتب الحسنات والسيئات | Bukhari 6491 and Muslim 131, Ibn Abbas. | App narrator and Bukhari route match. A Muslim candidate recorded with Abu Hurayrah and other candidates with Abu Dharr/Iyad are other routes and should not be treated as the grading of Ibn Abbas's hadith. | Keep Ibn Abbas route; separate all other candidate narrations. |
| n38 — من عادى لي وليا | Bukhari 6502, Abu Hurayrah; this report is singled out as a Bukhari-only report in the cited index. | Core source and narrator match. The text in the app omits the ending present in the full Bukhari narration («وما ترددت عن شيء...»). That is acceptable only if explicitly marked as an excerpt. | Mark as excerpt or restore the full source text after reviewer approval; do not call it full verbatim text if truncated. |
| n39 — إن الله تجاوز لي عن أمتي الخطأ والنسيان | Ibn Majah 2045 reports «إن الله وضع عن أمتي...» from Ibn Abbas; other sources transmit «تجاوز» wording. | The app attributes «تجاوز» to Ibn Abbas and cites Ibn Majah 2045 without noting that Ibn Majah's wording is «وضع». This is a material wording/source mismatch. | Keep the wording and source variants separate; don't quote «تجاوز» as the exact Ibn Majah 2045 wording. Preserve the grading disagreement. |
| n40 — كن في الدنيا كأنك غريب | Bukhari 6416, Ibn Umar. | The Prophetic statement ends at «أو عابر سبيل». The following counsel («إذا أمسيت فلا تنتظر الصباح...») is Ibn Umar's own statement (mawquf), not part of the Prophet's marfu' wording. | Split the marfu' hadith from Ibn Umar's mawquf commentary and label each attribution clearly. High-priority attribution fix. |

## Evidence links

- n33: https://hadeethenc.com/ar/browse/hadith/4722
- n34: https://www.islam.museum/ar/passage/arbaun-34/
- n35: https://dorar.net/h/gaTdnRDw/osoul
- n36: https://dorar.net/h/evvcYL9G?osoul=1
- n37: https://dorar.net/h/C8FCYQQv?osoul=1 and https://dorar.net/h/rGE0WuU7?osoul=1
- n38: https://dorar.net/h/wQQEQADi?osoul=1 and https://www.islam.museum/ar/passage/arbaun-38/
- n39: https://dorar.net/h/rLH8Mpqn/osoul and https://dorar.net/h/cd8qDWWS/osoul
- n40: https://dorar.net/h/ (source edition Bukhari 6416; verify exact edition and companion attribution before migration)

## Required next verification

1. Separate marfu' Prophetic wording from mawquf Companion commentary (n40).
2. Keep partial/related Sahihayn wording distinct from complete report (n33, n35).
3. Preserve exact source wording differences (n38, n39).
4. Keep narrator-route candidates separate from the app's selected route (n37).
5. Require named human review before changing any text, source, grade, or status.

**No hadith text, grade, narrator, or status was changed in this batch.**

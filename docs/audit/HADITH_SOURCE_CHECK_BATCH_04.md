# Hadith source cross-check — batch 04

**Scope:** Nawawi records n17–n24 in `app/assets/hadith_v2.json`.
**Review level:** source-index and primary-text comparison. Not a scholarly authentication or human approval. All records remain pending.

| Record | Source cross-check | Finding / risk | Safe action |
|---|---|---|---|
| n17 — إن الله كتب الإحسان على كل شيء | Muslim 1955, Abu Dawud 2815, Tirmidhi 1409; narrator Shaddad ibn Aws. | App's Muslim attribution and narrator match. Exact Muslim wording includes «فأحسنوا القتلة» and «فأحسنوا الذبح»; app text is close but requires edition-level comparison. | Retain Muslim 1955; record parallel references and exact wording variants separately. |
| n18 — اتق الله حيثما كنت | Tirmidhi 1987 gives the Abu Dharr route as the correct route in its text; another chain is mentioned from Muadh. | The app lists Abu Dharr and Muadh together as narrators in one record. This obscures that they are separate routes, and the Tirmidhi passage explicitly prefers Abu Dharr's route. | Keep Abu Dharr as the primary route; represent Muadh as a separate parallel route, not a joint narrator label. |
| n19 — احفظ الله يحفظك | Tirmidhi 2516, Ibn Abbas. | The app's main text follows Tirmidhi's concise route. The appended extended wording («تعرف إلى الله في الرخاء...») is a variant from other transmissions, not part of the exact Tirmidhi wording. | Split the short Tirmidhi matn from longer variants; keep source-specific route and grades distinct. |
| n20 — إذا لم تستح فاصنع ما شئت | Bukhari 6120, Abu Mas'ud al-Badri. | Primary reference and narrator match. The text is consistent with the Bukhari report. | Retain; no content change indicated by this index check. |
| n21 — قل آمنت بالله ثم استقم | Muslim 38, Sufyan ibn Abdullah al-Thaqafi. | Primary reference and narrator match. Candidate records for Aisha, Kabisah and Ibn Abbas concern other routes/reports and should not be displayed as grades for this exact Muslim chain. | Keep Sufyan's route; isolate unrelated candidates. |
| n22 — أرأيت إذا صليت المكتوبات | Muslim 15, Jabir ibn Abdullah. | The app's narrator is Jabir, while al-Nu'man ibn Qawqal is the questioner named in a parallel wording. A grade candidate naming al-Nu'man may describe the same report's questioner/companion context, not necessarily an unrelated route. | Do not automatically flag al-Nu'man as a mismatched route; model narrator and questioner separately if source evidence supports it. |
| n23 — الطهور شطر الإيمان | Muslim 223, Abu Malik al-Ash'ari. | The app's narrator and source match. There is a known transmission discussion about the route through Abu Salam / Zayd ibn Salam and whether an additional intermediary appears in parallel routes. There is also a textual variant «والصبر ضياء» / «والصيام ضياء» in copies. | Preserve Muslim's text as selected; document the route discussion and edition-specific wording without silently rewriting. |
| n24 — يا عبادي إني حرمت الظلم على نفسي | Muslim 2577, Abu Dharr. | Primary source and narrator match. Existing candidates attributed to Nu'aym ibn Hammar, Iyad ibn Himar and Abu Hurayrah are other narrations/routes and must not be merged into Abu Dharr's Muslim route. | Keep Abu Dharr/Muslim 2577 as the core route; separate parallel narrations. |

## Evidence links

- n17: https://dorar.net/h/3YJZrxM6/osoul and https://dorar.net/h/zJB1WCUU?osoul=1
- n18: https://dorar.net/h/RTPTe2ya/osoul and https://dorar.net/h/v1DIUsXZ/osoul
- n19: https://dorar.net/h/HGu0xrey/osoul
- n20: https://sunna.alifta.gov.sa/BookToc/ViewMatnPage?BookID=1&mainId=9483
- n21: https://dorar.net/hadith/sharh/26734 and https://dorar.net/h/8aXAIyTx?osoul=1
- n22: https://dorar.net/hadith/sharh/25553
- n23: https://islam.museum/ar/passage/arbaun-23/
- n24: https://dorar.net/h/kUubJmRB?osoul=1

## Required next verification

1. Separate routes and questioner identities from the Companion narrator field.
2. Preserve short/long variants with exact source references.
3. For n23, consult the cited hadith commentaries and printed Muslim edition before making any isnad or text decision.
4. Require named human review before changing any status, text, narrator, or grade.

**No hadith text, grade, narrator, or status was changed in this batch.**

# Qudsi collection source cross-check — batch 03

**Scope:** Qudsi-index records q17–q25, including q20 which is already typed as `nabawi`.
**Review level:** source-index and primary-text comparison. Not a scholarly authentication or human approval. All records remain pending.

| Record | Source cross-check | Finding / risk | Safe action |
|---|---|---|---|
| q17 — يا عبادي إني حرمت الظلم على نفسي | Muslim 2577, Abu Dharr. | Core source/narrator match. Existing grade candidates include Abu Hurayrah, Anas and al-Hasan al-Basri routes; they are not the Abu Dharr Muslim chain. | Keep Muslim/Abu Dharr as core; separate other routes and preserve the disputed grading scope. |
| q18 — مرضت فلم تعدني | Muslim 2569, Abu Hurayrah. | Core source/narrator match. Weak-grade candidates from al-Sharid and Mu'adh refer to other routes; do not transfer them to Muslim's Abu Hurayrah chain. | Retain Muslim 2569; isolate parallel routes. |
| q19 — الكبرياء ردائي والعظمة إزاري | Abu Dawud 4090 and Ibn Majah 4174, Abu Hurayrah; related Muslim 2620 route is narrated by Abu Sa'id and Abu Hurayrah. | Current takhrij correctly names Abu Dawud but omits exact number and Ibn Majah 4174. Candidate Ibn Abbas grading is a different route. | Add exact references and keep route-specific variants separate. |
| q20 — تفتح أبواب الجنة يوم الاثنين والخميس | Muslim 2565, Abu Hurayrah. | The record's own `kind` is `nabawi` and audit says `nabawi_inside_qudsi_collection`; it contains no divine quotation. This is a Prophetic report, not Qudsi. | Keep the Nabawi classification, but ensure the UI does not display it as a Qudsi item. It is already correctly flagged in data. |
| q21 — ثلاثة أنا خصمهم يوم القيامة | Bukhari 2270, Abu Hurayrah. | Primary source is correct. Weak grades in the candidate list conflict with the explicit Bukhari route; they need exact route/text scope and must not be displayed as if they overturn Bukhari's own authentication. | Keep Bukhari 2270 as primary; document each secondary assessment and its route separately. |
| q22 — لا يحقر أحدكم نفسه | Ibn Majah 4008, Abu Sa'id al-Khudri; Ahmad 11255 has a parallel route. | App says «بسند صحيح», but the candidate grading list is predominantly weak/disputed. A separate Ahmad route names Anas and should not be attached to Abu Sa'id's chain. | Remove any unqualified “sound chain” assertion only after reviewer approval; preserve the disagreement and route distinctions. |
| q23 — أين المتحابون بجلالي | Muslim 2566, Abu Hurayrah; Ahmad/Malik/Darimi parallel sources. | App takhrij says Bukhari, but the indexed report is a Muslim-only report (من أفراد مسلم على البخاري). This is a clear source attribution error. | Correct takhrij to Muslim 2566 and separately list verified parallels; do not claim Bukhari. |
| q24 — إذا أحب الله عبدا دعا جبريل | Bukhari 3209 and Muslim 2637, Abu Hurayrah. | Main source/narrator match. Bukhari's text focuses on love/acceptance; Muslim has the longer opposing/b بغض variant. App combines the longer Muslim wording with a takhrij mentioning both sources. | Preserve source-specific extents and distinguish the additional dislike section. |
| q25 — من عادى لي وليا | Bukhari 6502, Abu Hurayrah. | This duplicates the same hadith already present as Nawawi n38. The two records have different text extents and candidate grading sets. | Avoid maintaining two independently editable copies; use one canonical hadith record with cross-collection membership and source-specific excerpts. |

## Evidence links

- q17: https://dorar.net/h/kUubJmRB?osoul=1
- q18: https://dorar.net/h/VHbtHltg/osoul
- q19: https://dorar.net/h/COrScDuA/osoul and https://dorar.net/h/COrScDuA/osoul
- q20: https://dorar.net/h/ (Muslim 2565; exact source needs lookup in the next verification pass)
- q21: https://dorar.net/h/7y4TZeLv/osoul
- q22: https://dorar.net/h/5VeYLBjx/osoul
- q23: https://dorar.net/h/155wMGCZ/osoul
- q24: https://dorar.net/h/40VAfkuj/osoul
- q25: https://dorar.net/h/wQQEQADi?osoul=1

## Required next verification

1. Verify q20 Muslim 2565 against the selected edition; keep it Nabawi and exclude it from the Qudsi display.
2. Correct q23's Bukhari attribution after human review; the cited source identifies it as Muslim-only.
3. Reconcile q22's claim «بسند صحيح» with the actual route-specific assessments.
4. Deduplicate q25/n38 through canonical IDs, not by deleting either collection membership.
5. Preserve source-specific matn lengths and exact narrator routes.

**No hadith text, narrator, grade, classification, or status was changed in this batch.**

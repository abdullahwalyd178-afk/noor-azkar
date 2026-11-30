# Hadith source cross-check — batch 03

**Scope:** Nawawi records n9–n16 in `app/assets/hadith_v2.json`.
**Review level:** source-index and primary-text comparison. This is not a scholarly authentication or human approval. Every record remains pending.

| Record | Source cross-check | Finding / risk | Safe action |
|---|---|---|---|
| n9 — ما نهيتكم عنه فاجتنبوه | Dorar reproduces Bukhari 7288 and Muslim 1337, both from Abu Hurayrah. | App takhrij names the two books but omits the exact numbers and contains punctuation artifacts. The app's composite wording follows Muslim's wording more closely; Bukhari begins «دعوني ما تركتكم» and has a different arrangement. | Store the two source-specific wordings/references separately; don't describe the app's composite as a verbatim quote from both. |
| n10 — إن الله طيب لا يقبل إلا طيبا | Muslim 1015, Abu Hurayrah; the indexed Muslim text includes the two Quranic quotations and the ending. | Core source and narrator match. The app's text is abbreviated/normalized in punctuation and should be checked against the chosen edition before being labelled verbatim. | Retain Muslim 1015; label as excerpt/normalized if not preserving the exact edition text. |
| n11 — دع ما يريبك إلى ما لا يريبك | Tirmidhi 2518 and Nasa'i 5711 are the indexed references for the wording. The Tirmidhi route is al-Hasan ibn Ali through Abu al-Hawra al-Sa'di. | App takhrij says Tirmidhi 2520, an incorrect reference for this report. Existing grade candidates include several other narrators/routes (Abu Rafi', Ibn Umar, Numaylah); they must not be merged into the Hasan ibn Ali route. | Flag 2520 as a reference error; replace only after reviewer approval with Tirmidhi 2518 and Nasa'i 5711. Keep alternate routes separately. |
| n12 — من حسن إسلام المرء تركه ما لا يعنيه | Tirmidhi 2317, Ibn Majah 3976 and Ibn Hibban 2689 are indexed for the Abu Hurayrah report. Tirmidhi calls this route gharīb. | App's grade candidate says Tirmidhi 2317, while takhrij text begins 2318 and is truncated. Other candidates concern mursal reports through Ali / al-Husayn / Ali ibn al-Husayn and should remain distinct. | Flag numbering inconsistency and truncated takhrij; keep Abu Hurayrah connected to Tirmidhi 2317. Do not collapse mursal routes into it. |
| n13 — لا يؤمن أحدكم حتى يحب لأخيه ما يحب لنفسه | Bukhari 13 and Muslim 45, from Anas ibn Malik. | Primary source route is correct. Candidates for Jabir, al-Mughirah, al-Dahhak, and Abu Bakr are other routes and cannot be used as grading observations for Anas's route without explicit linkage. | Keep Anas route; separate all other narrator-route candidates. |
| n14 — لا يحل دم امرئ مسلم إلا بإحدى ثلاث | Bukhari 6878 and Muslim 1676, from Abdullah ibn Mas'ud. | Primary references and narrator are confirmed. The app's bracketed phrase and ordering need edition-specific comparison: Bukhari and Muslim differ in ordering and wording. | Keep source-specific variants; do not force a single merged quotation. |
| n15 — من كان يؤمن بالله واليوم الآخر | Bukhari 6475 and Muslim 47, Abu Hurayrah. | App text uses «فليكرم جاره», which matches Muslim 47, whereas Bukhari 6475 reads «فلا يؤذ جاره». The grade candidate from Abdullah ibn Amr is a different route. | Preserve separate Bukhari/Muslim wordings; isolate Abdullah ibn Amr route. |
| n16 — لا تغضب | Bukhari 6116, Abu Hurayrah; the source page reproduces the exact core wording. | Primary reference and narrator match. Other supporting references can remain secondary observations, but their exact route and wording should be checked independently. | Retain Bukhari 6116; keep record pending until edition and route fields are reviewed. |

## Evidence links

- n9: https://dorar.net/h/pJgCEzSV/osoul and https://dorar.net/h/3vCXIvUG/osoul
- n10: https://dorar.net/h/QsWdQUuL/osoul
- n11: https://dorar.net/h/9ehtGiQB/osoul and https://dorar.net/h/e2izjqtc/osoul
- n12: https://dorar.net/h/pQMYre7I/osoul and https://dorar.net/h/jn6F7m24/osoul
- n13: https://dorar.net/h/VTvsz3LI/osoul and https://dorar.net/h/Q14yVqsa/osoul
- n14: https://dorar.net/h/4UgDArBS/osoul
- n15: https://dorar.net/h/rpp1S6uX/osoul
- n16: https://dorar.net/h/otlGuKMz/osoul and https://dorar.net/h/YsUk7RDs/osoul

## Required next verification

1. Check the exact printed editions and preserve source-specific matn variants.
2. Correct n11/n12 numbering only through the human-reviewed data migration.
3. Split narrator routes before displaying any grade as applying to the app's chosen route.
4. Obtain a named reviewer and review date before changing any religious content status.

**No hadith text, grade, narrator, or status was changed in this batch. Findings are recorded for review only.**

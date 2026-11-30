# Hadith source cross-check — batch 05

**Scope:** Nawawi records n25–n32 in `app/assets/hadith_v2.json`.
**Review level:** source-index and primary-text comparison. Not a scholarly authentication or human approval. All records remain pending.

| Record | Source cross-check | Finding / risk | Safe action |
|---|---|---|---|
| n25 — ذهب أهل الدثور بالأجور | Muslim 1006, Abu Dharr. | Core source/narrator match. Some grade candidates in the queue concern Abu Hurayrah or a man from Banu Tha'labah and are not automatically grades for Abu Dharr's Muslim route. | Keep Muslim 1006/Abu Dharr as the core record; separate parallel routes. |
| n26 — كل سلامى من الناس عليه صدقة | Bukhari 2707 and Muslim 1009, Abu Hurayrah. | Core source/narrator match. Bukhari 2707 gives the opening; Muslim 1009 carries the expanded wording in the app. | Preserve source-specific extents and references. |
| n27 — البر حسن الخلق / استفت قلبك | First report: Muslim 2553, al-Nawwas ibn Sam'an. Second report: Wabisah ibn Ma'bad, reported through Ahmad and al-Darimi with distinct chains. | **Two separate hadiths are merged into one record** while narrator is only al-Nawwas and takhrij is empty. The second report cannot be treated as a continuation of Muslim 2553 or inherit its grade. | Split into two independent records, each with its own narrator, text, references, and grading. This is a high-priority structural correction. |
| n28 — أوصيكم بتقوى الله والسمع والطاعة | Abu Dawud 4607, Tirmidhi 2676, Ibn Majah 42; narrator al-Irbad ibn Sariyah. | App says Tirmidhi 266, which is an incorrect number; the source index confirms 2676. Abu Dawud 4607 is a primary reference and should be explicit. | Flag the reference correction for review; preserve the different source wordings (e.g. «كل محدثة بدعة»). |
| n29 — أخبرني بعمل يدخلني الجنة | Tirmidhi 2616, Mu'adh ibn Jabal. | Core source/narrator match. Some candidate grades concern other transmitters/routes (al-Salt ibn Rashid, Abu Abdullah al-Khuza'i) and should not be applied to Mu'adh's route without route matching. | Keep Mu'adh/Tirmidhi route distinct; preserve other routes separately. |
| n30 — إن الله فرض فرائض | Abu Tha'labah al-Khushani report is indexed with Daraqutni 4/183, al-Hakim 7114, and al-Bayhaqi 20217; Shu'ayb al-Arna'ut grades it hasan through supporting routes. | App's Daraqutni page says 4/184; indexed source gives 4/183. This report is debated by route and supporting narrations; don't present one isolated isnad grade as universal. | Flag page-number discrepancy and retain the qualified «حسن بشواهده» assessment with its source/scope. |
| n31 — ازهد في الدنيا يحبك الله | Ibn Majah 4102, Sahl ibn Sa'd al-Sa'idi. | Main narrator/reference match. A Muslim 14 candidate attributed to Abu Hurayrah is unrelated to this report and should not be included as its grade. | Keep Sahl route; remove the unrelated candidate only through reviewed migration. |
| n32 — لا ضرر ولا ضرار | The Ibn Majah 2341 / Ahmad 2865 connected route is from Ibn Abbas, not Abu Sa'id. A separate Muwatta route from Yahya al-Mazini is mursal. A narration from Abu Sa'id exists as a supporting route in other sources. | App labels Abu Sa'id as sole narrator while takhrij points to Ibn Majah 2341 and Daraqutni 4/228, whose cited route is Ibn Abbas; it also mentions Malik's mursal route. The record's own grade list is empty and status unverified. | Do not silently change narrator. Split/represent the Ibn Abbas connected route, Yahya al-Mazini mursal route, and Abu Sa'id supporting route distinctly after source review. Keep unverified until then. |

## Evidence links

- n25: https://dorar.net/h/y3CMm3SQ/osoul and https://dorar.net/hadith/sharh/20089
- n26: https://dorar.net/h/u0ULOpCM/osoul
- n27: https://dorar.net/hadith/sharh/21821 and https://www.islam.museum/ar/passage/muslim-2553/
- n28: https://ar.assabile.com/hadith/tirmidhi/2676 and https://ar.assabile.com/hadith/abu-dawud/4607
- n29: https://dorar.net/h/HpjeAGO4/osoul
- n30: https://dorar.net/hadith/sharh/151568 and https://dorar.net/h/rmcurL9p?osoul=1
- n31: https://dorar.net/h/GcZuljNx?osoul=1 and https://dorar.net/h/exVUA64Y/osoul
- n32: https://dorar.net/h/WDtiOw00/osoul and https://dorar.net/h/PKPTgWgP/osoul

## Required next verification

1. Split n27 into two records before any UI treatment; preserve each hadith's independent narrator and grading.
2. Resolve n28 numbering against a selected edition (Tirmidhi 2676, not 266).
3. Keep the n30 grading qualified by route/supporting evidence.
4. Represent n32's multiple Companion and mursal routes without assigning one narrator to all.
5. Require named human review before editing texts, grades, narrators, or statuses.

**No hadith text, grade, narrator, or status was changed in this batch.**

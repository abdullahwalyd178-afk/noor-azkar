# Hadith source cross-check — batch 01

**Scope:** Nawawi records n1–n4 in `app/assets/hadith_v2.json`.
**Review level:** source-index cross-check only. This is not a scholarly authentication, sanad analysis, or human approval. The records remain pending in the review queue.

## Findings

| Record | Source cross-check | Data-quality finding | Safe action |
|---|---|---|---|
| n1 — الأعمال بالنيات | Dorar indexes the Umar report under al-Bukhari 1, Abu Dawud 2201, and Muslim 1907, with the same main wording and a slight Muslim variant. It also displays Ibn Hajar's assessment from *al-Talkhis al-Habir* 1/81: «لا يصح لها إسناد، وهو وهم». | The negative assessment is not an unrelated record: the index associates it with this hadith. Its precise scope/route and reconciliation with the well-known Sahihayn routes cannot be settled from the index snippet alone. Preserve it as a recorded scholarly disagreement; do not silently delete or normalize it. | Keep n1 disputed. Replace the current note only to clarify that the index associates the statement with this report, while route-level scope still requires checking against the printed source. |
| n2 — حديث جبريل | Dorar's source page reproduces Sahih Muslim 8 and the report's chain through Yahya ibn Ya'mar, Ibn Umar, then Umar. | The app's narrator label «عمر» is consistent with the Companion narrator of the matn, although the Muslim chain is transmitted through Ibn Umar. Keep chain-transmitter and Companion narrator distinct in the data model. | Keep the reference and narrator; add no blanket grade based on parallel routes. |
| n3 — بني الإسلام على خمس | Dorar confirms al-Bukhari 8 and Muslim 16 for the Abdullah ibn Umar report. | Two grade candidates in the queue name Abdullah ibn Abbas and Jarir ibn Abdullah, not the displayed Ibn Umar route. Those may concern parallel reports, but they are not evidence for this exact route without separate route matching. | Retain them as separate candidate-route observations; do not use them to grade the Ibn Umar record. |
| n4 — خلق الإنسان والقدر | Dorar's source pages confirm al-Bukhari 3208 and Muslim 2643, narrated by Abdullah ibn Mas'ud. The two source texts differ in wording/extent. | The app text combines wording that is represented with small differences across the two canonical sources. Daraqutni/Abu Nu'aym entries are route-specific observations, not automatically competing grades for the Bukhari route. | Preserve source-specific variants; avoid presenting a single merged matn as a verbatim quote from both books. |

## Evidence links

- n1: https://dorar.net/h/JMSYH0HB/osoul and https://dorar.net/hadith/sharh/127811
- n2: https://dorar.net/h/YOHYvbWc?alts=1 and https://dorar.net/h/N13BHAjR/osoul
- n3: https://dorar.net/h/JDqeTpYd and https://dorar.net/h/uBuD1V1P?osoul=1
- n4: https://dorar.net/h/dgTSNGBS?osoul=1 and https://dorar.net/h/PlSKZAGo?osoul=1

## Required next verification

1. Inspect the cited printed editions/pages, especially al-Talkhis al-Habir 1/81 for n1.
2. Record each sanad route independently; do not treat a shared matn as proof of a shared route.
3. Split source-specific matn variants before claiming exact quotation.
4. Have a qualified human reviewer sign off before changing any record from pending.

**No religious text, existing grade, or record status was changed by this batch.**

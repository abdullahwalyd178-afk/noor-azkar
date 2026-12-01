# Azkar source cross-check — batch 03

**Scope:** Azkar records z31–z45 in `app/assets/azkar_v2.json`.
**Review level:** Source-index and primary-text comparison only. Not scholarly authentication or human approval. All records remain pending.

| Record | Source cross-check | Finding / risk | Safe action |
|---|---|---|---|
| z31 | Abu Dawud 30; Aisha; «غفرانك» on leaving the privy | The text and occasion match Sunan Abi Dawud 30 from Aisha. The source is a short independent report and should remain distinct from the entry-time supplication z30. | Retain the concise wording and source/narrator metadata; keep exit timing distinct from the entry supplication. |
| z32 | Muslim 234; testimony after completing wudu; wording without a three-times count; Ibn Majah 469; Anas route adds three repetitions but is graded weak on the indexed page | The core testimony is supported by Muslim 234 after completing wudu, with no three-times count in that route. A separate Ibn Majah 469 route from Anas adds «ثلاث مرات» and is graded weak on the indexed page. The current record's count 1 is consistent with the Muslim route; do not import the weak route's repetition count. | Anchor the default wording to Muslim 234; store Ibn Majah 469 as a separate route/variant and keep its count/grade separate. |
| z33 | Abu Dawud 5095; Anas; exact formula when leaving home | Abu Dawud 5095 contains the exact formula and the instruction to say it when leaving the house. The indexed route is from Anas and includes the reward wording «هديت وكفيت ووقيت». The app's additional grade candidates include a mursal route; keep connected and mursal chains distinct. | Retain the text and occasion; map the connected Anas route and any mursal supporting route separately. |
| z34 | Abu Dawud 5096; Abu Malik al-Ash'ari; house-entry wording and weak grade | Abu Dawud 5096 identifies Abu Malik al-Ash'ari and includes the longer introductory phrase «اللهم إني أسألك خير المولج وخير المخرج» before the stored text. The indexed page grades it weak. The app's stored candidates record that Al-Albani later retracted the earlier positive grade and returned to weakness due to an interrupted chain; the positive grading must not be shown without this history. | Keep it disputed/weak pending specialist review; preserve the complete source wording and the grading retraction trail. Do not present the shortened text as an independently authenticated quotation. |
| z35 | Muslim 713a; mosque-entry supplication; narrator reported as Abu Humaid or Abu Usaid | The wording matches the entry half of one Muslim 713a report that also contains z36. The source itself has narrator uncertainty («عن أبي حميد أو عن أبي أسيد»); do not choose one narrator as certain without noting the uncertainty. | Link z35 and z36 to one paired mosque-entry/exit report and preserve the narrator uncertainty in the source metadata. |
| z36 | Muslim 713a; mosque-exit supplication paired with the entry formula | This is the exit half of the same Muslim 713a report as z35, not a separate independent narration. It shares the narrator uncertainty between Abu Humaid and Abu Usaid. | Keep as a separate UI action if useful, but link to the same canonical source event and preserve narrator uncertainty. |
| z37 | Bukhari 614 and parallel sources; Jabir; supplication after hearing the adhan | The core wording matches the well-known post-adhan supplication and Bukhari 614 is among the indexed primary references. The app text ends at «الذي وعدته», which is supported. Do not append «إنك لا تخلف الميعاد» automatically: the stored grading candidates explicitly identify that extra ending as anomalous in one route. | Keep the current text boundary; preserve the «إنك لا تخلف الميعاد» addition only as a separately sourced variant if a reliable exact route is established. |
| z38 | Muslim 591; Thawban; seeking forgiveness three times after prayer | The count 3 and wording «أستغفر الله» match the opening of the same Thawban report in Muslim 591 that continues with z39. The source says the Prophet sought forgiveness three times after finishing prayer. | Link z38 and z39 to one shared post-prayer narration; preserve the count 3 and source sequence. |
| z39 | Muslim 591; Thawban; «اللهم أنت السلام ومنك السلام...» follows the three istighfar | This is the continuation of the same Muslim 591 report as z38, not a separate source event. The app's text matches the main wording; retain the exact source's «تباركت يا ذا الجلال والإكرام» form. | Link to z38's canonical narration and retain the ordering after three istighfar. |
| z40 | Muslim 597; Abu Hurayrah; 33 tasbih, 33 tahmid, 33 takbir, then tahlil to complete 100 | The post-prayer formula and its 33/33/33 plus final tahlil sequence match Muslim 597 from Abu Hurayrah. A separate variant with takbir 34 belongs to Ka'b ibn Ujrah/Muslim 596 and should not be merged into this Abu Hurayrah route. | Keep the 33/33/33 plus final tahlil version tied to Muslim 597; store the 34-takbir version as a distinct route/variant. |
| z41 | Abu Umamah report; Ayat al-Kursi after every obligatory prayer; Nasa'i and Ibn Hibban references | The exact formula is attributed to Abu Umamah and cited from Nasa'i's Amal al-Yawm wa al-Laylah and Ibn Hibban. The app's grading candidates record genuine scholarly disagreement: some authenticate it while Ibn Uthaymin expresses reservation. This is not equivalent to the unanimously established Quranic text; the virtue report itself remains a disputed hadith requiring route review. | Keep the verse text independently verified as Quran 2:255 and show the post-prayer virtue report with its grading disagreement; do not erase the dissenting assessment. |
| z42 | Abu Dawud 1523; Uqbah ibn Amir; reciting al-Mu'awwidhat after every prayer; Indexed source note for Abu Dawud 1523 and Nasa'i 1336 | Abu Dawud 1523 from Uqbah ibn Amir commands recitation of «المعوذات» after every prayer. The app's expanded display as al-Ikhlas plus al-Falaq and al-Nas is consistent with the conventional three-surah identification; count 1 is not contradicted by this report. | Keep the three surahs grouped as one after-prayer practice and retain Uqbah ibn Amir/Abu Dawud 1523 as the primary route. |
| z43 | Abu Dawud 3767; Aisha; saying Bismillah before eating and if forgotten, «بسم الله أوله وآخره» | The two-part wording matches Abu Dawud 3767 from Aisha: mention Allah's name at the beginning, and if forgotten, say «بسم الله أوله وآخره». The hadith's chain includes Umm Kulthum through a woman from the group; the app's stored grades vary across scholars and parallel routes. | Preserve the conditional structure exactly; do not present «بسم الله أوله وآخره» as a routine second phrase when the opening was not forgotten. |
| z44 | Tirmidhi 3458; Sahl ibn Mu'adh from his father; supplication after finishing food; Tirmidhi says hasan gharib | The wording and after-food occasion match Tirmidhi 3458 from Mu'adh ibn Anas through his son Sahl. Tirmidhi explicitly grades it hasan gharib; the app also records a weakness comment concerning Abu Marhum, so preserve the grading discussion rather than flattening it. | Keep the text and count 1; map the Tirmidhi route and each scholar's grading separately. |
| z45 | Muslim 1342; Ibn Umar; travel supplication and three takbirs when mounting | The travel supplication matches Muslim 1342 from Ibn Umar, including three takbirs before the text. The source adds a separate return-from-travel ending («آيبون تائبون عابدون لربنا حامدون»); its absence from this outbound travel item is not an omission if the app models the return formula separately. | Retain the outbound wording and three takbirs; create a distinct return-from-travel variant only if the app supports that separate occasion. |

## Evidence links

- **z31:** https://sunnah.com/urn/800300
- **z32:** https://sunnah.com/bulugh:57 ; https://sunnah.com/ibnmajah/1
- **z33:** https://sunnah.com/search?page=2&q=%D8%A8%D8%B3%D9%85+%D8%A7%D9%84%D9%84%D9%87+%D9%85%D8%AC%D8%B1%D8%A7%D9%87%D8%A7+%D9%88%D9%85%D8%B1%D8%B3%D8%A7%D9%87%D8%A7
- **z34:** https://sunnah.com/search?q=%D8%A8%D8%B3%D9%85%20%D8%A7%D9%84%D9%84%D9%87%20%D9%88%D9%84%D8%AC%D9%86%D8%A7%20%D9%88%D8%A8%D8%B3%D9%85%20%D8%A7%D9%84%D9%84%D9%87%20%D8%AE%D8%B1%D8%AC%D9%86%D8%A7
- **z35:** https://sunnah.com/muslim:713a
- **z36:** https://sunnah.com/muslim:713a
- **z37:** https://sunnah.com/bulugh/2/67
- **z38:** https://sunnah.com/bulugh/2/216
- **z39:** https://sunnah.com/bulugh/2/216
- **z40:** https://sunnah.com/bulugh/2/217
- **z41:** https://sunnah.com/bulugh/2/220
- **z42:** https://sunnah.com/abudawud/8 ; https://sunnah.com/virtues
- **z43:** https://sunnah.com/abudawud:3767
- **z44:** https://sunnah.com/tirmidhi:3458
- **z45:** https://sunnah.com/muslim/15/479

## Priority issues

1. **z32:** Muslim 234 supports the post-wudu testimony without a three-times count; Ibn Majah 469 has a separate weak route with the added count.
2. **z34:** Abu Dawud 5096 is weak in the indexed assessment; the positive Al-Albani grading was later retracted because of the chain's disconnection.
3. **z35–z36:** one paired Muslim 713a report, with narrator uncertainty between Abu Humaid and Abu Usaid.
4. **z38–z39:** one Thawban report in Muslim 591; z39 follows the three istighfar.
5. **z40:** the app's 33/33/33 plus tahlil variant is Muslim 597; the 34-takbir variant belongs to a different route.
6. **z41:** the Quranic verse is certain, but the virtue report for reciting it after obligatory prayers has recorded scholarly disagreement.
7. **z43:** the final «بسم الله أوله وآخره» is conditional on forgetting the initial basmala.
8. **z45:** Muslim 1342 includes a separate return-from-travel addition; keep that as a distinct occasion.

## Required next verification

- Preserve one canonical source event for paired records.
- Separate source-specific counts, wordings, and narrators.
- Keep the Quranic text distinct from the hadith that states a particular virtue.
- Keep conditional wording and occasions explicit in the UI.
- Require a named qualified reviewer before changing text, narrator, grade, attribution, count, or status.

**No Azkar wording, narrator, grade, repetition count, or status was changed in this batch.**

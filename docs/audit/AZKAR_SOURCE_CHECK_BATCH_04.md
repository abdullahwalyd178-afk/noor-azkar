# Azkar source cross-check — batch 04

**Scope:** Azkar records z46–z60 in `app/assets/azkar_v2.json`.
**Review level:** Source-index and primary-text comparison only. Not scholarly authentication or human approval. All records remain pending.

| Record | Source cross-check | Finding / risk | Safe action |
|---|---|---|---|
| z46 | Muslim 2708a; Khawlah bint Hakim; supplication when alighting at a place | This is the correctly scoped travel/stopping-place use of the same formula recorded in z22. The source supports saying it when alighting at a place, once; z22 currently duplicates the wording in the morning/evening category with count 3, which the cited Muslim route does not establish. | Use z46 as the canonical place/travel-context item; reconcile z22 as a duplicate and remove unsupported morning/evening/count metadata only after human review. |
| z47 | Bukhari 6346; Ibn Abbas; distress supplication; Muslim 2730a; Ibn Abbas; same distress supplication | The text matches Bukhari 6346 and Muslim 2730a from Ibn Abbas and is explicitly said at times of distress. The wording variants in the two collections should be retained, including the source-specific connective wording. | Keep it categorized as distress supplication, not as a fixed daily formula; map Bukhari and Muslim routes separately. |
| z48 | Bukhari 6369; Anas ibn Malik; exact supplication against worry, grief, incapacity, laziness, cowardice, miserliness, debt and domination | The text matches Bukhari 6369 from Anas. The source describes the Prophet regularly saying it, but does not set a count or restrict it to a morning/evening time window. | Keep count 1 as a single display action, but do not imply a prescribed repetition count or time-specific morning/evening schedule. |
| z49 | Tirmidhi 3505; Sa'd ibn Abi Waqqas; supplication of Dhun-Nun | The wording matches Tirmidhi 3505, which identifies it as the supplication of Dhun-Nun and reports its use in supplication. It is not tied to a fixed time of day; the stored grading candidates concern multiple routes and should remain separately mapped. | Keep it as a general supplication; do not attach a morning/evening schedule or fixed repetition count. |
| z50 | Tirmidhi 3513; Aisha; supplication for Laylat al-Qadr; Tirmidhi grades it hasan sahih; Bulugh al-Maram's reference to Tirmidhi 3513 and related sources | The occasion is specifically Laylat al-Qadr, based on Aisha's question about what to say when she knows which night it is. Tirmidhi's wording includes «كريم» in one version, while the app's stored text omits it; this is a source wording variant, not grounds to silently insert or delete the word. | Label the occasion as Laylat al-Qadr and preserve the exact wording variant with its source; do not imply this is a daily general formula. |
| z51 | Tirmidhi 3522; Umm Salamah; Prophet frequently made this supplication; graded hasan | Tirmidhi 3522 from Umm Salamah says this was among the Prophet's most frequent supplications; it is not assigned a fixed daily time or repetition count. Other routes, including Anas, are separate source paths. | Keep it as a general supplication and preserve the narrator/source for each route; avoid presenting it as a timed morning/evening dhikr. |
| z52 | Muslim 2721a; Abdullah ibn Mas'ud; exact supplication | The wording matches Sahih Muslim 2721a from Abdullah ibn Mas'ud. The source says the Prophet used to supplicate with it, but does not specify a fixed time or repetition count. | Keep as a general supplication; preserve the exact Muslim wording and narrator. |
| z53 | Muslim 2720; Abu Hurayrah; exact supplication for religion, worldly life and hereafter | The text matches Sahih Muslim 2720 from Abu Hurayrah. It is a general Prophetic supplication; no fixed count or time window is specified in this source. | Keep as a general supplication with one display repetition; do not add a daily schedule. |
| z54 | Muslim 483; Abu Hurayrah; exact wording used while prostrating | The wording matches Muslim 483 from Abu Hurayrah, but the source context is explicitly prostration in prayer («كان يقول في سجوده»). The current record is categorized as a general dua and omits this context. | Preserve the exact text and add the prostration context to the occasion metadata; do not detach it from its source context without a separate route. |
| z55 | Ibn Majah 925; Umm Salamah; said after the Fajr prayer salam; Hisn al-Muslim 95; morning version and references to Ibn Majah 925 | The text is explicitly said after the Prophet completed the Fajr prayer, narrated from Umm Salamah in Ibn Majah 925. It is not merely a generic supplication; its occasion is a specific post-Fajr practice. The route contains an unnamed client of Umm Salamah in the chain, and grading should be tied to that chain. | Set the occasion to after Fajr (not an unrestricted daily dua) and retain the route's chain details and grading. |
| z56 | Abu Dawud 1522; Mu'adh; instruction to say this after every prayer | The text matches Abu Dawud 1522. The report is specifically an instruction to Mu'adh to say it after every prayer; the current general dua category does not express that occasion. | Set the occasion to after every obligatory prayer and preserve the direct instruction/route; do not list it as an untimed generic dua. |
| z57 | Abu Dawud 792; wording is spoken by a man during prayer after tashahhud; Nasa'i 5521; a separate report recommends asking for Paradise and seeking refuge from Fire three times | Abu Dawud 792 places this phrase inside the man's supplication during prayer after tashahhud; it does not prescribe it as an untimed standalone dhikr. A separate Nasa'i 5521 report instructs asking for Paradise and seeking refuge from Hell three times, but its wording and report structure are not identical. Do not transfer the three-times count from that separate report to this record. | Keep the prayer context attached to Abu Dawud 792; store the Nasa'i three-times report separately if the app wants to include it. |
| z58 | Mustadrak al-Hakim 6539; Busr ibn Abi Arta'ah route; source chain includes Yazid ibn Ubaydah; Narrator index shows Yazid ibn Abi Yazid as unknown status in a related route | The app's own grading data records this report as weak in Al-Albani's al-Silsilah al-Da'ifah and Da'if al-Jami', while Ibn Hibban's inclusion is not sufficient to erase the chain criticism. The available indexed route has narrator-level concerns and needs specialist chain review. | Keep it disputed/weak and pending; do not display it as an established Sunnah until the exact route and narrator criticism are resolved. |
| z59 | Ibn Hibban 974; Anas; wording «اللهم لا سهل إلا ما جعلته سهلا...» | The wording matches Ibn Hibban 974 from Anas. The source does not specify a particular occasion or repetition count; the stored source list also includes several grading assessments and should be route-mapped. | Keep it as a general supplication for ease; do not attach a fixed event or time schedule. |
| z60 | Abu Dawud 5090; Abu Bakrah route; «دعوات المكروب» formula | This is the distress-supplication ending of the same Abu Dawud 5090 report that contains z9 and z10. It is narrated in the same composite report, with a route-specific introduction («دعوات المكروب»). The record is correctly a separate phrase for display but should not be treated as an independent source event. | Link z60 to the canonical Abu Dawud 5090 event shared with z9/z10; preserve the route and do not invent a repetition count. |

## Evidence links

- **z46:** https://sunnah.com/muslim/48/72
- **z47:** https://sunnah.com/bukhari/80/43 ; https://sunnah.com/muslim/48
- **z48:** https://sunnah.com/bukhari/80/66
- **z49:** https://sunnah.com/tirmidhi/48/136
- **z50:** https://sunnah.com/tirmidhi:3513 ; https://sunnah.com/urn/2108530
- **z51:** https://sunnah.com/search?q=%D9%8A%D8%A7%20%D9%85%D9%82%D9%84%D8%A8%20%D8%A7%D9%84%D9%82%D9%84%D9%88%D8%A8%20%D8%AB%D8%A8%D8%AA%20%D9%82%D9%84%D8%A8%D9%8A%20%D8%B9%D9%84%D9%89%20%D8%AF%D9%8A%D9%86%D9%83
- **z52:** https://sunnah.com/muslim:2721a
- **z53:** https://sunnah.com/muslim/48
- **z54:** https://sunnah.com/muslim/4
- **z55:** https://sunnah.com/ibnmajah/5/123 ; https://sunnah.com/hisn/96
- **z56:** https://sunnah.com/abudawud/8
- **z57:** https://sunnah.com/abudawud:792 ; https://sunnah.com/nasai/50
- **z58:** https://sunnah.com/urn/6865390 ; https://sunnah.com/narrator/33946
- **z59:** https://sunnah.com/ibnhibban:974
- **z60:** https://sunnah.com/abudawud/43/318

## Priority issues

1. **z22/z46:** duplicate wording and same Muslim 2708 source. z46 is the correct place/travel context; z22's morning/evening category and count 3 are unsupported by that cited route.
2. **z9/z10/z60:** all three phrases belong to one composite Abu Dawud 5090 report from Abu Bakrah; link them as one source event while keeping separate display phrases.
3. **z50:** the occasion is Laylat al-Qadr, not a daily general formula; Tirmidhi 3513 has a wording variant including «كريم».
4. **z54:** Muslim 483 places this supplication in prostration, not as an untimed general dua.
5. **z55:** Ibn Majah 925 places this supplication immediately after the Fajr prayer.
6. **z56:** Abu Dawud 1522 places this supplication after every prayer.
7. **z57:** Abu Dawud 792 places the phrase inside prayer after tashahhud; Nasa'i 5521's three-times request is a separate report and must not be merged.
8. **z58:** grading and narrator-chain concerns remain; do not present as established without specialist review.

## Required next verification

- Deduplicate repeated phrases by canonical source event while preserving separate contexts.
- Keep time-specific, prayer-specific, travel-specific, and general supplications distinct.
- Never transfer a repetition count or grade from a parallel but non-identical route.
- Require a named qualified reviewer before changing text, narrator, grade, attribution, count, or status.

**No Azkar wording, narrator, grade, repetition count, or status was changed in this batch.**

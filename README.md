# نور الأذكار / Noor Azkar

Offline Android app (Java, no libraries): azkar with counters and sources, 82 hadiths (40 Nawawi + 40 Qudsi, plus 2 extra entries) with scholar grades, tasbeeh, reminders, widget, prayer times, search, favorites.

## Layout
- `app/` Android source (`src`, `res`, `assets`, `AndroidManifest.xml`).
- `app/assets/hadith_v2.json`, `azkar_v2.json`: content database (see data notes below).
- `data/` scripts that built the database (Dorar API matching, Quran check).
- `tests/` data tests and prayer-time test.
- `build.sh VERSION_CODE VERSION_NAME`: build with JDK 17 + Android SDK (platform 34, build-tools 34). Set `KS_PASS`. The signing key is NOT in this repo: to update an installed copy you must sign with the original key.

## Data honesty
- Hadith text: fawazahmed0/hadith-api (ara-nawawi, ara-qudsi). Grades: dorar.net API, matched automatically by the first words of the text; a matched grade may belong to another wording or route.
- Azkar text was typed from memory. Counts come from the known hadith wording and are NOT machine-verified. Items without a matched source show as unverified.
- Quran verses: checked against api.alquran.cloud.
- Topic tags are keyword-based guesses.
- Not tested on a device.

## Tests
`python3 tests/test_data.py` (run from `data/`: the test reads `hadith_v2.json` in the current directory) and `bash tests/test_prayer.sh`.

## Needs human review before relying on it (unverified)
- Every azkar count (e.g. 7, 10, 100) and the azkar texts themselves: written from memory, counts not checked against a source. A second AI review (Gemini) was inconclusive and changed nothing.
- Azkar and hadith grades: shown as returned by Dorar for text that begins the same way. They can belong to a different wording or chain. 20 azkar and 18 hadith carry a warning because some scholar weakened some wording.
- Hadith that failed matching: Nawawi 32, Qudsi 26 and 27 show as unverified.
- Qudsi 20 is a prophetic (not qudsi) hadith; Qudsi 13 and 14 may be misclassified.
- Topic tags are keyword guesses; hadith terminology definitions are brief and self-written.
- Not included: hadith explanation (sharh), audio. Prayer times are computed offline (Egyptian Authority method) and may differ from the official table by a minute or two.

## الصلاة على النبي ﷺ (Salawat counter)
Three formulas, all checked against the Arabic text of Sahih al-Bukhari (3370, 6357, 3369) from hadith-api (fawazahmed0), plus Quran 33:56 (api.alquran.cloud) and the hadith of Abu Hurayra (Jami at-Tirmidhi 485, "whoever sends one salat upon me..."). No other fadl is claimed. Counter is offline, daily/7-day/total stats are stored locally. Not tested on a device.

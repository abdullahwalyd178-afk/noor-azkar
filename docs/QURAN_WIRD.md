# Quran text and the daily wird

## Where the text comes from

| | |
|---|---|
| Text | Tanzil Quran Text, Uthmani (rasm), version 1.1 |
| Copyright | (C) 2007-2021 Tanzil Project |
| Licence | Creative Commons Attribution 3.0 (CC BY 3.0) |
| Terms | verbatim copies only; changing the text is not allowed; attribution required |
| Project page | https://tanzil.net (licence text: https://tanzil.net/docs/text_license) |
| Copy used | `https://api.alquran.cloud/v1/quran/quran-uthmani` (edition `quran-uthmani`), fetched 2026-11-30, sha256 `0df03e1d6da4fc813820...` of the downloaded JSON |
| Surah list | `https://api.alquran.cloud/v1/surah`, fetched 2026-11-30, sha256 `9eabbbdc27f9d37acdf7...` |
| Second source | `https://api.quran.com/api/v4/quran/verses/uthmani_simple` (King Fahd Complex based), fetched 2026-11-30, sha256 `8bc44123b6d5ac96016c...` |

The full sha256 values are in `data/build_quran.py` output and in the commit that added the asset; the source files
themselves are not committed (they are re-downloadable and the asset hash below pins the result).

`app/assets/quran_uthmani.txt` sha256: `e4fb9a2d3f3eb63f016023c7a30fa1782ced1bbfce281605233b4e2006b1a87f`

## What was done to the source, and what was not

Only two display-neutral steps, both reproducible with `data/build_quran.py`:

1. The invisible BOM (U+FEFF) that the source leaves at the start of some ayat is removed.
2. In this edition the basmala is glued to the front of ayah 1 in the 112 surahs that open with it. It is written on its
   own header line (`#b|surah|basmala`) and the ayah keeps the rest. Header + ayah rebuilds the source string exactly,
   and the test checks that the stored basmala is character-for-character the 1:1 text.

No diacritic, letter, pause mark or word was changed, added or removed. Nothing was "corrected". The app shows the
surah heading and the basmala as a header, then the ayat, each ending with ۝ and its number.

## File format

```
#s|2|البَقَرَةِ                       surah name
#b|2|بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ   the surah's basmala (when it has one)
2|1|2|1|ٱل...                          surah|ayah|page|juz|text
```

`page` is the Madinah mushaf page (1-604), `juz` is 1-30, both from the same source.

## Verification (all offline, run by CI)

`python3 tests/test_quran_wird.py`
* 114 surahs, 6236 ayat, 604 pages, 30 juz, the standard number of ayat per surah, and known page starts
  (2:2, 3:50, 4:77, 18:293, 19:305, 36:440, 55:531, 67:562, 78:582, 112:604).
* The asset hash is pinned, so any change to the text fails the build until it is reviewed.
* Every ayah is compared with the independent second text on its consonant skeleton (marks, alef/yaa/waw variants
  normalised). 6236/6236 match.
* The licence and attribution header must be present.

`bash tests/test_wird.sh` runs the real Java classes (`QuranIndex`, `WirdPlan`, `WirdProgress`) against the same asset:
counts, page starts, surah names, the basmala reconstruction, contiguous and near-equal parts, wrap at the end.

**Not verified:** this is a programmatic check, not a scholarly review or a page-by-page comparison with a printed
mushaf. A second text can share a script convention with the first, so agreement is strong evidence, not proof. Anyone
using the app for recitation should confirm against their own mushaf.

## How the wird works

* The plan is page based, like the mushaf: you choose how many days to finish (default 30) and the app works out the
  pages per day (604 / days, rounded up), starting from the page you choose (first page, a surah, a page number, or a
  bookmark).
* The day's pages are split into contiguous parts of near-equal length (default 4). A part never splits an ayah.
* Each part has three states: قرأته (read), لسه مقرأتش (not yet), مشغول (busy). "مشغول" does not lose the part: it stays
  in place, is shown again, and the reminder is repeated after 90 minutes.
* The start advances to the next pages only when every part of the day is read. Otherwise the same portion stays.
  After page 604 the plan wraps to page 1 and counts a khatma. No points, no streaks.
* Progress is stored per day in the app's preferences; nothing leaves the phone.

## Reminders

* Wird reminders at the times you set (default 06:30, 15:00, 21:30), prayer notifications per prayer, an optional
  after-prayer azkar reminder N minutes later, and an evening fasting reminder (Monday/Thursday, the white days 13-15,
  Arafah 9 Dhul-Hijjah, Ashura 10 Muharram; the two Eids and the days of Tashreeq are never suggested).
* All alarms use `setAndAllowWhileIdle`: they are not exact and can arrive a few minutes late (Doze). The app does not
  request the exact-alarm permission.
* The Hijri date is **calculated** with the arithmetic (tabular) Islamic calendar, so a date can differ by a day from
  local sighting and from the Umm al-Qura calendar. The app says this where it shows a Hijri date. It is a reminder,
  not a religious ruling.
* Quiet mode suppresses both the popup and the notifications inside the windows you set.

## Prayer times from the phone's location

The prayer times are still computed on the device with `PrayerCalc` (no network). A "use my location" button takes a
one-shot fix from the platform LocationManager (GPS/network provider, no Play Services) and stores the coordinates;
the calculation method is then picked from the coordinates (Egypt -> Egyptian General Authority of Survey, Saudi Arabia
-> Umm al-Qura, elsewhere MWL) and can be overridden by hand. The time zone used is the phone's own zone for
coordinates, and the city's zone when a city is selected. Location permission is requested only when the button is
pressed; the app has no INTERNET permission.

# Prayer calculation methods

Code: `app/src/com/abdullah/unlockpic/PrayerCalc.java` (pure Java, testable on a plain JDK), used by `PrayerTimes.java` and the two screens. Formulas: low-precision solar position as described by praytimes.org (declination, equation of time), iterated 4 times.

## Methods
| Method | Fajr | Isha | Used by default for |
|---|---|---|---|
| Egyptian General Authority of Survey (`M_EGYPT`) | 19.5 deg | 17.5 deg | the 9 Egyptian cities and manual coordinates |
| Umm al-Qura (`M_UMM_AL_QURA`) | 18.5 deg | 90 min after Maghrib | Makkah, Madinah, Riyadh |
| Muslim World League (`M_MWL`) | 18 deg | 17 deg | selectable only |

Common: sunrise/sunset at 0.833 deg below the horizon, Asr with shadow factor 1 (Shafi/majority), Dhuhr at solar noon. Umm al-Qura's fixed 120 minutes of Isha in Ramadan is **not** implemented (the 90-minute rule is used all year); this can make Isha up to 30 minutes earlier than the Umm al-Qura calendar in Ramadan. The user can pick the method in the prayer screen (setting key `pmethod`, new; -1 = automatic by city).

## Time zones
Each city has a zone id (`PrayerTimes.ZONE`): Egyptian cities `Africa/Cairo`, Saudi cities `Asia/Riyadh`. The date is the city's local date and the UTC offset is read for that date (`PrayerCalc.offsetHours`), so daylight saving follows the JDK/Android tz database. The phone's zone is not used for a selected city. **Manual coordinates have no known zone: the phone's zone is used and the screen says so.**

## High latitudes
`HL_ANGLE_BASED` (praytimes.org "angle based"): Fajr/Isha are limited to angle/60 of the night. Adjusted times are flagged (`F_ADJUSTED`) and the screen marks them with `*`. Without adjustment, impossible geometry returns NaN, never a clamped plausible time. Sunrise/Maghrib that do not exist (midnight sun, polar night) are `F_UNDEFINED` and shown as "غير متاح". `acos` arguments outside [-1, 1] are no longer clamped.

## Next prayer
`PrayerCalc.next` returns Fajr, Dhuhr, Asr, Maghrib or Isha, never sunrise. After Isha it returns tomorrow's Fajr (computed for tomorrow's date and offset). Around midnight it uses the city's local date.

## Validation

`PrayerCalc.compute` now rejects impossible Gregorian dates (for example, 30 February), not just out-of-range month/day numbers. `computeIn` and `offsetHours` reject empty or unknown IANA timezone IDs instead of silently accepting `TimeZone.getTimeZone`'s fallback to GMT. These checks are covered by plain-JDK regression cases.

Reference: https://api.aladhan.com (methods 5 Egyptian, 4 Umm al-Qura, 3 MWL; `latitudeAdjustmentMethod=3` for high latitudes), captured 2026-11-30 in `tests/prayer_reference.tsv`: Cairo, Giza, Alexandria (Egyptian), Makkah, Madinah, Riyadh (Umm al-Qura), London (MWL, high latitude) on 7 dates each for the Saudi/Egyptian cities, including both sides of the Egypt DST changes. Tolerance: 2 minutes (3 above 50 N where the low-precision formula drifts). Aladhan is a reference implementation, **not an official timetable**; it was not compared to any official calendar. Tromso (polar) was excluded from the comparison because the reference returned meaningless identical times; polar behaviour is tested for "undefined, not clamped" instead.

Test results: see `docs/BUILD_AND_TESTING.md`. Known limits: low-precision sun model (about 1-3 min error), no elevation correction, no Ramadan Isha rule, tz database comes from the JDK/device (Egypt DST rules need an up-to-date tzdata).

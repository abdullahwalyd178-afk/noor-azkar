# What uses the network, and what stays offline

The owner approved network access in this version. It is used only for optional extras; the core of the app
(azkar, hadith, the Quran text, prayer-time calculation, the wird plan, tasbih, bookmarks) works with no connection.

| Feature | Endpoint | Needs network? | Notes |
|---|---|---|---|
| Recitation audio | `https://cdn.islamic.network/quran/audio/128/ar.alafasy/<ayah>.mp3` | yes, when you press play | One file per ayah, streamed by `MediaPlayer`. Reciter: Mishary Rashid al-Afasy, 128 kbps. The CDN is Islamic Network's free service; **I did not verify the terms of use for the recordings**, so treat this as a convenience link, not a licensed asset. Nothing is stored on the device. |
| Place name from coordinates | Android `Geocoder` | yes (falls back offline) | The platform Geocoder resolves the coordinates to a city name. Without a network, `Geo.nearest()` picks the closest city from a bundled list of 24 Egyptian and Saudi cities and says so. |
| Update | `https://api.github.com/repos/abdullahwalyd178-afk/noor-azkar/releases/latest` | yes (check on open, at most once every 12h; download only when you press) | Reads the newest GitHub Release tag and its `.apk` asset, compares the number with the installed `versionCode`, downloads the APK into the app's own folder and opens the Android installer on it. The install itself is always confirmed by the user. Details: `docs/UPDATES.md`. |
| Prayer times | none | no | `PrayerCalc` computes everything on the device. The location fix comes from the platform `LocationManager`. |
| Quran text, azkar, hadith | none | no | Bundled assets (see docs/QURAN_WIRD.md for the Quran text licence). |

No API keys, accounts or personal data are sent anywhere. The app declares `INTERNET`, `ACCESS_NETWORK_STATE`,
`REQUEST_INSTALL_PACKAGES` (to hand a downloaded update to the Android installer), `SCHEDULE_EXACT_ALARM`,
`USE_FULL_SCREEN_INTENT` and location permissions.

## Real alarms

The Friday Surat al-Kahf reminder (and any reminder when "كل التذكيرات تبقى منبّه حقيقي" is on) is scheduled with
`AlarmManager.setAlarmClock`, which is exact, survives Doze and shows the alarm icon in the status bar. When it fires,
`RingService` plays a generated tone on `STREAM_ALARM` (so it sounds even when notification sound is off) and vibrates,
and a full-screen `AlarmActivity` offers dismiss and a 10-minute snooze. The other reminders stay ordinary
notifications unless the alarm switch is on.

`setAlarmClock` needs the `SCHEDULE_EXACT_ALARM` permission on Android 12+; on a device that withholds it, the code
falls back to `setAndAllowWhileIdle` (inexact) instead of crashing.

## Friday Surat al-Kahf

The surah text comes from the same bundled Tanzil Uthmani asset as the wird, unmodified. It is shown in chunks of ten
ayat; "وقفت هنا" saves the chunk, "تم، اللي بعده" moves on, and "خلصت السورة" marks the day done (which stops the
rings until the next Friday). While the day is not marked done, the alarm repeats every three hours, with the last one
before 21:00.

## Limits

* Nothing here was run on a device or emulator: the alarm screen, the ringtone on the alarm stream, the audio playback,
  the Geocoder, the update download and the installer hand-off are compile-checked and unit-tested only
  where the logic is pure Java (`ReleaseInfo`).
* A tone generated on the device is not a recorded adhan; it is a plain alarm beep.

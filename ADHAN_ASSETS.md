# Adhan audio assets (42 files)

Source: branch `data/salatuk-import`, under `app/assets/adhans/` (dirs `haramayn`,
`maghrebi`, `standard`, `reminders`). Target on this branch: the same paths,
`app/assets/adhans/...`. The audio is NOT in this staging dir (binary files are
uploaded by the parent via browser later). Code handles missing assets gracefully:
`AdhanService` falls back to the `RingService` beep when a clip is missing or
unplayable, so the APK works (with beep instead of adhan) until the files land.

## Verification note

Branch-verified via the GitHub tree pages: `app/assets/adhans/` holds the 4 dirs
(`haramayn`, `maghrebi`, `standard`, `reminders`); `reminders/` holds all 18 files
below, verbatim (including the `iqama_nabwai_full.ogg` spelling); `haramayn/01/`
holds the 4 expected files. The remaining 20 files (`haramayn/02`,
`maghrebi/01|02`, `standard/01|02`) follow the identical pattern and are confirmed
via the local push-ready copies plus `AdhanPlan.playlistFor` — the parent should
still confirm those 5 dirs when uploading.

## Files used by the adhan playlist (24)

Only these 24 are referenced by `AdhanPlan.playlistFor`. For each style and each
voice (01 / 02): one Fajr file + three segments for other prayers.

### haramayn (8)

- `app/assets/adhans/haramayn/01/01-debut.ogg`
- `app/assets/adhans/haramayn/01/01-milieu.ogg`
- `app/assets/adhans/haramayn/01/01-fin.ogg`
- `app/assets/adhans/haramayn/01/01-fajr.ogg`
- `app/assets/adhans/haramayn/02/02-debut.ogg`
- `app/assets/adhans/haramayn/02/02-milieu.ogg`
- `app/assets/adhans/haramayn/02/02-fin.ogg`
- `app/assets/adhans/haramayn/02/02-fajr.ogg`

### maghrebi (8)

- `app/assets/adhans/maghrebi/01/01-debut.ogg`
- `app/assets/adhans/maghrebi/01/01-milieu.ogg`
- `app/assets/adhans/maghrebi/01/01-fin.ogg`
- `app/assets/adhans/maghrebi/01/01-fajr.ogg`
- `app/assets/adhans/maghrebi/02/02-debut.ogg`
- `app/assets/adhans/maghrebi/02/02-milieu.ogg`
- `app/assets/adhans/maghrebi/02/02-fin.ogg`
- `app/assets/adhans/maghrebi/02/02-fajr.ogg`

### standard (8)

- `app/assets/adhans/standard/01/01-debut.ogg`
- `app/assets/adhans/standard/01/01-milieu.ogg`
- `app/assets/adhans/standard/01/01-fin.ogg`
- `app/assets/adhans/standard/01/01-fajr.ogg`
- `app/assets/adhans/standard/02/02-debut.ogg`
- `app/assets/adhans/standard/02/02-milieu.ogg`
- `app/assets/adhans/standard/02/02-fin.ogg`
- `app/assets/adhans/standard/02/02-fajr.ogg`

## Extra Salatuk files, NOT used by the adhan playlist (18)

Under `app/assets/adhans/reminders/`. No code in this feature references them
(iqama recordings and ringtone/bird sounds from the Salatuk set). Copy them anyway
with the rest of the tree so the branch stays complete; they are candidates for a
future iqama/ringtone option, not for this feature.

- `app/assets/adhans/reminders/02_default_shahada.m4a`
- `app/assets/adhans/reminders/03_default_7ay3alaSalah.m4a`
- `app/assets/adhans/reminders/05_makkah_shahada.m4a`
- `app/assets/adhans/reminders/06_makkah_7ay3alaSalah.m4a`
- `app/assets/adhans/reminders/08_madina_shahada.m4a`
- `app/assets/adhans/reminders/09_madina_7ay3alaSalah.m4a`
- `app/assets/adhans/reminders/13_bird_1.m4a`
- `app/assets/adhans/reminders/14_bird_2.m4a`
- `app/assets/adhans/reminders/15_bird_3.m4a`
- `app/assets/adhans/reminders/16_ringtone.m4a`
- `app/assets/adhans/reminders/17_bird_long_1.ogg`
- `app/assets/adhans/reminders/18_bird_long_2.ogg`
- `app/assets/adhans/reminders/19_bird_long_3.ogg`
- `app/assets/adhans/reminders/20_ringtone_long.ogg`
- `app/assets/adhans/reminders/iqama_haram_full.ogg`
- `app/assets/adhans/reminders/iqama_haram_short.ogg`
- `app/assets/adhans/reminders/iqama_nabawi_short.ogg`
- `app/assets/adhans/reminders/iqama_nabwai_full.ogg`

Note the last two filenames as they are on disk (including the `nabwai` spelling
in `iqama_nabwai_full.ogg` — keep it verbatim; do not "fix" it when copying).

## Local staging copies (checked, not copied)

`~/workspace/noor-azkar-apk2/push-ready/data/salatuk/audio/adhans/` exists and
contains exactly the same 42 files in the same layout (`haramayn/01|02`,
`maghrebi/01|02`, `standard/01|02`, `reminders/` with the 18 files above).
These are the source copies for the parent's upload: copy
`data/salatuk/audio/adhans/*` → `app/assets/adhans/` on the feature branch.

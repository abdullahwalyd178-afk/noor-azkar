# Salatuk data — `data/salatuk/`

Data extracted from the **Salatuk** prayer-times app
(package `com.masarat.salati`, version **3.7.73**, code 438, by MASARAT APP),
from the APK the repo owner supplied (`base_0_mdbe.apk`, 34.2 MB).
Staged 30 Nov 2026. Main branch untouched; nothing merged.

Salatuk is a prayer-times / Qibla / adhan app — **not** an azkar or hadith
app. There are no azkar/hadith tables and no Quran text in this APK.
The only dhikr-like content is the 21 short `prayer_events` messages
(morning/evening adhkar tied to prayer times) and the 59 Islamic
`day_events` (Hijri occasions). See `database/prayer_events.json` and
`database/day_events.json`.

## Layout

| Path | What it is | Size |
|---|---|---|
| `app-identity.json` | App name, package, version, APK/DB hashes | — |
| `database/SalatukDB.db.gz` | **Binary** SQLite DB (user version 151), gzipped. Gunzip to get the full 26.5 MB `SalatukDB.db` (SHA-256 `3fd4562be6c4d056ba5cde57eeb41571dea6eae97e2f733f1ff08a37e77e6bd7`). Stored gzipped because GitHub's web upload caps at 25 MB/file. | 10.1 MB |
| `database/schema.sql` | Full DB schema (text) | — |
| `database/countries.json` | 251 countries (EN/AR/FR names, calc method) | — |
| `database/cities-summary.json` | Per-country city counts + 10-row Egypt sample. Full 218,034-row cities table lives only in the .db (a CSV export is 20.7 MB). | — |
| `database/day_events.json` | 59 Hijri occasions (AR/EN/FR) | — |
| `database/prayer_events.json` | 21 prayer-time reminder messages (AR/EN/FR) | — |
| `database/zone.json` | 416 time zones | — |
| `database/qibla.json` | 112 Qibla rows | — |
| `database/staticprayertimes.csv` | 20,862 precomputed prayer times, 57 cities × 24 methods, 2014–2019 | 1.3 MB |
| `database/timezone.csv` | 28,522 timezone rows | 0.8 MB |
| `audio/adhans/` | 42 adhan/reminder clips (haramayn, maghrebi, standard × 2 muezzins; reminders/iqama) | 9.1 MB |
| `audio/adhan-inventory.json` | File list with sizes + durations (24.1 min total) | — |
| `fonts/` | 16 TTFs (Cairo, Roboto, Rubik, Eurostile, Seravek + font.ttf) | 2.0 MB |
| `fonts.json` | Font list; notes res/*.ttf are duplicates of these | — |
| `images-inventory.json` | 465 res/ UI images (obfuscated names, 8.9 MB) — inventory; 250 of 465 files staged on the branch in `images/` (batches 1–5); upload stopped on the owner's instruction 30 Nov 21:21 ("فكك من الصور لو مش مهمة") | — |

## Push notes

- **Text files** (JSON/CSV/SQL/README, ~2.5 MB total) can go through the
  GitHub connector's text push.
- **Binaries need the browser route** (connector is text-only):
  `database/SalatukDB.db.gz` (10.1 MB gzipped; raw DB 26.5 MB) and the 42 audio files (9.1 MB) and
  fonts (2.0 MB).
- `prayer_times_compare_libs` table is empty (0 rows) — kept in schema only.
- The DB zip also contained a junk `__MACOSX/._SalatukDB.db` (219 bytes,
  macOS metadata) — not staged.
- No API keys, tokens or credentials were found baked into the dex/assets
  (strings scan, 30 Nov 2026).

## ⚠️ Needs the owner's decision

Salatuk is a **third-party commercial app** (MASARAT APP, on Google Play).
This data — its city database, precomputed prayer times and adhan
recordings — is the app's own dataset, not the owner's original content
(unlike TajweedMate, which he said was his). Publishing it, even in a
private repo, is his call.

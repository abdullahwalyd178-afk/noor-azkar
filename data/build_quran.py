"""Builds app/assets/quran_uthmani.txt from the Tanzil Uthmani text (alquran.cloud edition quran-uthmani).

The ayah text is copied verbatim. Two display-neutral steps only:
  1. the invisible BOM (U+FEFF) that the source leaves at the start of some ayat is removed;
  2. for the 112 surahs whose first ayah carries the basmala glued to it in this edition, the basmala is
     written on its own header line (the test reconstructs the source string exactly from header + ayah).

License: Tanzil Quran Text, Copyright (C) 2007-2021 Tanzil Project, Creative Commons Attribution 3.0.
Verbatim copying only; changing the text is not allowed. See docs/QURAN_WIRD.md.

Usage: python3 data/build_quran.py <quran-uthmani.json> <quran.com uthmani_simple.json> <surah-list.json>
"""
import json, sys, hashlib, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from qlib import skel, strip_basmala

src = json.load(open(sys.argv[1]))['data']['surahs']
second = json.load(open(sys.argv[2]))['verses']
surahs = json.load(open(sys.argv[3]))['data']
root = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')

head = [
    '# Quran text: Tanzil Quran Text (Uthmani, v1.1), (C) 2007-2021 Tanzil Project, License: Creative Commons Attribution 3.0',
    '# Source: https://tanzil.net  fetched via https://api.alquran.cloud/v1/quran/quran-uthmani on 2026-11-30',
    '# Terms: verbatim copies only; changing the text is not allowed. Text unchanged except the removal of U+FEFF',
    '# and the display split of the basmala (kept verbatim in the "#b" line of the surah it belongs to).',
    '# Format: surah|ayah|page|juz|text   (#s|surah|name, #b|surah|basmala)',
]
for s in surahs:
    name = s['name'].replace('سُورَةُ ', '').replace('\ufeff', '').strip()
    head.append('#s|%d|%s' % (s['number'], name))

body = []
for s in src:
    n = s['number']
    for a in s['ayahs']:
        t = a['text'].replace('\ufeff', '')
        k = a['numberInSurah']
        if k == 1 and n not in (1, 9):
            t, b = strip_basmala(t)
            assert b, (n, k)
            body.append('#b|%d|%s' % (n, b))
        body.append('%d|%d|%d|%d|%s' % (n, k, a['page'], a['juz'], t))

out = os.path.join(root, 'app/assets/quran_uthmani.txt')
with open(out, 'w', encoding='utf8') as f:
    f.write('\n'.join(head + body) + '\n')

# Independent second source (quran.com, King Fahd Complex based): store only a hash of each ayah's consonant
# skeleton, so the second text is not redistributed while every ayah can still be cross-checked.
h = {v['verse_key']: hashlib.sha256(skel(v['text_uthmani_simple']).encode('utf8')).hexdigest()[:16] for v in second}
with open(os.path.join(root, 'data/cache/second_source_skeleton_hashes.json'), 'w') as f:
    json.dump({'source': 'https://api.quran.com/api/v4/quran/verses/uthmani_simple fetched 2026-11-30',
               'method': 'sha256(consonant skeleton)[:16] per ayah key "s:a"', 'hashes': h}, f, indent=0)
print('%d ayahs, asset sha256 %s' % (len(body), hashlib.sha256(open(out, 'rb').read()).hexdigest()))

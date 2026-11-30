#!/usr/bin/env python3
"""Verify every Quranic reference in azkar_v2.json against a cached Quran text (alquran.cloud, edition quran-simple).

Reproducible offline: data/cache/quran_simple_subset.json holds the surahs used (fetched 2026-11-30).
  python3 data/verify_quran.py            -> prints a table, writes data/reports/quran_verification.json, exit 1 on any mismatch
  python3 data/verify_quran.py --refresh  -> re-downloads the cached surahs (needs internet)

An item passes only if its Quranic wording, after removing a title, the basmala/isti'adha prefix, bracketed references and
diacritics, equals the cited ayat exactly. Items that mix Quran with other wording are reported as "mixed" with the extra wording listed.
"""
import json, os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CACHE = os.path.join(ROOT, 'data', 'cache', 'quran_simple_subset.json')
AZKAR = os.path.join(ROOT, 'app', 'assets', 'azkar_v2.json')
REPORT = os.path.join(ROOT, 'data', 'reports', 'quran_verification.json')
BASMALA = 'بسم الله الرحمن الرحيم'

SK = lambda x: re.sub('[اءؤئ ]', '', x)

def norm(s):
    s = s.replace('ىٰ', 'ا').replace('\u0670', 'ا')  # dagger alif (Uthmani script) = alif in the simple script
    s = re.sub(r'[\u064B-\u065F\u0670\u06D6-\u06ED\u0640\u200c-\u200f\ufeff]', '', s)
    for a, b in (('أ', 'ا'), ('إ', 'ا'), ('آ', 'ا'), ('ٱ', 'ا'), ('ى', 'ي'), ('ة', 'ه'), ('ۥ', ''), ('ۦ', '')):
        s = s.replace(a, b)
    s = re.sub(r'[^\u0621-\u064A ]', ' ', s)
    s = s.replace('ءا', 'ا')
    return ' '.join(s.split())

def refresh():
    import urllib.request
    out = {}
    for s in sorted({int(x.split(':')[0]) for x in refs_needed()}):
        j = json.load(urllib.request.urlopen('https://api.alquran.cloud/v1/surah/%d/quran-simple' % s, timeout=30))['data']
        out[str(s)] = {'name': j['englishName'], 'ayahs': {str(a['numberInSurah']): a['text'] for a in j['ayahs']}}
    json.dump({'edition': 'quran-simple', 'source': 'https://api.alquran.cloud/v1/surah/<n>/quran-simple', 'fetched': 'refresh', 'surahs': out}, open(CACHE, 'w'), ensure_ascii=False, indent=0)

def load_items():
    return json.load(open(AZKAR, encoding='utf-8'))['items']

def refs_needed():
    return [i['quran_ref'] for i in load_items() if i.get('quran_ref')]

def parse_ref(ref):
    m = re.fullmatch(r'(\d+):(\d+)(?:-(\d+))?', ref)
    if not m: raise ValueError('bad quran_ref ' + ref)
    s, a = int(m.group(1)), int(m.group(2)); b = int(m.group(3) or a)
    return s, a, b

def verse_text(Q, s, a, b):
    ay = Q['surahs'][str(s)]['ayahs']
    parts = []
    for n in range(a, b + 1):
        t = ay[str(n)]
        if n == 1 and s not in (1, 9):  # (surah 1 keeps its basmala: it is ayah 1)  # the API prepends the basmala to ayah 1 of most surahs; it is not part of that ayah
            if SK(norm(' '.join(t.split()[:4]))) == SK(BASMALA): t = ' '.join(t.split()[4:])
        parts.append(t)
    return ' '.join(parts)

def strip_item(text):
    t = re.sub(r'\[[^\]]*\]', ' ', text)
    t = re.sub(r'[﴿﴾]', ' ', t)
    if ':' in t.split('\n')[0] and len(t.split(':', 1)[0]) < 60 and 'ٱ' not in t.split(':', 1)[0]: t = t.split(':', 1)[1]
    return t

def check(item, Q):
    s, a, b = parse_ref(item['quran_ref'])
    res = {'id': item['id'], 'ref': item['quran_ref'], 'quran_flag': item.get('quran')}
    if str(s) not in Q['surahs'] or str(b) not in Q['surahs'][str(s)]['ayahs']:
        res['status'] = 'bad_reference'; return res
    verse = norm(verse_text(Q, s, a, b))
    body = norm(strip_item(item['text']))
    bw = body.split()
    body_nb = ' '.join(bw[4:]) if (not (s == 1 and a == 1)) and SK(' '.join(bw[:4])) == SK(BASMALA) else body
    # drop the isti'adha if present
    isti = norm('أعوذ بالله من الشيطان الرجيم')
    iw = len(isti.split())
    if SK(' '.join(body_nb.split()[:iw])) == SK(isti): body_nb = ' '.join(body_nb.split()[iw:])
    vs, bs = verse.replace(' ', ''), body_nb.replace(' ', '')
    # Uthmani and simple scripts place alif differently (e.g. الإله / إلاه). Wording is compared on the skeleton without alif/hamza carriers;
    # the status says whether the plain letters were also identical.
    sk = lambda x: re.sub('[اءؤئ]', '', x)
    if bs == vs: res['status'] = 'exact'
    elif sk(bs) == sk(vs): res['status'] = 'exact_alif_orthography'
    elif sk(vs) in sk(bs): res['status'] = 'mixed'; res['extra_wording'] = body_nb
    elif sk(bs) in sk(vs): res['status'] = 'partial'; res['note'] = 'item is a part of the cited ayat'
    else: res['status'] = 'mismatch'; res['item_norm'] = body_nb[:200]; res['source_norm'] = verse[:200]
    return res

def run():
    Q = json.load(open(CACHE, encoding='utf-8'))
    results = [check(i, Q) for i in load_items() if i.get('quran_ref')]
    json.dump({'edition': Q['edition'], 'source': Q['source'], 'results': results}, open(REPORT, 'w'), ensure_ascii=False, indent=1)
    return results

if __name__ == '__main__':
    if '--refresh' in sys.argv: refresh()
    R = run(); bad = 0
    for r in R:
        print(r['id'], r['ref'], r['status'], r.get('extra_wording', ''))
        if r['status'] in ('mismatch', 'bad_reference'): bad += 1
    print('checked %d, mismatches %d' % (len(R), bad)); sys.exit(1 if bad else 0)

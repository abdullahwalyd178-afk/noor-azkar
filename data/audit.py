#!/usr/bin/env python3
"""Audit of the religious data files. Deterministic, offline, never edits wording or grades.

  python3 data/audit.py            -> prints findings, writes data/reports/audit.json, exit 0
  python3 data/audit.py --apply    -> also writes the derived fields `status` and `audit` (+ curated flags from data/curation.json)
                                      into app/assets/{hadith_v2,azkar_v2}.json and data/*.json (same content).
Nothing here proves authenticity. A grade is shown as the scholar wrote it. `verified` is reserved for (a) Quran text
matched to the mushaf by data/verify_quran.py and (b) records a named human reviewer marked verified in data/curation.json.
Statuses: verified | needs_review | disputed | unverified.
"""
import json, os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, 'data'))
import verify_quran as vq

ASSETS = os.path.join(ROOT, 'app', 'assets')
CURATION = os.path.join(ROOT, 'data', 'curation.json')
REPORT = os.path.join(ROOT, 'data', 'reports', 'audit.json')

# Wording in a grade that signals a criticism of some route/wording (used only to compare with the stored weak/disputed flags).
NEG = ['ضعيف', 'منكر', 'موضوع', 'شاذ', 'لا يصح', 'وهم', 'انقطاع', 'باطل', 'لا أصل', 'بعيد جد', 'مرسل', 'ضعف']
POS = ['صحيح', 'حسن', 'إسناده جيد', 'رجاله كلهم رجال الصحيح']

def _orig():
    d = {}
    for fn, key in (('hadith_v2.json', None), ('azkar_v2.json', 'items')):
        p = os.path.join(ROOT, 'data', 'backup_pre_repair', fn)
        if os.path.exists(p):
            o = json.load(open(p, encoding='utf-8')); d.update({x['id']: x for x in (o[key] if key else o)})
    return d
ORIG = _orig()

def nd(s):
    s = re.sub(r'[\u064B-\u065F\u0670\u0640]', '', s or '')
    return s.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي').replace('ة', 'ه')

def is_neg(g): return any(nd(w) in nd(g) for w in NEG)
def is_pos(g): return any(nd(w) in nd(g) for w in POS) and not is_neg(g)

def load(name): return json.load(open(os.path.join(ASSETS, name), encoding='utf-8'))
def cur(): return json.load(open(CURATION, encoding='utf-8')) if os.path.exists(CURATION) else {'records': {}}

def grade_issues(rec, narrator):
    out = []
    gs = rec.get('grades') or []
    neg = [g for g in gs if is_neg(g['grade'])]; pos = [g for g in gs if is_pos(g['grade'])]
    if neg and not rec.get('weak'): out.append('negative_grade_but_weak_flag_false')
    if neg and pos and not rec.get('disputed'): out.append('mixed_grades_but_disputed_flag_false')
    if rec.get('weak') and not neg: out.append('weak_flag_without_negative_grade')
    if narrator:
        nn = nd(narrator)
        other = {g.get('rawi') for g in gs if g.get('rawi') and g.get('rawi') != '-' and not any(nd(x) in nn or nn in nd(x) for x in re.split(r'[\[\]، ]+', g['rawi']) if len(x) > 2) and nd(g['rawi']) not in nn}
        if other: out.append('grade_for_other_narrator_route: ' + ' | '.join(sorted(other)))
    return out

def flag_sync(rec, changes):
    """Make weak/disputed consistent with the record's OWN grades (never touches the grades).
    weak = some recorded grade criticises some route/wording; disputed = criticism and approval both recorded."""
    gs = rec.get('grades') or []
    neg = [g for g in gs if is_neg(g['grade'])]; pos = [g for g in gs if is_pos(g['grade'])]
    o = ORIG.get(rec['id'], rec)  # compare with the pre-repair backup so the change list is stable across re-runs
    new_weak = bool(neg) or bool(o.get('weak')); new_disp = bool(neg and pos) or bool(o.get('disputed'))
    if new_weak != bool(o.get('weak')) or new_disp != bool(o.get('disputed')):
        changes.append({'id': rec['id'], 'weak': [bool(o.get('weak')), new_weak], 'disputed': [bool(o.get('disputed')), new_disp],
                        'because': [g['who'] + ' | ' + g['src'] + ' | ' + g['grade'] for g in neg][:3]})
    rec['weak'], rec['disputed'] = new_weak, new_disp

def hadith_audit(H, C):
    res = {}
    for x in H:
        iss = grade_issues(x, x.get('narrator'))
        if not x.get('grades'): iss.append('no_grades')
        if not x.get('matched'): iss.append('not_matched_to_dorar')
        if x['kind'] == 'qudsi' and not re.search(r'(قال|يقول|قالت) (الله|ربكم|ربي|ربك)|عز وجل|تبارك وتعالي|فيما يروي عن ربه|عن ربه', nd(x['text'])):
            iss.append('qudsi_without_attribution_phrase')
        if x['kind'] == 'qudsi' and x.get('note', '').startswith('ملاحظة تصنيف'): iss.append('classification_doubtful')
        if x['kind'] == 'nabawi': iss.append('nabawi_inside_qudsi_collection')
        if not x.get('takhrij') and x['kind'] != 'nabawi': iss.append('no_takhrij_text')
        r = C['records'].get(x['id'], {})
        res[x['id']] = {'issues': iss + r.get('extra_issues', [])}
    return res

def status_of(rec, issues, curated):
    if curated.get('reviewed_by') and curated.get('status') == 'verified': return 'verified'
    gs = rec.get('grades') or []
    if rec.get('weak') or rec.get('disputed') or any('negative_grade' in i or 'mixed_grades' in i for i in issues) or any(is_neg(g['grade']) for g in gs): return 'disputed'
    if not gs or not rec.get('matched', True): return 'unverified'
    return 'needs_review'

def build(apply=False):
    C = cur()
    H, A = load('hadith_v2.json'), load('azkar_v2.json')
    Q = {r['id']: r for r in vq.run()}
    findings = {'hadith': {}, 'azkar': {}}; changes = []
    ha = hadith_audit(H, C)
    for x in H:
        c = C['records'].get(x['id'], {})
        iss = ha[x['id']]['issues']
        if apply: flag_sync(x, changes)
        st = status_of(x, iss, c)
        findings['hadith'][x['id']] = {'status': st, 'issues': iss}
        if apply:
            for k, v in c.get('set', {}).items(): x[k] = v
            if c.get('add_note') and c['add_note'] not in x.get('note', ''): x['note'] = (x.get('note', '') + ' ' + c['add_note']).strip()
            if c.get('parts'): x['parts'] = c['parts']
            if c.get('grade_scope_by_rawi'): x['grade_scope'] = [c['grade_scope_by_rawi'].get(g.get('rawi'), 'غير محدد') for g in x['grades']]
            x['status'] = status_of(x, iss, c); x['audit'] = iss
    items = A['items']
    for z in items:
        c = C['records'].get(z['id'], {}); iss = []
        if apply: flag_sync(z, changes)
        q = Q.get(z['id'])
        if q:
            if q['status'] in ('exact', 'exact_alif_orthography', 'partial'): iss.append('quran_text_matches_mushaf:' + q['status'])
            else: iss.append('quran_mismatch:' + q['status'])
        if z['count'] > 1: iss.append('count_not_source_verified:%d' % z['count'])
        if not z.get('grades') and not q: iss.append('no_grades_no_source')
        if z['cat'] == 'me' and not z.get('ev'): iss.append('no_separate_evening_wording')
        if z.get('ev') and ('صبح' not in nd(z['text']) or 'مس' not in nd(z['ev'])): iss.append('ev_variant_not_recognisable')
        iss += grade_issues(z, None) + c.get('extra_issues', [])
        if q and q['status'] in ('exact', 'exact_alif_orthography') and not z.get('grades'):
            st = 'verified'
        elif q and q['status'] == 'partial' and not z.get('grades'):
            # A matching excerpt is not proof that the complete stored text is an exact Quran quotation.
            st = 'needs_review'
        elif c.get('reviewed_by') and c.get('status') == 'verified': st = 'verified'
        elif z.get('weak') or any('negative_grade' in i or 'mixed_grades' in i for i in iss) or any(is_neg(g['grade']) for g in z.get('grades', [])): st = 'disputed'
        elif not z.get('grades'): st = 'unverified'
        else: st = 'needs_review'
        if z['id'] == 'z61': st = 'unverified'
        findings['azkar'][z['id']] = {'status': st, 'issues': iss}
        if apply:
            for k, v in c.get('set', {}).items(): z[k] = v
            z['status'] = st; z['audit'] = iss
    from collections import Counter
    summary = {k: dict(Counter(v['status'] for v in d.values())) for k, d in findings.items()}
    json.dump({'summary': summary, 'findings': findings}, open(REPORT, 'w'), ensure_ascii=False, indent=1)
    if apply:
        json.dump(changes, open(os.path.join(ROOT, 'data', 'reports', 'flag_changes.json'), 'w'), ensure_ascii=False, indent=1)
        for fn, obj in (('hadith_v2.json', H), ('azkar_v2.json', A)):
            for d in (ASSETS, os.path.join(ROOT, 'data')):
                json.dump(obj, open(os.path.join(d, fn), 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    return findings, summary

if __name__ == '__main__':
    f, s = build('--apply' in sys.argv)
    print(json.dumps(s, ensure_ascii=False))
    for kind in f:
        for i, v in f[kind].items():
            real = [x for x in v['issues'] if not x.startswith(('count_not', 'quran_text_matches', 'no_separate'))]
            if real: print(kind, i, v['status'], real)

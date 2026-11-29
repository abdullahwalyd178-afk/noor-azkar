import json,re,unittest
H=json.load(open('hadith_v2.json'));Z=json.load(open('azkar_v2.json'))
class T(unittest.TestCase):
    def test_counts(self): self.assertEqual(len(H),82); self.assertEqual(sum(h['kind']=='nawawi' for h in H),42)
    def test_no_html(self):
        for h in H: self.assertFalse(re.search(r'<[^>]+>|&\w+;',h['text']+h['takhrij']+h['note']),h['id'])
    def test_no_footnote_markers(self):
        for h in H: self.assertFalse(re.search(r'\(\d+\)',h['text']),h['id'])
    def test_text_nonempty(self):
        for h in H: self.assertGreater(len(h['text']),30,h['id'])
    def test_named_cases(self):
        d={h['id']:h for h in H}
        for k in('n41','n19','q1','q11','q20'): self.assertTrue(d[k]['note'],k)
        self.assertEqual(d['q20']['kind'],'nabawi')
    def test_azkar_cats(self):
        for z in Z['items']: self.assertIn(z['cat'],Z['cats']); self.assertGreaterEqual(z['count'],1)
    def test_azkar_flags(self):
        for z in Z['items']: self.assertEqual(z['verified'],bool(z['grades']) or z['quran'])
    def test_quran_items(self):
        for z in Z['items']:
            if z['quran']: self.assertTrue(z.get('quran_ref') or z['id'] not in ('z0','z1','z2','z3')); 
    def test_z61_unverified(self):
        z=[x for x in Z['items'] if x['id']=='z61'][0]; self.assertFalse(z['verified'])
if __name__=='__main__': unittest.main(verbosity=1)

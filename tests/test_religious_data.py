#!/usr/bin/env python3
"""Tests for the religious data (82 hadith, 77 azkar, Quran records). Run: python3 tests/test_religious_data.py
These tests check structure, consistency and traceability. They do NOT prove any hadith grade is correct."""
import json, os, re, sys, unittest
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, 'data'))
import verify_quran as vq, audit

def J(*p): return json.load(open(os.path.join(ROOT, *p), encoding='utf-8'))
H = J('app', 'assets', 'hadith_v2.json'); A = J('app', 'assets', 'azkar_v2.json'); Z = A['items']
HB = {x['id']: x for x in J('data', 'backup_pre_repair', 'hadith_v2.json')}
ZB = {x['id']: x for x in J('data', 'backup_pre_repair', 'azkar_v2.json')['items']}
STATUSES = {'verified', 'needs_review', 'disputed', 'unverified'}

class Hadith(unittest.TestCase):
    def test_counts(self):
        self.assertEqual(len(H), 82)
        k = [x['kind'] for x in H]
        self.assertEqual((k.count('nawawi'), k.count('qudsi'), k.count('nabawi')), (42, 39, 1))
    def test_ids_unique_and_kind_matches_prefix(self):
        ids = [x['id'] for x in H]; self.assertEqual(len(ids), len(set(ids)))
        for x in H:
            self.assertIn(x['kind'], ('nawawi', 'qudsi', 'nabawi'))
            self.assertTrue(x['id'].startswith('n' if x['kind'] == 'nawawi' else 'q'), x['id'])
    def test_required_fields(self):
        for x in H:
            for f in ('id', 'kind', 'num', 'text', 'narrator', 'grades', 'weak', 'disputed', 'status', 'audit'):
                self.assertIn(f, x, x['id'] + ' missing ' + f)
            self.assertTrue(x['text'].strip(), x['id']); self.assertIn(x['status'], STATUSES, x['id'])
            for g in x['grades']:
                for f in ('who', 'src', 'grade'): self.assertTrue(g.get(f), x['id'] + ' grade missing ' + f)
    def test_numbers_unique_per_kind(self):
        for kind in ('nawawi', 'qudsi'):
            nums = [x['num'] for x in H if x['kind'] == kind]; self.assertEqual(len(nums), len(set(nums)), kind)
    def test_wording_and_grades_never_altered(self):
        self.assertEqual(set(HB), {x['id'] for x in H})
        for x in H:
            for f in ('text', 'takhrij', 'narrator', 'grades', 'kind', 'num'): self.assertEqual(x[f], HB[x['id']][f], x['id'] + '.' + f)
    def test_flags_consistent_with_own_grades(self):
        for x in H:
            neg = [g for g in x['grades'] if audit.is_neg(g['grade'])]; pos = [g for g in x['grades'] if audit.is_pos(g['grade'])]
            if neg: self.assertTrue(x['weak'], x['id'] + ' has a negative grade but weak=false')
            if neg and pos: self.assertTrue(x['disputed'], x['id'] + ' has mixed grades but disputed=false')
    def test_no_record_is_called_verified_without_reviewer(self):
        c = audit.cur()['records']
        for x in H: self.assertFalse(x['status'] == 'verified' and not c.get(x['id'], {}).get('reviewed_by'), x['id'])
    def test_no_grades_means_unverified(self):
        for x in H:
            if not x['grades']: self.assertEqual(x['status'], 'unverified', x['id'])
    def test_flagged_records(self):
        H_ = {x['id']: x for x in H}
        self.assertTrue(H_['n1']['weak'] and H_['n1']['disputed'])          # negative assessment recorded
        self.assertTrue(H_['n30']['disputed'])
        self.assertEqual(H_['n32']['status'], 'unverified'); self.assertIn('n32', {x['id'] for x in H if not x['grades']})
        self.assertTrue(H_['n41']['disputed'] and H_['n41']['weak'])        # disagreement kept
        self.assertIn('two_narrations_in_one_record', H_['q30']['audit']); self.assertEqual(len(H_['q30']['parts']), 2)
        self.assertEqual(len(H_['q30']['grade_scope']), len(H_['q30']['grades']))
        self.assertEqual(H_['q20']['kind'], 'nabawi')
        for k in ('q13', 'q14', 'q20', 'q26'): self.assertTrue(H_[k]['audit'] or H_[k]['status'] != 'verified', k)
        for k in ('q13', 'q14'): self.assertIn('classification_doubtful', H_[k]['audit'])
    def test_qudsi_attribution_findings_are_listed_not_hidden(self):
        for x in H:
            if x['kind'] == 'qudsi' and not re.search(r'(قال|يقول|قالت) (الله|ربكم|ربي|ربك)|عز وجل|تبارك وتعالي|عن ربه', audit.nd(x['text'])):
                self.assertIn('qudsi_without_attribution_phrase', x['audit'], x['id'])

class Azkar(unittest.TestCase):
    def test_counts(self):
        self.assertEqual(len(Z), 77); self.assertEqual(len(A['cats']), 14)
        self.assertEqual(sum(1 for z in Z if z.get('weak')), len([z for z in Z if z.get('weak')]))
    def test_required_fields_and_categories(self):
        ids = [z['id'] for z in Z]; self.assertEqual(len(ids), len(set(ids)))
        for z in Z:
            for f in ('id', 'cat', 'text', 'count', 'grades', 'status', 'audit'): self.assertIn(f, z, z['id'])
            self.assertIn(z['cat'], A['cats'], z['id']); self.assertIn(z['status'], STATUSES, z['id'])
            self.assertIsInstance(z['count'], int); self.assertGreaterEqual(z['count'], 1); self.assertTrue(z['text'].strip())
    def test_counts_are_flagged_unverified(self):
        for z in Z:
            if z['count'] > 1: self.assertIn('count_not_source_verified:%d' % z['count'], z['audit'], z['id'])
    def test_wording_and_grades_never_altered(self):
        self.assertEqual(set(ZB), {z['id'] for z in Z})
        for z in Z:
            for f in ('text', 'ev', 'count', 'grades', 'cat'): self.assertEqual(z[f], ZB[z['id']][f], z['id'] + '.' + f)
    def test_evening_variants(self):
        for z in Z:
            if z.get('ev'):
                self.assertEqual(z['cat'], 'me', z['id']); self.assertNotEqual(z['ev'], z['text'], z['id'])
                self.assertNotIn('ev_variant_not_recognisable', z['audit'], z['id'])
        for z in Z:
            if z['cat'] == 'me' and not z.get('ev'): self.assertIn('no_separate_evening_wording', z['audit'], z['id'])
    def test_flags_consistent(self):
        for z in Z:
            neg = [g for g in z['grades'] if audit.is_neg(g['grade'])]; pos = [g for g in z['grades'] if audit.is_pos(g['grade'])]
            if neg: self.assertTrue(z['weak'], z['id'])
            if neg and pos: self.assertTrue(z['disputed'], z['id']) if 'disputed' in z else None
    def test_listed_records(self):
        Z_ = {z['id']: z for z in Z}
        for k in ('z0', 'z4', 'z7', 'z8', 'z9', 'z10', 'z11', 'z12', 'z14', 'z16', 'z18', 'z21', 'z22'): self.assertEqual(Z_[k]['status'], 'disputed', k)
        self.assertEqual(Z_['z61']['status'], 'unverified'); self.assertFalse(Z_['z61'].get('quran_ref'))
        self.assertIn('no_grades_no_source', Z_['z61']['audit'])
    def test_no_grades_no_claim(self):
        for z in Z:
            if not z['grades'] and not z.get('quran_ref'): self.assertEqual(z['status'], 'unverified', z['id'])
    def test_weak_never_presented_verified(self):
        for z in Z:
            if z.get('weak') or any(audit.is_neg(g['grade']) for g in z['grades']): self.assertNotEqual(z['status'], 'verified', z['id'])

class Quran(unittest.TestCase):
    @classmethod
    def setUpClass(cls): cls.R = {r['id']: r for r in vq.run()}
    def test_every_quranic_record_is_covered(self):
        want = {z['id'] for z in Z if z.get('quran_ref')}
        for z in Z:
            if z.get('quran') and z['id'] not in want: self.fail(z['id'] + ' is flagged quran=true without quran_ref')
        self.assertEqual(set(self.R), want)
        for k in ('q100', 'q101', 'q102', 'q103', 'q104', 'q105'): self.assertIn(k, self.R)
        for k in ('z1', 'z2', 'z3') + tuple('z%d' % i for i in range(62, 71)): self.assertIn(k, self.R)
    def test_all_match_mushaf(self):
        for i, r in self.R.items(): self.assertIn(r['status'], ('exact', 'exact_alif_orthography', 'partial'), '%s %s %s' % (i, r['ref'], r['status']))
    def test_expected_status_per_record(self):
        exp = {'q100': 'exact', 'q102': 'exact', 'q103': 'exact', 'q104': 'exact', 'q105': 'exact', 'q101': 'exact_alif_orthography', 'z1': 'exact', 'z2': 'exact', 'z68': 'exact'}
        for k, v in exp.items(): self.assertEqual(self.R[k]['status'], v, k)
        for k in ['z62', 'z63', 'z64', 'z65', 'z66', 'z67', 'z69', 'z70']: self.assertEqual(self.R[k]['status'], 'partial', k)  # prayers quoting part of an ayah
    def test_references_wellformed_and_in_range(self):
        Q = json.load(open(vq.CACHE, encoding='utf-8'))
        for z in Z:
            if z.get('quran_ref'):
                s, a, b = vq.parse_ref(z['quran_ref']); self.assertLessEqual(a, b)
                self.assertIn(str(b), Q['surahs'][str(s)]['ayahs'], z['id'])
    def test_quran_flag_consistency(self):
        for z in Z:
            if z['id'].startswith('q1'): self.assertTrue(z['quran'] and z['quran_ref'], z['id'])
            if z.get('quran'): self.assertTrue(z.get('quran_ref'), z['id'])
            if z.get('quran_ref') and z['id'] in self.R: self.assertIn(z['status'], ('verified', 'disputed', 'needs_review'), z['id'])
    def test_corrupted_text_is_detected(self):
        Q = json.load(open(vq.CACHE, encoding='utf-8')); it = dict(next(z for z in Z if z['id'] == 'z64')); it['text'] = it['text'].replace('زِدْنِي', 'أَعْطِنِي')
        self.assertEqual(vq.check(it, Q)['status'], 'mismatch')


    def test_partial_quran_quotes_are_not_fully_verified(self):
        findings, _ = audit.build()
        partial_ids = {r['id'] for r in vq.run() if r['status'] == 'partial'}
        self.assertEqual(partial_ids, {'z62', 'z63', 'z64', 'z65', 'z66', 'z67', 'z69', 'z70'})
        for rid in partial_ids:
            self.assertEqual(findings['azkar'][rid]['status'], 'needs_review', rid)


class ContentReviewQueue(unittest.TestCase):
    def test_queue_covers_every_record_and_never_preapproves(self):
        import build_review_queue
        queue = build_review_queue.build()
        self.assertEqual(queue["summary"]["hadith"], 82)
        self.assertEqual(queue["summary"]["azkar"], 77)
        self.assertEqual(queue["summary"]["total_records"], 159)
        keys = [(x["collection"], x["id"]) for x in queue["records"]]
        self.assertEqual(len(keys), len(set(keys)))
        self.assertTrue(all(x["record_review_status"] == "pending" for x in queue["records"]))
        for item in queue["records"]:
            for source in item["source_checks"]:
                self.assertEqual(source["verification_status"], "pending_exact_source_and_route_match")
                self.assertIsNone(source["reviewer"])
                self.assertIsNone(source["reviewed_at"])

    def test_partial_quran_records_are_never_verified(self):
        queue = __import__("build_review_queue").build()
        partial = [x for x in queue["records"] if x.get("quran_match_status") == "partial"]
        self.assertEqual(len(partial), 8)
        self.assertTrue(all(x["existing_status"] == "needs_review" for x in partial))


    def test_generated_queue_matches_committed_manifest(self):
        import build_review_queue
        self.assertEqual(build_review_queue.build(), J("data", "reports", "content_review_queue.json"))


class HadithSourceAuditReports(unittest.TestCase):
    def test_source_audit_batches_are_evidence_only_and_pending(self):
        for path, expected in (
            ("hadith_source_audit_batch_01.json", {"n1", "n2", "n3", "n4"}),
            ("hadith_source_audit_batch_02.json", {"n5", "n6", "n7", "n8"}),
        ):
            report = J("data", "reports", path)
            self.assertFalse(report["scholarly_authentication"])
            self.assertFalse(report["human_approval"])
            self.assertEqual({x["id"] for x in report["records"]}, expected)
            for item in report["records"]:
                self.assertEqual(item["record_status"], "pending")
                self.assertTrue(item["references"])
                for ref in item["references"]:
                    self.assertTrue(ref["url"].startswith("https://"), item["id"])




    def test_source_audit_batch_03_is_pending_and_complete(self):
        report = J("data", "reports", "hadith_source_audit_batch_03.json")
        self.assertFalse(report["scholarly_authentication"])
        self.assertFalse(report["human_approval"])
        self.assertEqual({x["id"] for x in report["records"]}, {f"n{i}" for i in range(9, 17)})
        for item in report["records"]:
            self.assertEqual(item["record_status"], "pending")
            self.assertTrue(item["references"])
            for ref in item["references"]:
                self.assertTrue(ref["url"].startswith("https://"), item["id"])



    def test_source_audit_batch_04_is_pending_and_complete(self):
        report = J("data", "reports", "hadith_source_audit_batch_04.json")
        self.assertFalse(report["scholarly_authentication"])
        self.assertFalse(report["human_approval"])
        self.assertEqual({x["id"] for x in report["records"]}, {f"n{i}" for i in range(17, 25)})
        for item in report["records"]:
            self.assertEqual(item["record_status"], "pending")
            self.assertTrue(item["references"])
            for ref in item["references"]:
                self.assertTrue(ref["url"].startswith("https://"), item["id"])



    def test_source_audit_batch_05_is_pending_and_complete(self):
        report = J("data", "reports", "hadith_source_audit_batch_05.json")
        self.assertFalse(report["scholarly_authentication"])
        self.assertFalse(report["human_approval"])
        self.assertEqual({x["id"] for x in report["records"]}, {f"n{i}" for i in range(25, 33)})
        for item in report["records"]:
            self.assertEqual(item["record_status"], "pending")
            self.assertTrue(item["references"])
            for ref in item["references"]:
                self.assertTrue(ref["url"].startswith("https://"), item["id"])



    def test_source_audit_batch_06_is_pending_and_complete(self):
        report = J("data", "reports", "hadith_source_audit_batch_06.json")
        self.assertFalse(report["scholarly_authentication"])
        self.assertFalse(report["human_approval"])
        self.assertEqual({x["id"] for x in report["records"]}, {f"n{i}" for i in range(33, 41)})
        for item in report["records"]:
            self.assertEqual(item["record_status"], "pending")
            self.assertTrue(item["references"])
            for ref in item["references"]:
                self.assertTrue(ref["url"].startswith("https://"), item["id"])



    def test_source_audit_batch_07_is_pending_and_complete(self):
        report = J("data", "reports", "hadith_source_audit_batch_07.json")
        self.assertFalse(report["scholarly_authentication"])
        self.assertFalse(report["human_approval"])
        self.assertEqual({x["id"] for x in report["records"]}, {"n41", "n42"})
        for item in report["records"]:
            self.assertEqual(item["record_status"], "pending")
            self.assertTrue(item["references"])
            for ref in item["references"]:
                self.assertTrue(ref["url"].startswith("https://"), item["id"])



    def test_source_audit_batches_05_to_07_and_qudsi_01_are_pending(self):
        specs = (
            ("hadith_source_audit_batch_05.json", {f"n{i}" for i in range(25, 33)}),
            ("hadith_source_audit_batch_06.json", {f"n{i}" for i in range(33, 41)}),
            ("hadith_source_audit_batch_07.json", {"n41", "n42"}),
            ("qudsi_source_audit_batch_01.json", {f"q{i}" for i in range(1, 9)}),
        )
        for filename, expected in specs:
            report = J("data", "reports", filename)
            self.assertFalse(report["scholarly_authentication"], filename)
            self.assertFalse(report["human_approval"], filename)
            self.assertEqual({x["id"] for x in report["records"]}, expected, filename)
            for item in report["records"]:
                self.assertEqual(item["record_status"], "pending", item["id"])
                self.assertTrue(item["references"], item["id"])
                for ref in item["references"]:
                    self.assertTrue(ref["url"].startswith("https://"), item["id"])



    def test_qudsi_source_audit_batches_01_and_02_are_pending(self):
        specs = (
            ("qudsi_source_audit_batch_01.json", {f"q{i}" for i in range(1, 9)}),
            ("qudsi_source_audit_batch_02.json", {f"q{i}" for i in range(9, 17)}),
        )
        for filename, expected in specs:
            report = J("data", "reports", filename)
            self.assertFalse(report["scholarly_authentication"], filename)
            self.assertFalse(report["human_approval"], filename)
            self.assertEqual({x["id"] for x in report["records"]}, expected, filename)
            for item in report["records"]:
                self.assertEqual(item["record_status"], "pending", item["id"])
                self.assertTrue(item["references"], item["id"])
                for ref in item["references"]:
                    self.assertTrue(ref["url"].startswith("https://"), item["id"])



    def test_qudsi_source_audit_batch_03_is_pending_and_complete(self):
        report = J("data", "reports", "qudsi_source_audit_batch_03.json")
        self.assertFalse(report["scholarly_authentication"])
        self.assertFalse(report["human_approval"])
        self.assertEqual({x["id"] for x in report["records"]}, {f"q{i}" for i in range(17, 26)})
        for item in report["records"]:
            self.assertEqual(item["record_status"], "pending", item["id"])
            self.assertTrue(item["references"], item["id"])
            for ref in item["references"]:
                self.assertTrue(ref["url"].startswith("https://"), item["id"])



    def test_qudsi_source_audit_batch_04_is_pending_and_complete(self):
        report = J("data", "reports", "qudsi_source_audit_batch_04.json")
        self.assertFalse(report["scholarly_authentication"])
        self.assertFalse(report["human_approval"])
        self.assertEqual({x["id"] for x in report["records"]}, {f"q{i}" for i in range(26, 34)})
        for item in report["records"]:
            self.assertEqual(item["record_status"], "pending", item["id"])
            self.assertTrue(item["references"], item["id"])
            for ref in item["references"]:
                self.assertTrue(ref["url"].startswith("https://"), item["id"])



    def test_qudsi_source_audit_batch_05_is_pending_and_complete(self):
        report = J("data", "reports", "qudsi_source_audit_batch_05.json")
        self.assertFalse(report["scholarly_authentication"])
        self.assertFalse(report["human_approval"])
        self.assertEqual({x["id"] for x in report["records"]}, {f"q{i}" for i in range(34, 41)})
        for item in report["records"]:
            self.assertEqual(item["record_status"], "pending", item["id"])
            self.assertTrue(item["references"], item["id"])
            for ref in item["references"]:
                self.assertTrue(ref["url"].startswith("https://"), item["id"])


    def test_azkar_source_audit_batch_01_is_complete_and_pending(self):
        report = J("data", "reports", "azkar_source_audit_batch_01.json")
        self.assertFalse(report["scholarly_authentication"])
        self.assertFalse(report["human_approval"])
        self.assertEqual({x["id"] for x in report["records"]}, {f"z{i}" for i in range(16)})
        for item in report["records"]:
            self.assertEqual(item["record_status"], "pending", item["id"])
            self.assertTrue(item["references"], item["id"])
            for ref in item["references"]:
                self.assertTrue(ref["url"].startswith("https://"), item["id"])



    def test_azkar_source_audit_batch_02_is_complete_and_pending(self):
        report = J("data", "reports", "azkar_source_audit_batch_02.json")
        self.assertFalse(report["scholarly_authentication"])
        self.assertFalse(report["human_approval"])
        self.assertEqual({x["id"] for x in report["records"]}, {f"z{i}" for i in range(16, 31)})
        for item in report["records"]:
            self.assertEqual(item["record_status"], "pending", item["id"])
            self.assertTrue(item["references"], item["id"])
            for ref in item["references"]:
                self.assertTrue(ref["url"].startswith("https://"), item["id"])



    def test_azkar_source_audit_batch_03_is_complete_and_pending(self):
        report = J("data", "reports", "azkar_source_audit_batch_03.json")
        self.assertFalse(report["scholarly_authentication"])
        self.assertFalse(report["human_approval"])
        self.assertEqual({x["id"] for x in report["records"]}, {f"z{i}" for i in range(31, 46)})
        for item in report["records"]:
            self.assertEqual(item["record_status"], "pending", item["id"])
            self.assertTrue(item["references"], item["id"])
            for ref in item["references"]:
                self.assertTrue(ref["url"].startswith("https://"), item["id"])



    def test_azkar_source_audit_batch_04_is_complete_and_pending(self):
        report = J("data", "reports", "azkar_source_audit_batch_04.json")
        self.assertFalse(report["scholarly_authentication"])
        self.assertFalse(report["human_approval"])
        self.assertEqual({x["id"] for x in report["records"]}, {f"z{i}" for i in range(46, 61)})
        for item in report["records"]:
            self.assertEqual(item["record_status"], "pending", item["id"])
            self.assertTrue(item["references"], item["id"])
            for ref in item["references"]:
                self.assertTrue(ref["url"].startswith("https://"), item["id"])



    def test_azkar_quran_text_audit_batch_05_is_complete_and_pending(self):
        report = J("data", "reports", "azkar_quran_text_audit_batch_05.json")
        self.assertFalse(report["scholarly_authentication"])
        self.assertFalse(report["human_approval"])
        expected = {f"z{i}" for i in range(61, 71)} | {f"q{i}" for i in range(100, 106)}
        self.assertEqual({x["id"] for x in report["records"]}, expected)
        for item in report["records"]:
            self.assertEqual(item["record_status"], "pending", item["id"])
            self.assertTrue(item["references"], item["id"])
            for ref in item["references"]:
                self.assertTrue(ref["url"].startswith("https://"), item["id"])


class Cache(unittest.TestCase):
    def test_reports_exist_and_summary(self):
        r = J('data', 'reports', 'audit.json'); self.assertEqual(sum(r['summary']['hadith'].values()), 82); self.assertEqual(sum(r['summary']['azkar'].values()), 77)


    def test_azkar_quran_excerpts_match_bundled_uthmani_text(self):
        import unicodedata
        quran_path = os.path.join(ROOT, "app", "assets", "quran_uthmani.txt")
        verses = {}
        basmalas = {}
        with open(quran_path, encoding="utf-8") as stream:
            for line in stream:
                line = line.rstrip("\n")
                if line.startswith("#b|"):
                    parts = line.split("|", 2)
                    basmalas[int(parts[1])] = parts[2]
                elif line and not line.startswith("#"):
                    parts = line.split("|", 4)
                    if len(parts) == 5:
                        verses[(int(parts[0]), int(parts[1]))] = parts[4]

        def normalize_arabic(value):
            value = unicodedata.normalize("NFD", value)
            value = value.replace("ٰ", "ا").replace("ۥ", "و").replace("ۦ", "ي")
            value = "".join(ch for ch in value if not unicodedata.category(ch).startswith("M"))
            value = value.translate(str.maketrans({"ٱ": "ا", "أ": "ا", "إ": "ا", "آ": "ا", "ء": "", "ى": "ي"}))
            return re.sub(r"\s+", "", value.replace("﴿", "").replace("﴾", ""))

        full_specs = {
            "q100": (1, 1, 7, False),
            "q101": (2, 255, 255, False),
            "q102": (2, 285, 286, False),
            "q103": (112, 1, 4, True),
            "q104": (113, 1, 5, True),
            "q105": (114, 1, 6, True),
        }
        by_id = {item["id"]: item for item in A["items"]}
        for item_id, (surah, first, last, include_basmala) in full_specs.items():
            expected = (basmalas.get(surah, "") if include_basmala else "")
            expected += "".join(verses[(surah, ayah)] for ayah in range(first, last + 1))
            actual = by_id[item_id]["text"].replace("\ufeff", "")
            actual = re.sub(r"^[^:]+:\s*", "", actual, count=1)
            self.assertEqual(normalize_arabic(actual), normalize_arabic(expected), item_id)

        excerpt_specs = {
            "z62": (2, [201]),
            "z63": (20, [25, 26]),
            "z64": (20, [114]),
            "z65": (2, [286]),
            "z66": (17, [24]),
            "z67": (25, [74]),
            "z68": (3, [8]),
            "z69": (7, [23]),
            "z70": (2, [127]),
        }
        for item_id, (surah, ayahs) in excerpt_specs.items():
            source = "".join(verses[(surah, ayah)] for ayah in ayahs)
            actual = re.sub(r"\s*\[[^\]]+\]\s*$", "", by_id[item_id]["text"])
            self.assertIn(normalize_arabic(actual), normalize_arabic(source), item_id)



    def test_azkar_source_audit_index_covers_all_77_records(self):
        index = J("data", "reports", "azkar_source_audit_index.json")
        self.assertFalse(index["scholarly_authentication"])
        self.assertFalse(index["human_approval"])
        self.assertEqual(index["scope"]["total"], 77)
        specs = (
            ("azkar_source_audit_batch_01.json", {f"z{i}" for i in range(16)}),
            ("azkar_source_audit_batch_02.json", {f"z{i}" for i in range(16, 31)}),
            ("azkar_source_audit_batch_03.json", {f"z{i}" for i in range(31, 46)}),
            ("azkar_source_audit_batch_04.json", {f"z{i}" for i in range(46, 61)}),
            ("azkar_quran_text_audit_batch_05.json", {f"z{i}" for i in range(61, 71)} | {f"q{i}" for i in range(100, 106)}),
        )
        covered = set()
        for filename, expected in specs:
            report = J("data", "reports", filename)
            ids = {item["id"] for item in report["records"]}
            self.assertEqual(ids, expected, filename)
            self.assertTrue(covered.isdisjoint(ids), filename)
            covered.update(ids)
            for item in report["records"]:
                self.assertEqual(item["record_status"], "pending", item["id"])
        self.assertEqual(covered, {f"z{i}" for i in range(71)} | {f"q{i}" for i in range(100, 106)})




    def test_morning_evening_policies_are_explicit_and_mirrored(self):
        data = J("data", "azkar_v2.json")
        asset = J("app", "assets", "azkar_v2.json")
        self.assertEqual(data, asset)
        by_id = {item["id"]: item for item in data["items"]}
        expected = {
            "z0": "pending",
            "z1": "same", "z2": "same", "z3": "same",
            "z4": "variant", "z5": "variant_review", "z6": "same",
            "z7": "variant", "z8": "variant",
            "z9": "same", "z10": "same", "z11": "same",
            "z12": "same", "z13": "same", "z14": "variant_review",
            "z15": "same", "z16": "same", "z17": "morning_only",
            "z18": "same", "z19": "daily_general", "z20": "same",
            "z21": "same", "z22": "duplicate",
        }
        for item_id, policy in expected.items():
            self.assertEqual(by_id[item_id].get("evening_policy"), policy, item_id)
        self.assertEqual(by_id["z22"].get("duplicate_of"), "z46")
        self.assertEqual(by_id["z46"]["cat"], "travel")



if __name__ == '__main__': unittest.main(verbosity=1)

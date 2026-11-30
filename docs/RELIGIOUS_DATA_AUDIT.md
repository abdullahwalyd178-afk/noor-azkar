# Religious data audit

Scope: `app/assets/hadith_v2.json` (82 records: 42 Nawawi, 39 Qudsi, 1 Nabawi), `app/assets/azkar_v2.json` (77 records, 14 categories), Quran references (20 records). `data/*.json` hold identical copies. The pre-repair files are kept in `data/backup_pre_repair/` (and in git history).

## What this audit is, and is not
This is an **engineering and consistency audit**, not a scholarly review. No hadith, dua or grading was added, removed, reworded or reclassified. Sources used: the records' own recorded grades (originally from dorar.net, matched automatically by the first words, as `README.md` already says), the Quran text from alquran.cloud (`quran-simple`), and for prayer times api.aladhan.com. No other religious source was consulted, so nothing here replaces a scholar.

## What was done
1. Every record gets a derived `status` (`verified | needs_review | disputed | unverified`) and an `audit` list of findings (`data/audit.py`, rules in its header). The app shows the status; weak/disputed material is never shown as authentic.
2. `weak`/`disputed` flags were made consistent with each record's own grades (list in `data/reports/flag_changes.json` and in HADITH/AZKAR docs): e.g. n1 (a recorded Ibn Hajar criticism existed while both flags were false), n30, n11, n12, n18, q6 and 21 azkar.
3. Curated notes from the records' own text (`data/curation.json`): n1, n30, n32; q30 is marked as two narrations in one record (Abu Hurayra and Aisha) with each recorded grade labelled by the route it names (Abu Umama's route does not match the displayed text).
4. Quran: all 20 records with a `quran_ref` are verified against the mushaf text including q100-q105 (see QURAN_VERIFICATION.md).
5. Counts, morning/evening variants and the audit findings are listed per record; nothing was assumed correct.

## Not done / needs a scholar
- No hadith is `verified`: the status needs a named human reviewer in `data/curation.json` (`reviewed_by`).
- q13, q14, q20, q26 classification is still unresolved (q13/q14 carry "classification doubtful" notes already in the data; q20 is Nabawi inside the Qudsi collection and is labelled so in the list).
- q30 is not split into two records (needs a source for each narration and its grading).
- n32 and q26/q27 have no recorded grades; n41's disagreement is preserved as recorded.
- 11 Qudsi records are flagged `qudsi_without_attribution_phrase` by a heuristic (the text does not contain a recognised "Allah said"-style phrase); the heuristic is rough and the list is for a scholar to review, not proof of misclassification.
- Grades recorded under another companion's route (`grade_for_other_narrator_route`) are listed; whether a grade applies to the exact wording is not decided.
- No azkar repetition count is source-verified; evening wording for most morning/evening azkar is not separate.
- `data/match.py` (75% similarity threshold), `data/build_db.py`, `data/dorar_parse.py` are **unchanged**. The matching pipeline was not rewritten: grades remain "automatic match, unconfirmed" and the audit layer labels them so. A safer pipeline needs network access to Dorar and manual review.
- Quranic verses quoted inside hadith/azkar text other than the 20 records were not checked.

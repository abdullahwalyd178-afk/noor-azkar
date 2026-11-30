# Morning/evening display policy

This is a **display-safety metadata layer**, not a scholarly authentication decision. It changes no Arabic text, source candidate, grade, or repetition count.

## Why it exists

The previous reader displayed every item in the `me` category in both morning and evening lists. When an evening-specific string was absent, it silently reused the morning text. The audit found that this is unsafe for items whose source context is morning-only, daily-general, duplicated under another occasion, or still awaiting a source decision.

## Policies

| Policy | Meaning | Reader behavior |
|---|---|---|
| `same` | Same wording is supported for both morning and evening by the indexed report | Show the same text in both lists |
| `variant` | A separate evening wording exists | Use the stored `ev` text in the evening list |
| `pending` | Evening applicability is not resolved | Show the stored text with a visible caution |
| `variant_review` | Evening wording exists but has a route/wording issue requiring review | Show the stored evening wording with a visible caution |
| `morning_only` | Source context is morning/Fajr and no evening route was established in this audit | Exclude from the evening list |
| `daily_general` | A general daily dhikr, not a morning/evening-specific formula | Keep visible in the morning collection with a label; exclude from evening |
| `duplicate` | Duplicate of a canonical record under another occasion | Hide this duplicate; preserve its record and progress history |

## Current mapping

- z0: pending; the text is displayed in the evening list only with a caution.
- z1–z3, z6, z9–z13, z15–z16, z18, z20–z21: same wording for both periods according to the indexed source review.
- z4, z7, z8: separate morning/evening wording.
- z5 and z14: separate evening wording, but flagged for route/wording review. z5's morning/evening endings appear inverted against Mishkat 2389; no text was edited.
- z17: morning/Fajr-context only; omitted from the evening list.
- z19: general daily dhikr; kept visible with a label but omitted from the evening list.
- z22: duplicate of z46 (travel/stopping-place context); hidden as a duplicate while z46 remains available in Travel.

## Safety boundaries

- All 77 records remain pending where the audit index says pending; this policy does not promote any hadith to authentic.
- Counts remain unverified against sources and are labelled as such in the reader.
- z5's wording inversion is not silently corrected.
- z14's route-specific evening grading disagreement is preserved.
- The app continues to display source and grading candidates with the existing warning that automated prefix matches can refer to different routes or wordings.

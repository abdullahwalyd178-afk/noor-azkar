#!/usr/bin/env python3
"""Build a deterministic, non-authoritative source-review queue for every Azkar and Hadith record."""
import hashlib
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

def read(*parts):
    with open(os.path.join(ROOT, *parts), encoding="utf-8") as f:
        return json.load(f)

def write(path, value):
    with open(os.path.join(ROOT, path), "w", encoding="utf-8") as f:
        json.dump(value, f, ensure_ascii=False, indent=2)
        f.write("\n")

def grade_check(g):
    return {
        "scholar": g.get("who", ""),
        "source_title": g.get("src", ""),
        "reference": g.get("page", ""),
        "recorded_narrator": g.get("rawi", ""),
        "recorded_grade": g.get("grade", ""),
        "verification_status": "pending_exact_source_and_route_match",
        "source_url": None,
        "reviewer": None,
        "reviewed_at": None,
        "review_note": None,
    }

def build():
    hadith = read("app", "assets", "hadith_v2.json")
    azkar = read("app", "assets", "azkar_v2.json")["items"]
    audit = read("data", "reports", "audit.json")["findings"]
    quran = {x["id"]: x for x in read("data", "reports", "quran_verification.json")["results"]}
    records = []
    for h in hadith:
        records.append({
            "id": h["id"], "collection": "hadith", "number": h.get("num"),
            "classification": h.get("kind"), "text_sha256": hashlib.sha256(h.get("text", "").encode("utf-8")).hexdigest(),
            "narrator": h.get("narrator", ""), "takhrij_as_recorded": h.get("takhrij", ""),
            "existing_status": h.get("status", "needs_review"),
            "audit_findings": audit["hadith"].get(h["id"], {}).get("issues", []),
            "record_review_status": "pending", "reviewer": None, "reviewed_at": None,
            "source_checks": [grade_check(g) for g in h.get("grades", [])],
            "required_checks": [
                "match_the_exact_arabic_wording_not_only_the_opening_phrase",
                "match_narrator_and_isnad_route", "verify_book_number_and_hadith_reference",
                "record_each_scholar_grade_without_collapsing_differences",
                "review_classification_nabawi_or_qudsi", "record_review_decision_and_named_reviewer"
            ]
        })
    for z in azkar:
        qr = quran.get(z["id"])
        records.append({
            "id": z["id"], "collection": "azkar", "category": z.get("cat"),
            "text_sha256": hashlib.sha256(z.get("text", "").encode("utf-8")).hexdigest(),
            "text": z.get("text", ""), "evening_text": z.get("ev"),
            "repetition_count": z.get("count"), "quran_reference": z.get("quran_ref"),
            "quran_match_status": qr.get("status") if qr else None,
            "existing_status": z.get("status", "needs_review"),
            "audit_findings": audit["azkar"].get(z["id"], {}).get("issues", []),
            "record_review_status": "pending", "reviewer": None, "reviewed_at": None,
            "source_checks": [grade_check(g) for g in z.get("grades", [])],
            "required_checks": [
                "verify_exact_wording_against_a_primary_or_reliable_hadith_source",
                "verify_attribution_and_narrator_if_hadith_based",
                "verify_repetition_count_and_time_specificity",
                "verify_morning_evening_variants_or_mark_shared_wording_explicitly",
                "verify_quran_reference_and_whether_quote_is_full_or_partial",
                "record_review_decision_and_named_reviewer"
            ]
        })
    records.sort(key=lambda x: (x["collection"], x["id"][0], int(x["id"][1:])))
    return {
        "schema_version": 1,
        "generated_by": "data/build_review_queue.py",
        "policy": "This queue is not an approval. All record reviews and grade/source checks start pending until a named reviewer checks the exact source, wording, narrator and route.",
        "summary": {
            "hadith": len(hadith), "azkar": len(azkar), "total_records": len(records),
            "grade_candidates": sum(len(x["source_checks"]) for x in records),
            "reviewed_records": sum(x["record_review_status"] == "approved" for x in records)
        },
        "records": records
    }

if __name__ == "__main__":
    result = build()
    write(os.path.join("data", "reports", "content_review_queue.json"), result)
    print(json.dumps(result["summary"], ensure_ascii=False))

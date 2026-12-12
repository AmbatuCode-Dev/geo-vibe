"""Builds core/data/src/main/assets/bundle/bundle.json from the CSV files in ml/data.

Run from the repository root:

    python -m geovibe_ml.bundle

Inputs:
- the current bundle.json: areas, holidays, and the sample ("Contoh") places kept for edge cases
- data/bundle_sample_reviews.csv (optional): extra synthetic reviews for the sample places
- data/places_real.csv: real places with OpenStreetMap or team coordinates (osm_type=team);
  rows without coordinates are skipped
- data/reviews_human.csv: consented form sentences, attached to the matched real places
- data/form_question_labels.csv: aspect labels taken from the form question a short answer replies to

Synthetic text only goes to sample places (PRD 9.2). Every review keeps its source and license.
"""

from __future__ import annotations

import argparse
import csv
import json
from collections import defaultdict
from pathlib import Path

ASPECTS = ("colokan", "wifi", "harga", "keramaian", "parkir")

# Form rows carry no date. This is the day the dataset was added to the repository (#10).
FORM_ADDED_AT = "2026-12-09"


def _read_csv(path: Path) -> list[dict[str, str]]:
    with path.open(encoding="utf-8", newline="") as f:
        return list(csv.DictReader(f))


def _labels(row: dict[str, str]) -> dict[str, str]:
    return {a: row[a] for a in ASPECTS if row[a] in ("pos", "neg")}


def sample_places(bundle: dict, extra_rows: list[dict[str, str]]) -> list[dict]:
    places = [p for p in bundle["places"] if p.get("is_sample")]
    # Drop reviews added by an earlier run, so building twice gives the same file.
    for place in places:
        if "reviews" in place:
            place["reviews"] = [r for r in place["reviews"] if r["license"] != "synthetic-llm"]
    by_id = {p["id"]: p for p in places}
    reviews: dict[tuple[str, str], dict] = {}
    for row in extra_rows:
        place = by_id.get(row["place_id"])
        if place is None or not place.get("is_sample"):
            raise ValueError(f"{row['id']}: {row['place_id']} is not a sample place")
        key = (row["place_id"], row["review_id"])
        if key not in reviews:
            reviews[key] = {
                "id": row["review_id"],
                "created_at": row["created_at"],
                "source": "llm_synthetic",
                "license": "synthetic-llm",
                "synthetic": True,
                "sentences": [],
            }
            place.setdefault("reviews", []).append(reviews[key])
        reviews[key]["sentences"].append({"text": row["text"], "labels": _labels(row)})
    return places


def _place_source(row: dict[str, str]) -> str:
    """`osm:<type>/<id>` for a place mapped in OpenStreetMap, `team` for coordinates from the team."""
    if row["osm_type"] in ("node", "way", "relation"):
        return f"osm:{row['osm_type']}/{row['osm_id']}"
    if row["osm_type"] == "team":
        return "team"
    raise ValueError(f"{row['place_id']}: osm_type must be node, way, relation or team")


def real_places(
    place_rows: list[dict[str, str]],
    form_rows: list[dict[str, str]],
    question_labels: list[dict[str, str]] = (),
) -> list[dict]:
    # A short form answer such as "kenceng banget" names no aspect; the form question it answers
    # does. These labels only feed the app, so the training labels in reviews_human.csv stay as is.
    extra = {(q["id"], q["aspect"]): q["label"] for q in question_labels}
    sentences = defaultdict(list)
    for row in form_rows:
        if row["synthetic"] != "false":
            raise ValueError(f"{row['id']}: form rows must not be synthetic")
        row = dict(row)
        for aspect in ASPECTS:
            if row[aspect] == "none" and (row["id"], aspect) in extra:
                row[aspect] = extra[(row["id"], aspect)]
        sentences[row["place_id"]].append(row)

    places = []
    for row in place_rows:
        if not row["lat"] or not row["lon"]:
            continue
        place = {
            "id": row["place_id"],
            "name": row["name"],
            "lat": float(row["lat"]),
            "lon": float(row["lon"]),
            "is_sample": False,
            "source": _place_source(row),
        }
        if row["area"]:
            place["area"] = row["area"]
        if row["opening_hours"]:
            place["opening_hours"] = row["opening_hours"]
        if row["price_min"] or row["price_max"]:
            place["price_min"] = int(row["price_min"])
            place["price_max"] = int(row["price_max"])
            place["price_checked_at"] = row["price_checked_at"]
        # One form row is one sentence; who wrote which sentence is not kept, so each is a review.
        # `reviews_from` lets a branch reuse a form answer written for the whole chain; the review
        # id then carries the branch, so ids stay unique.
        reviews_from = row.get("reviews_from") or row["place_id"]
        suffix = f"@{row['place_id']}" if reviews_from != row["place_id"] else ""
        place["reviews"] = [
            {
                "id": s["id"] + suffix,
                "created_at": FORM_ADDED_AT,
                "source": s["source"],
                "license": s["license"],
                "synthetic": False,
                "sentences": [{"text": s["text"].strip(), "labels": _labels(s)}],
            }
            for s in sentences[reviews_from]
        ]
        places.append(place)
    return places


def build(data_dir: Path, bundle_path: Path, data_version: str) -> dict:
    bundle = json.loads(bundle_path.read_text(encoding="utf-8"))
    extra = data_dir / "bundle_sample_reviews.csv"
    samples = sample_places(bundle, _read_csv(extra) if extra.exists() else [])
    questions = data_dir / "form_question_labels.csv"
    real = real_places(
        _read_csv(data_dir / "places_real.csv"),
        _read_csv(data_dir / "reviews_human.csv"),
        _read_csv(questions) if questions.exists() else [],
    )
    return {
        "data_version": data_version,
        "areas": bundle["areas"],
        "holidays": bundle.get("holidays", []),
        "places": real + samples,
    }


def main() -> None:
    root = Path(__file__).resolve().parents[3]
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--data-version", required=True, help="for example 2026.12.12")
    parser.add_argument("--base", type=Path, help="bundle to take areas and sample places from")
    args = parser.parse_args()

    out = root / "core/data/src/main/assets/bundle/bundle.json"
    bundle = build(root / "ml/data", args.base or out, args.data_version)
    out.write_text(json.dumps(bundle, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n")
    real = [p for p in bundle["places"] if not p["is_sample"]]
    print(f"{len(bundle['places'])} places ({len(real)} real), written to {out}")


if __name__ == "__main__":
    main()

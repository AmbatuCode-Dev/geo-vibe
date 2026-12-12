"""Checks that the bundle built from ml/data follows the bundle rules (PRD 9.2)."""

from __future__ import annotations

import json
import sys
import unittest
from pathlib import Path

ML_ROOT = Path(__file__).resolve().parents[1]
REPO_ROOT = ML_ROOT.parent
SRC_DIR = ML_ROOT / "src"
if str(SRC_DIR) not in sys.path:
    sys.path.insert(0, str(SRC_DIR))

from geovibe_ml.bundle import build  # noqa: E402

BUNDLE = REPO_ROOT / "core/data/src/main/assets/bundle/bundle.json"


class BundleTest(unittest.TestCase):
    def setUp(self) -> None:
        current = json.loads(BUNDLE.read_text(encoding="utf-8"))
        self.bundle = build(ML_ROOT / "data", BUNDLE, current["data_version"])
        self.current = current

    def test_committed_bundle_is_up_to_date(self) -> None:
        self.assertEqual(self.current, self.bundle, "run python -m geovibe_ml.bundle")

    def test_synthetic_reviews_only_on_sample_places(self) -> None:
        for place in self.bundle["places"]:
            for review in place.get("reviews", []):
                if review["synthetic"]:
                    self.assertTrue(place["is_sample"], f"{review['id']} on {place['id']}")

    def test_real_places_use_form_reviews_and_known_coordinates(self) -> None:
        real = [p for p in self.bundle["places"] if not p["is_sample"]]
        self.assertTrue(real)
        for place in real:
            self.assertTrue(
                place["source"] == "team" or place["source"].startswith("osm:"), place["id"]
            )
            for review in place["reviews"]:
                self.assertEqual("friend-consented", review["license"])

    def test_ids_are_unique(self) -> None:
        reviews = [r["id"] for p in self.bundle["places"] for r in p.get("reviews", [])]
        self.assertEqual(len(reviews), len(set(reviews)))
        places = [p["id"] for p in self.bundle["places"]]
        self.assertEqual(len(places), len(set(places)))


if __name__ == "__main__":
    unittest.main()

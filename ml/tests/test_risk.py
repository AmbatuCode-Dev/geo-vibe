from __future__ import annotations

import json
import sys
import tempfile
import unittest
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "src"))

from geovibe_ml.monotone import kernel_sign_violations  # noqa: E402
from geovibe_ml.risk import (  # noqa: E402
    FEATURES,
    MONOTONIC_FEATURES,
    MONOTONIC_SIGNS,
    build_risk_mlp,
    export_risk_bundle,
    features_of,
    fit_standardizer,
    monotonic_failures,
    monotonic_test_pairs,
    mvp_rule_risk,
    rain_test_pairs,
    rule_risk,
    simulate_trips,
    split_trips,
    standardize,
    sweep_failures,
)


def _rule(rows: list[list[float]]) -> np.ndarray:
    x = np.asarray(rows, dtype=np.float64)
    return rule_risk(x[:, 0], x[:, 1], x[:, 2], x[:, 3], x[:, 4])


class RiskRulesTest(unittest.TestCase):
    def test_normal_conditions_equal_the_mvp_rules(self) -> None:
        # 11:00, not a holiday, 28 degrees: no rule beyond the MVP applies.
        rows = [[2.0, 11, 0, 0.0, 28.0], [5.0, 11, 0, 0.0, 28.0],
                [2.0, 11, 0, 3.0, 28.0], [5.0, 11, 0, 3.0, 28.0]]
        np.testing.assert_allclose(_rule(rows), [0.2, 0.4, 0.5, 0.8])
        x = np.asarray(rows)
        np.testing.assert_allclose(mvp_rule_risk(x[:, 0], x[:, 3]), [0.2, 0.4, 0.5, 0.8])

    def test_each_extra_rule(self) -> None:
        base = [5.0, 11, 0, 3.0, 28.0]
        self.assertAlmostEqual(_rule([base])[0], 0.8)
        self.assertAlmostEqual(_rule([[5.0, 11, 0, 12.0, 28.0]])[0], 0.9)  # heavy rain
        self.assertAlmostEqual(_rule([[5.0, 17, 0, 3.0, 28.0]])[0], 0.9)  # rush hour
        self.assertAlmostEqual(_rule([[5.0, 17, 1, 3.0, 28.0]])[0], 0.8)  # holiday, no rush
        self.assertAlmostEqual(_rule([[5.0, 23, 0, 3.0, 28.0]])[0], 0.85)  # night
        self.assertAlmostEqual(_rule([[5.0, 11, 0, 0.0, 34.0]])[0], 0.45)  # hot, dry, far
        self.assertAlmostEqual(_rule([[0.5, 11, 0, 0.0, 34.0]])[0], 0.2)  # hot but near
        self.assertAlmostEqual(_rule([[5.0, 17, 0, 15.0, 28.0]])[0], 0.95)  # capped

    def test_rules_move_the_way_the_model_is_built_to(self) -> None:
        # The model is forced to follow MONOTONIC_SIGNS, so the rules it learns must too.
        def rules(raw: np.ndarray) -> np.ndarray:
            return rule_risk(raw[:, 0], raw[:, 1], raw[:, 2], raw[:, 3], raw[:, 4])

        base = features_of(simulate_trips(200, seed=3))
        for feature in MONOTONIC_FEATURES:
            pairs = monotonic_test_pairs(feature, 500, seed=3)
            self.assertEqual(monotonic_failures(rules, pairs, feature), [], feature)
            self.assertEqual(sweep_failures(rules, base, feature), [], feature)

    def test_only_hour_is_free(self) -> None:
        self.assertEqual(dict(zip(FEATURES, MONOTONIC_SIGNS))["hour"], 0)
        self.assertEqual(set(MONOTONIC_FEATURES), set(FEATURES) - {"hour"})

    def test_pairs_differ_only_in_their_feature(self) -> None:
        rain = rain_test_pairs(20)
        self.assertTrue(any(low[3] == 0 for low, _ in rain))
        self.assertTrue(any(low[3] > 0 for low, _ in rain))
        for feature in MONOTONIC_FEATURES:
            column = FEATURES.index(feature)
            pairs = monotonic_test_pairs(feature, 20)
            self.assertEqual(len(pairs), 20)
            for low, high in pairs:
                self.assertEqual(low[:column] + low[column + 1 :],
                                 high[:column] + high[column + 1 :])
                self.assertGreater(high[column], low[column])


class RiskDataTest(unittest.TestCase):
    def test_simulation_is_deterministic_and_in_range(self) -> None:
        a = simulate_trips(1000, seed=42)
        self.assertTrue(a.equals(simulate_trips(1000, seed=42)))
        self.assertEqual(list(a.columns), [*FEATURES, "risk"])
        self.assertTrue(a["hour"].between(0, 23).all())
        self.assertTrue((a["rain_mm_per_hour"] >= 0).all())
        self.assertTrue(a["risk"].between(0.05, 0.95).all())
        self.assertTrue(0.4 < (a["rain_mm_per_hour"] > 0).mean() < 0.6)

    def test_split_is_70_15_15_without_overlap(self) -> None:
        frame = simulate_trips(1000, seed=1)
        frame["row"] = range(len(frame))
        train, val, test = split_trips(frame)
        self.assertEqual((len(train), len(val), len(test)), (700, 150, 150))
        rows = set(train["row"]) | set(val["row"]) | set(test["row"])
        self.assertEqual(len(rows), 1000)

    def test_standardizer_keeps_constant_columns_finite(self) -> None:
        x = np.asarray([[1, 2, 0, 0, 30], [3, 4, 0, 2, 30]], dtype=np.float32)
        mean, std = fit_standardizer(x)
        np.testing.assert_allclose(mean, [2, 3, 0, 1, 30])
        np.testing.assert_allclose(std, [1, 1, 1, 1, 1])
        np.testing.assert_allclose(standardize(x, mean, std)[0], [-1, -1, 0, -1, 0])


class RiskModelTest(unittest.TestCase):
    def test_untrained_model_is_already_monotonic(self) -> None:
        # Random weights, one training step to apply the constraints: the shape alone holds it.
        frame = simulate_trips(64, seed=8)
        x = features_of(frame)
        mean, std = fit_standardizer(x)
        model = build_risk_mlp(learning_rate=0.5)
        model.fit(standardize(x, mean, std), frame["risk"].to_numpy(np.float32),
                  epochs=1, verbose=0)
        self.assertEqual(kernel_sign_violations(model, list(MONOTONIC_SIGNS)), [])

        def predict(raw: np.ndarray) -> np.ndarray:
            return model.predict(standardize(raw, mean, std), verbose=0)

        for feature in MONOTONIC_FEATURES:
            pairs = monotonic_test_pairs(feature, 200, seed=9)
            self.assertEqual(monotonic_failures(predict, pairs, feature), [], feature)
            self.assertEqual(sweep_failures(predict, x[:20], feature), [], feature)

    def test_failures_follow_the_sign_of_each_feature(self) -> None:
        def rises_with_holiday(raw: np.ndarray) -> np.ndarray:
            return raw[:, 2]

        holiday = monotonic_test_pairs("is_holiday", 3)
        self.assertEqual(len(monotonic_failures(rises_with_holiday, holiday, "is_holiday")), 3)
        distance = monotonic_test_pairs("distance_km", 3)
        self.assertEqual(monotonic_failures(rises_with_holiday, distance, "distance_km"), [])


class RiskExportTest(unittest.TestCase):
    def test_export_writes_model_meta_and_parity_within_tolerance(self) -> None:
        frame = simulate_trips(200, seed=5)
        x = features_of(frame)
        mean, std = fit_standardizer(x)
        model = build_risk_mlp()
        model.fit(standardize(x, mean, std), frame["risk"].to_numpy(np.float32),
                  epochs=3, verbose=0)
        pairs = {feature: monotonic_test_pairs(feature, 4) for feature in MONOTONIC_FEATURES}

        with tempfile.TemporaryDirectory() as tmp:
            result = export_risk_bundle(
                model, mean, std, x[:20], monotonic_pairs=pairs, output_dir=tmp,
                model_version="risk-test", test_mae=0.05,
            )
            meta = json.loads(Path(result["meta_path"]).read_text(encoding="utf-8"))
            parity = json.loads(Path(result["parity_path"]).read_text(encoding="utf-8"))
            self.assertTrue(Path(result["tflite_path"]).stat().st_size > 0)

        self.assertEqual(meta["features"], list(FEATURES))
        self.assertTrue(meta["simulated"])
        self.assertEqual(len(meta["mean"]), 5)
        self.assertLessEqual(result["max_keras_tflite_diff"], 1e-4)
        self.assertEqual(len(parity["samples"]), 20)
        self.assertEqual(parity["model_version"], "risk-test")
        self.assertEqual(len(parity["monotonic_pairs"]), 16)
        self.assertEqual({p["feature"] for p in parity["monotonic_pairs"]},
                         set(MONOTONIC_FEATURES))


if __name__ == "__main__":
    unittest.main()

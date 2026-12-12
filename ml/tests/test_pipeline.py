"""End-to-end pipeline, splitting, baseline, and TFLite export verification tests."""

from __future__ import annotations

import json
import sys
import tempfile
import unittest
from pathlib import Path

import numpy as np

ML_ROOT = Path(__file__).resolve().parents[1]
SRC_DIR = ML_ROOT / "src"
if str(SRC_DIR) not in sys.path:
    sys.path.insert(0, str(SRC_DIR))

from geovibe_ml.data import (  # noqa: E402
    ASPECTS,
    apply_question_labels,
    deduplicate_by_text,
    encode_targets,
    load_and_validate_csv,
    prepare_training_frame,
    split_by_place,
    split_queries,
)
from geovibe_ml.evaluate import cross_validate_by_place, evaluate_predictions  # noqa: E402
from geovibe_ml.export import export_model_bundle, run_tflite_inference  # noqa: E402
from geovibe_ml.model import (  # noqa: E402
    MajorityClassBaseline,
    TfidfLogRegBaseline,
    apply_thresholds,
    calibrate_thresholds,
    train_aspect_cnn,
)
from geovibe_ml.text import MAX_TOKENS, Vocabulary, encode_batch  # noqa: E402


class PipelineAndExportTest(unittest.TestCase):
    def test_place_grouped_split_has_zero_place_leakage(self) -> None:
        human = deduplicate_by_text(load_and_validate_csv(ML_ROOT / "data" / "reviews_human.csv"))
        train_df, val_df, test_df, manifest = split_by_place(human, seed=42)

        train_places = set(train_df["place_id"])
        val_places = set(val_df["place_id"])
        test_places = set(test_df["place_id"])

        self.assertEqual(set(), train_places & val_places)
        self.assertEqual(set(), train_places & test_places)
        self.assertEqual(set(), val_places & test_places)
        self.assertEqual(len(human), len(train_df) + len(val_df) + len(test_df))
        self.assertEqual(42, manifest["seed"])
        for aspect in ASPECTS:
            self.assertTrue((test_df[aspect] == "pos").any(), f"Missing pos for {aspect} in test")
            self.assertTrue((test_df[aspect] == "neg").any(), f"Missing neg for {aspect} in test")
            self.assertTrue((train_df[aspect] == "pos").any(), f"Missing pos for {aspect} in train")
            self.assertTrue((train_df[aspect] == "neg").any(), f"Missing neg for {aspect} in train")

    def test_question_labels_fill_only_none_labels(self) -> None:
        human = load_and_validate_csv(ML_ROOT / "data" / "reviews_human.csv")
        labelled = apply_question_labels(human, ML_ROOT / "data" / "form_question_labels.csv")
        row = labelled.set_index("id").loc["gf_0062"]
        self.assertEqual(row["wifi"], "pos")
        self.assertEqual(len(labelled), len(human))
        changed = (labelled[list(ASPECTS)] != human[list(ASPECTS)]).any(axis=1)
        self.assertTrue((human.loc[changed, list(ASPECTS)] != "neg").all().all())

    def test_evaluate_predictions_marks_zero_support_as_none(self) -> None:
        # All 3 samples have label 0 ('none') -> pos/neg support=0 -> macro_f1 uses only supported label (1.0).
        y_true = np.zeros((3, 5), dtype=np.int32)
        y_pred = np.zeros((3, 5), dtype=np.int32)
        metrics = evaluate_predictions(y_true, y_pred)
        self.assertEqual(1.0, metrics["macro_f1"])
        self.assertIsNone(metrics["positive_macro_f1"])
        self.assertIsNone(metrics["negative_macro_f1"])
        self.assertIsNone(metrics["per_aspect"]["wifi"]["per_label"]["pos"]["f1"])

    def test_calibrate_thresholds_uses_fixed_default_on_small_val(self) -> None:
        probs = np.full((18, 5, 3), 1.0 / 3.0, dtype=np.float32)
        y_val = np.zeros((18, 5), dtype=np.int32)
        self.assertEqual([0.5] * 5, calibrate_thresholds(probs, y_val))

    def test_cross_validate_by_place_keeps_outer_val_unseen(self) -> None:
        human = deduplicate_by_text(load_and_validate_csv(ML_ROOT / "data" / "reviews_human.csv"))
        _, _, _, manifest = split_by_place(human, seed=42)
        pool = human[~human["place_id"].isin(manifest["test_places"])].reset_index(drop=True)
        cv = cross_validate_by_place(pool, synthetic_df=None, n_splits=2, seed=42, epochs=1)
        self.assertEqual(2, cv["n_splits"])
        self.assertEqual(0.5, cv["eval_threshold"])
        self.assertEqual(2, len(cv["fold_macro_f1"]))

    def test_synthetic_downweighted_when_larger_than_human(self) -> None:
        human = load_and_validate_csv(ML_ROOT / "data" / "reviews_human.csv").iloc[:50].copy()
        synth = load_and_validate_csv(ML_ROOT / "data" / "reviews_synthetic.csv")
        combined, weights = prepare_training_frame(human, synthetic_df=synth)
        self.assertEqual(len(human) + len(synth), len(combined))
        self.assertTrue(np.allclose(weights[: len(human)], 1.0))
        self.assertTrue(np.all(weights[len(human) :] < 1.0))

    def test_baselines_train_evaluate_and_tflite_exports_within_tolerance(self) -> None:
        human = deduplicate_by_text(load_and_validate_csv(ML_ROOT / "data" / "reviews_human.csv"))
        queries = load_and_validate_csv(ML_ROOT / "data" / "queries.csv")
        synth = load_and_validate_csv(ML_ROOT / "data" / "reviews_synthetic.csv")

        tr_h, va_h, te_h, _ = split_by_place(human, seed=42)
        tr_q, _, _ = split_queries(queries, seed=42)
        tr_all, tr_w = prepare_training_frame(tr_h, synthetic_df=synth, queries_train_df=tr_q)

        vocab = Vocabulary.from_texts(tr_all["text"])
        x_tr = encode_batch(tr_all["text"], vocab)
        y_tr = encode_targets(tr_all)
        x_va = encode_batch(va_h["text"], vocab)
        y_va = encode_targets(va_h)
        x_te = encode_batch(te_h["text"], vocab)
        y_te = encode_targets(te_h)

        # Baselines
        maj = MajorityClassBaseline().fit(y_tr)
        maj_metrics = evaluate_predictions(y_te, maj.predict(len(y_te)))
        tfidf = TfidfLogRegBaseline().fit(tr_all["text"].tolist(), y_tr)
        tfidf_metrics = evaluate_predictions(y_te, tfidf.predict(te_h["text"].tolist()))
        self.assertGreaterEqual(maj_metrics["macro_f1"], 0.0)
        self.assertGreaterEqual(tfidf_metrics["macro_f1"], 0.0)

        # Smoke training + TFLite export + contract verification
        model, _ = train_aspect_cnn(
            x_tr,
            y_tr,
            x_va,
            y_va,
            vocab_size=vocab.size,
            sample_weights=tr_w,
            epochs=3,
            seed=42,
        )
        va_probs = model.predict(x_va, verbose=0)
        thresholds = calibrate_thresholds(va_probs, y_va)
        preds = apply_thresholds(model.predict(x_te, verbose=0), thresholds)
        self.assertEqual(y_te.shape, preds.shape)

        sample_texts = te_h["text"].tolist()[:10] + queries["text"].tolist()[:10]
        with tempfile.TemporaryDirectory() as tmpdir:
            artifacts = export_model_bundle(
                model=model,
                vocabulary=vocab,
                thresholds=thresholds,
                sample_texts=sample_texts,
                output_dir=tmpdir,
                model_version="aspect-cnn-test",
            )
            self.assertLessEqual(artifacts["max_keras_tflite_diff"], 1e-4)

            tflite_bytes = Path(artifacts["tflite_path"]).read_bytes()
            x_20 = encode_batch(sample_texts[:20], vocab)
            out_20 = run_tflite_inference(tflite_bytes, x_20)
            self.assertEqual((20, 5, 3), out_20.shape)

            meta = json.loads(Path(artifacts["meta_path"]).read_text(encoding="utf-8"))
            self.assertEqual(MAX_TOKENS, meta["max_tokens"])
            self.assertEqual(["colokan", "wifi", "harga", "keramaian", "parkir"], meta["aspects"])
            self.assertEqual(["none", "neg", "pos"], meta["labels"])

            parity = json.loads(Path(artifacts["parity_path"]).read_text(encoding="utf-8"))
            self.assertEqual(20, len(parity["samples"]))
            self.assertEqual(32, len(parity["samples"][0]["tokens"]))


if __name__ == "__main__":
    unittest.main()

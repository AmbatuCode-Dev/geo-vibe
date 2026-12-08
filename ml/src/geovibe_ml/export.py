"""TFLite export, metadata, and 20-sample parity artifacts (PRD 9.6)."""

from __future__ import annotations

import json
from collections.abc import Sequence
from pathlib import Path
from typing import Any

import numpy as np
import tensorflow as tf

from geovibe_ml.data import ASPECTS, LABELS
from geovibe_ml.model import apply_thresholds
from geovibe_ml.text import MAX_TOKENS, Vocabulary, encode, encode_batch


def _create_tflite_interpreter(tflite_bytes: bytes):
    try:
        from ai_edge_litert.interpreter import Interpreter  # type: ignore
    except ImportError:
        Interpreter = tf.lite.Interpreter
    interpreter = Interpreter(model_content=tflite_bytes)
    interpreter.allocate_tensors()
    return interpreter


def run_tflite_inference(tflite_bytes: bytes, x_tokens: np.ndarray) -> np.ndarray:
    """Runs one-by-one inference matching on-device [1, 32] -> [1, 5, 3] contract."""
    interpreter = _create_tflite_interpreter(tflite_bytes)
    input_detail = interpreter.get_input_details()[0]
    output_detail = interpreter.get_output_details()[0]

    outputs: list[np.ndarray] = []
    for row in x_tokens:
        sample = np.asarray(row, dtype=np.int32).reshape(1, MAX_TOKENS)
        interpreter.set_tensor(input_detail["index"], sample)
        interpreter.invoke()
        out = interpreter.get_tensor(output_detail["index"]).copy()
        outputs.append(out[0])
    return np.asarray(outputs, dtype=np.float32)


def export_model_bundle(
    model,
    vocabulary: Vocabulary,
    thresholds: list[float],
    sample_texts: Sequence[str],
    output_dir: str | Path,
    model_version: str,
    max_keras_tflite_diff: float = 1e-4,
) -> dict[str, Any]:
    """Exports float32 TFLite, vocab.txt, model_meta.json, and 20-sample parity_samples.json."""
    out_dir = Path(output_dir)
    out_dir.mkdir(parents=True, exist_ok=True)

    # 1. Convert Keras model to float32 TFLite matching [1, MAX_TOKENS] -> [1, 5, 3].
    converter = tf.lite.TFLiteConverter.from_keras_model(model)
    tflite_bytes = converter.convert()

    tflite_path = out_dir / "aspect_classifier.tflite"
    tflite_path.write_bytes(tflite_bytes)

    # 2. Verify Keras vs TFLite parity across 20 samples (<= 0.0001 per PRD 9.6).
    selected_texts = list(sample_texts[:20])
    if len(selected_texts) < 20:
        raise ValueError(f"Need 20 parity sample texts (PRD 9.6), got {len(selected_texts)}")

    x_samples = encode_batch(selected_texts, vocabulary)
    keras_probs = np.asarray(model.predict(x_samples, verbose=0), dtype=np.float32)
    tflite_probs = run_tflite_inference(tflite_bytes, x_samples)
    max_diff = float(np.max(np.abs(keras_probs - tflite_probs)))
    if max_diff > max_keras_tflite_diff:
        raise AssertionError(
            f"Keras vs TFLite diff {max_diff:.6f} exceeds limit {max_keras_tflite_diff}"
        )

    # 3. Save vocab.txt and model_meta.json.
    vocabulary.save(out_dir / "vocab.txt")

    meta = {
        "model_version": model_version,
        "max_tokens": MAX_TOKENS,
        "vocab_size": vocabulary.size,
        "aspects": list(ASPECTS),
        "labels": list(LABELS),
        "thresholds": {aspect: float(t) for aspect, t in zip(ASPECTS, thresholds)},
        "max_keras_tflite_diff": round(max_diff, 8),
    }
    with (out_dir / "model_meta.json").open("w", encoding="utf-8", newline="\n") as f:
        json.dump(meta, f, indent=2, ensure_ascii=False)
        f.write("\n")

    # 4. Save parity_samples.json with 20 texts, tokens, probabilities, and thresholded labels.
    pred_indices = apply_thresholds(tflite_probs, thresholds)
    parity_samples = []
    for idx, text in enumerate(selected_texts):
        probs_list = [[round(float(v), 6) for v in row] for row in tflite_probs[idx]]
        labels_map = {aspect: LABELS[int(pred_indices[idx, a_idx])] for a_idx, aspect in enumerate(ASPECTS)}
        parity_samples.append(
            {
                "text": text,
                "tokens": encode(text, vocabulary),
                "probs": probs_list,
                "labels": labels_map,
            }
        )

    with (out_dir / "parity_samples.json").open("w", encoding="utf-8", newline="\n") as f:
        json.dump(
            {
                "model_version": model_version,
                "max_tokens": MAX_TOKENS,
                "aspects": list(ASPECTS),
                "labels": list(LABELS),
                "samples": parity_samples,
            },
            f,
            indent=2,
            ensure_ascii=False,
        )
        f.write("\n")

    return {
        "tflite_path": str(tflite_path),
        "vocab_path": str(out_dir / "vocab.txt"),
        "meta_path": str(out_dir / "model_meta.json"),
        "parity_path": str(out_dir / "parity_samples.json"),
        "max_keras_tflite_diff": max_diff,
    }

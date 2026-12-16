"""Model 2: the trip risk MLP trained on simulated trips (PRD 10).

The labels come from written rules, not from real trips, so the model can only show that it
follows those rules. Report it as a simulation.
"""

from __future__ import annotations

import json
from collections.abc import Callable
from pathlib import Path
from typing import Any

import numpy as np
import pandas as pd

# Input order of the float32 [1, 5] tensor. RiskModelSpec and TripInput in Kotlin use it too.
FEATURES = ("distance_km", "hour", "is_holiday", "rain_mm_per_hour", "temperature_c")

NEAR_KM = 3.0
HEAVY_RAIN_MM = 10.0
HOT_C = 33.0
# How each input moves the risk, in FEATURES order: 1 never lowers it, -1 never raises it, 0 free.
# Hour is free because rush hour and night are windows. A holiday only removes the rush hour step.
MONOTONIC_SIGNS = (1, 0, -1, 1, 1)
MONOTONIC_FEATURES = tuple(f for f, s in zip(FEATURES, MONOTONIC_SIGNS) if s != 0)
RUSH_HOURS = frozenset({7, 8, 9, 16, 17, 18, 19})
NIGHT_HOURS = frozenset({22, 23, 0, 1, 2, 3, 4})
MIN_RISK = 0.05
MAX_RISK = 0.95


def rule_risk(
    distance_km: np.ndarray,
    hour: np.ndarray,
    is_holiday: np.ndarray,
    rain_mm_per_hour: np.ndarray,
    temperature_c: np.ndarray,
) -> np.ndarray:
    """The simulation rules. In normal conditions they equal the MVP rules of PRD 10.

    - Base (MVP): 0.2 dry and up to 3 km, 0.4 dry and farther, 0.5 raining and up to 3 km,
      0.8 raining and farther.
    - Heavy rain (>= 10 mm/h): +0.1.
    - Rush hour (07-09, 16-19) on a day that is not a holiday: +0.1.
    - Night (22-04): +0.05.
    - Dry, at least 33 degrees C, and farther than 1 km: +0.05.
    - The result is kept within 0.05..0.95.
    """
    distance = np.asarray(distance_km, dtype=np.float64)
    hours = np.asarray(hour).astype(int)
    holiday = np.asarray(is_holiday).astype(bool)
    rain = np.asarray(rain_mm_per_hour, dtype=np.float64)
    temp = np.asarray(temperature_c, dtype=np.float64)

    raining = rain > 0
    near = distance <= NEAR_KM
    risk = np.where(raining, np.where(near, 0.5, 0.8), np.where(near, 0.2, 0.4))
    risk = risk + np.where(rain >= HEAVY_RAIN_MM, 0.1, 0.0)
    risk = risk + np.where(np.isin(hours, list(RUSH_HOURS)) & ~holiday, 0.1, 0.0)
    risk = risk + np.where(np.isin(hours, list(NIGHT_HOURS)), 0.05, 0.0)
    risk = risk + np.where(~raining & (temp >= HOT_C) & (distance > 1.0), 0.05, 0.0)
    return np.clip(risk, MIN_RISK, MAX_RISK)


def mvp_rule_risk(distance_km: np.ndarray, rain_mm_per_hour: np.ndarray) -> np.ndarray:
    """The four MVP values alone, the same as RuleRiskPredictor in core:data."""
    distance = np.asarray(distance_km, dtype=np.float64)
    raining = np.asarray(rain_mm_per_hour, dtype=np.float64) > 0
    near = distance <= NEAR_KM
    return np.where(raining, np.where(near, 0.5, 0.8), np.where(near, 0.2, 0.4))


def simulate_trips(n: int = 1000, seed: int = 42) -> pd.DataFrame:
    """Random trips inside the pilot areas, labelled with [rule_risk].

    About half the trips are in rain. Rain amounts follow an exponential distribution with a
    mean of 6 mm/h, capped at 40.
    """
    rng = np.random.default_rng(seed)
    distance = np.round(rng.uniform(0.1, 8.0, n), 2)
    hour = rng.integers(0, 24, n)
    holiday = (rng.random(n) < 0.15).astype(int)
    raining = rng.random(n) < 0.5
    rain = np.where(raining, np.round(np.clip(rng.exponential(6.0, n), 0.1, 40.0), 1), 0.0)
    temperature = np.round(rng.uniform(24.0, 36.0, n), 1)
    frame = pd.DataFrame(
        {
            "distance_km": distance,
            "hour": hour,
            "is_holiday": holiday,
            "rain_mm_per_hour": rain,
            "temperature_c": temperature,
        }
    )
    frame["risk"] = rule_risk(distance, hour, holiday, rain, temperature)
    return frame


def split_trips(
    frame: pd.DataFrame, seed: int = 42, val_fraction: float = 0.15, test_fraction: float = 0.15
) -> tuple[pd.DataFrame, pd.DataFrame, pd.DataFrame]:
    """Random 70/15/15 split. Rows are independent, so there is nothing to group by."""
    order = np.random.default_rng(seed).permutation(len(frame))
    n_test = int(round(len(frame) * test_fraction))
    n_val = int(round(len(frame) * val_fraction))
    test = frame.iloc[order[:n_test]].reset_index(drop=True)
    val = frame.iloc[order[n_test : n_test + n_val]].reset_index(drop=True)
    train = frame.iloc[order[n_test + n_val :]].reset_index(drop=True)
    return train, val, test


def features_of(frame: pd.DataFrame) -> np.ndarray:
    return frame[list(FEATURES)].to_numpy(dtype=np.float32)


def fit_standardizer(x_train: np.ndarray) -> tuple[np.ndarray, np.ndarray]:
    """Mean and standard deviation of the training data. A constant column keeps a std of 1."""
    mean = x_train.mean(axis=0).astype(np.float32)
    std = x_train.std(axis=0).astype(np.float32)
    std = np.where(std > 1e-6, std, 1.0).astype(np.float32)
    return mean, std


def standardize(x: np.ndarray, mean: np.ndarray, std: np.ndarray) -> np.ndarray:
    """(x - mean) / std in float32, the same arithmetic as LiteRtRiskPredictor."""
    return ((np.asarray(x, dtype=np.float32) - mean) / std).astype(np.float32)


def build_risk_mlp(learning_rate: float = 1e-2):
    """Dense 16 -> Dense 8 -> Dense 1 sigmoid (PRD 10), monotonic by construction.

    More distance, rain, or heat never lowers the risk, and a holiday never raises it, for any
    input and not only for the tested ones. Two places with the same reviews therefore keep the
    nearer one first. See monotone.py for how the weights and activations make this hold.
    """
    import keras

    from geovibe_ml.monotone import MonotoneActivation, SignConstraint

    inputs = keras.Input(shape=(len(FEATURES),), dtype="float32", name="features")
    x = keras.layers.Dense(
        16, kernel_constraint=SignConstraint(list(MONOTONIC_SIGNS)), name="dense_16"
    )(inputs)
    x = MonotoneActivation(name="act_16")(x)
    x = keras.layers.Dense(8, kernel_constraint=keras.constraints.NonNeg(), name="dense_8")(x)
    x = MonotoneActivation(name="act_8")(x)
    outputs = keras.layers.Dense(
        1, activation="sigmoid", kernel_constraint=keras.constraints.NonNeg(), name="risk"
    )(x)
    model = keras.Model(inputs=inputs, outputs=outputs, name="route_risk_mlp")
    model.compile(
        optimizer=keras.optimizers.Adam(learning_rate=learning_rate),
        loss="mse",
        metrics=["mae"],
    )
    return model


def train_risk_mlp(
    x_train: np.ndarray,
    y_train: np.ndarray,
    x_val: np.ndarray,
    y_val: np.ndarray,
    epochs: int = 1500,
    batch_size: int = 16,
    patience: int = 120,
    seed: int = 42,
):
    """Trains on standardized features and keeps the weights with the lowest validation loss.

    The learning rate halves after 30 epochs without progress. The rush hour and night windows
    are hard for a 16-8 network, and the slower steps fit them better.
    """
    import keras

    keras.utils.set_random_seed(seed)
    model = build_risk_mlp()
    history = model.fit(
        x_train,
        y_train,
        validation_data=(x_val, y_val),
        epochs=epochs,
        batch_size=batch_size,
        callbacks=[
            keras.callbacks.ReduceLROnPlateau(
                monitor="val_loss", factor=0.5, patience=30, min_lr=1e-5
            ),
            keras.callbacks.EarlyStopping(
                monitor="val_loss", patience=patience, restore_best_weights=True
            ),
        ],
        verbose=0,
    )
    return model, history


def monotonic_test_pairs(
    feature: str, n: int = 20, seed: int = 7
) -> list[tuple[list[float], list[float]]]:
    """Pairs that differ only in [feature], the second always higher (more rain, a holiday...).

    For rain the first half starts dry and the second half in light rain, so both the
    dry-to-rain step and the light-to-heavy step are covered (PRD 10). Distance steps start at
    50 m, so places close to each other are covered too.
    """
    column = FEATURES.index(feature)
    rng = np.random.default_rng(seed)
    pairs = []
    for index in range(n):
        row = [
            float(np.round(rng.uniform(0.1, 8.0), 2)),
            float(rng.integers(0, 24)),
            float(rng.random() < 0.15),
            float(np.round(rng.uniform(0.0, 20.0), 1)) if rng.random() < 0.5 else 0.0,
            float(np.round(rng.uniform(24.0, 36.0), 1)),
        ]
        if feature == "distance_km":
            low = float(np.round(rng.uniform(0.1, 7.0), 2))
            high = float(np.round(low + rng.uniform(0.05, 4.0), 2))
        elif feature == "rain_mm_per_hour":
            low = 0.0 if index < n // 2 else float(np.round(rng.uniform(0.5, 5.0), 1))
            high = float(np.round(low + rng.uniform(1.0, 20.0), 1))
        elif feature == "temperature_c":
            low = float(np.round(rng.uniform(24.0, 35.0), 1))
            high = float(np.round(low + rng.uniform(0.2, 6.0), 1))
        elif feature == "is_holiday":
            low, high = 0.0, 1.0
        else:
            raise ValueError(f"{feature} has no fixed direction")
        lower, higher = list(row), list(row)
        lower[column], higher[column] = low, high
        pairs.append((lower, higher))
    return pairs


def rain_test_pairs(n: int = 20, seed: int = 7) -> list[tuple[list[float], list[float]]]:
    """The PRD 10 rain test: pairs that differ only in rain, the second always wetter."""
    return monotonic_test_pairs("rain_mm_per_hour", n, seed)


def monotonic_failures(
    predict: Callable[[np.ndarray], np.ndarray],
    pairs: list[tuple[list[float], list[float]]],
    feature: str,
    tolerance: float = 1e-6,
) -> list[dict[str, Any]]:
    """Pairs where the risk moved against MONOTONIC_SIGNS. An empty list passes."""
    if not pairs:
        return []
    sign = MONOTONIC_SIGNS[FEATURES.index(feature)]
    lower = np.asarray(predict(np.asarray([p[0] for p in pairs], dtype=np.float32))).reshape(-1)
    higher = np.asarray(predict(np.asarray([p[1] for p in pairs], dtype=np.float32))).reshape(-1)
    return [
        {"feature": feature, "lower": pairs[i][0], "higher": pairs[i][1],
         "risk_lower": float(lower[i]), "risk_higher": float(higher[i])}
        for i in range(len(pairs))
        if sign * (higher[i] - lower[i]) < -tolerance
    ]


# Values each monotonic input is swept over, from the lowest to the highest in the simulation.
SWEEPS = {
    "distance_km": np.round(np.arange(0.1, 8.0001, 0.1), 2),
    "is_holiday": np.asarray([0.0, 1.0]),
    "rain_mm_per_hour": np.round(np.arange(0.0, 40.0001, 0.5), 1),
    "temperature_c": np.round(np.arange(24.0, 36.0001, 0.25), 2),
}


def sweep_failures(
    predict: Callable[[np.ndarray], np.ndarray],
    base_rows: np.ndarray,
    feature: str,
    tolerance: float = 1e-6,
) -> list[dict[str, Any]]:
    """Moves [feature] step by step across SWEEPS for each base row and lists wrong-way steps."""
    column = FEATURES.index(feature)
    sign = MONOTONIC_SIGNS[column]
    values = SWEEPS[feature]
    base = np.asarray(base_rows, dtype=np.float32)
    rows = np.repeat(base, len(values), axis=0)
    rows[:, column] = np.tile(values, len(base))
    risk = np.asarray(predict(rows)).reshape(len(base), len(values))
    steps = sign * np.diff(risk, axis=1)
    return [
        {"feature": feature, "base": [float(v) for v in base[i]],
         "from": float(values[j]), "to": float(values[j + 1]), "change": float(steps[i, j])}
        for i, j in zip(*np.nonzero(steps < -tolerance))
    ]


def run_tflite_risk(tflite_bytes: bytes, x_standardized: np.ndarray) -> np.ndarray:
    """One-by-one inference matching the on-device [1, 5] -> [1, 1] contract."""
    from geovibe_ml.export import _create_tflite_interpreter

    interpreter = _create_tflite_interpreter(tflite_bytes)
    input_detail = interpreter.get_input_details()[0]
    output_detail = interpreter.get_output_details()[0]
    outputs = []
    for row in np.asarray(x_standardized, dtype=np.float32):
        interpreter.set_tensor(input_detail["index"], row.reshape(1, len(FEATURES)))
        interpreter.invoke()
        outputs.append(float(interpreter.get_tensor(output_detail["index"])[0, 0]))
    return np.asarray(outputs, dtype=np.float32)


def export_risk_bundle(
    model,
    mean: np.ndarray,
    std: np.ndarray,
    sample_inputs: np.ndarray,
    monotonic_pairs: dict[str, list[tuple[list[float], list[float]]]],
    output_dir: str | Path,
    model_version: str,
    test_mae: float,
    max_keras_tflite_diff: float = 1e-4,
) -> dict[str, Any]:
    """Writes route_risk.tflite, risk_meta.json, and risk_parity_samples.json.

    The parity file holds 20 raw inputs with the TFLite risk, and the monotonic test pairs, so
    the app can check both on the device. Before writing, it checks the kernel signs, the pairs,
    and a sweep of every monotonic input from each of the 20 inputs, all on the TFLite model.
    """
    import tensorflow as tf

    from geovibe_ml.monotone import kernel_sign_violations

    raw = np.asarray(sample_inputs, dtype=np.float32)
    if raw.shape != (20, len(FEATURES)):
        raise ValueError(f"Need 20 parity inputs of {len(FEATURES)} features, got {raw.shape}")

    out_dir = Path(output_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    tflite_bytes = tf.lite.TFLiteConverter.from_keras_model(model).convert()
    (out_dir / "route_risk.tflite").write_bytes(tflite_bytes)

    x = standardize(raw, mean, std)
    keras_out = np.asarray(model.predict(x, verbose=0), dtype=np.float32).reshape(-1)
    tflite_out = run_tflite_risk(tflite_bytes, x)
    max_diff = float(np.max(np.abs(keras_out - tflite_out)))
    if max_diff > max_keras_tflite_diff:
        raise AssertionError(
            f"Keras vs TFLite diff {max_diff:.6f} exceeds limit {max_keras_tflite_diff}"
        )
    sign_problems = kernel_sign_violations(model, list(MONOTONIC_SIGNS))
    if sign_problems:
        raise AssertionError(f"The model is not monotonic: {sign_problems}")

    def predict_tflite(raw_x: np.ndarray) -> np.ndarray:
        return run_tflite_risk(tflite_bytes, standardize(raw_x, mean, std))

    failures = [
        failure
        for feature, pairs in monotonic_pairs.items()
        for failure in monotonic_failures(predict_tflite, pairs, feature)
    ]
    failures += [
        failure
        for feature in MONOTONIC_FEATURES
        for failure in sweep_failures(predict_tflite, raw, feature)
    ]
    if failures:
        raise AssertionError(f"The TFLite risk moved the wrong way: {failures[:5]}")

    meta = {
        "model_version": model_version,
        "features": list(FEATURES),
        "mean": [float(v) for v in mean],
        "std": [float(v) for v in std],
        "simulated": True,
        "test_mae": round(float(test_mae), 6),
        "max_keras_tflite_diff": round(max_diff, 8),
    }
    _write_json(out_dir / "risk_meta.json", meta)
    parity = {
        "model_version": model_version,
        "features": list(FEATURES),
        "samples": [
            {"input": [float(v) for v in raw[i]], "risk": round(float(tflite_out[i]), 6)}
            for i in range(len(raw))
        ],
        "monotonic_pairs": [
            {"feature": feature, "lower": list(low), "higher": list(high)}
            for feature, pairs in monotonic_pairs.items()
            for low, high in pairs
        ],
    }
    _write_json(out_dir / "risk_parity_samples.json", parity)
    return {
        "tflite_path": str(out_dir / "route_risk.tflite"),
        "meta_path": str(out_dir / "risk_meta.json"),
        "parity_path": str(out_dir / "risk_parity_samples.json"),
        "max_keras_tflite_diff": max_diff,
    }


def _write_json(path: Path, value: dict[str, Any]) -> None:
    with path.open("w", encoding="utf-8", newline="\n") as f:
        json.dump(value, f, indent=2, ensure_ascii=False)
        f.write("\n")

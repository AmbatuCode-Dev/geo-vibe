"""Dataset validation, deduplication, and place-grouped splitting (PRD 9.1, 9.2)."""

from __future__ import annotations

import csv
import random
import re
from pathlib import Path
from typing import Any

import numpy as np
import pandas as pd

# Declaration order must match Aspect.kt and ModelSpecs.kt (PRD 9.4).
ASPECTS: tuple[str, ...] = ("colokan", "wifi", "harga", "keramaian", "parkir")
# Declaration order must match SentimentLabel.kt and ModelSpecs.kt (PRD 9.4).
LABELS: tuple[str, ...] = ("none", "neg", "pos")
LABEL_TO_INDEX: dict[str, int] = {label: idx for idx, label in enumerate(LABELS)}
VALID_SYNTHETIC: frozenset[str] = frozenset({"true", "false"})

CSV_COLUMNS: tuple[str, ...] = (
    "id",
    "place_id",
    "text",
    "source",
    *ASPECTS,
    "annotator",
    "license",
    "synthetic",
)


def load_and_validate_csv(path: str | Path) -> pd.DataFrame:
    """Loads a 12-column PRD 9.1 CSV file and validates all fields."""
    csv_path = Path(path)
    with csv_path.open("r", encoding="utf-8", newline="") as f:
        reader = csv.DictReader(f)
        if tuple(reader.fieldnames or ()) != CSV_COLUMNS:
            raise ValueError(
                f"{csv_path}: expected columns {CSV_COLUMNS}, got {tuple(reader.fieldnames or ())}"
            )
        rows: list[dict[str, str]] = []
        seen_ids: set[str] = set()
        for line_no, row in enumerate(reader, start=2):
            if None in row:
                raise ValueError(f"{csv_path}:{line_no}: extra columns found")
            cleaned: dict[str, str] = {}
            for col in CSV_COLUMNS:
                val = row[col]
                if val is None or not val.strip():
                    raise ValueError(f"{csv_path}:{line_no}: column '{col}' is blank")
                cleaned[col] = val.strip()
            row_id = cleaned["id"]
            if row_id in seen_ids:
                raise ValueError(f"{csv_path}:{line_no}: duplicate id '{row_id}'")
            seen_ids.add(row_id)
            for aspect in ASPECTS:
                if cleaned[aspect] not in LABEL_TO_INDEX:
                    raise ValueError(
                        f"{csv_path}:{line_no}: invalid label '{cleaned[aspect]}' for '{aspect}'"
                    )
            if cleaned["synthetic"] not in VALID_SYNTHETIC:
                raise ValueError(
                    f"{csv_path}:{line_no}: invalid synthetic value '{cleaned['synthetic']}'"
                )
            rows.append(cleaned)
    return pd.DataFrame(rows, columns=list(CSV_COLUMNS))


def apply_question_labels(df: pd.DataFrame, path: str | Path) -> pd.DataFrame:
    """Gives short form answers the aspect of their form question, e.g. "kenceng banget" under the
    wifi question. A label is only filled in where the sentence itself says `none`."""
    with Path(path).open("r", encoding="utf-8", newline="") as f:
        rows = list(csv.DictReader(f))
    out = df.copy()
    ids = set(out["id"])
    for row in rows:
        aspect, label = row["aspect"], row["label"]
        if aspect not in ASPECTS or label not in ("pos", "neg"):
            raise ValueError(f"{path}: invalid question label {row}")
        if row["id"] not in ids:
            raise ValueError(f"{path}: unknown review id '{row['id']}'")
        mask = (out["id"] == row["id"]) & (out[aspect] == "none")
        out.loc[mask, aspect] = label
    return out


def deduplicate_by_text(df: pd.DataFrame) -> pd.DataFrame:
    """Removes exact/whitespace-normalized duplicate review sentences before splitting (PRD 9.2)."""
    norm_keys = df["text"].map(lambda t: re.sub(r"\s+", " ", t.strip().lower()))
    mask = ~norm_keys.duplicated(keep="first")
    return df.loc[mask].reset_index(drop=True)


def _polarity_coverage_count(df: pd.DataFrame) -> int:
    """Counts how many (aspect, pos/neg) pairs appear at least once in df."""
    return sum(1 for aspect in ASPECTS for lbl in ("pos", "neg") if (df[aspect] == lbl).any())


def split_by_place(
    human_df: pd.DataFrame,
    seed: int = 42,
    train_ratio: float = 0.7,
    val_ratio: float = 0.1,
    test_ratio: float = 0.2,
    search_attempts: int = 800,
) -> tuple[pd.DataFrame, pd.DataFrame, pd.DataFrame, dict[str, Any]]:
    """Splits human-written reviews ~70/10/20 keeping all sentences of each place_id together,
    and searches deterministically from `seed` so test and train cover pos/neg across aspects."""
    if not np.isclose(train_ratio + val_ratio + test_ratio, 1.0):
        raise ValueError("Split ratios must sum to 1.0")
    if (human_df["synthetic"] == "true").any():
        raise ValueError("Synthetic rows must not be passed into human place-grouped split")

    total = len(human_df)
    target_test = max(1, round(total * test_ratio))
    target_val = max(1, round(total * val_ratio))

    place_groups = {place: grp for place, grp in human_df.groupby("place_id", sort=True)}
    places = sorted(place_groups.keys())
    if len(places) < 3:
        raise ValueError(f"Need at least 3 distinct place_id values, got {len(places)}")

    rng = random.Random(seed)
    best: tuple[int, list[str], list[str], list[str]] | None = None

    for _ in range(max(1, search_attempts)):
        order = list(places)
        rng.shuffle(order)

        val_places: list[str] = []
        test_places: list[str] = []
        train_places: list[str] = []
        val_count = 0
        test_count = 0

        for place in order:
            size = len(place_groups[place])
            if (
                test_count < target_test
                and abs((test_count + size) - target_test) <= abs(test_count - target_test) + 3
            ):
                test_places.append(place)
                test_count += size
            elif (
                val_count < target_val
                and abs((val_count + size) - target_val) <= abs(val_count - target_val) + 3
            ):
                val_places.append(place)
                val_count += size
            else:
                train_places.append(place)

        if not train_places or not val_places or not test_places:
            continue

        tr_df = pd.concat([place_groups[p] for p in train_places], ignore_index=True)
        va_df = pd.concat([place_groups[p] for p in val_places], ignore_index=True)
        te_df = pd.concat([place_groups[p] for p in test_places], ignore_index=True)

        score = (
            _polarity_coverage_count(te_df) * 100
            + _polarity_coverage_count(tr_df) * 100
            + _polarity_coverage_count(va_df) * 5
            - abs(len(te_df) - target_test)
            - abs(len(va_df) - target_val)
        )
        if best is None or score > best[0]:
            best = (score, train_places, val_places, test_places)

    if best is None:
        raise ValueError("Could not partition places into non-empty train, val, and test splits")

    _, train_places, val_places, test_places = best
    train_df = human_df[human_df["place_id"].isin(train_places)].reset_index(drop=True)
    val_df = human_df[human_df["place_id"].isin(val_places)].reset_index(drop=True)
    test_df = human_df[human_df["place_id"].isin(test_places)].reset_index(drop=True)

    manifest = {
        "seed": seed,
        "train_places": sorted(train_places),
        "val_places": sorted(val_places),
        "test_places": sorted(test_places),
        "counts": {"train": len(train_df), "val": len(val_df), "test": len(test_df)},
    }
    return train_df, val_df, test_df, manifest


def split_queries(
    queries_df: pd.DataFrame,
    seed: int = 42,
    train_ratio: float = 0.7,
    val_ratio: float = 0.1,
    test_ratio: float = 0.2,
) -> tuple[pd.DataFrame, pd.DataFrame, pd.DataFrame]:
    """Randomly splits search queries 70/10/20 using the given seed (PRD 9.2)."""
    if not np.isclose(train_ratio + val_ratio + test_ratio, 1.0):
        raise ValueError("Split ratios must sum to 1.0")
    shuffled = queries_df.sample(frac=1.0, random_state=seed).reset_index(drop=True)
    n = len(shuffled)
    n_train = round(n * train_ratio)
    n_val = max(1, round(n * val_ratio))
    train_q = shuffled.iloc[:n_train].reset_index(drop=True)
    val_q = shuffled.iloc[n_train : n_train + n_val].reset_index(drop=True)
    test_q = shuffled.iloc[n_train + n_val :].reset_index(drop=True)
    return train_q, val_q, test_q


def prepare_training_frame(
    human_train_df: pd.DataFrame,
    synthetic_df: pd.DataFrame | None = None,
    queries_train_df: pd.DataFrame | None = None,
) -> tuple[pd.DataFrame, np.ndarray]:
    """Combines training frames and computes smaller weights if synthetic exceeds human (PRD 9.2)."""
    human_parts = [human_train_df]
    if queries_train_df is not None and len(queries_train_df) > 0:
        human_parts.append(queries_train_df)
    human_combined = pd.concat(human_parts, ignore_index=True)
    if (human_combined["synthetic"] == "true").any():
        raise ValueError("human_combined unexpectedly contains synthetic=true rows")

    frames = [human_combined]
    weights = [np.ones(len(human_combined), dtype=np.float32)]

    if synthetic_df is not None and len(synthetic_df) > 0:
        # Down-weight synthetic samples if there are more synthetic rows than human rows (PRD 9.2).
        synth_weight = min(1.0, len(human_combined) / float(len(synthetic_df)))
        frames.append(synthetic_df.reset_index(drop=True))
        weights.append(np.full(len(synthetic_df), synth_weight, dtype=np.float32))

    train_df = pd.concat(frames, ignore_index=True)
    sample_weights = np.concatenate(weights).astype(np.float32)
    return train_df, sample_weights


def encode_targets(df: pd.DataFrame) -> np.ndarray:
    """Encodes the 5 aspect columns into int32 indices of shape (N, 5)."""
    return np.asarray(
        [[LABEL_TO_INDEX[row[a]] for a in ASPECTS] for _, row in df.iterrows()],
        dtype=np.int32,
    )

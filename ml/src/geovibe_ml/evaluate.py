"""Evaluation metrics, baselines comparison, CV, and special probes (PRD 9.5)."""

from __future__ import annotations

import json
import random
import re
from collections.abc import Iterable
from pathlib import Path
from typing import Any

import numpy as np
import pandas as pd
from sklearn.metrics import confusion_matrix, precision_recall_fscore_support
from sklearn.model_selection import GroupKFold

from geovibe_ml.data import ASPECTS, LABEL_TO_INDEX, LABELS, encode_targets, prepare_training_frame
from geovibe_ml.model import apply_thresholds, train_aspect_cnn
from geovibe_ml.text import Vocabulary, encode_batch, tokenize_words

# Fresh evaluation probes for PRD 9.5 with zero exact or 3-gram overlap against committed CSVs.
SPECIAL_TEST_CASES: list[dict[str, Any]] = [
    {"category": "negation", "text": "stopkontak tidak tersedia di dekat kursi pojok", "expected": {"colokan": "neg"}},
    {"category": "negation", "text": "sinyal internet di ruangan ini kurang stabil untuk presentasi", "expected": {"wifi": "neg"}},
    {"category": "negation", "text": "teh tarik di warung kopi ini tidak mahal kok bagi pelajar", "expected": {"harga": "pos"}},
    {"category": "slang", "text": "kafe ini crowded abis sampai bising banget", "expected": {"keramaian": "neg"}},
    {"category": "slang", "text": "internet kenceng pol dan stopkontak melimpah", "expected": {"wifi": "pos", "colokan": "pos"}},
    {
        "category": "multi_aspect",
        "text": "ruangan tenang, stopkontak lengkap, internet lancar, tarif hemat",
        "expected": {"keramaian": "pos", "colokan": "pos", "wifi": "pos", "harga": "pos"},
    },
    {
        "category": "multi_aspect",
        "text": "halaman parkir lega tapi es kopi terlalu mahal",
        "expected": {"parkir": "pos", "harga": "neg"},
    },
    {"category": "oov", "text": "qwzx stopkontak gampang ditemukan di meja sudut kytp", "expected": {"colokan": "pos"}},
    {
        "category": "context",
        "text": "parkirannya sepi dan wifinya kenceng",
        "expected": {"parkir": "pos", "wifi": "pos", "keramaian": "none"},
    },
    {
        "category": "context",
        "text": "halaman parkir kosong melompong jam segini",
        "expected": {"parkir": "pos", "keramaian": "none"},
    },
    {"category": "negation", "text": "jaringan internetnya putus terus waktu rapat daring", "expected": {"wifi": "neg"}},
    {
        "category": "negation",
        "text": "kendaraan roda dua ditaruh di trotoar karena lahannya kecil",
        "expected": {"parkir": "neg"},
    },
]


def _normalize_space(text: str) -> str:
    return re.sub(r"\s+", " ", text.strip().lower())


def find_probe_leakage(
    probe_cases: list[dict[str, Any]],
    dataset_texts: Iterable[str],
    ngram_size: int = 3,
) -> list[dict[str, Any]]:
    """Returns probe entries that match dataset texts verbatim or share an n-gram of `ngram_size` words."""
    ref_norms: set[str] = set()
    ref_ngrams: set[tuple[str, ...]] = set()
    for raw in dataset_texts:
        ref_norms.add(_normalize_space(raw))
        tokens = tokenize_words(raw)
        for i in range(len(tokens) - ngram_size + 1):
            ref_ngrams.add(tuple(tokens[i : i + ngram_size]))

    leaks: list[dict[str, Any]] = []
    for case in probe_cases:
        text = case["text"]
        exact = _normalize_space(text) in ref_norms
        toks = tokenize_words(text)
        shared = [
            " ".join(toks[i : i + ngram_size])
            for i in range(len(toks) - ngram_size + 1)
            if tuple(toks[i : i + ngram_size]) in ref_ngrams
        ]
        if exact or shared:
            leaks.append({"text": text, "exact": exact, "shared_ngrams": shared})
    return leaks


def assert_no_probe_leakage(
    probe_cases: list[dict[str, Any]],
    dataset_texts: Iterable[str],
    ngram_size: int = 3,
) -> None:
    """Raises AssertionError if any probe case overlaps with training or bundle CSV sentences."""
    leaks = find_probe_leakage(probe_cases, dataset_texts, ngram_size=ngram_size)
    if leaks:
        raise AssertionError(f"Probe test leakage detected against dataset texts: {leaks}")


def _mean_or_none(values: list[float]) -> float | None:
    return round(float(np.mean(values)), 4) if values else None


def _fmt_metric(value: float | None) -> str:
    return "n/a" if value is None else f"{value:.4f}"


def evaluate_predictions(y_true: np.ndarray, y_pred: np.ndarray) -> dict[str, Any]:
    """Computes support-aware P/R/F1 per aspect & label, skipping 0-support labels from macro averages."""
    per_aspect: dict[str, Any] = {}
    aspect_macro_f1s: list[float] = []
    pos_f1s: list[float] = []
    neg_f1s: list[float] = []

    for a_idx, aspect in enumerate(ASPECTS):
        yt = y_true[:, a_idx]
        yp = y_pred[:, a_idx]
        p, r, f1, support = precision_recall_fscore_support(
            yt, yp, labels=[0, 1, 2], zero_division=0
        )
        cm = confusion_matrix(yt, yp, labels=[0, 1, 2]).tolist()
        per_label: dict[str, Any] = {}
        active_label_f1s: list[float] = []

        for l_idx, label in enumerate(LABELS):
            sup = int(support[l_idx])
            if sup > 0:
                f1_val: float | None = round(float(f1[l_idx]), 4)
                p_val: float | None = round(float(p[l_idx]), 4)
                r_val: float | None = round(float(r[l_idx]), 4)
                active_label_f1s.append(float(f1[l_idx]))
            else:
                f1_val = None
                p_val = None
                r_val = None
            per_label[label] = {
                "precision": p_val,
                "recall": r_val,
                "f1": f1_val,
                "support": sup,
            }

        aspect_macro = _mean_or_none(active_label_f1s)
        if active_label_f1s:
            aspect_macro_f1s.append(float(np.mean(active_label_f1s)))
        if int(support[LABEL_TO_INDEX["neg"]]) > 0:
            neg_f1s.append(float(f1[LABEL_TO_INDEX["neg"]]))
        if int(support[LABEL_TO_INDEX["pos"]]) > 0:
            pos_f1s.append(float(f1[LABEL_TO_INDEX["pos"]]))

        per_aspect[aspect] = {
            "macro_f1": aspect_macro,
            "per_label": per_label,
            "confusion_matrix": cm,
        }

    return {
        "macro_f1": _mean_or_none(aspect_macro_f1s),
        "positive_macro_f1": _mean_or_none(pos_f1s),
        "negative_macro_f1": _mean_or_none(neg_f1s),
        "per_aspect": per_aspect,
    }


def evaluate_special_cases(
    model,
    vocabulary: Vocabulary,
    thresholds: list[float],
    dataset_texts: Iterable[str] | None = None,
) -> list[dict[str, Any]]:
    """Evaluates PRD 9.5 required edge cases: negation, slang, multi-aspect, and OOV."""
    if dataset_texts is not None:
        assert_no_probe_leakage(SPECIAL_TEST_CASES, dataset_texts)

    texts = [case["text"] for case in SPECIAL_TEST_CASES]
    x = encode_batch(texts, vocabulary)
    probs = model.predict(x, verbose=0)
    preds = apply_thresholds(probs, thresholds)

    results: list[dict[str, Any]] = []
    for idx, case in enumerate(SPECIAL_TEST_CASES):
        predicted_map = {aspect: LABELS[int(preds[idx, a_idx])] for a_idx, aspect in enumerate(ASPECTS)}
        expected = case["expected"]
        passed = all(predicted_map[k] == v for k, v in expected.items())
        results.append(
            {
                "category": case["category"],
                "text": case["text"],
                "expected": expected,
                "predicted": {k: predicted_map[k] for k in expected},
                "passed": passed,
            }
        )
    return results


def _split_inner_validation(train_df: pd.DataFrame, seed: int) -> tuple[pd.DataFrame, pd.DataFrame]:
    """Holds out ~15% of places inside a CV fold for EarlyStopping so outer fold val stays unseen."""
    places = sorted(train_df["place_id"].unique())
    if len(places) < 2:
        return train_df, train_df
    rng = random.Random(seed)
    shuffled = list(places)
    rng.shuffle(shuffled)
    n_inner_val = max(1, round(len(shuffled) * 0.15))
    inner_val_places = set(shuffled[:n_inner_val])
    inner_tr = train_df[~train_df["place_id"].isin(inner_val_places)].reset_index(drop=True)
    inner_va = train_df[train_df["place_id"].isin(inner_val_places)].reset_index(drop=True)
    return inner_tr, inner_va


def cross_validate_by_place(
    human_pool_df: pd.DataFrame,
    synthetic_df: pd.DataFrame | None = None,
    n_splits: int = 5,
    seed: int = 42,
    epochs: int = 40,
    eval_threshold: float = 0.50,
) -> dict[str, Any]:
    """Runs GroupKFold cross-validation grouped by place_id outside the locked test split (PRD 9.5).

    Uses an inner place-grouped validation holdout for early stopping and evaluates the outer fold
    strictly with fixed `eval_threshold` so the held-out fold never influences training or thresholds.
    """
    unique_places = human_pool_df["place_id"].nunique()
    splits = min(n_splits, unique_places)
    if splits < 2:
        raise ValueError("Need at least 2 places for GroupKFold cross-validation")

    gkf = GroupKFold(n_splits=splits)
    fold_f1s: list[float] = []
    for fold_idx, (tr_idx, va_idx) in enumerate(gkf.split(human_pool_df, groups=human_pool_df["place_id"])):
        fold_train_human = human_pool_df.iloc[tr_idx].reset_index(drop=True)
        outer_val_human = human_pool_df.iloc[va_idx].reset_index(drop=True)
        inner_tr_human, inner_va_human = _split_inner_validation(fold_train_human, seed=seed + fold_idx)

        tr_combined, tr_weights = prepare_training_frame(inner_tr_human, synthetic_df=synthetic_df)
        vocab = Vocabulary.from_texts(tr_combined["text"])

        x_tr = encode_batch(tr_combined["text"], vocab)
        y_tr = encode_targets(tr_combined)
        x_inner_va = encode_batch(inner_va_human["text"], vocab)
        y_inner_va = encode_targets(inner_va_human)

        fold_model, _ = train_aspect_cnn(
            x_tr,
            y_tr,
            x_inner_va,
            y_inner_va,
            vocab_size=vocab.size,
            sample_weights=tr_weights,
            epochs=epochs,
            seed=seed + fold_idx,
        )
        x_outer_va = encode_batch(outer_val_human["text"], vocab)
        y_outer_va = encode_targets(outer_val_human)
        outer_probs = fold_model.predict(x_outer_va, verbose=0)
        outer_preds = apply_thresholds(outer_probs, eval_threshold)
        score = evaluate_predictions(y_outer_va, outer_preds)["macro_f1"]
        if score is not None:
            fold_f1s.append(score)

    return {
        "n_splits": splits,
        "eval_threshold": float(eval_threshold),
        "fold_macro_f1": fold_f1s,
        "min_macro_f1": round(float(min(fold_f1s)), 4),
        "max_macro_f1": round(float(max(fold_f1s)), 4),
        "mean_macro_f1": round(float(np.mean(fold_f1s)), 4),
    }


def save_evaluation_report(
    report: dict[str, Any],
    json_path: str | Path,
    md_path: str | Path,
) -> None:
    """Writes evaluation JSON and Spotless-compliant Markdown summary into ml/reports/."""
    j_path = Path(json_path)
    j_path.parent.mkdir(parents=True, exist_ok=True)
    with j_path.open("w", encoding="utf-8", newline="\n") as f:
        json.dump(report, f, indent=2, ensure_ascii=False)
        f.write("\n")

    cnn = report["human_test"]
    tfidf = report["baselines"]["tfidf_logreg"]
    maj = report["baselines"]["majority"]
    val_count = int(report["split"]["counts"]["val"])
    thresholds_str = ", ".join(f"`{k}`={v:.2f}" for k, v in report["thresholds"].items())
    threshold_note = (
        f"Ambang batas memakai nilai tetap `{next(iter(report['thresholds'].values())):.2f}` "
        f"(sampel validasi={val_count} < 30, belum cukup untuk kalibrasi grid)."
        if val_count < 30
        else f"Ambang batas hasil kalibrasi validasi: {thresholds_str}."
    )

    lines = [
        "# Laporan Evaluasi Model 1 (`AspectClassifier`)",
        "",
        f"- Model version: `{report['model_version']}`",
        f"- Seed: `{report['split']['seed']}`",
        f"- {threshold_note}",
        "",
        "## Perbandingan Model vs Baseline (Data Uji Manusia)",
        "",
        "> Rata-rata macro-F1 di bawah hanya menghitung label yang memiliki `support > 0`.",
        "",
        "| Model | Macro-F1 | Positive F1 | Negative F1 |",
        "|---|---:|---:|---:|",
        (
            f"| 1D-CNN (TFLite / Keras) | {_fmt_metric(cnn['macro_f1'])} | "
            f"{_fmt_metric(cnn['positive_macro_f1'])} | "
            f"{_fmt_metric(cnn['negative_macro_f1'])} |"
        ),
        (
            f"| TF-IDF + Logistic Regression | {_fmt_metric(tfidf['macro_f1'])} | "
            f"{_fmt_metric(tfidf['positive_macro_f1'])} | "
            f"{_fmt_metric(tfidf['negative_macro_f1'])} |"
        ),
        (
            f"| Majority Class | {_fmt_metric(maj['macro_f1'])} | "
            f"{_fmt_metric(maj['positive_macro_f1'])} | "
            f"{_fmt_metric(maj['negative_macro_f1'])} |"
        ),
        "",
        "## F1 Kueri & Cross-Validation",
        "",
        f"- Macro-F1 kueri uji: **{_fmt_metric(report['query_test']['macro_f1'])}**",
        (
            f"- GroupKFold per `place_id` ({report['cv']['n_splits']} fold, inner-val early stopping, "
            f"ambang tetap {report['cv'].get('eval_threshold', 0.5):.2f}): "
            f"rentang **{_fmt_metric(report['cv']['min_macro_f1'])} – {_fmt_metric(report['cv']['max_macro_f1'])}** "
            f"(rata-rata {_fmt_metric(report['cv']['mean_macro_f1'])})"
        ),
        "",
        "## Detail Per Aspek (Data Uji Manusia)",
        "",
        "| Aspek | Macro-F1 | F1 `pos` | F1 `neg` | F1 `none` | Support (`none`/`neg`/`pos`) |",
        "|---|---:|---:|---:|---:|---:|",
    ]
    for aspect in ASPECTS:
        a = cnn["per_aspect"][aspect]
        pl = a["per_label"]
        sup_str = f"{pl['none']['support']}/{pl['neg']['support']}/{pl['pos']['support']}"
        lines.append(
            f"| `{aspect}` | {_fmt_metric(a['macro_f1'])} | {_fmt_metric(pl['pos']['f1'])} | "
            f"{_fmt_metric(pl['neg']['f1'])} | {_fmt_metric(pl['none']['f1'])} | {sup_str} |"
        )

    special_passed = sum(1 for item in report["special_cases"] if item["passed"])
    lines.extend(
        [
            "",
            f"## Uji Kasus Khusus (PRD 9.5 — Lulus {special_passed}/{len(report['special_cases'])}, tanpa irisan data latih)",
            "",
            "| Kategori | Teks | Lulus? |",
            "|---|---|---|",
        ]
    )
    for item in report["special_cases"]:
        status = "Ya" if item["passed"] else "Tidak"
        lines.append(f"| `{item['category']}` | {item['text']} | {status} |")

    def _compare(name: str, ours: float, theirs: float) -> str:
        if ours >= theirs:
            return f"1D-CNN menyamai atau mengungguli TF-IDF+LogReg pada {name} ({ours:.4f} vs {theirs:.4f})."
        return f"TF-IDF+LogReg lebih tinggi pada {name} ({theirs:.4f} vs {ours:.4f})."

    notes = [
        _compare("macro-F1 uji", cnn["macro_f1"] or 0.0, tfidf["macro_f1"] or 0.0),
        _compare("F1 positif", cnn["positive_macro_f1"] or 0.0, tfidf["positive_macro_f1"] or 0.0),
        _compare("F1 negatif", cnn["negative_macro_f1"] or 0.0, tfidf["negative_macro_f1"] or 0.0),
        "Sesuai PRD 9.5, perbandingan ini dicatat untuk keputusan bersama. Aplikasi memakai 1D-CNN.",
        "Data uji hanya tulisan manusia. Label `neg` per aspek masih sedikit (lihat kolom support), "
        "sehingga skor per aspek harus dibaca bersama rentang CV 5-fold.",
    ]
    lines.extend(["", "## Catatan & Keputusan Model (PRD 9.5)", ""])
    lines.extend(f"- {note}" for note in notes)

    m_path = Path(md_path)
    m_path.parent.mkdir(parents=True, exist_ok=True)
    with m_path.open("w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")

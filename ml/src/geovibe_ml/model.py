"""Model 1 (1D-CNN), baselines, and threshold calibration (PRD 9.4, 9.5)."""

from __future__ import annotations

from collections import Counter

import numpy as np
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import f1_score

from geovibe_ml.data import ASPECTS, LABEL_TO_INDEX, LABELS
from geovibe_ml.text import MAX_TOKENS, tokenize_words


def build_aspect_cnn(
    vocab_size: int,
    max_tokens: int = MAX_TOKENS,
    embedding_dim: int = 32,
    conv_filters: int = 64,
    kernel_size: int = 3,
    dropout_rate: float = 0.3,
    learning_rate: float = 1e-3,
):
    """Builds the 1D-CNN aspect sentiment classifier specified in PRD 9.4."""
    import keras

    inputs = keras.Input(shape=(max_tokens,), dtype="int32", name="tokens")
    x = keras.layers.Embedding(input_dim=vocab_size, output_dim=embedding_dim, name="embedding")(inputs)
    x = keras.layers.Conv1D(
        filters=conv_filters,
        kernel_size=kernel_size,
        activation="relu",
        name="conv1d",
    )(x)
    x = keras.layers.GlobalMaxPooling1D(name="global_max_pool")(x)
    x = keras.layers.Dropout(rate=dropout_rate, name="dropout")(x)
    x = keras.layers.Dense(len(ASPECTS) * len(LABELS), name="logits")(x)
    x = keras.layers.Reshape((len(ASPECTS), len(LABELS)), name="reshape")(x)
    outputs = keras.layers.Softmax(axis=-1, name="probabilities")(x)

    model = keras.Model(inputs=inputs, outputs=outputs, name="aspect_classifier_cnn")
    model.compile(
        optimizer=keras.optimizers.Adam(learning_rate=learning_rate),
        loss=keras.losses.SparseCategoricalCrossentropy(from_logits=False),
    )
    return model


def compute_training_weights(
    y_train: np.ndarray,
    base_weights: np.ndarray,
    aspect_evidence_boost: float = 2.5,
) -> np.ndarray:
    """Expands sample weights to (N, 5) matching SparseCategoricalCrossentropy loss shape
    and boosts non-'none' aspect entries so 'none' does not dominate training."""
    signal_mask = y_train != LABEL_TO_INDEX["none"]
    per_entry = np.where(signal_mask, aspect_evidence_boost, 1.0).astype(np.float32)
    return (base_weights.astype(np.float32)[:, None] * per_entry).astype(np.float32)


def train_aspect_cnn(
    x_train: np.ndarray,
    y_train: np.ndarray,
    x_val: np.ndarray,
    y_val: np.ndarray,
    vocab_size: int,
    sample_weights: np.ndarray | None = None,
    epochs: int = 60,
    batch_size: int = 16,
    patience: int = 8,
    seed: int = 42,
):
    """Trains the 1D-CNN with reproducibility seed and early stopping on validation loss."""
    import keras

    keras.utils.set_random_seed(seed)
    model = build_aspect_cnn(vocab_size=vocab_size)
    weights = (
        np.ones(len(x_train), dtype=np.float32)
        if sample_weights is None
        else sample_weights.astype(np.float32)
    )
    weights = compute_training_weights(y_train, weights)

    callbacks = [
        keras.callbacks.EarlyStopping(
            monitor="val_loss",
            patience=patience,
            restore_best_weights=True,
        )
    ]
    history = model.fit(
        x_train,
        y_train,
        sample_weight=weights,
        validation_data=(x_val, y_val),
        epochs=epochs,
        batch_size=batch_size,
        callbacks=callbacks,
        verbose=0,
    )
    return model, history


def apply_thresholds(probs: np.ndarray, thresholds: float | list[float] = 0.5) -> np.ndarray:
    """Applies AspectClassifier.kt threshold rule: best prob < threshold -> NONE (0)."""
    if isinstance(thresholds, (int, float)):
        thresh_arr = np.full(len(ASPECTS), float(thresholds), dtype=np.float32)
    else:
        thresh_arr = np.asarray(thresholds, dtype=np.float32)
    best_idx = np.argmax(probs, axis=-1)
    best_conf = np.max(probs, axis=-1)
    none_idx = LABEL_TO_INDEX["none"]
    return np.where(best_conf < thresh_arr[None, :], none_idx, best_idx)


def calibrate_thresholds(
    val_probs: np.ndarray,
    y_val: np.ndarray,
    candidates: tuple[float, ...] = (0.45, 0.50, 0.55, 0.60, 0.65, 0.70),
    min_val_samples: int = 30,
    default_threshold: float = 0.50,
) -> list[float]:
    """Selects per-aspect confidence threshold maximizing supported macro-F1 on validation data,
    or falls back to fixed `default_threshold` when validation sample size is too small."""
    if len(y_val) < min_val_samples:
        return [float(default_threshold)] * len(ASPECTS)

    best_thresholds: list[float] = []
    for a_idx in range(len(ASPECTS)):
        y_true = y_val[:, a_idx]
        active_labels = [l_idx for l_idx in range(len(LABELS)) if np.any(y_true == l_idx)]
        if not active_labels:
            best_thresholds.append(float(default_threshold))
            continue

        probs_a = val_probs[:, a_idx, :]
        raw_pred = np.argmax(probs_a, axis=-1)
        raw_conf = np.max(probs_a, axis=-1)

        best_t = float(default_threshold)
        best_score = -1.0
        for t in candidates:
            pred_t = np.where(raw_conf < t, LABEL_TO_INDEX["none"], raw_pred)
            score = float(f1_score(y_true, pred_t, labels=active_labels, average="macro", zero_division=0))
            if score > best_score:
                best_score = score
                best_t = float(t)
        best_thresholds.append(best_t)
    return best_thresholds


class MajorityClassBaseline:
    """Predicts the most frequent training label independently for each aspect (PRD 9.5)."""

    def __init__(self) -> None:
        self.majority_: list[int] = [0] * len(ASPECTS)

    def fit(self, y_train: np.ndarray) -> MajorityClassBaseline:
        self.majority_ = [
            Counter(y_train[:, a_idx].tolist()).most_common(1)[0][0]
            for a_idx in range(len(ASPECTS))
        ]
        return self

    def predict(self, n_samples: int) -> np.ndarray:
        return np.tile(np.asarray(self.majority_, dtype=np.int32), (n_samples, 1))


class TfidfLogRegBaseline:
    """TF-IDF + per-aspect Logistic Regression baseline using core:model tokenizer (PRD 9.5)."""

    def __init__(self, max_features: int = 2000, seed: int = 42) -> None:
        self.vectorizer = TfidfVectorizer(
            tokenizer=tokenize_words,
            token_pattern=None,
            lowercase=False,
            ngram_range=(1, 2),
            max_features=max_features,
        )
        self.seed = seed
        self.models_: list[LogisticRegression | int] = []

    def fit(self, texts: list[str], y_train: np.ndarray) -> TfidfLogRegBaseline:
        x_tfidf = self.vectorizer.fit_transform(texts)
        self.models_ = []
        for a_idx in range(len(ASPECTS)):
            y_col = y_train[:, a_idx]
            unique = np.unique(y_col)
            if len(unique) < 2:
                self.models_.append(int(unique[0]))
            else:
                clf = LogisticRegression(
                    max_iter=1000,
                    class_weight="balanced",
                    random_state=self.seed,
                )
                clf.fit(x_tfidf, y_col)
                self.models_.append(clf)
        return self

    def predict(self, texts: list[str]) -> np.ndarray:
        x_tfidf = self.vectorizer.transform(texts)
        preds = np.zeros((len(texts), len(ASPECTS)), dtype=np.int32)
        for a_idx, model in enumerate(self.models_):
            if isinstance(model, int):
                preds[:, a_idx] = model
            else:
                preds[:, a_idx] = model.predict(x_tfidf)
        return preds

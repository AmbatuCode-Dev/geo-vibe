"""Keras pieces that make Model 2 monotonic by construction.

A network moves the same way as an input when every path from that input has non-negative
weights and every activation is non-decreasing. The first layer keeps a sign per input row; the
later layers keep all weights non-negative. Hour is free, because rush hour and night are windows.

Each layer mixes three non-decreasing activations, as in Runje and Shankaranarayana (2023),
"Constrained Monotonic Neural Networks": ReLU (convex), its mirror -ReLU(-x) (concave), and a
clip to -1..1 (saturating). ReLU alone would only allow convex shapes, and the rules have steps.
"""

from __future__ import annotations

import keras
import numpy as np
from keras import ops


@keras.saving.register_keras_serializable(package="geovibe")
class SignConstraint(keras.constraints.Constraint):
    """Keeps each kernel row at its sign: 1 non-negative, -1 non-positive, 0 free."""

    def __init__(self, signs: list[int]) -> None:
        self.signs = [int(s) for s in signs]

    def __call__(self, w):
        signs = ops.convert_to_tensor(np.asarray(self.signs, dtype="float32").reshape(-1, 1))
        return ops.where(signs > 0, ops.relu(w), ops.where(signs < 0, -ops.relu(-w), w))

    def get_config(self) -> dict:
        return {"signs": self.signs}


@keras.saving.register_keras_serializable(package="geovibe")
class MonotoneActivation(keras.layers.Layer):
    """Splits the units into ReLU, -ReLU(-x), and clip(x, -1, 1) thirds."""

    def call(self, x):
        third = x.shape[-1] // 3
        return ops.concatenate(
            [
                ops.relu(x[:, :third]),
                -ops.relu(-x[:, third : 2 * third]),
                ops.clip(x[:, 2 * third :], -1.0, 1.0),
            ],
            axis=-1,
        )


def kernel_sign_violations(model, first_layer_signs: list[int]) -> list[str]:
    """Kernel entries that break the sign rules. An empty list means the model is monotonic."""
    problems = []
    for layer in model.layers:
        if not isinstance(layer, keras.layers.Dense):
            continue
        kernel = np.asarray(layer.get_weights()[0])
        if isinstance(layer.kernel_constraint, SignConstraint):
            signs = np.asarray(first_layer_signs).reshape(-1, 1)
            bad = ((signs > 0) & (kernel < 0)) | ((signs < 0) & (kernel > 0))
        else:
            bad = kernel < 0
        if bad.any():
            problems.append(f"{layer.name}: {int(bad.sum())} weights with the wrong sign")
    return problems

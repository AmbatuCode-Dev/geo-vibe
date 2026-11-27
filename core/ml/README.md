# core:ml

On-device inference with LiteRT. Implements `AspectClassifier` and the MLP `RiskPredictor`.
Depends only on `core:model`.

Model files live in `src/main/assets/`. Asset names and tensor shapes are in `ModelSpecs.kt` and
follow PRD 9.4, 9.6 and 10. Inference runs on `Dispatchers.Default` (PRD 12).

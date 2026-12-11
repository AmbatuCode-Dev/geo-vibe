# core:ml

Inferensi di perangkat dengan LiteRT (`LiteRtAspectClassifier`). Mengimplementasikan
`AspectClassifier` (dan nantinya `RiskPredictor` versi MLP). Hanya bergantung pada `core:model`.

File model disimpan di `src/main/assets/`:

- `aspect_classifier.tflite`: model 1D-CNN float32 `[1, 32]` int32 → `[1, 5, 3]` float32
- `vocab.txt`: kosakata berurut `[PAD]`, `[UNK]`, kata-kata terindeks
- `model_meta.json`: versi model, urutan aspek/label, dan ambang keyakinan
- `parity_samples.json`: 20 sampel uji token & probabilitas referensi Python (PRD 9.6)

Nama aset dan bentuk tensor ada di `ModelSpecs.kt` dan mengikuti [PRD](../../docs/prd.md). Inferensi
berjalan di `Dispatchers.Default` melalui `CompiledModel` LiteRT (CPU). Parity token & dekoding
diuji di JVM (`./gradlew :core:ml:test`), sedangkan parity inferensi native penuh di perangkat
Android diuji lewat `./gradlew :core:ml:connectedDebugAndroidTest`.

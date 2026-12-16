# core:ml

Inferensi di perangkat dengan LiteRT. Mengimplementasikan `AspectClassifier`
(`LiteRtAspectClassifier`, Model 1) dan `RiskPredictor` (`LiteRtRiskPredictor`, Model 2). Hanya
bergantung pada `core:model`.

File model disimpan di `src/main/assets/`:

- `aspect_classifier.tflite`: model 1D-CNN float32 `[1, 32]` int32 → `[1, 5, 3]` float32
- `vocab.txt`: kosakata berurut `[PAD]`, `[UNK]`, kata-kata terindeks
- `model_meta.json`: versi model, urutan aspek/label, dan ambang keyakinan
- `parity_samples.json`: 20 sampel uji token & probabilitas referensi Python (PRD 9.6)
- `route_risk.tflite`: MLP risiko perjalanan float32 `[1, 5]` → `[1, 1]` (PRD 10)
- `risk_meta.json`: versi model, urutan fitur, serta rata-rata dan simpangan baku data latih untuk
  standarisasi
- `risk_parity_samples.json`: 20 masukan mentah dengan risiko dari TFLite Python, ditambah 20 pasang
  uji per fitur yang berarah (jarak, hujan, suhu, libur)

Nama aset dan bentuk tensor ada di `ModelSpecs.kt` dan mengikuti [PRD](../../docs/prd.md). Inferensi
berjalan di `Dispatchers.Default` melalui `CompiledModel` LiteRT (CPU). Kedua model dimuat saat
pertama dipakai; kegagalan muat atau inferensi dilaporkan sebagai `ModelUnavailableException`.
Untuk Model 2, `TripRisk` di `core:data` lalu memakai aturan MVP (`RuleRiskPredictor`).

Model 2 dilatih dengan data simulasi (lihat [ml/README.md](../../ml/README.md#model-2-risiko-perjalanan)),
jadi hasilnya mengikuti aturan tertulis tim, bukan risiko perjalanan nyata.

Parity token, dekoding, dan standarisasi diuji di JVM (`./gradlew :core:ml:test`), sedangkan parity
inferensi native penuh dan uji arah risiko Model 2 diuji di perangkat Android lewat
`./gradlew :core:ml:connectedDebugAndroidTest`.

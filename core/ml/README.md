# core:ml

Inferensi di perangkat dengan LiteRT. Mengimplementasikan `AspectClassifier` dan `RiskPredictor`
versi MLP. Hanya bergantung pada `core:model`.

File model disimpan di `src/main/assets/`. Nama aset dan bentuk tensor ada di `ModelSpecs.kt` dan
mengikuti [PRD](../../docs/prd.md). Inferensi berjalan di `Dispatchers.Default`.

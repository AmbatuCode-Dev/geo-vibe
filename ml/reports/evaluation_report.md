# Laporan Evaluasi Model 1 (`AspectClassifier`)

- Model version: `aspect-cnn-2026-12-12`
- Seed: `42`
- Ambang batas memakai nilai tetap `0.50` (sampel validasi=18 < 30, belum cukup untuk kalibrasi grid).

## Perbandingan Model vs Baseline (Data Uji Manusia)

> Rata-rata macro-F1 di bawah hanya menghitung label yang memiliki `support > 0`.

| Model | Macro-F1 | Positive F1 | Negative F1 |
|---|---:|---:|---:|
| 1D-CNN (TFLite / Keras) | 0.8189 | 0.8548 | 0.6227 |
| TF-IDF + Logistic Regression | 0.8600 | 0.8921 | 0.6957 |
| Majority Class | 0.2991 | 0.0000 | 0.0000 |

## F1 Kueri & Cross-Validation

- Macro-F1 kueri uji: **0.8568**
- GroupKFold per `place_id` (5 fold, inner-val early stopping, ambang tetap 0.50): rentang **0.6754 – 0.7824** (rata-rata 0.7340)

## Detail Per Aspek (Data Uji Manusia)

| Aspek | Macro-F1 | F1 `pos` | F1 `neg` | F1 `none` | Support (`none`/`neg`/`pos`) |
|---|---:|---:|---:|---:|---:|
| `colokan` | 0.8413 | 0.8571 | 0.6667 | 1.0000 | 32/2/3 |
| `wifi` | 0.5506 | 0.6667 | 0.0000 | 0.9851 | 33/1/3 |
| `harga` | 0.9467 | 1.0000 | 0.8571 | 0.9831 | 29/4/4 |
| `keramaian` | 0.8722 | 0.7500 | 0.9231 | 0.9434 | 26/7/4 |
| `parkir` | 0.8836 | 1.0000 | 0.6667 | 0.9841 | 31/2/4 |

## Uji Kasus Khusus (PRD 9.5 — Lulus 11/12, tanpa irisan data latih)

| Kategori | Teks | Lulus? |
|---|---|---|
| `negation` | stopkontak tidak tersedia di dekat kursi pojok | Ya |
| `negation` | sinyal internet di ruangan ini kurang stabil untuk presentasi | Ya |
| `negation` | teh tarik di warung kopi ini tidak mahal kok bagi pelajar | Ya |
| `slang` | kafe ini crowded abis sampai bising banget | Ya |
| `slang` | internet kenceng pol dan stopkontak melimpah | Ya |
| `multi_aspect` | ruangan tenang, stopkontak lengkap, internet lancar, tarif hemat | Ya |
| `multi_aspect` | halaman parkir lega tapi es kopi terlalu mahal | Ya |
| `oov` | qwzx stopkontak gampang ditemukan di meja sudut kytp | Ya |
| `context` | parkirannya sepi dan wifinya kenceng | Ya |
| `context` | halaman parkir kosong melompong jam segini | Ya |
| `negation` | jaringan internetnya putus terus waktu rapat daring | Ya |
| `negation` | kendaraan roda dua ditaruh di trotoar karena lahannya kecil | Tidak |

## Catatan & Keputusan Model (PRD 9.5)

- TF-IDF+LogReg lebih tinggi pada macro-F1 uji (0.8600 vs 0.8189).
- TF-IDF+LogReg lebih tinggi pada F1 positif (0.8921 vs 0.8548).
- TF-IDF+LogReg lebih tinggi pada F1 negatif (0.6957 vs 0.6227).
- Sesuai PRD 9.5, perbandingan ini dicatat untuk keputusan bersama. Aplikasi memakai 1D-CNN.
- Data uji hanya tulisan manusia. Label `neg` per aspek masih sedikit (lihat kolom support), sehingga skor per aspek harus dibaca bersama rentang CV 5-fold.

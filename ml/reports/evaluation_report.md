# Laporan Evaluasi Model 1 (`AspectClassifier`)

- Model version: `aspect-cnn-2026-12-08`
- Seed: `42`
- Ambang batas memakai nilai tetap `0.50` (sampel validasi=19 < 30, belum cukup untuk kalibrasi grid).

## Perbandingan Model vs Baseline (Data Uji Manusia)

> Rata-rata macro-F1 di bawah hanya menghitung label yang memiliki `support > 0`.

| Model | Macro-F1 | Positive F1 | Negative F1 |
|---|---:|---:|---:|
| 1D-CNN (TFLite / Keras) | 0.7324 | 0.7133 | 0.5111 |
| TF-IDF + Logistic Regression | 0.7347 | 0.6286 | 0.6033 |
| Majority Class | 0.3106 | 0.0000 | 0.0000 |

## F1 Kueri & Cross-Validation

- Macro-F1 kueri uji: **0.9333**
- GroupKFold per `place_id` (5 fold, inner-val early stopping, ambang tetap 0.50): rentang **0.6739 – 0.8403** (rata-rata 0.7594)

## Detail Per Aspek (Data Uji Manusia)

| Aspek | Macro-F1 | F1 `pos` | F1 `neg` | F1 `none` | Support (`none`/`neg`/`pos`) |
|---|---:|---:|---:|---:|---:|
| `colokan` | 0.7617 | 0.8000 | 0.5000 | 0.9851 | 34/1/3 |
| `wifi` | 0.5905 | 0.8000 | 0.0000 | 0.9714 | 34/1/3 |
| `harga` | 0.8414 | 0.6667 | 0.8889 | 0.9688 | 33/4/1 |
| `keramaian` | 0.8115 | 0.8000 | 0.6667 | 0.9677 | 30/5/3 |
| `parkir` | 0.6569 | 0.5000 | 0.5000 | 0.9706 | 35/1/2 |

## Uji Kasus Khusus (PRD 9.5 — Lulus 6/8, tanpa irisan data latih)

| Kategori | Teks | Lulus? |
|---|---|---|
| `negation` | stopkontak tidak tersedia di dekat kursi pojok | Ya |
| `negation` | sinyal internet di ruangan ini kurang stabil untuk presentasi | Ya |
| `negation` | teh tarik di warung kopi ini tidak mahal kok bagi pelajar | Ya |
| `slang` | kafe ini crowded abis sampai bising banget | Ya |
| `slang` | internet kenceng pol dan stopkontak melimpah | Ya |
| `multi_aspect` | ruangan tenang, stopkontak lengkap, internet lancar, tarif hemat | Tidak |
| `multi_aspect` | halaman parkir lega tapi es kopi terlalu mahal | Ya |
| `oov` | qwzx stopkontak gampang ditemukan di meja sudut kytp | Tidak |

## Catatan & Keputusan Model (PRD 9.5)

- TF-IDF+LogReg unggul tipis pada macro-F1 uji (0.7347 vs 0.7324), sedangkan 1D-CNN unggul pada positive F1 serta macro-F1 kueri; sesuai PRD 9.5 hasil dicatat untuk keputusan bersama.
- TF-IDF+LogReg juga lebih tinggi pada F1 negatif (0.6033 vs 0.5111); keterbatasan ini dicatat untuk ditambah data manusia berlabel `neg` di v1.0.
- Jumlah data manusia untuk `wifi neg` saat ini sangat terbatas (2 kalimat dari 2 tempat), sehingga skor aspek individual ber-support rendah harus dibaca bersama rentang CV 5-fold dan perlu diperkaya pada fase v1.0.

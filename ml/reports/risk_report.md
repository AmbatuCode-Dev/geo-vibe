# Laporan Evaluasi Model 2 (Risiko Perjalanan)

Versi model: `risk-mlp-2026-12-15`

Data **simulasi**: 1.000 perjalanan acak yang diberi label oleh aturan tertulis di
`ml/src/geovibe_ml/risk.py`. Angka di bawah hanya menunjukkan seberapa dekat MLP mengikuti aturan
itu, bukan akurasi risiko perjalanan nyata.

| Ukuran | Nilai |
|---|---|
| Baris latih / validasi / uji | 700 / 150 / 150 |
| MAE uji (target <= 0,10) | 0.0320 |
| MAE uji, cerah / hujan | 0.0265 / 0.0380 |
| MAE validasi | 0.0317 |
| MAE aturan MVP (4 nilai) pada data uji yang sama | 0.0493 |

## Arah risiko

Model dibuat monoton sejak rancangannya (`ml/src/geovibe_ml/monotone.py`): bobot dari jarak, hujan,
dan suhu tidak pernah negatif, bobot dari hari libur tidak pernah positif, dan semua fungsi aktivasi
tidak pernah turun. Jadi arah ini berlaku untuk semua masukan, bukan hanya yang diuji. Jam bebas,
karena jam sibuk dan malam adalah rentang waktu. Bobot yang salah tanda: 0.

Akibatnya, dua tempat dengan ulasan yang sama selalu mengurutkan yang lebih dekat lebih dulu.

| Perubahan | Risiko harus | Pasangan uji (ikut ke aplikasi) | Pasangan tambahan | Langkah sapuan yang salah arah |
|---|---|---|---|---|
| Jarak naik | tidak turun | 0 dari 20 | 0 dari 1000 | 0 |
| Hari libur | tidak naik | 0 dari 20 | 0 dari 1000 | 0 |
| Hujan naik | tidak turun | 0 dari 20 | 0 dari 1000 | 0 |
| Suhu naik | tidak turun | 0 dari 20 | 0 dari 1000 | 0 |

Sapuan: dari tiap baris data uji (150 baris), satu fitur digeser bertahap dari nilai
terendah ke tertinggi (jarak per 0,1 km, hujan per 0,5 mm/jam, suhu per 0,25 °C). Uji hujan PRD
adalah 20 pasang hujan di kolom pertama.

Aturan MVP hanya memakai hujan dan jarak, sehingga tidak bisa mengikuti jam sibuk, malam, hujan
lebat, dan panas.

# ml

Pelatihan dan evaluasi untuk dua model di perangkat: classifier sentimen aspek dan model risiko
perjalanan.

## Susunan folder

| Path | Isi |
|---|---|
| `data/` | File CSV berizin dan aturan pelabelan. `data/raw/` diabaikan oleh git, untuk data yang tidak boleh masuk ke repositori, misalnya dataset publik yang izin redistribusinya belum jelas. |
| `notebooks/` | Notebook pelatihan dan evaluasi, dijalankan di Google Colab |
| `src/geovibe_ml/` | Kode Python yang di-import oleh notebook |
| `reports/` | Skor F1 dan confusion matrix |

## Format data

Kolom CSV mengikuti aturan label di [PRD](../docs/prd.md#91-aturan-label): `id`, `place_id`, `text`, `source`, `colokan`, `wifi`,
`harga`, `keramaian`, `parkir`, `annotator`, `license`, dan `synthetic`. Nilai label adalah `pos`,
`neg`, atau `none`; nilai `synthetic` adalah `true` atau `false`. Nama pengulas tidak disimpan.

## Lingkungan

Python 3.13, sesuai versi runtime Google Colab. Versi di `pyproject.toml` dikunci sama dengan versi
bawaan Colab, sehingga memasang paket ini tidak menggantinya. Perbarui versi yang dikunci saat Colab
melakukan upgrade.

Di notebook Colab, clone repositori lalu pasang folder ini sebagai paket:

```python
%pip install -e geo-vibe/ml
```

Setelah itu, notebook mengimpor kode bersama dengan `import geovibe_ml`.

## Serah terima ke aplikasi

Tokenizer harus mengikuti aturan di [PRD](../docs/prd.md#93-tokenizer) persis, karena aplikasi mengimplementasikannya ulang di
Kotlin.

Pembaruan model dikirim dalam satu pull request berisi `aspect_classifier.tflite`, `vocab.txt`,
`model_meta.json`, dan `parity_samples.json` di `core/ml/src/main/assets/`, bersama notebook dan
laporan evaluasinya. Untuk Model 2, isinya `route_risk.tflite`, `risk_meta.json`, dan
`risk_parity_samples.json`, bersama `notebooks/train_risk_model.ipynb` dan `reports/risk_report.md`.

## Dataset di `data/`

- `reviews_human.csv`: kalimat ulasan asli dari Google Form responden yang telah menyetujui
  penggunaan anonim (`source=friend_form`, `license=friend-consented`, `synthetic=false`).
- `queries.csv`: kueri pencarian pendek (<= 32 token) mencakup aspek tunggal, gabungan, negasi,
  dan bahasa santai (`source=team_query`, `license=team-original`, `synthetic=false`).
- `reviews_synthetic.csv`: data latih tambahan untuk tempat fiktif `sample-01` s/d `sample-32`
  (`source=llm_synthetic`, `license=synthetic-llm`, `synthetic=true`) guna menyeimbangkan label
  positif/negatif saat pelatihan dan tidak dipakai pada validasi maupun uji akhir.

- `places_real.csv`: koordinat tempat di `reviews_human.csv`, dari OpenStreetMap (© OpenStreetMap
  contributors, ODbL) atau dari tim (`osm_type=team`, disetujui tech lead). Baris tanpa koordinat
  tidak masuk bundel; kolom `note` menjelaskan alasannya. `reviews_from` memakai ulasan form tempat
  lain, untuk satu jawaban tentang semua cabang Starbucks (keputusan tim).

- `form_question_labels.csv`: label aspek untuk jawaban form pendek yang aspeknya hanya terlihat dari
  pertanyaannya (misalnya "kenceng banget" di pertanyaan wifi). Dipakai bundel dan pelatihan
  (`apply_question_labels`), dan hanya mengisi label yang masih `none`.

Bundel aplikasi dibuat dari file-file ini dengan `python -m geovibe_ml.bundle --data-version
<tanggal>` dari folder `src/`.

### Catatan pembuatan & audit data (PRD 9.1, 9.2, 9.5)

- Model pencipta data sintetis: LLM assistant (Antigravity / Gemini) — dihasilkan terkurasi untuk
  menyeimbangkan aspek `colokan`, `wifi`, `harga`, `keramaian`, dan `parkir` (termasuk negasi,
  multi-aspek, typo ringan, dan kalimat netral `none`).
- Inti prompt: *"Buat kalimat ulasan kafe fiktif bahasa Indonesia gaya mahasiswa (maks 32 token, 1
  kalimat per baris, untuk tempat fiktif `sample-01`..`sample-26`) yang fokus pada 5 aspek Betah,
  mencakup contoh negatif/negasi serta multi-aspek pada colokan/wifi/harga/keramaian/parkir serta
  kalimat netral, dan beri label ketat sesuai aturan PRD 9.1."*
- Batch kedua (`syn_0257`..`syn_0326`, `annotator=claude_llm`, Claude dari Anthropic) menyasar
  kelemahan model v0: wifi, colokan, dan parkir negatif; "parkiran sepi/kosong" yang berarti parkir
  saja tanpa keramaian; kalimat kontras seperti "parkiran sepi, tapi di dalam rame"; multi-aspek; dan
  kalimat netral. Inti prompt: *"Tulis kalimat ulasan atau kueri kafe fiktif bahasa Indonesia santai
  untuk kelemahan berikut, dan beri label sesuai PRD 9.1; kata sepi atau kosong yang menjelaskan
  parkiran hanya diberi label parkir."*
- Dampak batch kedua (CV 5-fold per tempat, semua data manusia, label pertanyaan form dipakai):
  rata-rata macro-F1 0,789 / 0,795 dengan sintetis lama dan 0,788 / 0,770 dengan sintetis baru
  (seed 42 / 7). Untuk ulasan manusia biasa tidak ada kenaikan; selisihnya masih di dalam rentang
  antar-fold. Kenaikan terlihat di uji kasus khusus (7/12 menjadi 11/12), termasuk "parkirannya
  sepi dan wifinya kenceng". Kalimat sintetis dan kasus khusus baru ditulis oleh model yang sama,
  jadi kenaikan itu bisa sebagian karena gaya bahasa yang mirip.
- **Audit manual 10% data sintetis (PRD 9.2):** 26 dari 256 baris batch pertama (~10,2%, perwakilan 1 kalimat per
  tempat `sample-01`..`sample-26`) telah ditandai `annotator=hamim` untuk pemeriksaan manual label
  sesuai aturan PRD 9.1. Dari batch kedua, 7 dari 70 baris (satu per jenis kelemahan) diperiksa
  `hamim`, sehingga totalnya 33 dari 326 baris (~10,1%).
- **Pelabelan ganda 50 kalimat (PRD 9.1):** pelabelan data manusia saat ini dikerjakan oleh satu
  anotator (`hamim`). Uji kesepakatan dua penilai pada 50 kalimat (target ≥ 80%) belum dilakukan
  dan dijadwalkan sebelum rilis v1.0.
- **Perbandingan baseline (PRD 9.5):** ringkasan F1 per aspek & label (termasuk F1 negatif CNN vs
  TF-IDF+LogReg serta catatan rendahnya jumlah sampel `wifi neg` manusia) dicatat lengkap di
  `reports/evaluation_report.md` untuk keputusan bersama tim.

## Model 2: risiko perjalanan

MLP kecil (Dense 16 → Dense 8 → Dense 1 sigmoid, PRD 10) yang memberi risiko 0 sampai 1 dari jarak
(km), jam, libur (0/1), hujan (mm/jam), dan suhu (°C), dengan urutan fitur yang sama di Python
(`risk.FEATURES`) dan Kotlin (`RiskModelSpec.FEATURES`). Masukan distandarisasi dengan rata-rata dan
simpangan baku data latih yang disimpan di `risk_meta.json`.

**Monoton sejak rancangan** (`monotone.py`). Jarak, hujan, atau suhu yang naik tidak pernah
menurunkan risiko, dan hari libur tidak pernah menaikkannya, untuk semua masukan. Caranya: bobot
lapis pertama dari fitur itu dijaga tandanya, bobot lapis berikutnya tidak pernah negatif, dan
aktivasinya campuran ReLU, cermin ReLU, dan clip yang semuanya tidak pernah turun (Runje dan
Shankaranarayana, 2023). Hanya jam yang bebas, karena jam sibuk dan malam adalah rentang. Tanpa ini,
MLP biasa sempat menilai tempat 0,3 km sedikit lebih berisiko daripada tempat 1,5 km, sehingga
tempat yang lebih jauh naik di atas tempat yang lebih dekat dengan ulasan yang sama.

**Data simulasi.** Tidak ada data perjalanan nyata. `simulate_trips` membuat 1.000 perjalanan acak
(jarak 0,1–8 km, jam 0–23, 15% libur, separuh hujan, suhu 24–36 °C) dengan seed 42, lalu memberi
label dengan `rule_risk`. Datanya dibuat ulang di notebook, jadi tidak ada CSV yang disimpan.
Hasil model hanya menunjukkan bahwa MLP mengikuti aturan ini, bukan akurasi risiko nyata.

**Aturan simulasi.** PRD hanya menulis aturan MVP, yang tidak memakai jam, libur, dan suhu. Aturan
di bawah sama dengan aturan MVP pada kondisi normal, lalu ditambah penyesuaian kecil. Tambahan ini
asumsi tim ML dan perlu disetujui tim:

| Kondisi | Risiko |
|---|---|
| Cerah, ≤ 3 km / > 3 km (MVP) | 0,2 / 0,4 |
| Hujan, ≤ 3 km / > 3 km (MVP) | 0,5 / 0,8 |
| Hujan lebat ≥ 10 mm/jam | +0,1 |
| Jam sibuk 07–09 atau 16–19, bukan hari libur | +0,1 |
| Malam 22–04 | +0,05 |
| Cerah, suhu ≥ 33 °C, dan jarak > 1 km | +0,05 |
| Batas akhir | 0,05–0,95 |

**Hasil** (`reports/risk_report.md`, versi `risk-mlp-2026-12-15`, split acak 700/150/150):

- MAE uji 0,032 (target PRD ≤ 0,10). Sebagai pembanding, aturan MVP saja mendapat 0,049 pada data
  uji yang sama, karena tidak mengikuti jam, hujan lebat, dan panas.
- Arah risiko: 0 kegagalan untuk jarak, hujan, suhu, dan libur, baik pada 20 pasang uji per fitur
  (termasuk uji hujan PRD), 1.000 pasang tambahan per fitur, maupun sapuan bertahap dari 150 baris
  uji. Notebook dan ekspor berhenti bila ada bobot yang salah tanda atau langkah yang salah arah.
- Kelemahan yang tersisa: tambahan jam sibuk saat hujan dan dekat belum terikuti (sekitar 0,53–0,54,
  aturannya 0,60). MAE tetap jauh di bawah target.
- Selisih Keras dan TFLite 3e-07. Ukuran `route_risk.tflite` sekitar 7 KB.

Di aplikasi, `LiteRtRiskPredictor` menjalankan model ini. Bila model gagal dimuat atau keluarannya
di luar 0..1, pencarian memakai aturan MVP (`RuleRiskPredictor`). Tanpa cuaca, risiko tetap 0,5 dan
model tidak dipanggil (PRD P1-4).

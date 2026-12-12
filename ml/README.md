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
laporan evaluasinya.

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

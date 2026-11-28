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

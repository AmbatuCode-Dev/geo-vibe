# core:data

Backend lokal: data bundel, pencarian, peringkat, alasan, risiko perjalanan, cuaca Open-Meteo, dan
ulasan pengguna di Room. Hanya bergantung pada `core:model`.

| Kelas | Kontrak | Isi |
|---|---|---|
| `CatalogRepository` | — | Membaca `bundle.json` sekali ke memori; gagal baca tidak di-cache, jadi bisa dicoba lagi |
| `BundleSearchPlaces` | `SearchPlaces` | Radius, harga, aspek dari tombol dan teks, skor, risiko, kutipan (PRD 11) |
| `BundleGetPlaceDetail` | `GetPlaceDetail` | Satu tempat, kutipan per aspek, ulasan pengguna |
| `BundleAreaSource` | `AreaSource` | Area pilot dari bundel |
| `RuleRiskPredictor` | `RiskPredictor` | Aturan risiko MVP (PRD 10); juga cadangan bila MLP gagal |
| `UnavailableWeatherSource` | `WeatherSource` | MVP: cuaca hanya dari Simulasi |
| `OpenMeteoWeatherSource` | `WeatherSource` | v1.0: cuaca langsung, batas tunggu 2 detik, cache 60 menit |
| `RoomUserReviews` | `UserReviews` | v1.0: ulasan pengguna, satu per tempat, hanya di perangkat (P1-5) |
| `DeviceData` | — | Pintu masuk Room untuk `app`: cuaca dan ulasan pengguna dari satu database |

## Pencarian hibrida (v1.0, P1-1)

`TfIdfIndex` dibangun sekali dari semua kalimat bundel; satu kalimat adalah satu dokumen.

- IDF: `ln((1 + N) / (1 + df)) + 1`, sama dengan `smooth_idf` sklearn. Vektor dinormalisasi L2.
- Kata dipotong dengan `Tokenizer.words`, jadi aturannya sama dengan Model 1. Kata di luar
  kosakata bundel diabaikan.
- `sim` sebuah tempat adalah cosine tertinggi antara teks kueri dan kalimat tempat itu, dan kalimat
  itu menjadi kutipan.
- Skor akhir: `0.5 * aspek + 0.2 * sim + 0.3 * (1 - risiko)`. Tanpa teks kueri, `sim` = 0 dan
  kutipan kembali memakai kalimat terbaru yang cocok dengan aspek (P0-6).
- `hybridRetrieval = false` mengembalikan rumus MVP `0.7 * aspek + 0.3 * (1 - risiko)`.

## Cuaca Open-Meteo (v1.0)

- `GET https://api.open-meteo.com/v1/forecast?current=precipitation,temperature_2m`.
- Koordinat dibulatkan ke 2 desimal (sekitar 1 km) sebelum dikirim dan dipakai sebagai kunci cache
  (PRD 13).
- `precipitation` adalah mm dalam satu interval (biasanya 15 menit); nilainya diubah ke mm per jam.
- Cache di tabel `weather_cache` berlaku 60 menit dan dipakai tanpa jaringan. Mode luring hanya
  memakai cache.
- Lewat 2 detik, error HTTP, atau JSON rusak menghasilkan `null`, dan pencarian memakai risiko 0.5
  dengan pemberitahuan `WEATHER_UNAVAILABLE`.

## Ulasan pengguna (v1.0, P1-5)

| Tabel | Isi |
|---|---|
| `reviews` | Satu baris per tempat (`place_id` unik); `source` = `user` |
| `review_sentences` | Kalimat ulasan berurutan, dipotong dengan `SentenceSplitter` |
| `review_aspects` | Satu baris per aspek per kalimat: `label` dari model dan `corrected_label` dari pengguna, disimpan terpisah |

- Menyimpan lagi untuk tempat yang sama mengganti ulasan lama dalam satu transaksi.
- Bila model gagal dimuat, `analyze` tetap mengembalikan kalimat tanpa prediksi dan
  `modelVersion = null`, jadi pengguna melabeli sendiri.
- Ulasan pengguna tidak mengubah skor bundel.
- File `betah.db` dikecualikan dari Android Auto Backup (`app/src/main/res/xml`), sesuai PRD 13.
- Migrasi database 1 ke 2 memakai `AutoMigration`; hanya menambah tabel.

Data bundel disimpan di memori, bukan di Room. Alasannya ada di
[ADR 0005](../../docs/adr/0005-bundle-in-memory.md).

## Format `bundle.json`

Lokasi: `src/main/assets/bundle/bundle.json`. Isinya divalidasi saat dimuat; file yang melanggar
aturan ditolak dan aplikasi menampilkan `DataUnavailable`.

```json
{
  "data_version": "2026.12.04-sample",
  "areas": [{ "id": "tebet", "name": "Tebet", "lat": -6.2262, "lon": 106.8583 }],
  "holidays": ["2026-12-25"],
  "places": [{
    "id": "sample-kopi-senja",
    "name": "Kopi Senja Tebet",
    "area": "tebet",
    "lat": -6.2291, "lon": 106.8551,
    "price_min": 25000, "price_max": 40000, "price_checked_at": "2026-11-20",
    "opening_hours": "Mo-Su 08:00-22:00",
    "status": "active",
    "is_sample": true,
    "source": "synthetic",
    "reviews": [{
      "id": "senja-1", "created_at": "2026-11-18",
      "source": "synthetic", "license": "team-synthetic", "synthetic": true,
      "sentences": [{ "text": "Colokan ada di tiap meja.", "labels": { "colokan": "pos" } }]
    }]
  }]
}
```

| Field | Aturan |
|---|---|
| `data_version` | Wajib, tidak kosong. Ganti setiap kali data berubah (PRD P2-2) |
| `areas` | Pilihan cepat lokasi di layar Cari, bukan batas pencarian |
| `holidays` | Tanggal libur nasional `YYYY-MM-DD`, untuk risiko dan jam buka `PH` |
| `places[].price_*` | Rupiah per orang. `price_min` dan `price_max` diisi berdua atau tidak sama sekali |
| `places[].opening_hours` | Sintaks `opening_hours` OpenStreetMap. Yang tidak terbaca menjadi "belum tahu buka" |
| `places[].status` | `active` atau `closed_permanently`; yang tutup permanen tidak pernah ditampilkan |
| `places[].is_sample` | `true` untuk tempat fiktif; UI memberi label "Contoh" |
| `places[].reviews` | Kosong untuk tempat OpenStreetMap tanpa ulasan |
| `reviews[].synthetic` | Ulasan sintetis hanya boleh ada di tempat `is_sample` (PRD 9.2) |
| `sentences[].labels` | Kunci aspek `colokan`, `wifi`, `harga`, `keramaian`, `parkir`; nilai `pos`, `neg`, atau `none`. Aspek yang tidak ditulis dianggap `none` |

Hitungan "8 dari 10" adalah jumlah kalimat berlabel, sama seperti tabel `review_aspects` di PRD.
Kutipan selalu satu kalimat asli dari `sentences[].text`.

### Data contoh

Bundel dibuat dari `ml/data` dengan `python -m geovibe_ml.bundle --data-version <tanggal>`
(jalankan dari `ml/src`); jangan ubah `bundle.json` dengan tangan.

- Tempat asli: tempat dari `ml/data/places_real.csv` yang punya koordinat OpenStreetMap atau tim
  (`source` = `osm:<tipe>/<id>` atau `team`), dengan ulasan form yang disetujui (`license` =
  `friend-consented`). Jam buka dan harga dari tim, dengan `price_checked_at`.
- Tempat Contoh: hanya tiga tempat fiktif untuk kasus tepi (dua tanpa ulasan, satu tutup permanen).
  Tempat Contoh berulasan dihapus setelah tempat asli masuk.

## Test

- Unit test berjalan di JVM dan memakai fake dari `core:testing`: `.\gradlew.bat :core:data:test`.
- `BundleParserTest` memeriksa bahwa `bundle.json` yang dibundel selalu valid.
- Test DAO berjalan di perangkat atau emulator: `.\gradlew.bat :core:data:connectedDebugAndroidTest`.
- Room mengekspor schema setiap versi database ke `schemas/`. Commit file-file tersebut; file itu
  dibutuhkan untuk menguji migrasi.

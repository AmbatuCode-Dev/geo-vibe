# core:data

Backend lokal: data bundel, pencarian, peringkat, alasan, dan risiko perjalanan berbasis aturan.
Nanti juga Room untuk ulasan pengguna, Retrofit (Open-Meteo), dan TF-IDF. Hanya bergantung pada
`core:model`.

| Kelas | Kontrak | Isi |
|---|---|---|
| `CatalogRepository` | — | Membaca `bundle.json` sekali ke memori; gagal baca tidak di-cache, jadi bisa dicoba lagi |
| `BundleSearchPlaces` | `SearchPlaces` | Radius, harga, aspek dari tombol dan teks, skor MVP, risiko, kutipan (PRD 11) |
| `BundleGetPlaceDetail` | `GetPlaceDetail` | Satu tempat, kutipan per aspek, ulasan pengguna |
| `BundleAreaSource` | `AreaSource` | Area pilot dari bundel |
| `RuleRiskPredictor` | `RiskPredictor` | Aturan risiko MVP (PRD 10); juga cadangan bila MLP gagal |
| `UnavailableWeatherSource` | `WeatherSource` | MVP: cuaca hanya dari Simulasi |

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

Bundel saat ini hanya berisi tempat dan ulasan fiktif untuk demo: semua tempat `is_sample` dan
semua ulasan `synthetic`. Data tim dan tempat OpenStreetMap asli ditambahkan oleh pemilik data,
dengan catatan sumber dan lisensi untuk setiap ulasan.

## Test

- Unit test berjalan di JVM dan memakai fake dari `core:testing`: `.\gradlew.bat :core:data:test`.
- `BundleParserTest` memeriksa bahwa `bundle.json` yang dibundel selalu valid.
- Test DAO berjalan di perangkat atau emulator: `.\gradlew.bat :core:data:connectedDebugAndroidTest`.
- Room mengekspor schema setiap versi database ke `schemas/`. Commit file-file tersebut; file itu
  dibutuhkan untuk menguji migrasi.

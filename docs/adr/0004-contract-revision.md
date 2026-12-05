# 4. Revisi kontrak antarfungsi

- Status: diterima
- Tanggal: 2026-12-04

## Konteks

Kontrak dari [ADR 0003](0003-cross-team-contracts.md) belum mencakup beberapa kebutuhan
[PRD](../prd.md) dan [arah desain v2](../design/betah-direction-v2.md):

- Frontend tidak punya cara membaca daftar area pilot (P0-1), memuat ulang layar Detail dari id
  (P0-7), atau menyimpan ulasan sendiri (P1-5).
- Simulasi cuaca dan mode offline (P0-8) tidak punya jalur. `SearchQuery` hanya membawa lokasi dan
  jam. Bila app membungkus `WeatherSource` agar mengembalikan `null` saat offline, cache cuaca yang
  masih segar ikut terlewati (P1-3).
- Hasil pencarian tidak menyebut aspek yang dicari, padahal UI harus menandainya (P0-2) dan menyusun
  "8 dari 10 ulasan". Untuk Rame, hitungannya adalah ulasan keramaian negatif.
- Ambang keyakinan ditetapkan tim ML dan disimpan bersama model di `core:ml`, tetapi ADR 0003
  menyerahkannya ke pemanggil di `core:data`, yang tidak boleh bergantung pada `core:ml`. Kolom
  `review_aspects.model_version` juga butuh versi model.
- `FakeAspectClassifier` mengembalikan map kosong, padahal kontraknya menjanjikan kelima aspek.
- Saran moda (P1-4) adalah aturan bisnis dan sebaiknya tidak dihitung di UI.

## Keputusan

- **Kontrak baru:**
  - `AreaSource` mengembalikan area pilot.
  - `GetPlaceDetail` memuat satu tempat dari id dalam konteks sebuah `SearchQuery`, beserta
    kutipan per aspek dan ulasan pengguna.
  - `UserReviews` menganalisis, menyimpan, membaca, dan menghapus ulasan pengguna. Setiap tempat
    punya paling banyak satu ulasan (keputusan PM, 2 Des 2026). Prediksi model dan koreksi
    pengguna disimpan terpisah.
- **Simulasi:** `SearchQuery` mendapat `weather: WeatherSetting` (`Live`, `Fixed`, `Unavailable`)
  dan `offline: Boolean`. `WeatherSource.current` mendapat `allowNetwork`, sehingga mode offline
  tetap memakai cache yang segar.
- **Hasil:** `SearchOutcome.Results` membawa `searchedAspects` dan wajib berisi 1–3 tempat. Hasil
  kosong selalu berupa `NoResults`, dan `NoResults.withoutPriceFilter` memberi tahu UI kapan
  menawarkan hapus filter harga. `PlaceResult.evidence()` menghitung bukti untuk satu aspek yang
  dicari, termasuk Rame. `PlaceResult.travelAdvice` dihitung backend.
- **Classifier:** `AspectClassifier` menerapkan ambangnya sendiri dan memiliki `modelVersion`.
  Hasilnya selalu berisi kelima aspek.
- **Data rusak:** pemanggil selain `SearchPlaces` menerima `DataUnavailableException`.
- **Batas nilai:** radius maksimal 10 km. Jarak dan curah hujan tidak boleh negatif. Tempat tanpa
  harga tidak lolos saat filter harga aktif.
- **Teks:** `Tokenizer` (PRD 9.3) dan `SentenceSplitter` ditempatkan di `core:model`.

Field baru di `SearchQuery` punya nilai bawaan, sehingga pemanggil lama tetap bisa dikompilasi.

## Konsekuensi

- Frontend bisa membangun semua layar MVP dan v1.0 dengan fake dan `SampleData` dari
  `core:testing`.
- `SentenceSplitter` dan `Tokenizer` menjadi acuan bersama; kode Python pelatihan harus memecah dan
  men-token teks dengan aturan yang sama, dan parity test memeriksanya.
- Kontrak untuk fitur v1.0 (`UserReviews`, `travelAdvice`) sudah ada di `main`, walaupun
  implementasinya menyusul.

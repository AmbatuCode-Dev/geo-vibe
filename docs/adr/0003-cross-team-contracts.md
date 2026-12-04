# 3. Kontrak antarfungsi

- Status: diterima, diubah oleh [ADR 0004](0004-contract-revision.md)
- Tanggal: 2026-11-27

## Konteks

Frontend dan backend bekerja paralel di atas kontrak di `core:model`. PRD menetapkan interface
`SearchPlaces`, `AspectClassifier`, `RiskPredictor`, dan `LocationSource`, lalu meminta field dan
kondisi gagalnya dikunci sebelum kerja paralel dimulai, termasuk interface sumber cuaca.

## Keputusan

- `SearchOutcome` adalah sealed interface dengan satu kasus untuk hasil dan satu kasus untuk setiap
  kondisi yang menghentikan pencarian: aspek tidak terbaca, kueri terlalu panjang, classifier tidak
  tersedia, tidak ada hasil, dan data bundel rusak.
- Masalah yang tidak menghentikan pencarian (cuaca tidak tersedia, classifier gagal tetapi tombol
  aspek dipakai, lokasi tanpa ulasan) dikirim sebagai `SearchNotice` bersama hasil.
- `SearchQuery` membawa lokasi, radius, dan waktu pencarian. Simulasi cukup mengganti nilai-nilai
  itu tanpa jalur kode terpisah.
- Tombol aspek dimodelkan sebagai `RequestedAspect`. Sepi dan Rame sama-sama aspek keramaian dengan
  label yang dicari berbeda.
- Validasi input ada di constructor (`SearchQuery`, `PriceRange`, `TripInput`), sehingga nilai yang
  tidak valid tidak bisa dibuat.
- `PlaceResult` memuat semua yang dibutuhkan kartu hasil dan layar detail, termasuk hitungan ulasan
  untuk kelima aspek.
- `AspectPrediction` berisi label paling mungkin dan probabilitasnya. Ambang keyakinan diterapkan
  oleh pemanggil.
- Model yang gagal dimuat dilaporkan dengan `ModelUnavailableException`. Pemanggil yang memutuskan
  fallback-nya.
- `WeatherSource` mengembalikan `null` bila cuaca tidak tersedia. Batas waktu, cache, dan pembulatan
  koordinat adalah urusan implementasinya.

## Konsekuensi

- Compiler memaksa UI menangani semua kasus `SearchOutcome` di dalam `when`.
- Perubahan kontrak memengaruhi semua fungsi dan harus lewat pull request yang disetujui tech lead.

# 5. Data bundel di memori

- Status: diterima
- Tanggal: 2026-12-04

## Konteks

[PRD](../prd.md#121-data-lokal) bagian 12.1 menulis tabel Room `places`, `reviews`,
`review_aspects`, dan `place_aspects` untuk tempat dan ulasan yang dibundel. Data itu hanya dibaca,
berubah hanya saat rilis, dan kecil: sekitar 210 kalimat di MVP dan paling banyak sekitar 2.000
ulasan di v1.0.

Mengimpor bundel ke Room berarti menulis kode impor, versi data, migrasi, dan test DAO yang butuh
emulator, padahal demo pertama tinggal seminggu lagi.

## Keputusan

- `bundle.json` di aset `core:data` dibaca sekali oleh `CatalogRepository`, divalidasi, lalu disimpan
  di memori sebagai `Catalog`. Hitungan aspek per tempat (`place_aspects`) dihitung saat dimuat.
- Pencarian, detail, dan area membaca `Catalog`. Logikanya Kotlin murni, sehingga semua aturan PRD
  diuji dengan unit test di JVM.
- Room tetap dipakai untuk data yang ditulis di perangkat: cache cuaca dan ulasan pengguna (P1-5).
- Format file dan aturan validasinya ada di [core/data/README.md](../../core/data/README.md).

## Konsekuensi

- Kolom PRD 12.1 tetap ada sebagai field di `bundle.json`; nama tabelnya saja yang tidak ada di
  Room.
- Ulasan pengguna di Room tidak pernah mengubah skor bundel, sesuai P1-5, karena keduanya terpisah.
- Pembaruan data tanpa rilis aplikasi (P2-2) cukup mengganti sumber `BundleReader`.
- Bila data tumbuh jauh di atas 2.000 ulasan, impor ke Room dipertimbangkan lagi.

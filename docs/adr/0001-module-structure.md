# 1. Struktur modul

- Status: diterima
- Tanggal: 2026-11-27

## Konteks

Empat fungsi tim bekerja paralel pada satu aplikasi Android: frontend, backend lokal, ML
engineering, serta integrasi dan rilis. Versi awal [PRD](../prd.md) hanya menggambarkan satu modul `app/`.
Dengan satu modul, tidak ada yang mencegah backend bergantung pada implementasi LiteRT, dan setiap
perubahan membuat semuanya dikompilasi ulang.

## Keputusan

Aplikasi Android dipecah menjadi modul Gradle:

| Modul | Jenis | Isi |
|---|---|---|
| `app` | Android application | Compose UI, navigasi, layar Simulasi, `LocationSource`, wiring dependency |
| `core:model` | Kotlin/JVM | Tipe domain, kontrak antarfungsi, tokenizer |
| `core:data` | Android library | Room, Retrofit, pencarian, TF-IDF, peringkat, `RiskPredictor` berbasis aturan, data bundel |
| `core:ml` | Android library | `AspectClassifier` LiteRT dan `RiskPredictor` MLP, aset model |
| `core:testing` | Kotlin/JVM | Fake untuk kerja paralel dan test |

Aturan dependency:

- `core:model` tidak bergantung pada apa pun dan tidak punya dependency Android.
- `core:data`, `core:ml`, dan `core:testing` hanya bergantung pada `core:model`.
- `core:data` tidak pernah bergantung pada `core:ml`. Backend mengenal interface `AspectClassifier`
  dan `RiskPredictor`, bukan implementasi LiteRT-nya.
- `app` bergantung pada semua modul dan merangkainya.

Tokenizer ditempatkan di `core:model` karena `core:data` dan `core:ml` sama-sama membutuhkannya.
Aset model berada di `core:ml` dan data bundel di `core:data`, dekat dengan kode yang membacanya;
Android menggabungkan aset library ke dalam APK.

Dependency injection dilakukan secara manual: `AppContainer` membuat dependency satu kali dan
dimiliki oleh `BetahApplication`. ViewModel menerima dependency lewat constructor, dibuat dengan
`viewModelFactory`. Framework DI bisa dipakai nanti kalau container menjadi sulit dirawat.

Tidak ada convention plugin (`build-logic/`). Nilai bersama seperti `compileSdk` disimpan di
`gradle/libs.versions.toml`.

## Konsekuensi

- Batas modul dijaga oleh compiler: import yang dilarang tidak bisa di-build.
- Setiap fungsi memiliki modulnya sendiri, sehingga konflik merge berkurang.
- Setiap modul Android mengulang beberapa baris konfigurasi `android {}`.

### Utang teknis

`app` bergantung pada `core:testing` dengan `implementation` agar UI bisa berjalan dengan fake
sebelum implementasi aslinya tersedia. Dependency ini wajib diganti dengan implementasi asli, dan
`core:testing` dipindahkan ke `testImplementation`, sebelum APK release pertama.

# Betah: Cari Spot Kerja & Nongkrong

Aplikasi Android yang merekomendasikan tempat kerja dan nongkrong berdasarkan isi ulasan: colokan,
wifi, suasana sepi/rame, parkir, dan harga. AI berjalan di perangkat; internet hanya dipakai untuk
cuaca dan membuka Google Maps.

Geo-Vibe adalah nama kode repositori ini; Betah adalah nama produknya.

## Status

Kerangka proyek. Modul, kontrak, dan tooling sudah tersedia; fitur belum diimplementasikan.

## Kebutuhan

- JDK 17 atau lebih baru, dengan `JAVA_HOME` sudah diatur
- Android SDK dengan platform `android-36` dan build-tools `36.0.0`, dengan `ANDROID_HOME` sudah
  diatur
- Gradle dan Kotlin sudah disertakan lewat Gradle wrapper. Android Studio tidak wajib.
- Python tidak dibutuhkan di komputer lokal. Pelatihan model berjalan di Google Colab; lihat
  [ml/README.md](ml/README.md).

## Build dan test

Di Windows (PowerShell):

```powershell
.\gradlew.bat test                                  # unit test semua modul
.\gradlew.bat assembleDebug                         # APK di app/build/outputs/apk/debug/
.\gradlew.bat spotlessCheck                         # cek format
.\gradlew.bat spotlessApply                         # perbaiki format
.\gradlew.bat :app:lintDebug                        # Android Lint, termasuk modul library
.\gradlew.bat installDebug                          # pasang di emulator atau HP yang sedang berjalan
.\gradlew.bat :core:data:connectedDebugAndroidTest  # instrumented test, butuh perangkat
```

Di macOS dan Linux, pakai `./gradlew` dengan task yang sama.

CI menjalankan `spotlessCheck`, `:app:lintDebug`, `test`, dan `assembleDebug` di setiap pull
request dan setiap push ke `main`.

## Peta repositori

| Path | Isi | Fungsi |
|---|---|---|
| `app/` | Compose UI, layar, navigasi, layar Simulasi, lokasi, wiring dependency | Frontend dan UI/UX |
| `core/model/` | Tipe domain dan kontrak antarfungsi, Kotlin murni | Bersama, perubahan lewat tech lead |
| `core/data/` | Room, Retrofit (Open-Meteo), pencarian, TF-IDF, peringkat, alasan, risiko berbasis aturan | Backend lokal dan RAG |
| `core/ml/` | Inferensi di perangkat dengan LiteRT, aset model | Integrasi dan rilis |
| `core/testing/` | Fake untuk kerja paralel dan test | Bersama |
| `ml/` | Dataset, notebook, kode pelatihan, laporan evaluasi (Python) | ML Engineering |
| `docs/adr/` | Catatan keputusan arsitektur | Tech lead |
| `docs/prd.md` | Dokumen kebutuhan produk (PRD) | Tech lead |
| `gradle/libs.versions.toml` | Versi semua dependency dan plugin | Tech lead |
| `.github/` | Workflow CI dan template pull request | Integrasi dan rilis |

## Aturan modul

- `core:model` tidak bergantung pada apa pun dan tidak punya dependency Android.
- `core:data` dan `core:ml` hanya bergantung pada `core:model`. `core:data` tidak pernah bergantung
  pada `core:ml`.
- `app` merangkai semua modul di `AppContainer`.

Lihat [docs/adr/0001-module-structure.md](docs/adr/0001-module-structure.md) untuk alasannya.

## Data

Ulasan hanya berasal dari sumber yang diizinkan. Formulir, survei, dan scraping Google Maps tidak
dipakai.

| Sumber | Dipakai untuk | Tampil di aplikasi |
|---|---|---|
| Tulisan tim | Latih dan uji akhir | Untuk tempat asli yang pernah didatangi |
| Tulisan teman lewat chat, dengan persetujuan | Latih dan uji akhir | Secara anonim; nama dan nomor dihapus |
| Dataset publik yang lisensinya lolos pemeriksaan | Latih | Hanya bila izin redistribusinya jelas |
| Ulasan sintetis | Latih | Hanya untuk tempat fiktif |
| OpenStreetMap | Lokasi tempat asli | Nama, koordinat, jam buka, dan wifi bila ada |

Uji akhir hanya memakai tulisan manusia. Tempat fiktif selalu berlabel "Contoh", dan ulasan
sintetis tidak pernah ditempel ke tempat asli.

Hasil F1 pada teks manusia: belum ada.

Repositori ini tidak pernah memuat ulasan Google, data tanpa izin, kunci API, atau keystore. Data
mentah disimpan di `ml/data/raw/`, yang diabaikan oleh git.

### Atribusi

- Data lokasi © OpenStreetMap contributors, dengan data turunan mengikuti lisensi ODbL.
- Data cuaca dari Open-Meteo, dipakai untuk keperluan nonkomersial.

Kedua atribusi ini juga akan ditampilkan di layar Tentang di aplikasi.

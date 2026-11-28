# 2. Tetap di compileSdk 36

- Status: diterima
- Tanggal: 2026-11-27

## Konteks

Tim mengembangkan aplikasi untuk API 36 (emulator) dan API 35 (HP acuan). Rilis terbaru beberapa
library Android mewajibkan compileSdk 37 di metadata AAR-nya, misalnya Compose 1.12 ke atas,
`lifecycle-*-compose` 2.11, `navigation-compose` 2.10, `core-ktx` 1.19, dan OkHttp 5.5.

## Keputusan

compileSdk dan targetSdk tetap 36. Versi library di `gradle/libs.versions.toml` adalah rilis
terbaru yang `minCompileSdk`-nya 36 atau lebih rendah: Compose BOM 2026.06.01, lifecycle 2.10.0,
core-ktx 1.18.0, dan OkHttp 5.4.0.

Sesuai [PRD](../prd.md#12-arsitektur), versi dikunci setelah LiteRT diuji di APK release pada HP acuan.

## Konsekuensi

- Tidak ada platform SDK yang perlu dipasang selain yang sudah dimiliki tim.
- Memperbarui library AndroidX bisa membuat build gagal dengan error `minCompileSdk`. Pindah ke
  compileSdk 37 menjadi keputusan tersendiri yang sekaligus memperbarui catatan ini.

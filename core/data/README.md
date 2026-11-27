# core:data

Backend lokal: Room, Retrofit (Open-Meteo), repository, pencarian, TF-IDF, peringkat, alasan, dan
risiko perjalanan berbasis aturan. Hanya bergantung pada `core:model`.

- Room mengekspor schema setiap versi database ke `schemas/`. Commit file-file tersebut; file itu
  dibutuhkan untuk menguji migrasi.
- Test DAO berjalan di perangkat atau emulator: `.\gradlew.bat :core:data:connectedDebugAndroidTest`.
- Unit test memakai fake dari `core:testing`.
- Data tempat dan ulasan yang dibundel ditaruh di `src/main/assets/`.

# core:data

Local backend: Room, Retrofit (Open-Meteo), repositories, search, TF-IDF, ranking, reasons and
the rule-based trip risk. Depends only on `core:model`.

- Room exports the schema of every database version to `schemas/`. Commit those files; they are
  needed to test migrations.
- DAO tests run on a device or emulator: `.\gradlew.bat :core:data:connectedDebugAndroidTest`.
- Unit tests use the fakes from `core:testing`.
- The bundled place and review data goes in `src/main/assets/`.

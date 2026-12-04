# core:model

Modul Kotlin murni berisi tipe domain dan kontrak antarfungsi tim. Modul ini tidak punya dependency
dan tidak memuat kode Android, sehingga semua modul lain bisa memakainya.

| Kontrak | Diimplementasikan di | Fake di `core:testing` |
|---|---|---|
| `SearchPlaces` | `core:data` | `FakeSearchPlaces` |
| `GetPlaceDetail` | `core:data` | `FakeGetPlaceDetail` |
| `AreaSource` | `core:data` | `FakeAreaSource` |
| `UserReviews` | `core:data` | `FakeUserReviews` |
| `WeatherSource` | `core:data` | `FakeWeatherSource` |
| `AspectClassifier` | `core:ml` | `FakeAspectClassifier` |
| `RiskPredictor` | `core:data` (aturan) dan `core:ml` (MLP) | `FakeRiskPredictor` |
| `LocationSource` | `app` | `FakeLocationSource` |

Field dan kondisi gagal setiap kontrak sudah dikunci. Alasan bentuknya ada di
[ADR 0003](../../docs/adr/0003-cross-team-contracts.md) dan revisinya di
[ADR 0004](../../docs/adr/0004-contract-revision.md). `SampleData` di `core:testing` berisi tempat
fiktif untuk preview dan test.

`Tokenizer` dan `SentenceSplitter` ada di sini, karena `core:data` (TF-IDF, ulasan) dan `core:ml`
(input model) sama-sama membutuhkannya. Kode Python pelatihan wajib menghasilkan token yang sama.

Perubahan pada modul ini harus lewat tech lead.

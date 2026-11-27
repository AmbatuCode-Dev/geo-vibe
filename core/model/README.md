# core:model

Modul Kotlin murni berisi tipe domain dan kontrak antarfungsi tim. Modul ini tidak punya dependency
dan tidak memuat kode Android, sehingga semua modul lain bisa memakainya.

| Kontrak | Diimplementasikan di |
|---|---|
| `SearchPlaces` | `core:data` |
| `AspectClassifier` | `core:ml` |
| `RiskPredictor` | `core:data` (aturan) dan `core:ml` (MLP) |
| `LocationSource` | `app` |
| `WeatherSource` | `core:data` |

Field dan kondisi gagal setiap kontrak sudah dikunci. Alasan bentuknya ada di
[ADR 0003](../../docs/adr/0003-cross-team-contracts.md).

Tokenizer akan ditempatkan di sini, karena `core:data` (TF-IDF) dan `core:ml` (input model)
sama-sama membutuhkannya.

Perubahan pada modul ini harus lewat tech lead.

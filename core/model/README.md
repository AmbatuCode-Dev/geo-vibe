# core:model

Pure Kotlin module with the domain types and the contracts between team functions (PRD 12.2). It
has no dependencies and no Android code, so every other module can use it.

| Contract | Implemented in |
|---|---|
| `SearchPlaces` | `core:data` |
| `AspectClassifier` | `core:ml` |
| `RiskPredictor` | `core:data` (rules, PRD 10) and `core:ml` (MLP) |
| `LocationSource` | `app` |

`SearchQuery`, `SearchOutcome`, `AspectPrediction` and `TripInput` are empty until the team locks
their fields and failure cases. The weather source interface is not defined yet either.

The tokenizer from PRD 9.3 will live here, because both `core:data` (TF-IDF) and `core:ml` (model
input) need it.

Changes to this module go through the tech lead.

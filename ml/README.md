# ml

Training and evaluation for the two on-device models: the aspect sentiment classifier (PRD 9)
and the trip risk model (PRD 10).

## Layout

| Path | Contents |
|---|---|
| `data/` | Licensed CSV files and labelling rules. `data/raw/` is ignored by git; raw survey data never goes into the repository (PRD 9.2). |
| `notebooks/` | Training and evaluation notebooks, run in Google Colab |
| `src/geovibe_ml/` | Python code imported by the notebooks |
| `reports/` | F1 scores and confusion matrices |

## Environment

Python 3.13, the version of the Google Colab runtime. The versions in `pyproject.toml` are pinned
to what Colab ships, so installing the package does not replace them. Update the pins when Colab
upgrades.

In a Colab notebook, clone the repository and install this folder as a package:

```python
%pip install -e geo-vibe/ml
```

After that, notebooks import shared code with `import geovibe_ml`.

## Handover to the app

The tokenizer must follow PRD 9.3 exactly, because the app reimplements it in Kotlin.

A model update ships in one pull request with `aspect_classifier.tflite`, `vocab.txt`,
`model_meta.json` and `parity_samples.json` in `core/ml/src/main/assets/`, together with the
notebook and the evaluation report (PRD 9.6, 12.3).

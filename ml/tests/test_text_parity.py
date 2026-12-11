"""Parity tests matching core:model TokenizerTest & SentenceSplitterTest, plus CSV checks."""

from __future__ import annotations

import sys
import unittest
from pathlib import Path

ML_ROOT = Path(__file__).resolve().parents[1]
SRC_DIR = ML_ROOT / "src"
if str(SRC_DIR) not in sys.path:
    sys.path.insert(0, str(SRC_DIR))

from geovibe_ml.data import ASPECTS, LABELS, load_and_validate_csv  # noqa: E402
from geovibe_ml.evaluate import SPECIAL_TEST_CASES, assert_no_probe_leakage  # noqa: E402
from geovibe_ml.text import (  # noqa: E402
    MAX_TOKENS,
    PAD_TOKEN,
    UNK_TOKEN,
    Vocabulary,
    encode,
    is_too_long,
    split_sentences,
    tokenize_words,
)


class TokenizerParityTest(unittest.TestCase):
    def setUp(self) -> None:
        self.vocabulary = Vocabulary.parse("[PAD]\n[UNK]\nsepi\nbanyak\ncolokan\n")

    def test_normalizes_case_and_punctuation(self) -> None:
        self.assertEqual(["sepi", "banyak", "colokan"], tokenize_words("SEPI,  banyak colokan!!"))

    def test_keeps_negation_and_digits(self) -> None:
        self.assertEqual(
            ["nggak", "ada", "wifi", "24", "jam"],
            tokenize_words("Nggak ada wifi 24 jam"),
        )

    def test_applies_nfkc_before_filtering(self) -> None:
        self.assertEqual(["wifi"], tokenize_words("ｗｉﬁ"))

    def test_lowercases_without_device_locale(self) -> None:
        self.assertEqual(["wifi"], tokenize_words("WIFI"))

    def test_encodes_unknown_words_and_pads_right(self) -> None:
        self.assertEqual([2, 1, 4] + [0] * 29, encode("sepi, wifi colokan", self.vocabulary))

    def test_cuts_to_max_tokens(self) -> None:
        text = " ".join(["sepi"] * 40)
        self.assertEqual(MAX_TOKENS, len(encode(text, self.vocabulary)))
        self.assertTrue(is_too_long(text))
        self.assertFalse(is_too_long(" ".join(["sepi"] * 32)))

    def test_rejects_vocabulary_without_special_tokens(self) -> None:
        with self.assertRaises(ValueError):
            Vocabulary(["sepi", "rame"])

    def test_from_texts_places_special_tokens_first(self) -> None:
        vocab = Vocabulary.from_texts(["sepi banyak colokan", "sepi wifi"])
        self.assertEqual(PAD_TOKEN, vocab.words[0])
        self.assertEqual(UNK_TOKEN, vocab.words[1])
        self.assertEqual(2, vocab.id("sepi"))


class SentenceSplitterParityTest(unittest.TestCase):
    def test_splits_at_sentence_ends_and_line_breaks(self) -> None:
        self.assertEqual(
            ["Wifi kenceng.", "Colokan rebutan!", "Parkir motor luas", "Mahal?"],
            split_sentences("Wifi kenceng. Colokan rebutan!\nParkir motor luas\n\nMahal?"),
        )

    def test_keeps_commas_and_numbers_in_one_sentence(self) -> None:
        self.assertEqual(
            ["Sepi, banyak colokan, kopi Rp15.000 aja."],
            split_sentences("Sepi, banyak colokan, kopi Rp15.000 aja."),
        )

    def test_drops_pieces_without_words(self) -> None:
        self.assertEqual(["Enak..."], split_sentences("Enak... !!! "))

    def test_nbsp_does_not_split_matching_java_ascii_whitespace(self) -> None:
        self.assertEqual(
            ["Bagus.\u00a0WiFi kencang."],
            split_sentences("Bagus.\u00a0WiFi kencang."),
        )

    def test_splits_on_vertical_tab_and_form_feed_linebreaks(self) -> None:
        self.assertEqual(["Satu", "Dua", "Tiga"], split_sentences("Satu\x0bDua\x0cTiga"))


class DatasetIntegrityTest(unittest.TestCase):
    def test_contract_axis_order_matches_core_model(self) -> None:
        self.assertEqual(("colokan", "wifi", "harga", "keramaian", "parkir"), ASPECTS)
        self.assertEqual(("none", "neg", "pos"), LABELS)

    def test_committed_csvs_are_valid_and_consented(self) -> None:
        human = load_and_validate_csv(ML_ROOT / "data" / "reviews_human.csv")
        queries = load_and_validate_csv(ML_ROOT / "data" / "queries.csv")
        synth = load_and_validate_csv(ML_ROOT / "data" / "reviews_synthetic.csv")

        self.assertGreaterEqual(len(human), 150)
        self.assertGreaterEqual(len(queries), 20)
        self.assertGreaterEqual(len(synth), 100)

        self.assertTrue((human["synthetic"] == "false").all())
        self.assertTrue((human["license"] == "friend-consented").all())
        self.assertFalse(human["license"].str.contains("UNVERIFIED|PENDING").any())

        self.assertTrue((queries["synthetic"] == "false").all())
        self.assertTrue((synth["synthetic"] == "true").all())
        self.assertTrue(synth["place_id"].str.startswith("sample-").all())
        audited_count = int((synth["annotator"] == "hamim").sum())
        self.assertGreaterEqual(audited_count * 10, len(synth))

    def test_special_probe_cases_do_not_leak_into_datasets(self) -> None:
        human = load_and_validate_csv(ML_ROOT / "data" / "reviews_human.csv")
        queries = load_and_validate_csv(ML_ROOT / "data" / "queries.csv")
        synth = load_and_validate_csv(ML_ROOT / "data" / "reviews_synthetic.csv")
        all_texts = list(human["text"]) + list(queries["text"]) + list(synth["text"])
        assert_no_probe_leakage(SPECIAL_TEST_CASES, all_texts, ngram_size=3)


if __name__ == "__main__":
    unittest.main()

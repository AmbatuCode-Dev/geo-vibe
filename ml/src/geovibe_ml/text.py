"""Sentence splitter, tokenizer, and vocabulary mirroring core:model (PRD 9.3, ADR 0004)."""

from __future__ import annotations

import re
import unicodedata
from collections import Counter
from collections.abc import Iterable, Sequence
from pathlib import Path

import numpy as np

MAX_TOKENS = 32
PAD_TOKEN = "[PAD]"
UNK_TOKEN = "[UNK]"
PAD_ID = 0
UNK_ID = 1

# Matches Kotlin SentenceSplitter: Regex("(?<=[.!?;])\\s+|\\R+")
# Java/Kotlin Pattern (without UNICODE_CHARACTER_CLASS) treats \s as ASCII [ \t\n\x0B\f\r]
# (not NBSP \u00A0) and \R as \r\n or [\n\x0B\f\r\x85\u2028\u2029].
_SENTENCE_BOUNDARY_RE = re.compile(
    r"(?<=[.!?;])[ \t\n\x0b\f\r]+|(?:\r\n|[\n\x0b\f\r\x85\u2028\u2029])+"
)
# Matches Kotlin Tokenizer: Regex("[^a-z0-9]+")
_NON_ALNUM_RE = re.compile(r"[^a-z0-9]+")


def _has_word_char(text: str) -> bool:
    """Matches Kotlin hasWord = Regex("[\\\\p{L}\\\\p{N}]")."""
    return any(unicodedata.category(ch)[0] in ("L", "N") for ch in text)


def split_sentences(text: str) -> list[str]:
    """Splits a review into sentences matching core:model SentenceSplitter."""
    pieces = [part.strip() for part in _SENTENCE_BOUNDARY_RE.split(text)]
    return [part for part in pieces if _has_word_char(part)]


def tokenize_words(text: str) -> list[str]:
    """Normalizes NFKC, lowercases, keeps a-z0-9, and splits matching core:model Tokenizer."""
    normalized = unicodedata.normalize("NFKC", text).lower()
    cleaned = _NON_ALNUM_RE.sub(" ", normalized).strip()
    if not cleaned:
        return []
    return [word for word in cleaned.split(" ") if word]


def is_too_long(text: str) -> bool:
    """Returns True when token count exceeds MAX_TOKENS (PRD 6)."""
    return len(tokenize_words(text)) > MAX_TOKENS


class Vocabulary:
    """Word vocabulary where index 0 is [PAD] and index 1 is [UNK], matching core:model."""

    def __init__(self, words: Sequence[str]) -> None:
        if len(words) < 2 or words[0] != PAD_TOKEN or words[1] != UNK_TOKEN:
            raise ValueError(f"Vocabulary must start with {PAD_TOKEN} and {UNK_TOKEN}")
        ids: dict[str, int] = {}
        for index, word in enumerate(words):
            if word in ids:
                raise ValueError(f"Duplicate vocabulary word: {word}")
            ids[word] = index
        self.words: list[str] = list(words)
        self._ids: dict[str, int] = ids

    @property
    def size(self) -> int:
        return len(self.words)

    def id(self, word: str) -> int:
        return self._ids.get(word, UNK_ID)

    @classmethod
    def from_texts(cls, texts: Iterable[str], min_freq: int = 1) -> Vocabulary:
        """Builds vocabulary strictly from training texts (PRD 9.3)."""
        counts: Counter[str] = Counter()
        for text in texts:
            counts.update(tokenize_words(text))
        vocab_words = [
            word
            for word, freq in sorted(counts.items(), key=lambda kv: (-kv[1], kv[0]))
            if freq >= min_freq and word not in {PAD_TOKEN, UNK_TOKEN}
        ]
        return cls([PAD_TOKEN, UNK_TOKEN, *vocab_words])

    def save(self, path: str | Path) -> None:
        out_path = Path(path)
        out_path.parent.mkdir(parents=True, exist_ok=True)
        with out_path.open("w", encoding="utf-8", newline="\n") as f:
            f.write("\n".join(self.words) + "\n")

    @classmethod
    def parse(cls, content: str) -> Vocabulary:
        lines = content.splitlines()
        while lines and lines[-1] == "":
            lines.pop()
        return cls(lines)

    @classmethod
    def load(cls, path: str | Path) -> Vocabulary:
        return cls.parse(Path(path).read_text(encoding="utf-8"))


def encode(text: str, vocabulary: Vocabulary) -> list[int]:
    """Encodes text into fixed-length MAX_TOKENS token IDs matching core:model Tokenizer."""
    ids = [PAD_ID] * MAX_TOKENS
    for index, word in enumerate(tokenize_words(text)[:MAX_TOKENS]):
        ids[index] = vocabulary.id(word)
    return ids


def encode_batch(texts: Iterable[str], vocabulary: Vocabulary) -> np.ndarray:
    """Encodes multiple texts into an int32 array of shape (N, MAX_TOKENS)."""
    rows = [encode(text, vocabulary) for text in texts]
    if not rows:
        return np.zeros((0, MAX_TOKENS), dtype=np.int32)
    return np.asarray(rows, dtype=np.int32)

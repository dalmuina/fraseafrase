#!/usr/bin/env python3
"""Adds a `romanization` field to every phrase of the given ru-RU catalog documents.

Simplified BGN/PCGN without diacritics (ADR-0036). Idempotent: an existing romanization is overwritten.

Usage: python scripts/romanize_ru.py <document.json>...
"""

import json
import re
import sys

LETTERS = {
    "а": "a", "б": "b", "в": "v", "г": "g", "д": "d", "е": "e", "ё": "yo", "ж": "zh", "з": "z", "и": "i",
    "й": "y", "к": "k", "л": "l", "м": "m", "н": "n", "о": "o", "п": "p", "р": "r", "с": "s", "т": "t",
    "у": "u", "ф": "f", "х": "kh", "ц": "ts", "ч": "ch", "ш": "sh", "щ": "shch", "ъ": '"', "ы": "y",
    "ь": "'", "э": "e", "ю": "yu", "я": "ya",
}

# `е` is written `ye` at the start of a word and after any of these
YE_AFTER = set("аеёиоуыэюяйьъ")

CYRILLIC_WORD = re.compile("[А-Яа-яЁё]+")


def romanize_word(match):
    word = match.group()
    all_caps = len(word) > 1 and word.isupper()
    result = []
    previous = None
    for char in word:
        lower = char.lower()
        latin = LETTERS[lower]
        if lower == "е" and (previous is None or previous in YE_AFTER):
            latin = "ye"
        if all_caps:
            latin = latin.upper()
        elif char.isupper():
            latin = latin.capitalize()
        result.append(latin)
        previous = lower
    return "".join(result)


def romanize(text):
    return CYRILLIC_WORD.sub(romanize_word, text)


def with_romanization(phrase):
    result = {}
    for key, value in phrase.items():
        if key == "romanization":
            continue
        result[key] = value
        if key == "target":
            result["romanization"] = romanize(value)
    return result


def rewrite(path):
    with open(path, encoding="utf-8", newline="") as file:
        original = file.read()
    document = json.loads(original)
    document["phrases"] = [with_romanization(phrase) for phrase in document["phrases"]]
    newline = "\r\n" if "\r\n" in original else "\n"
    text = json.dumps(document, ensure_ascii=False, indent=2)
    if original.endswith("\n"):
        text += "\n"
    with open(path, "w", encoding="utf-8", newline="") as file:
        file.write(text.replace("\n", newline))
    print(f"{path}: {len(document['phrases'])} phrases")


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    for argument in sys.argv[1:]:
        rewrite(argument)

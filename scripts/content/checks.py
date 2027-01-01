"""Local checks over rows. Pure functions."""

import re
from collections import defaultdict
from dataclasses import dataclass
from difflib import SequenceMatcher

from catalog import normalized_text

SIMILARITY_THRESHOLD = 0.85
SIMILARITY_LOCALES = ("es-ES", "en-GB")
MAX_SPANISH_WORDS = {"A1": 10, "A2": 14, "B1": 18, "B2": 24, "C1": 30}

CYRILLIC = re.compile("[Ѐ-ӿ]")
CLOSING_MARKS = "   \"'»«”“’)]"
FRENCH_SPACED_SIGNS = "?!:;"


@dataclass(frozen=True)
class Issue:
    kind: str
    id: str
    locale: str
    other_id: str = None
    detail: str = ""


def find_repetitions(new_rows, existing_rows):
    """Repeated and almost repeated texts of [new_rows], against [existing_rows] and the earlier new ones."""
    ids_by_text = defaultdict(list)
    similarity_pool = defaultdict(list)

    def remember(row):
        for locale, text in row["texts"].items():
            key = normalized_text(text)
            if not key:
                continue
            ids_by_text[locale, key].append(row["id"])
            if locale in SIMILARITY_LOCALES:
                similarity_pool[locale].append((key, row["id"]))

    for row in existing_rows:
        remember(row)

    issues = []
    for row in new_rows:
        for locale, text in row["texts"].items():
            key = normalized_text(text)
            if not key:
                continue
            same = next((other for other in ids_by_text.get((locale, key), []) if other != row["id"]), None)
            if same:
                issues.append(Issue("repeated", row["id"], locale, same))
            elif locale in SIMILARITY_LOCALES:
                similar = _most_similar(key, row["id"], similarity_pool[locale])
                if similar:
                    ratio, other = similar
                    issues.append(Issue("near_repeated", row["id"], locale, other, f"similarity {ratio:.2f}"))
        remember(row)
    return issues


def _most_similar(key, own_id, pool):
    """`(ratio, id)` of the closest text of [pool] reaching the threshold, or None."""
    matcher = SequenceMatcher(autojunk=False)
    matcher.set_seq2(key)
    best = None
    for other_key, other_id in pool:
        if other_id == own_id:
            continue
        # Cheap upper bounds first: comparing the whole catalog is quadratic.
        if 2 * min(len(key), len(other_key)) < SIMILARITY_THRESHOLD * (len(key) + len(other_key)):
            continue
        matcher.set_seq1(other_key)
        if matcher.quick_ratio() < SIMILARITY_THRESHOLD:
            continue
        ratio = matcher.ratio()
        if ratio >= SIMILARITY_THRESHOLD and (best is None or ratio > best[0]):
            best = (ratio, other_id)
    return best


def check_form(rows):
    return [issue for row in rows for issue in _form_issues(row)]


def _form_issues(row):
    texts = row["texts"]
    spanish = texts.get("es-ES", "")

    def issue(kind, locale, detail=""):
        return Issue(kind, row["id"], locale, detail=detail)

    if spanish.count("?") > spanish.count("¿") or spanish.count("!") > spanish.count("¡"):
        yield issue("missing_opening_sign", "es-ES")
    if _lacks_french_space(texts.get("fr-FR", "")):
        yield issue("french_spacing", "fr-FR")

    expected = _final_sign(spanish)
    for locale, text in texts.items():
        sign = _final_sign(text)
        if sign != expected:
            yield issue("final_sign", locale, f"ends with '{sign}', es-ES with '{expected}'")
        if bool(CYRILLIC.search(text)) != (locale == "ru-RU"):
            yield issue("script", locale)

    words = sum(1 for token in spanish.split() if any(char.isalnum() for char in token))
    maximum = MAX_SPANISH_WORDS.get(row["level"])
    if maximum and words > maximum:
        yield issue("too_long", "es-ES", f"{words} words, {row['level']} allows {maximum}")


def _lacks_french_space(text):
    for index, char in enumerate(text):
        if char not in FRENCH_SPACED_SIGNS:
            continue
        previous = text[index - 1] if index else ""
        if previous.isspace() or previous in ("?", "!"):
            continue
        if char == ":" and previous.isdigit() and text[index + 1:index + 2].isdigit():
            continue
        return True
    return False


def _final_sign(text):
    stripped = text.rstrip().rstrip(CLOSING_MARKS)
    if stripped.endswith(("…", "...")):
        return "…"
    return stripped[-1] if stripped.endswith((".", "?", "!")) else ""

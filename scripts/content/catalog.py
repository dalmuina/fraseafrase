"""Reading and writing catalog documents and rows, and text normalization.

A row is `{"id", "level", "topic", "texts": {locale: text}}`, one JSON object per line.
"""

import hashlib
import json
import os
import unicodedata
from pathlib import Path

CONTENT_DIR = Path(__file__).resolve().parent
DEFAULT_CATALOG = CONTENT_DIR.parents[1] / "core" / "data" / "src" / "main" / "assets" / "catalog"
DEFAULT_REVIEWED = CONTENT_DIR / "reviewed.jsonl"
WORK_DIR = CONTENT_DIR / "work"

LOCALES = ("es-ES", "pt-PT", "en-GB", "fr-FR", "de-DE", "it-IT", "ru-RU")
LEVELS = ("A1", "A2", "B1", "B2", "C1")


def normalized_text(text):
    """Same as `CatalogContract.normalizedText`: NFC, lowercase, no punctuation, single spaces, accents kept."""
    lowered = unicodedata.normalize("NFC", text).lower()
    letters = "".join(char for char in lowered if not unicodedata.category(char).startswith("P"))
    return " ".join(letters.split())


def read_jsonl(path):
    with open(path, encoding="utf-8") as file:
        return [json.loads(line) for line in file if line.strip()]


def replace_file(path, data):
    """Writes through a temporary file, so that an interruption never leaves a half written file."""
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    temporary = path.with_name(path.name + ".tmp")
    temporary.write_bytes(data)
    os.replace(temporary, path)


def write_jsonl(path, entries):
    text = "".join(json.dumps(entry, ensure_ascii=False) + "\n" for entry in entries)
    replace_file(path, text.encode("utf-8"))


def fingerprint(texts):
    """Identifies the seven texts of a phrase: it changes when any of them does."""
    ordered = json.dumps([texts.get(locale, "") for locale in LOCALES], ensure_ascii=False)
    return hashlib.sha256(ordered.encode("utf-8")).hexdigest()


def _read_reviewed(path):
    if not Path(path).exists():
        return {}
    return {entry["id"]: entry["fingerprint"] for entry in read_jsonl(path)}


def mark_reviewed(path, rows):
    """Records the current texts of [rows] as reviewed."""
    reviewed = _read_reviewed(path)
    reviewed.update({row["id"]: fingerprint(row["texts"]) for row in rows})
    write_jsonl(path, [{"id": key, "fingerprint": reviewed[key]} for key in sorted(reviewed)])


def pending_review(rows, path):
    """The rows never reviewed, or changed since they were."""
    reviewed = _read_reviewed(path)
    return [row for row in rows if reviewed.get(row["id"]) != fingerprint(row["texts"])]


def source_dirs(root):
    """The base catalog followed by every pack."""
    packs = Path(root) / "packs"
    return [Path(root)] + sorted(path for path in packs.glob("*") if path.is_dir())


def document_path(directory, locale):
    return Path(directory) / f"phrases-{locale}.json"


def read_document(path):
    with open(path, encoding="utf-8") as file:
        return json.load(file)


def write_document(path, document):
    """Writes a catalog document keeping the line endings of the file it replaces."""
    path = Path(path)
    newline = "\r\n" if path.exists() and b"\r\n" in path.read_bytes() else "\n"
    text = json.dumps(document, ensure_ascii=False, indent=2) + "\n"
    replace_file(path, text.replace("\n", newline).encode("utf-8"))


def load_rows(root):
    """Every phrase of the base catalog and of all packs, as rows."""
    rows = {}
    for directory in source_dirs(root):
        for locale in LOCALES:
            path = document_path(directory, locale)
            if not path.exists():
                continue
            for phrase in read_document(path)["phrases"]:
                row = rows.setdefault(
                    phrase["id"],
                    {"id": phrase["id"], "level": phrase["level"], "topic": phrase["topic"], "texts": {}},
                )
                row["texts"][locale] = phrase["target"]
    return list(rows.values())

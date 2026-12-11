"""Shared helpers for the content tool tests. Importing it makes `scripts/content` importable."""

import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

LOCALES = ("es-ES", "pt-PT", "en-GB", "fr-FR", "de-DE", "it-IT", "ru-RU")


def make_row(phrase_id, level="A1", topic="viajes", texts=None):
    """A well formed row; [texts] overrides the default text of some locales."""
    defaults = {locale: f"Texto {locale} {phrase_id}." for locale in LOCALES}
    defaults["ru-RU"] = f"Это фраза {phrase_id}."
    defaults.update(texts or {})
    return {"id": phrase_id, "level": level, "topic": topic, "texts": defaults}


def write_catalog(root, rows, source=""):
    """Writes [rows] as the seven documents of the base catalog, or of a pack when [source] is given."""
    directory = Path(root) / "packs" / source if source else Path(root)
    directory.mkdir(parents=True, exist_ok=True)
    for locale in LOCALES:
        phrases = []
        for row in rows:
            phrase = {"id": row["id"], "level": row["level"], "topic": row["topic"], "target": row["texts"][locale]}
            if locale == "ru-RU":
                phrase["romanization"] = "old"
            phrases.append(phrase)
        document = {"schemaVersion": 1, "targetLocale": locale, "phrases": phrases}
        text = json.dumps(document, ensure_ascii=False, indent=2) + "\n"
        (directory / f"phrases-{locale}.json").write_bytes(text.encode("utf-8"))


def snapshot(root):
    """Bytes of every file under [root], to assert that nothing changed."""
    return {str(path.relative_to(root)): path.read_bytes() for path in Path(root).rglob("*") if path.is_file()}

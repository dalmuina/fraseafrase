"""Generates the missing phrases of a pack, in the seven languages, with the Message Batches API.

The brief is `{"pack", "block", "relatedTopics": [...], "levels": {level: {topic: count}}}`. Every accepted
phrase is appended to the rows file with its final id. Running the command again only asks for what is
missing; deleting a row makes it pending.

Nothing is sent without `--max-cost`. The key is read from FRASEAFRASE_REVIEW_API_KEY.
"""

import argparse
import json
import sys
import time
from pathlib import Path

import batches
import catalog
import checks

MODEL = "claude-sonnet-5-5"
EFFORT = "low"
PHRASES_PER_REQUEST = 20
MAX_TOKENS = 16000
# For the estimate: seven texts per phrase, plus the reasoning, billed as output.
OUTPUT_TOKENS_PER_PHRASE = 220
REASONING_TOKENS_PER_REQUEST = 2000

SCHEMA = {
    "type": "object",
    "properties": {
        "phrases": {
            "type": "array",
            "items": {
                "type": "object",
                "properties": {locale: {"type": "string"} for locale in catalog.LOCALES},
                "required": list(catalog.LOCALES),
                "additionalProperties": False,
            },
        }
    },
    "required": ["phrases"],
    "additionalProperties": False,
}


def _count(rows, level, topic):
    return sum(1 for row in rows if row["level"] == level and row["topic"] == topic)


def _missing(brief, rows):
    """`{(level, topic): phrases still needed}`, in catalog order."""
    missing = {}
    for level in catalog.LEVELS:
        for topic, target in brief["levels"].get(level, {}).items():
            needed = target - _count(rows, level, topic)
            if needed > 0:
                missing[level, topic] = needed
    return missing


def _free_id(rows, block, level, topic):
    prefix = f"{block}-{level.lower()}-{topic}-"
    used = {row["id"] for row in rows}
    number = 1
    while f"{prefix}{number:03d}" in used:
        number += 1
    return f"{prefix}{number:03d}"


def accept(rows, meta, data):
    """Appends to [rows] the complete phrases of an answer, up to the target of the brief.

    Returns how many were discarded for lacking a text. A phrase already in [rows] is skipped, so receiving
    the same answer twice changes nothing.
    """
    level, topic = meta["level"], meta["topic"]
    known = [row["texts"] for row in rows if row["level"] == level and row["topic"] == topic]
    discarded = 0
    for phrase in data["phrases"]:
        texts = {locale: phrase.get(locale) for locale in catalog.LOCALES} if isinstance(phrase, dict) else {}
        if not texts or not all(isinstance(text, str) and text.strip() for text in texts.values()):
            discarded += 1
            continue
        texts = {locale: text.strip() for locale, text in texts.items()}
        if texts in known or _count(rows, level, topic) >= meta["target"]:
            continue
        known.append(texts)
        phrase_id = _free_id(rows, meta["block"], level, topic)
        rows.append({"id": phrase_id, "level": level, "topic": topic, "texts": texts})
    return discarded


def _prompt(brief, level, topic, count, rows, related):
    existing = [row["texts"]["es-ES"] for row in rows if row["topic"] == topic] + related
    lines = [
        f'Write exactly {count} phrase(s) for the "{brief["pack"]}" pack of a language learning app.',
        f"CEFR level: {level}. Topic: {topic}. At most {checks.MAX_SPANISH_WORDS[level]} words in es-ES.",
        f"Give every phrase in {', '.join(catalog.LOCALES)}, following the style guide.",
    ]
    if existing:
        lines.append("Do not repeat or paraphrase any of these existing es-ES phrases:")
        lines.extend(f"- {text}" for text in existing)
    return "\n".join(lines)


def build_requests(brief, rows, existing, guide, levels=None, topics=None):
    """One request per (level, topic) with phrases missing, grouped in one batch per level."""
    related = [
        row["texts"]["es-ES"]
        for row in existing
        if row["topic"] in brief.get("relatedTopics", []) and "es-ES" in row["texts"]
    ]
    groups = {}
    for (level, topic), needed in _missing(brief, rows).items():
        if (levels and level not in levels) or (topics and topic not in topics):
            continue
        count = min(needed, PHRASES_PER_REQUEST)
        request = batches.Request(
            label=f"{brief['pack']}-{level}-{topic}",
            model=MODEL,
            effort=EFFORT,
            system=guide,
            prompt=_prompt(brief, level, topic, count, rows, related),
            schema=SCHEMA,
            result_key="phrases",
            output_tokens=REASONING_TOKENS_PER_REQUEST + OUTPUT_TOKENS_PER_PHRASE * count,
            max_tokens=MAX_TOKENS,
            meta={"block": brief["block"], "level": level, "topic": topic, "target": brief["levels"][level][topic]},
        )
        groups.setdefault(level, []).append(request)
    return list(groups.values())


def _print_progress(brief, rows):
    total = sum(count for topics in brief["levels"].values() for count in topics.values())
    missing = _missing(brief, rows)
    pending = sum(missing.values())
    print(f"{brief['pack']}: {total - pending} of {total} phrases accepted, {pending} pending")
    for (level, topic), count in missing.items():
        print(f"  {level} {topic}: {count}")


def main(argv=None, connect=batches.create_client, sleep=time.sleep):
    parser = argparse.ArgumentParser(description="Generate the missing phrases of a pack.")
    parser.add_argument("brief", help="brief of the pack (JSON)")
    parser.add_argument("--rows", help="rows file to complete (default: work/<pack>.jsonl)")
    parser.add_argument("--max-cost", type=float, help="spending cap in dollars; without it nothing is sent")
    parser.add_argument("--level", action="append", choices=catalog.LEVELS, help="only this level (repeatable)")
    parser.add_argument("--topic", action="append", help="only this topic (repeatable)")
    parser.add_argument("--guide", default=catalog.CONTENT_DIR / "style-guide.md", help="style guide (system prompt)")
    parser.add_argument("--catalog", default=catalog.DEFAULT_CATALOG, help="catalog directory")
    parser.add_argument("--run-dir", help="saved state of the run (default: work/generate-<pack>)")
    arguments = parser.parse_args(argv)

    brief = json.loads(Path(arguments.brief).read_text(encoding="utf-8"))
    rows_path = Path(arguments.rows or catalog.WORK_DIR / f"{brief['pack']}.jsonl")
    run = batches.Run(arguments.run_dir or catalog.WORK_DIR / f"generate-{brief['pack']}", sleep=sleep)
    rows = catalog.read_jsonl(rows_path) if rows_path.exists() else []

    def handle(meta, data):
        discarded = accept(rows, meta, data)
        catalog.write_jsonl(rows_path, rows)
        if discarded:
            print(f"{discarded} incomplete phrases discarded in {meta['level']} {meta['topic']}")
        return True

    try:
        guide = Path(arguments.guide).read_text(encoding="utf-8")
        recovered = run.recover(connect, handle)
        groups = build_requests(
            brief, rows, catalog.load_rows(arguments.catalog), guide, arguments.level, arguments.topic
        )
        sent = None
        if groups:
            sent = batches.submit(run, groups, arguments.max_cost, connect, handle)
        else:
            print("Nothing to send: no phrases missing")
    except (batches.BudgetError, batches.MissingKeyError, FileNotFoundError) as error:
        print(error, file=sys.stderr)
        return 1

    _print_progress(brief, rows)
    print(f"Rows: {rows_path}")
    return 1 if any(outcome and outcome.failed for outcome in (recovered, sent)) else 0


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    sys.stderr.reconfigure(encoding="utf-8")
    sys.exit(main())

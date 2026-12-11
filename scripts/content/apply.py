"""Applies review findings to rows or to the catalog, and writes the documents of a complete pack.

A findings report has one JSON object per line:
`{"id", "locale", "type", "severity": "error"|"mejora", "proposal", "reason", "fingerprint"}`.

A finding is applied only while the seven texts of its phrase are the reviewed ones (same fingerprint):
otherwise the phrase was edited, or regenerated under the same id, and the finding is skipped as outdated.

`revision` is never changed, which is only valid while the phrases are unpublished (ADR-0035).

Usage:
  python scripts/content/apply.py findings report.jsonl [--rows rows.jsonl] [--improvements]
  python scripts/content/apply.py pack briefs/<pack>.json --rows rows.jsonl
"""

import argparse
import json
import re
import sys
from collections import defaultdict
from pathlib import Path
from typing import NamedTuple

import catalog

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import romanize_ru  # noqa: E402  (lives in scripts/)

ERROR = "error"
IMPROVEMENT = "mejora"


class ApplyError(Exception):
    pass


class Summary(NamedTuple):
    applied: int
    without_proposal: int
    outdated: int
    conflicts: list


def _check_targets(findings, locales_by_id):
    """Fails before anything is written if a finding points to a text that does not exist."""
    unknown = [
        f"{finding['id']} {finding['locale']}"
        for finding in findings
        if finding["locale"] not in locales_by_id.get(finding["id"], ())
    ]
    if unknown:
        raise ApplyError(f"Unknown id or language, nothing applied: {', '.join(unknown)}")
    severities = {finding["severity"] for finding in findings} - {ERROR, IMPROVEMENT}
    if severities:
        raise ApplyError(f"Unknown severity, nothing applied: {', '.join(sorted(severities))}")


def _split_outdated(findings, rows_by_id):
    """The findings about the current texts, and the number of those about texts that changed since."""
    prints = {key: catalog.fingerprint(row["texts"]) for key, row in rows_by_id.items()}
    current = [finding for finding in findings if finding.get("fingerprint") == prints[finding["id"]]]
    return current, len(findings) - len(current)


def _conflicts(findings):
    """`(id, locale)` with errors that propose different texts."""
    proposals = defaultdict(set)
    for finding in findings:
        if finding["severity"] == ERROR and (finding.get("proposal") or "").strip():
            proposals[finding["id"], finding["locale"]].add(finding["proposal"])
    return sorted(key for key, texts in proposals.items() if len(texts) > 1)


def _select(findings, include_improvements):
    """`{(id, locale): proposal}` to apply, and the selected findings that propose no text."""
    selected = [finding for finding in findings if include_improvements or finding["severity"] == ERROR]
    proposals = {}
    empty = []
    # Errors go last so that they win over an improvement of the same text.
    for finding in sorted(selected, key=lambda finding: finding["severity"] == ERROR):
        if (finding.get("proposal") or "").strip():
            proposals[finding["id"], finding["locale"]] = finding["proposal"]
        else:
            empty.append(finding)
    return proposals, empty


def _resolved_ids(proposals, empty, conflicts):
    """Ids whose resulting text counts as reviewed: changed, and without an error left unfixed or in doubt."""
    unfixed = {finding["id"] for finding in empty if finding["severity"] == ERROR}
    doubtful = {phrase_id for phrase_id, _ in conflicts}
    return {phrase_id for phrase_id, _ in proposals} - unfixed - doubtful


def apply_to_rows(findings, rows_path, include_improvements, reviewed_path):
    rows = catalog.read_jsonl(rows_path)
    rows_by_id = {row["id"]: row for row in rows}
    _check_targets(findings, {key: row["texts"] for key, row in rows_by_id.items()})
    current, outdated = _split_outdated(findings, rows_by_id)
    proposals, empty = _select(current, include_improvements)
    conflicts = _conflicts(current)
    if proposals:
        for (phrase_id, locale), proposal in proposals.items():
            rows_by_id[phrase_id]["texts"][locale] = proposal
        catalog.write_jsonl(rows_path, rows)
        resolved = _resolved_ids(proposals, empty, conflicts)
        catalog.mark_reviewed(reviewed_path, [row for row in rows if row["id"] in resolved])
    return Summary(len(proposals), len(empty), outdated, conflicts)


def apply_to_catalog(findings, root, include_improvements, reviewed_path):
    documents = {}
    places = {}
    locales_by_id = defaultdict(set)
    for directory in catalog.source_dirs(root):
        for locale in catalog.LOCALES:
            path = catalog.document_path(directory, locale)
            if not path.exists():
                continue
            documents[path] = catalog.read_document(path)
            for index, phrase in enumerate(documents[path]["phrases"]):
                places[phrase["id"], locale] = (path, index)
                locales_by_id[phrase["id"]].add(locale)

    _check_targets(findings, locales_by_id)
    current, outdated = _split_outdated(findings, {row["id"]: row for row in catalog.load_rows(root)})
    proposals, empty = _select(current, include_improvements)
    conflicts = _conflicts(current)
    changed = set()
    for key, proposal in proposals.items():
        path, index = places[key]
        phrases = documents[path]["phrases"]
        phrases[index] = {**phrases[index], "target": proposal}
        if key[1] == "ru-RU":
            phrases[index] = romanize_ru.with_romanization(phrases[index])
        changed.add(path)
    for path in changed:
        catalog.write_document(path, documents[path])

    if proposals:
        resolved = _resolved_ids(proposals, empty, conflicts)
        catalog.mark_reviewed(reviewed_path, [row for row in catalog.load_rows(root) if row["id"] in resolved])
    return Summary(len(proposals), len(empty), outdated, conflicts)


def write_pack(brief_path, rows_path, root):
    """Writes the seven documents of the pack, only if the rows are exactly those of its brief."""
    with open(brief_path, encoding="utf-8") as file:
        brief = json.load(file)
    ordered = _pack_rows(brief, catalog.read_jsonl(rows_path))
    directory = Path(root) / "packs" / brief["pack"]
    if any(catalog.document_path(directory, locale).exists() for locale in catalog.LOCALES):
        # Writing again would undo the corrections made in the catalog since.
        raise ApplyError(f"Pack already written in {directory}, nothing written: delete it to write it again")
    for locale in catalog.LOCALES:
        phrases = []
        for row in ordered:
            phrase = {"id": row["id"], "level": row["level"], "topic": row["topic"], "target": row["texts"][locale]}
            if locale == "ru-RU":
                phrase = romanize_ru.with_romanization(phrase)
            phrases.append(phrase)
        document = {"schemaVersion": 1, "targetLocale": locale, "phrases": phrases}
        catalog.write_document(catalog.document_path(directory, locale), document)
    return directory, len(ordered)


def _pack_rows(brief, rows):
    """The rows in catalog order: level, topic as listed in the brief, number."""
    expected = {
        (level, topic): count
        for level in catalog.LEVELS
        for topic, count in brief["levels"].get(level, {}).items()
    }
    accepted = {key: [] for key in expected}
    seen = set()
    unexpected = []
    for row in rows:
        key = (row["level"], row["topic"])
        id_pattern = f"{brief['block']}-{row['level'].lower()}-{row['topic']}-(?!000)[0-9]{{3}}"
        if key not in expected or row["id"] in seen or not re.fullmatch(id_pattern, row["id"]):
            unexpected.append(row["id"])
            continue
        seen.add(row["id"])
        if all(row["texts"].get(locale, "").strip() for locale in catalog.LOCALES):
            accepted[key].append(row)

    for key, found in accepted.items():
        found.sort(key=lambda row: row["id"])
        unexpected.extend(row["id"] for row in found[expected[key]:])
    if unexpected:
        raise ApplyError(f"Rows that do not fit the brief, nothing written: {', '.join(unexpected)}")

    missing = {key: expected[key] - len(found) for key, found in accepted.items() if len(found) < expected[key]}
    if missing:
        lines = [f"  {level} {topic}: {count}" for (level, topic), count in missing.items()]
        raise ApplyError("\n".join([f"{sum(missing.values())} phrases missing, nothing written:", *lines]))
    return [row for found in accepted.values() for row in found]


def main(argv=None):
    parser = argparse.ArgumentParser(description="Apply review findings, or write a complete pack.")
    commands = parser.add_subparsers(dest="command", required=True)

    findings = commands.add_parser("findings", help="apply a findings report")
    findings.add_argument("report", help="findings report (JSONL)")
    findings.add_argument("--rows", help="rows to correct; without it, the catalog is corrected")
    findings.add_argument("--improvements", action="store_true", help="also apply the `mejora` findings")
    findings.add_argument("--reviewed", default=catalog.DEFAULT_REVIEWED, help="registry of reviewed phrases")
    findings.add_argument("--catalog", default=catalog.DEFAULT_CATALOG, help="catalog directory")

    pack = commands.add_parser("pack", help="write the documents of a complete pack")
    pack.add_argument("brief", help="brief of the pack (JSON)")
    pack.add_argument("--rows", required=True, help="rows of the pack")
    pack.add_argument("--catalog", default=catalog.DEFAULT_CATALOG, help="catalog directory")

    arguments = parser.parse_args(argv)
    try:
        if arguments.command == "pack":
            directory, count = write_pack(arguments.brief, arguments.rows, arguments.catalog)
            print(f"{count} phrases written in {len(catalog.LOCALES)} documents under {directory}")
        else:
            report = catalog.read_jsonl(arguments.report)
            if arguments.rows:
                summary = apply_to_rows(report, arguments.rows, arguments.improvements, arguments.reviewed)
            else:
                summary = apply_to_catalog(report, arguments.catalog, arguments.improvements, arguments.reviewed)
            print(
                f"{len(report)} findings read, {summary.applied} texts changed, "
                f"{summary.without_proposal} without proposal, {summary.outdated} outdated and skipped"
            )
            for phrase_id, locale in summary.conflicts:
                print(f"Different proposals for {phrase_id} {locale}: one applied, the phrase will be reviewed again")
    except ApplyError as error:
        print(error, file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    sys.stderr.reconfigure(encoding="utf-8")
    sys.exit(main())

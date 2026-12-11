"""Reviews rows, or the catalog, with the Message Batches API, and reports only the problems found.

Each line of the report is `{"id", "locale", "type", "severity": "error"|"mejora", "proposal", "reason",
"fingerprint"}`, where the fingerprint identifies the texts that were reviewed.
Every phrase of a correct answer is recorded in `reviewed.jsonl`, with or without findings, and is not sent
again until one of its texts changes. New findings are added to the report without losing earlier ones.

`--calibrate` reviews a set of rows with known errors, where `"expected": {"locale", "type"}` marks the rows
that have one, and prints the detection and false alarm rates. It never reads or writes `reviewed.jsonl`.

Nothing is sent without `--max-cost`. The key is read from FRASEAFRASE_REVIEW_API_KEY.
"""

import argparse
import json
import sys
import time
from collections import Counter
from pathlib import Path

import batches
import catalog
from apply import ERROR, IMPROVEMENT

MODEL = "claude-opus-5-5"
EFFORT = "medium"
PHRASES_PER_REQUEST = 20
REQUESTS_PER_BATCH = 5
MAX_TOKENS = 16000
# For the estimate: little text comes back, most of the output is reasoning.
OUTPUT_TOKENS_PER_PHRASE = 120
REASONING_TOKENS_PER_REQUEST = 4000
DEFAULT_CALIBRATION = catalog.CONTENT_DIR / "calibration.jsonl"

INSTRUCTIONS = f"""Review the phrases below against the style guide. Each one has its text in seven languages \
and es-ES is the reference.
Return only the problems you find: a correct phrase must not appear in the answer. For each finding give the id, \
the language of the text to change, a short type in Spanish (for example: tiempo o persona, modalidad, \
brasileñismo, calco, registro, género, casi repetida, ortografía), the severity, the full corrected text as \
proposal and a short reason in Spanish.
Severity "{ERROR}" means the text is wrong or does not say the same as es-ES; "{IMPROVEMENT}" means it is correct \
but could be better."""


def _schema(ids):
    finding = {
        "id": {"type": "string", "enum": ids},
        "locale": {"type": "string", "enum": list(catalog.LOCALES)},
        "type": {"type": "string"},
        "severity": {"type": "string", "enum": [ERROR, IMPROVEMENT]},
        "proposal": {"type": "string"},
        "reason": {"type": "string"},
    }
    return {
        "type": "object",
        "properties": {
            "findings": {
                "type": "array",
                "items": {
                    "type": "object",
                    "properties": finding,
                    "required": list(finding),
                    "additionalProperties": False,
                },
            }
        },
        "required": ["findings"],
        "additionalProperties": False,
    }


def _prompt(chunk, rows):
    lines = [INSTRUCTIONS, "", "Phrases to review:"]
    lines.extend(json.dumps(row, ensure_ascii=False) for row in chunk)
    ids = {row["id"] for row in chunk}
    topics = {row["topic"] for row in chunk}
    others = [row["texts"].get("es-ES") for row in rows if row["topic"] in topics and row["id"] not in ids]
    if others:
        lines.append("")
        lines.append('Other es-ES phrases on the same topics, only to detect "casi repetida":')
        lines.extend(f"- {text}" for text in others if text)
    return "\n".join(lines)


def build_requests(rows, context, guide, effort):
    """One request per 20 phrases, grouped by topic, in batches of 100. [context] gives the same-topic phrases."""
    # Only these keys are sent: a calibration row also carries the expected error.
    clean = [{key: row[key] for key in ("id", "level", "topic", "texts")} for row in rows]
    clean.sort(key=lambda row: (row["topic"], row["level"], row["id"]))
    requests = []
    for start in range(0, len(clean), PHRASES_PER_REQUEST):
        chunk = clean[start : start + PHRASES_PER_REQUEST]
        requests.append(
            batches.Request(
                label=f"review-{chunk[0]['id']}",
                model=MODEL,
                effort=effort,
                system=guide,
                prompt=_prompt(chunk, context),
                schema=_schema([row["id"] for row in chunk]),
                result_key="findings",
                output_tokens=REASONING_TOKENS_PER_REQUEST + OUTPUT_TOKENS_PER_PHRASE * len(chunk),
                max_tokens=MAX_TOKENS,
                meta={"rows": chunk},
            )
        )
    return [requests[start : start + REQUESTS_PER_BATCH] for start in range(0, len(requests), REQUESTS_PER_BATCH)]


def _is_usable(meta, data):
    """A finding about a phrase or language that was not sent makes the whole answer unreliable."""
    ids = {row["id"] for row in meta["rows"]}
    return all(
        isinstance(finding, dict)
        and finding.get("id") in ids
        and finding.get("locale") in catalog.LOCALES
        and finding.get("severity") in (ERROR, IMPROVEMENT)
        for finding in data["findings"]
    )


def _read_report(path):
    return catalog.read_jsonl(path) if path.exists() else []


def _review(arguments, run, guide, connect):
    """Reviews what is not in the registry yet. Returns True if every request sent succeeded."""
    report_path = Path(arguments.report or run.directory / "findings.jsonl")

    def handle(meta, data):
        if not _is_usable(meta, data):
            return False
        prints = {row["id"]: catalog.fingerprint(row["texts"]) for row in meta["rows"]}
        kept = [finding for finding in _read_report(report_path) if finding["id"] not in prints]
        found = [{**finding, "fingerprint": prints[finding["id"]]} for finding in data["findings"]]
        # The report is written first: a phrase must never be recorded while its findings are not saved.
        catalog.write_jsonl(report_path, sorted(kept + found, key=lambda finding: finding["id"]))
        catalog.mark_reviewed(arguments.reviewed, meta["rows"])
        return True

    recovered = run.recover(connect, handle)
    rows = catalog.read_jsonl(arguments.rows) if arguments.rows else catalog.load_rows(arguments.catalog)
    pending = catalog.pending_review(rows, arguments.reviewed)
    print(f"{len(rows)} phrases, {len(pending)} to review")
    sent = None
    if pending:
        groups = build_requests(pending, rows, guide, arguments.effort)
        sent = batches.submit(run, groups, arguments.max_cost, connect, handle)
    else:
        print("Nothing to send")

    findings = _read_report(report_path)
    if findings:
        print(f"{len(findings)} findings in {report_path}")
        for (severity, locale), count in sorted(Counter((f["severity"], f["locale"]) for f in findings).items()):
            print(f"  {severity:<8}{locale}  {count}")
    return not any(outcome and outcome.failed for outcome in (recovered, sent))


def _calibrate(arguments, run, guide, connect):
    """Reviews the calibration set and prints the rates once every request has a result."""
    run.recover(connect, _is_usable)
    rows = catalog.read_jsonl(arguments.calibrate)
    groups = build_requests(rows, rows, guide, arguments.effort)
    requests = [request for group in groups for request in group]
    pending = [run.pending(group) for group in groups]
    if any(pending):
        if batches.submit(run, [group for group in pending if group], arguments.max_cost, connect, _is_usable) is None:
            return True
        if run.pending(requests):
            print("Calibration incomplete: run the command again to send what is missing")
            return False

    results = run.results()
    findings = [finding for request in requests for finding in results[request.custom_id]["findings"]]
    report_path = Path(arguments.report or run.directory / "findings.jsonl")
    catalog.write_jsonl(report_path, findings)
    _print_rates(rows, findings)
    print(f"Findings: {report_path}")
    return True


def _print_rates(rows, findings):
    """An error is detected with any finding in its language; a correct phrase is a false alarm with an error."""
    found = {(finding["id"], finding["locale"]) for finding in findings}
    flagged = {finding["id"] for finding in findings if finding["severity"] == ERROR}
    errors = [row for row in rows if row.get("expected")]
    correct = [row for row in rows if not row.get("expected")]
    missed = [row["id"] for row in errors if (row["id"], row["expected"]["locale"]) not in found]
    alarms = [row["id"] for row in correct if row["id"] in flagged]
    detected = len(errors) - len(missed)
    print(f"Detection: {detected} of {len(errors)} errors ({_percent(detected, len(errors))} %)")
    print(f"False alarms: {len(alarms)} of {len(correct)} correct phrases ({_percent(len(alarms), len(correct))} %)")
    if missed:
        print(f"Missed: {', '.join(missed)}")
    if alarms:
        print(f"Flagged although correct: {', '.join(alarms)}")


def _percent(part, total):
    return round(100 * part / total) if total else 0


def main(argv=None, connect=batches.create_client, sleep=time.sleep):
    parser = argparse.ArgumentParser(description="Review rows or the catalog and report the problems found.")
    parser.add_argument("--rows", help="rows to review; without it, the catalog is reviewed")
    parser.add_argument(
        "--calibrate",
        nargs="?",
        const=DEFAULT_CALIBRATION,
        help="measure the reviewer with a set of known errors (default: calibration.jsonl)",
    )
    parser.add_argument("--max-cost", type=float, help="spending cap in dollars; without it nothing is sent")
    parser.add_argument("--effort", default=EFFORT, choices=("low", "medium", "high"), help="reasoning effort")
    parser.add_argument("--report", help="findings report (default: findings.jsonl in the run directory)")
    parser.add_argument("--reviewed", default=catalog.DEFAULT_REVIEWED, help="registry of reviewed phrases")
    parser.add_argument("--guide", default=catalog.CONTENT_DIR / "style-guide.md", help="style guide (system prompt)")
    parser.add_argument("--catalog", default=catalog.DEFAULT_CATALOG, help="catalog directory")
    parser.add_argument("--run-dir", help="saved state of the run (default: work/review-<rows> or work/calibrate)")
    arguments = parser.parse_args(argv)
    if arguments.calibrate and arguments.rows:
        parser.error("--calibrate and --rows cannot be used together")

    if arguments.calibrate:
        name = "calibrate"
    else:
        name = f"review-{Path(arguments.rows).stem if arguments.rows else 'catalog'}"
    run = batches.Run(arguments.run_dir or catalog.WORK_DIR / name, sleep=sleep)
    try:
        guide = Path(arguments.guide).read_text(encoding="utf-8")
        command = _calibrate if arguments.calibrate else _review
        succeeded = command(arguments, run, guide, connect)
    except (batches.BudgetError, batches.MissingKeyError, FileNotFoundError) as error:
        print(error, file=sys.stderr)
        return 1
    return 0 if succeeded else 1


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    sys.stderr.reconfigure(encoding="utf-8")
    sys.exit(main())

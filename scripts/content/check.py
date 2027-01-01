"""Runs the local checks over the catalog, or over new rows against the catalog.

Prints a summary; the details go to the report file.

Usage: python scripts/content/check.py [--rows rows.jsonl] [--catalog dir] [--report report.jsonl]
"""

import argparse
import sys
from collections import Counter
from dataclasses import asdict

import catalog
import checks


def main(argv=None):
    parser = argparse.ArgumentParser(description="Local checks over rows or over the catalog.")
    parser.add_argument("--rows", help="rows to check against the catalog; without it, the catalog is checked")
    parser.add_argument("--catalog", default=catalog.DEFAULT_CATALOG, help="catalog directory")
    parser.add_argument("--report", default=catalog.WORK_DIR / "check-report.jsonl", help="detailed report")
    arguments = parser.parse_args(argv)

    existing = catalog.load_rows(arguments.catalog)
    if arguments.rows:
        rows = catalog.read_jsonl(arguments.rows)
    else:
        rows, existing = existing, []

    issues = checks.find_repetitions(rows, existing) + checks.check_form(rows)
    catalog.write_jsonl(arguments.report, [asdict(issue) for issue in issues])

    print(f"{len(rows)} phrases checked, {len(issues)} issues in {len({issue.id for issue in issues})} phrases")
    for (kind, locale), count in sorted(Counter((issue.kind, issue.locale) for issue in issues).items()):
        print(f"  {kind:<22}{locale}  {count}")
    print(f"Report: {arguments.report}")
    return 0


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    sys.exit(main())

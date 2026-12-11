"""Checks over the data files of the tool: pack briefs and calibration set."""

import json
import re
import unittest

import support  # noqa: F401  (makes `scripts/content` importable)

import catalog
import checks

BRIEFS_DIR = catalog.CONTENT_DIR / "briefs"
CALIBRATION = catalog.CONTENT_DIR / "calibration.jsonl"
TOPICS_FILE = catalog.CONTENT_DIR.parents[1] / "core" / "data" / "src" / "test" / "resources" / "catalog" / "topics.txt"
BLOCKS = {"business": "2000", "communication": "3000", "entertainment": "4000", "food": "5000"}
TOPIC_PATTERN = re.compile(r"[a-z]+(_[a-z]+)*")


def _briefs():
    return {name: json.loads((BRIEFS_DIR / f"{name}.json").read_text(encoding="utf-8")) for name in BLOCKS}


class BriefsTest(unittest.TestCase):
    def test_each_pack_has_its_own_block(self):
        briefs = _briefs()

        self.assertEqual(BLOCKS, {name: brief["block"] for name, brief in briefs.items()})
        self.assertEqual(sorted(BLOCKS), sorted(brief["pack"] for brief in briefs.values()))

    def test_each_level_has_five_topics_of_twenty_phrases(self):
        for name, brief in _briefs().items():
            with self.subTest(pack=name):
                self.assertEqual(list(catalog.LEVELS), list(brief["levels"]))
                for level, topics in brief["levels"].items():
                    self.assertEqual([20] * 5, list(topics.values()), level)

    def test_topics_are_valid_in_an_id(self):
        for name, brief in _briefs().items():
            for topics in brief["levels"].values():
                for topic in topics:
                    with self.subTest(pack=name, topic=topic):
                        self.assertRegex(topic, f"^{TOPIC_PATTERN.pattern}$")

    def test_related_topics_exist_in_the_catalog(self):
        known = set(TOPICS_FILE.read_text(encoding="utf-8").split())

        for name, brief in _briefs().items():
            with self.subTest(pack=name):
                self.assertTrue(brief["relatedTopics"])
                self.assertEqual(set(), set(brief["relatedTopics"]) - known)


class CalibrationTest(unittest.TestCase):
    def setUp(self):
        self.rows = catalog.read_jsonl(CALIBRATION)

    def test_has_enough_wrong_and_correct_rows(self):
        wrong = [row for row in self.rows if row.get("expected")]

        self.assertGreaterEqual(len(self.rows), 40)
        self.assertGreaterEqual(len(wrong), 20)
        self.assertGreaterEqual(len(self.rows) - len(wrong), 15)

    def test_rows_are_complete_and_ids_unique(self):
        self.assertEqual(len(self.rows), len({row["id"] for row in self.rows}))
        for row in self.rows:
            with self.subTest(id=row["id"]):
                self.assertRegex(row["id"], r"^cal-\d{3}$")
                self.assertIn(row["level"], catalog.LEVELS)
                self.assertEqual(set(catalog.LOCALES), set(row["texts"]))
                if row.get("expected"):
                    self.assertIn(row["expected"]["locale"], catalog.LOCALES)
                    self.assertTrue(row["expected"]["type"])

    def test_errors_cannot_be_found_by_the_local_checks(self):
        self.assertEqual([], checks.check_form(self.rows))
        self.assertEqual([], checks.find_repetitions(self.rows, []))


if __name__ == "__main__":
    unittest.main()

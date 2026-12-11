import contextlib
import io
import json
import tempfile
import unittest
from pathlib import Path

from support import make_row, write_catalog

import catalog
import review
from fake_api import FakeClient, prompt_of


def ids_to_review(params):
    return params["output_config"]["format"]["schema"]["properties"]["findings"]["items"]["properties"]["id"]["enum"]


def finding(phrase_id, locale="pt-PT", severity="error"):
    return {
        "id": phrase_id,
        "locale": locale,
        "type": "brasileñismo",
        "severity": severity,
        "proposal": "Apanho o autocarro.",
        "reason": "Brazilian wording",
    }


def answering(*findings):
    """Returns the findings that belong to the phrases of each request."""
    return lambda params: {"findings": [found for found in findings if found["id"] in ids_to_review(params)]}


class ReviewTestCase(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)
        self.rows = self.root / "rows.jsonl"
        self.report = self.root / "findings.jsonl"
        self.reviewed = self.root / "reviewed.jsonl"
        self.guide = self.root / "style-guide.md"
        self.guide.write_text("Style guide.", encoding="utf-8")

    def review(self, client, *extra, rows=True, max_cost="50"):
        arguments = ["--guide", str(self.guide), "--reviewed", str(self.reviewed)]
        arguments += ["--report", str(self.report), "--run-dir", str(self.root / "run")]
        if rows:
            arguments += ["--rows", str(self.rows)]
        if max_cost is not None:
            arguments += ["--max-cost", max_cost]
        self.output = io.StringIO()
        with contextlib.redirect_stdout(self.output), contextlib.redirect_stderr(self.output):
            return review.main(arguments + list(extra), connect=lambda: client, sleep=lambda seconds: None)

    def write_rows(self, *rows):
        catalog.write_jsonl(self.rows, rows)

    def read_report(self):
        return catalog.read_jsonl(self.report)


class ReviewTest(ReviewTestCase):
    def test_given_a_phrase_with_an_error_when_reviewing_then_the_report_has_the_finding(self):
        # Scenario: Frase con un error
        row = make_row("2000-a1-viajes-001")
        self.write_rows(row, make_row("2000-a1-viajes-002"))

        code = self.review(FakeClient(answering(finding("2000-a1-viajes-001"))))

        self.assertEqual(0, code)
        expected = {**finding("2000-a1-viajes-001"), "fingerprint": catalog.fingerprint(row["texts"])}
        self.assertEqual([expected], self.read_report())

    def test_given_a_correct_phrase_when_reviewing_then_it_is_not_reported_and_is_recorded(self):
        # Scenario: Frase correcta
        correct = make_row("2000-a1-viajes-002")
        self.write_rows(make_row("2000-a1-viajes-001"), correct)

        self.review(FakeClient(answering(finding("2000-a1-viajes-001"))))

        self.assertNotIn("2000-a1-viajes-002", [found["id"] for found in self.read_report()])
        self.assertEqual([], catalog.pending_review([correct], self.reviewed))

    def test_given_rows_when_reviewing_then_it_asks_opus_with_the_guide_and_the_seven_texts(self):
        # Requirement: Validación que devuelve solo fallos; Design: Modelos y coste
        row = make_row("2000-a1-viajes-001")
        self.write_rows(row)
        client = FakeClient(answering())

        self.review(client)

        params = client.sent_requests[0]["params"]
        self.assertEqual("claude-opus-5-5", params["model"])
        self.assertEqual("medium", params["output_config"]["effort"])
        self.assertEqual("Style guide.", params["system"])
        for text in row["texts"].values():
            self.assertIn(text, prompt_of(params))

    def test_given_an_unchanged_reviewed_document_when_reviewing_again_then_nothing_is_sent(self):
        # Scenario: Segunda pasada sin cambios
        self.write_rows(make_row("2000-a1-viajes-001"))
        self.review(FakeClient(answering()))
        client = FakeClient(answering())

        code = self.review(client)

        self.assertEqual(0, code)
        self.assertEqual([], client.sent)

    def test_given_a_changed_phrase_when_reviewing_again_then_only_that_one_is_sent(self):
        # Scenario: Una frase cambió
        first = make_row("2000-a1-viajes-001")
        second = make_row("2000-a1-viajes-002")
        self.write_rows(first, second)
        self.review(FakeClient(answering()))
        second["texts"]["it-IT"] = "Un altro testo."
        self.write_rows(first, second)
        client = FakeClient(answering())

        self.review(client)

        self.assertEqual(["2000-a1-viajes-002"], ids_to_review(client.sent_requests[0]["params"]))

    def test_given_120_phrases_when_reviewing_then_it_sends_20_per_request_and_100_per_batch(self):
        # Design: Unidades de trabajo
        self.write_rows(*[make_row(f"2000-a1-viajes-{n:03d}") for n in range(1, 121)])
        client = FakeClient(answering())

        self.review(client)

        self.assertEqual([5, 1], [len(batch) for batch in client.sent])
        self.assertEqual([20] * 6, [len(ids_to_review(sent["params"])) for sent in client.sent_requests])

    def test_given_an_earlier_report_when_reviewing_new_phrases_then_its_findings_are_kept(self):
        # Requirement: Reanudación sin pagar dos veces (a paid finding is not lost)
        first = make_row("2000-a1-viajes-001")
        self.write_rows(first)
        self.review(FakeClient(answering(finding("2000-a1-viajes-001"))))
        self.write_rows(first, make_row("2000-a1-viajes-002"))

        self.review(FakeClient(answering(finding("2000-a1-viajes-002"))))

        self.assertEqual(
            ["2000-a1-viajes-001", "2000-a1-viajes-002"], [found["id"] for found in self.read_report()]
        )

    def test_given_a_finding_for_an_unknown_id_when_reviewing_then_nothing_is_recorded(self):
        # Requirement: Reanudación sin pagar dos veces (an unusable answer is not a result)
        row = make_row("2000-a1-viajes-001")
        self.write_rows(row)

        code = self.review(FakeClient(lambda params: {"findings": [finding("9999-a1-viajes-001")]}))

        self.assertEqual(1, code)
        self.assertEqual([row], catalog.pending_review([row], self.reviewed))

    def test_given_no_cap_when_reviewing_then_it_sends_nothing(self):
        # Scenario: Sin tope de gasto
        self.write_rows(make_row("2000-a1-viajes-001"))
        client = FakeClient(answering())

        code = self.review(client, max_cost=None)

        self.assertEqual(0, code)
        self.assertEqual([], client.sent)
        self.assertIn("Estimated cost", self.output.getvalue())

    def test_given_no_rows_argument_when_reviewing_then_the_catalog_is_reviewed(self):
        # Requirement: Validación que devuelve solo fallos
        write_catalog(self.root / "catalog", [make_row("0000-a1-viajes-001")])
        client = FakeClient(answering())

        self.review(client, "--catalog", str(self.root / "catalog"), rows=False)

        self.assertEqual(["0000-a1-viajes-001"], ids_to_review(client.sent_requests[0]["params"]))


class CalibrationTest(ReviewTestCase):
    def setUp(self):
        super().setUp()
        self.calibration = self.root / "calibration.jsonl"
        self.errors = [
            {**make_row(f"cal-{n:03d}"), "expected": {"locale": "pt-PT", "type": "brasileñismo"}} for n in range(1, 21)
        ]
        self.correct = [make_row(f"cal-{n:03d}") for n in range(21, 41)]
        catalog.write_jsonl(self.calibration, self.errors + self.correct)

    def calibrate(self, client):
        return self.review(client, "--calibrate", str(self.calibration), rows=False)

    def test_given_18_of_20_errors_and_1_false_alarm_when_calibrating_then_it_reports_both_rates(self):
        # Scenario: Informe de calibración
        findings = [finding(f"cal-{n:03d}") for n in range(1, 19)]
        # An error found in another language does not count; an improvement is not a false alarm.
        findings += [finding("cal-019", locale="fr-FR"), finding("cal-021"), finding("cal-022", severity="mejora")]
        catalog.mark_reviewed(self.reviewed, self.correct)
        before = self.reviewed.read_bytes()
        client = FakeClient(answering(*findings))

        code = self.calibrate(client)

        self.assertEqual(0, code)
        self.assertIn("Detection: 18 of 20 errors (90 %)", self.output.getvalue())
        self.assertIn("False alarms: 1 of 20 correct phrases (5 %)", self.output.getvalue())
        # The registry is neither consulted (all 40 are sent) nor modified.
        self.assertEqual(40, sum(len(ids_to_review(sent["params"])) for sent in client.sent_requests))
        self.assertEqual(before, self.reviewed.read_bytes())

    def test_given_expected_errors_when_calibrating_then_they_are_not_sent_to_the_model(self):
        # Requirement: Calibración de la validación
        client = FakeClient(answering())

        self.calibrate(client)

        for sent in client.sent_requests:
            self.assertNotIn("expected", json.dumps(sent["params"]))

    def test_given_a_finished_calibration_when_relaunched_then_it_is_not_paid_again(self):
        # Requirement: Reanudación sin pagar dos veces
        client = FakeClient(answering(finding("cal-001")))
        self.calibrate(client)

        self.calibrate(client)

        self.assertEqual(1, len(client.sent))
        self.assertIn("Detection: 1 of 20 errors (5 %)", self.output.getvalue())

    def test_given_no_cap_when_calibrating_then_it_shows_no_rates(self):
        # Scenario: Sin tope de gasto
        client = FakeClient(answering())

        self.review(client, "--calibrate", str(self.calibration), rows=False, max_cost=None)

        self.assertEqual([], client.sent)
        self.assertNotIn("Detection", self.output.getvalue())


if __name__ == "__main__":
    unittest.main()

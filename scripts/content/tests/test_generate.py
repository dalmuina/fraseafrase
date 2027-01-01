import contextlib
import io
import json
import re
import tempfile
import unittest
from pathlib import Path

from support import LOCALES, make_row, write_catalog

import batches
import catalog
import generate
from fake_api import Failure, FakeClient, prompt_of


def phrase(number):
    texts = {locale: f"Nueva {number} {locale}." for locale in LOCALES}
    texts["ru-RU"] = f"Новая фраза {number}."
    return texts


def complete_answer(params):
    """As many phrases as the request asks for."""
    count = int(re.search(r"exactly (\d+) phrase", prompt_of(params)).group(1))
    return {"phrases": [phrase(number) for number in range(count)]}


class GenerateTestCase(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)
        self.rows = self.root / "rows.jsonl"
        self.guide = self.root / "style-guide.md"
        self.guide.write_text("Style guide.", encoding="utf-8")
        self.catalog = self.root / "catalog"
        write_catalog(
            self.catalog,
            [
                make_row("0000-a1-work-001", topic="work", texts={"es-ES": "Trabajo en una oficina."}),
                make_row("0000-a1-food-001", topic="food", texts={"es-ES": "Quiero una manzana."}),
            ],
        )
        self.write_brief({"A1": {"meetings": 20}})

    def write_brief(self, levels):
        self.brief = self.root / "business.json"
        brief = {"pack": "business", "block": "2000", "relatedTopics": ["work"], "levels": levels}
        self.brief.write_text(json.dumps(brief), encoding="utf-8")

    def generate(self, client, *extra, max_cost="5", connect=None):
        arguments = [str(self.brief), "--rows", str(self.rows), "--guide", str(self.guide)]
        arguments += ["--catalog", str(self.catalog), "--run-dir", str(self.root / "run")]
        if max_cost is not None:
            arguments += ["--max-cost", max_cost]
        self.output = io.StringIO()
        with contextlib.redirect_stdout(self.output), contextlib.redirect_stderr(self.output):
            return generate.main(
                arguments + list(extra), connect=connect or (lambda: client), sleep=lambda seconds: None
            )

    def read_rows(self):
        return catalog.read_jsonl(self.rows) if self.rows.exists() else []


class GenerationTest(GenerateTestCase):
    def test_given_a_complete_answer_when_generating_then_every_row_has_seven_texts_level_and_topic(self):
        # Scenario: Respuesta completa
        client = FakeClient(complete_answer)

        code = self.generate(client)

        rows = self.read_rows()
        self.assertEqual(0, code)
        self.assertEqual(20, len(rows))
        for row in rows:
            self.assertEqual(set(LOCALES), set(row["texts"]))
            self.assertTrue(all(text.strip() for text in row["texts"].values()))
            self.assertEqual(("A1", "meetings"), (row["level"], row["topic"]))
        self.assertEqual([f"2000-a1-meetings-{n:03d}" for n in range(1, 21)], [row["id"] for row in rows])

    def test_given_a_brief_when_generating_then_it_asks_sonnet_with_the_guide_and_only_related_phrases(self):
        # Design: Modelos y coste, Unidades de trabajo
        client = FakeClient(complete_answer)

        self.generate(client)

        params = client.sent_requests[0]["params"]
        self.assertEqual("claude-sonnet-5-5", params["model"])
        self.assertEqual("low", params["output_config"]["effort"])
        self.assertEqual("Style guide.", params["system"])
        self.assertIn("Trabajo en una oficina.", prompt_of(params))
        self.assertNotIn("Quiero una manzana.", prompt_of(params))

    def test_given_a_phrase_without_german_when_generating_then_it_is_discarded_and_counted_as_pending(self):
        # Scenario: Falta un idioma
        def answer(params):
            phrases = [phrase(number) for number in range(20)]
            del phrases[4]["de-DE"]
            return {"phrases": phrases}

        self.generate(FakeClient(answer))

        self.assertEqual(19, len(self.read_rows()))
        self.assertIn("19 of 20 phrases accepted, 1 pending", self.output.getvalue())
        self.assertIn("A1 meetings: 1", self.output.getvalue())

    def test_given_an_empty_text_when_generating_then_the_phrase_is_discarded(self):
        # Scenario: Falta un idioma
        def answer(params):
            return {"phrases": [{**phrase(1), "de-DE": "  "}]}

        self.generate(FakeClient(answer))

        self.assertEqual([], self.read_rows())

    def test_given_19_of_20_rows_when_relaunched_then_it_asks_for_one_and_gives_it_the_free_number(self):
        # Scenario: Falta una frase de un tema
        rows = [
            make_row(f"2000-a1-meetings-{n:03d}", topic="meetings", texts={"es-ES": f"Aceptada {n}."})
            for n in range(1, 21)
            if n != 7
        ]
        catalog.write_jsonl(self.rows, rows)
        client = FakeClient(complete_answer)

        self.generate(client)

        self.assertEqual(1, len(client.sent_requests))
        prompt = prompt_of(client.sent_requests[0]["params"])
        self.assertIn("exactly 1 phrase", prompt)
        self.assertIn("Aceptada 20.", prompt)
        self.assertEqual(20, len(self.read_rows()))
        self.assertEqual("2000-a1-meetings-007", self.read_rows()[-1]["id"])

    def test_given_a_complete_topic_when_relaunched_then_it_is_not_asked_again(self):
        # Requirement: Generación solo de lo que falta
        client = FakeClient(complete_answer)
        self.generate(client)

        code = self.generate(client)

        self.assertEqual(0, code)
        self.assertEqual(1, len(client.sent))

    def test_given_two_levels_when_generating_then_it_sends_one_batch_per_level(self):
        # Design: Unidades de trabajo
        self.write_brief({"A1": {"meetings": 20, "emails": 20}, "A2": {"meetings": 20}})
        client = FakeClient(complete_answer)

        self.generate(client)

        self.assertEqual([2, 1], [len(batch) for batch in client.sent])
        self.assertEqual(60, len({row["id"] for row in self.read_rows()}))

    def test_given_level_and_topic_filters_when_generating_then_only_those_are_asked(self):
        # Pilot of 40 phrases: two requests
        self.write_brief({"A1": {"meetings": 20, "emails": 20, "calls": 20}, "A2": {"meetings": 20}})
        client = FakeClient(complete_answer)

        self.generate(client, "--level", "A1", "--topic", "meetings", "--topic", "emails")

        self.assertEqual(2, len(client.sent_requests))
        self.assertEqual(40, len(self.read_rows()))

    def test_given_no_cap_when_generating_then_it_shows_the_estimate_and_sends_nothing(self):
        # Scenario: Sin tope de gasto
        client = FakeClient(complete_answer)

        code = self.generate(client, max_cost=None)

        self.assertEqual(0, code)
        self.assertEqual([], client.sent)
        self.assertIn("Estimated cost", self.output.getvalue())

    def test_given_a_cap_below_the_estimate_when_generating_then_it_fails_without_sending(self):
        # Scenario: Estimación por encima del tope
        client = FakeClient(complete_answer)

        code = self.generate(client, max_cost="0.000001")

        self.assertEqual(1, code)
        self.assertEqual([], client.sent)

    def test_given_no_review_key_when_generating_then_it_fails(self):
        # Scenario: Falta la clave
        code = self.generate(None, connect=lambda: batches.create_client({"ANTHROPIC_API_KEY": "other"}))

        self.assertEqual(1, code)
        self.assertIn("FRASEAFRASE_REVIEW_API_KEY", self.output.getvalue())

    def test_given_an_interrupted_generation_when_relaunched_then_the_batch_is_not_sent_again(self):
        # Scenario: Corte mientras se espera un lote
        client = FakeClient(complete_answer)
        client.interrupted = True
        with self.assertRaises(KeyboardInterrupt):
            self.generate(client)
        client.interrupted = False

        self.generate(client)

        self.assertEqual(1, len(client.sent))
        self.assertEqual(20, len(self.read_rows()))

    def test_given_answers_received_twice_when_recovering_then_rows_are_not_duplicated(self):
        # Scenario: Corte mientras se espera un lote (interrupted while collecting)
        rows = []
        meta = {"block": "2000", "level": "A1", "topic": "meetings", "count": 2, "target": 20}
        data = {"phrases": [phrase(1), phrase(2)]}

        generate.accept(rows, meta, data)
        generate.accept(rows, meta, data)

        self.assertEqual(2, len(rows))

    def test_given_a_failed_request_when_generating_then_it_ends_with_error(self):
        # Scenario: Saldo agotado a mitad
        code = self.generate(FakeClient(lambda params: Failure()))

        self.assertEqual(1, code)
        self.assertEqual([], self.read_rows())


if __name__ == "__main__":
    unittest.main()

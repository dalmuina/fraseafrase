import contextlib
import io
import json
import tempfile
import unittest
from pathlib import Path

from support import make_row, snapshot, write_catalog

import check
import checks


def spanish_row(phrase_id, spanish, english):
    return make_row(phrase_id, texts={"es-ES": spanish, "en-GB": english})


def marks(issues):
    return {(issue.kind, issue.id, issue.locale) for issue in issues}


class RepetitionTest(unittest.TestCase):

    def test_given_same_text_but_punctuation_when_checking_then_it_is_repeated_with_the_existing_id(self):
        # Scenario: Repetida salvo puntuación
        existing = spanish_row("0000-a1-comida-001", "Me trae la cuenta.", "Bring me the bill.")
        new = spanish_row("2000-a1-comida-001", "¿Me trae la cuenta?", "Where is the station?")

        issues = checks.find_repetitions([new], [existing])

        self.assertEqual({("repeated", "2000-a1-comida-001", "es-ES")}, marks(issues))
        self.assertEqual("0000-a1-comida-001", issues[0].other_id)

    def test_given_case_and_no_break_space_differences_when_checking_then_it_is_repeated(self):
        # Requirement: Detección local de repeticiones (normalization)
        existing = make_row("0000-a1-comida-001", texts={"fr-FR": "Ça va ?"})
        new = make_row("2000-a1-comida-001", texts={"fr-FR": "ça  va?"})

        issues = checks.find_repetitions([new], [existing])

        self.assertIn(("repeated", "2000-a1-comida-001", "fr-FR"), marks(issues))

    def test_given_texts_differing_only_in_accents_when_checking_then_they_are_not_repeated(self):
        # Requirement: Detección local de repeticiones (accents are kept)
        existing = make_row("0000-a1-comida-001", texts={"it-IT": "Papà."})
        new = make_row("2000-a1-comida-001", texts={"it-IT": "Papa."})

        issues = checks.find_repetitions([new], [existing])

        self.assertNotIn(("repeated", "2000-a1-comida-001", "it-IT"), marks(issues))

    def test_given_an_almost_equal_phrase_when_checking_then_it_is_near_repeated(self):
        # Scenario: Casi repetida
        existing = spanish_row("0000-a1-comida-001", "¿Me puede traer la cuenta, por favor, señor?", "Bill, sir?")
        new = spanish_row("2000-a1-comida-001", "¿Me puede traer la cuenta, por favor?", "Where is the station?")

        issues = checks.find_repetitions([new], [existing])

        self.assertEqual({("near_repeated", "2000-a1-comida-001", "es-ES")}, marks(issues))
        self.assertEqual("0000-a1-comida-001", issues[0].other_id)

    def test_given_an_almost_equal_english_text_when_checking_then_it_is_near_repeated(self):
        # Requirement: Detección local de repeticiones (en-GB similarity)
        existing = spanish_row("0000-a1-comida-001", "Una cosa.", "Could you bring me the bill, please, sir?")
        new = spanish_row("2000-a1-comida-001", "Algo muy diferente.", "Could you bring me the bill, please?")

        issues = checks.find_repetitions([new], [existing])

        self.assertEqual({("near_repeated", "2000-a1-comida-001", "en-GB")}, marks(issues))

    def test_given_a_phrase_unlike_any_other_when_checking_then_it_is_not_marked(self):
        # Scenario: Frases distintas
        existing = spanish_row("0000-a1-comida-001", "Me trae la cuenta.", "Bring me the bill.")
        new = spanish_row("2000-a1-comida-001", "La reunión empieza a las nueve.", "The meeting starts at nine.")

        issues = checks.find_repetitions([new], [existing])

        self.assertEqual([], issues)

    def test_given_two_equal_new_phrases_when_checking_then_the_second_is_marked(self):
        # Requirement: Detección local de repeticiones (new phrases among themselves)
        first = spanish_row("2000-a1-comida-001", "Tengo mucha hambre.", "I am very hungry.")
        second = spanish_row("2000-a1-comida-002", "Tengo mucha hambre.", "The meeting starts at nine.")

        issues = checks.find_repetitions([first, second], [])

        self.assertEqual({("repeated", "2000-a1-comida-002", "es-ES")}, marks(issues))
        self.assertEqual("2000-a1-comida-001", issues[0].other_id)

    def test_given_a_row_already_in_the_catalog_when_checking_then_it_is_not_compared_with_itself(self):
        row = make_row("2000-a1-comida-001")

        issues = checks.find_repetitions([row], [row])

        self.assertEqual([], issues)


class FormTest(unittest.TestCase):

    def form_marks(self, texts, level="A1"):
        return marks(checks.check_form([make_row("2000-a1-comida-001", level=level, texts=texts)]))

    def final(self, sign, **overrides):
        """The seven texts, all ending with [sign] and well formed."""
        space = " " if sign in "?!" else ""
        texts = {
            "es-ES": ("¿" if sign == "?" else "¡" if sign == "!" else "") + "Vale" + sign,
            "pt-PT": "Está bem" + sign,
            "en-GB": "All right" + sign,
            "fr-FR": "D'accord" + space + sign,
            "de-DE": "In Ordnung" + sign,
            "it-IT": "Va bene" + sign,
            "ru-RU": "Хорошо" + sign,
        }
        texts.update({key.replace("_", "-"): value for key, value in overrides.items()})
        return texts

    def test_given_well_formed_texts_when_checking_then_nothing_is_marked(self):
        for sign in ".?!":
            with self.subTest(sign=sign):
                self.assertEqual(set(), self.form_marks(self.final(sign)))

    def test_given_a_question_without_opening_sign_when_checking_then_phrase_and_language_are_marked(self):
        # Scenario: Falta el signo de apertura
        result = self.form_marks(self.final("?", es_ES="Dónde está el baño?"))

        self.assertEqual({("missing_opening_sign", "2000-a1-comida-001", "es-ES")}, result)

    def test_given_an_exclamation_without_opening_sign_when_checking_then_it_is_marked(self):
        # Requirement: Comprobación local de forma
        result = self.form_marks(self.final("!", es_ES="Qué bien!"))

        self.assertEqual({("missing_opening_sign", "2000-a1-comida-001", "es-ES")}, result)

    def test_given_french_punctuation_without_space_when_checking_then_it_is_marked(self):
        # Requirement: Comprobación local de forma (French punctuation)
        for text in ("D'accord?", "Oui: d'accord ?", "Oui; d'accord ?", "Super! D'accord ?"):
            with self.subTest(text=text):
                result = self.form_marks(self.final("?", fr_FR=text))

                self.assertEqual({("french_spacing", "2000-a1-comida-001", "fr-FR")}, result)

    def test_given_french_no_break_spaces_times_or_double_signs_when_checking_then_nothing_is_marked(self):
        for text in ("D'accord ?", "D'accord ?", "À 10:30, d'accord ?", "D'accord ?!  Alors ?"):
            with self.subTest(text=text):
                self.assertEqual(set(), self.form_marks(self.final("?", fr_FR=text)))

    def test_given_a_different_final_sign_in_one_language_when_checking_then_that_language_is_marked(self):
        # Requirement: Comprobación local de forma (final sign)
        for text in ("Va bene?", "Va bene"):
            with self.subTest(text=text):
                result = self.form_marks(self.final(".", it_IT=text))

                self.assertEqual({("final_sign", "2000-a1-comida-001", "it-IT")}, result)

    def test_given_a_final_sign_followed_by_a_closing_quote_when_checking_then_nothing_is_marked(self):
        self.assertEqual(set(), self.form_marks(self.final(".", de_DE="Er sagte: „Gut.“")))

    def test_given_russian_text_without_cyrillic_when_checking_then_it_is_marked(self):
        # Requirement: Comprobación local de forma (Cyrillic)
        result = self.form_marks(self.final(".", ru_RU="Khorosho."))

        self.assertEqual({("script", "2000-a1-comida-001", "ru-RU")}, result)

    def test_given_cyrillic_in_another_language_when_checking_then_it_is_marked(self):
        # Requirement: Comprobación local de forma (Cyrillic)
        result = self.form_marks(self.final(".", de_DE="In Оrdnung."))

        self.assertEqual({("script", "2000-a1-comida-001", "de-DE")}, result)

    def test_given_more_words_than_the_level_allows_when_checking_then_it_is_marked(self):
        # Scenario: Frase demasiado larga para su nivel
        for level, maximum in (("A1", 10), ("A2", 14), ("B1", 18), ("B2", 24), ("C1", 30)):
            with self.subTest(level=level):
                longest = " ".join(["sí"] * maximum) + "."
                too_long = " ".join(["sí"] * (maximum + 1)) + "."

                self.assertEqual(set(), self.form_marks(self.final(".", es_ES=longest), level))
                self.assertEqual(
                    {("too_long", "2000-a1-comida-001", "es-ES")},
                    self.form_marks(self.final(".", es_ES=too_long), level),
                )


class CheckCommandTest(unittest.TestCase):

    def run_check(self, *arguments):
        output = io.StringIO()
        with contextlib.redirect_stdout(output):
            check.main([str(argument) for argument in arguments])
        return output.getvalue()

    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.root = Path(directory.name)
        self.catalog = self.root / "catalog"
        self.report = self.root / "report.jsonl"
        write_catalog(self.catalog, [spanish_row("0000-a1-comida-001", "Me trae la cuenta.", "Bring me the bill.")])
        write_catalog(
            self.catalog,
            [spanish_row("1000-a1-viajes-001", "Dónde está el baño?", "Where is the toilet?")],
            source="travel",
        )

    def test_given_a_catalog_when_checking_it_then_a_summary_is_printed_and_details_go_to_the_report(self):
        before = snapshot(self.catalog)

        output = self.run_check("--catalog", self.catalog, "--report", self.report)

        self.assertIn("2 phrases checked", output)
        self.assertIn("missing_opening_sign", output)
        self.assertNotIn("Dónde está el baño", output)
        details = [json.loads(line) for line in self.report.read_text(encoding="utf-8").splitlines()]
        self.assertIn(
            ("missing_opening_sign", "1000-a1-viajes-001"), [(entry["kind"], entry["id"]) for entry in details]
        )
        self.assertEqual(before, snapshot(self.catalog))

    def test_given_new_rows_when_checking_them_then_they_are_compared_with_base_and_packs(self):
        # Requirement: Detección local de repeticiones (base and all packs)
        rows = self.root / "rows.jsonl"
        new = [
            spanish_row("2000-a1-comida-001", "¿Me trae la cuenta?", "The meeting starts at nine."),
            spanish_row("2000-a1-comida-002", "Dónde está el baño.", "I am very hungry."),
        ]
        rows.write_text("".join(json.dumps(row, ensure_ascii=False) + "\n" for row in new), encoding="utf-8")

        self.run_check("--catalog", self.catalog, "--rows", rows, "--report", self.report)

        details = [json.loads(line) for line in self.report.read_text(encoding="utf-8").splitlines()]
        repeated = {(entry["id"], entry["other_id"]) for entry in details if entry["kind"] == "repeated"}
        self.assertEqual(
            {("2000-a1-comida-001", "0000-a1-comida-001"), ("2000-a1-comida-002", "1000-a1-viajes-001")},
            repeated,
        )


if __name__ == "__main__":
    unittest.main()

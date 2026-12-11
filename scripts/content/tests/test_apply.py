import contextlib
import io
import json
import tempfile
import unittest
from pathlib import Path
from unittest import mock

from support import LOCALES, make_row, snapshot, write_catalog

import apply
import catalog

LEVELS = ("A1", "A2", "B1", "B2", "C1")
TOPICS = ("reuniones", "correo", "oficina", "contratos", "entrevistas")


def brief():
    return {
        "pack": "business",
        "block": "2000",
        "relatedTopics": [],
        "levels": {level: {topic: 20 for topic in TOPICS} for level in LEVELS},
    }


def pack_rows():
    return [
        make_row(f"2000-{level.lower()}-{topic}-{number:03d}", level=level, topic=topic)
        for level in LEVELS
        for topic in TOPICS
        for number in range(1, 21)
    ]


def finding(phrase_id, locale, proposal, severity="error"):
    return {
        "id": phrase_id,
        "locale": locale,
        "type": "grammar",
        "severity": severity,
        "proposal": proposal,
        "reason": "test",
    }


class ContentTestCase(unittest.TestCase):

    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.root = Path(directory.name)
        self.catalog = self.root / "catalog"
        self.catalog.mkdir()
        self.rows = self.root / "rows.jsonl"
        self.report = self.root / "findings.jsonl"
        self.reviewed = self.root / "reviewed.jsonl"

    def run_apply(self, *arguments):
        """Returns the exit code and everything printed."""
        output = io.StringIO()
        with contextlib.redirect_stdout(output), contextlib.redirect_stderr(output):
            code = apply.main([str(argument) for argument in arguments])
        return code, output.getvalue()

    def apply_findings(self, findings, *extra):
        """Findings without a fingerprint get the one of the current texts, as if just reviewed."""
        rows = catalog.read_jsonl(self.rows) if "--rows" in extra else catalog.load_rows(self.catalog)
        current = {row["id"]: catalog.fingerprint(row["texts"]) for row in rows}
        findings = [{"fingerprint": current.get(entry["id"], ""), **entry} for entry in findings]
        catalog.write_jsonl(self.report, findings)
        return self.run_apply(
            "findings", self.report, "--catalog", self.catalog, "--reviewed", self.reviewed, *extra
        )

    def write_pack(self):
        brief_path = self.root / "business.json"
        brief_path.write_text(json.dumps(brief()), encoding="utf-8")
        return self.run_apply("pack", brief_path, "--rows", self.rows, "--catalog", self.catalog)

    def document(self, locale, source="business"):
        return catalog.read_document(self.catalog / "packs" / source / f"phrases-{locale}.json")


class ReviewedRegistryTest(ContentTestCase):

    def test_given_reviewed_rows_without_changes_when_asking_what_to_review_then_nothing_is_pending(self):
        # Scenario: Segunda pasada sin cambios
        rows = [make_row("2000-a1-correo-001"), make_row("2000-a1-correo-002")]
        catalog.mark_reviewed(self.reviewed, rows)

        self.assertEqual([], catalog.pending_review(rows, self.reviewed))

    def test_given_a_changed_italian_text_when_asking_what_to_review_then_only_that_phrase_is_pending(self):
        # Scenario: Una frase cambió
        rows = [make_row("2000-a1-correo-001"), make_row("2000-a1-correo-002")]
        catalog.mark_reviewed(self.reviewed, rows)
        rows[1]["texts"]["it-IT"] = "Un altro testo."

        self.assertEqual([rows[1]], catalog.pending_review(rows, self.reviewed))

    def test_given_no_registry_when_asking_what_to_review_then_everything_is_pending(self):
        rows = [make_row("2000-a1-correo-001")]

        self.assertEqual(rows, catalog.pending_review(rows, self.reviewed))

    def test_given_a_phrase_reviewed_again_when_registering_it_then_it_keeps_a_single_entry(self):
        row = make_row("2000-a1-correo-001")
        catalog.mark_reviewed(self.reviewed, [row])
        row["texts"]["it-IT"] = "Un altro testo."

        catalog.mark_reviewed(self.reviewed, [row])

        self.assertEqual(1, len(catalog.read_jsonl(self.reviewed)))
        self.assertEqual([], catalog.pending_review([row], self.reviewed))


class InterruptedWriteTest(ContentTestCase):

    def test_given_an_interrupted_write_when_reading_again_then_the_previous_content_is_intact(self):
        row = make_row("2000-a1-correo-001")
        catalog.write_jsonl(self.rows, [row])
        document = self.catalog / "phrases-it-IT.json"
        catalog.write_document(document, {"phrases": []})
        writes = {
            "rows": lambda: catalog.write_jsonl(self.rows, [row, row]),
            "document": lambda: catalog.write_document(document, {"phrases": [1]}),
        }
        before = snapshot(self.root)
        for name, write in writes.items():
            with self.subTest(name):
                with mock.patch("os.replace", side_effect=KeyboardInterrupt):
                    with self.assertRaises(KeyboardInterrupt):
                        write()

                after = snapshot(self.root)
                self.assertEqual(before, {key: after[key] for key in before})


class ApplyToCatalogTest(ContentTestCase):

    def setUp(self):
        super().setUp()
        self.phrases = [make_row("1000-a1-viajes-001"), make_row("1000-a1-viajes-002")]
        write_catalog(self.catalog, [make_row("0000-a1-saludos-001", topic="saludos")])
        write_catalog(self.catalog, self.phrases, source="travel")

    def test_given_a_russian_error_when_applying_it_then_only_target_and_romanization_of_that_phrase_change(self):
        # Scenario: Corrección en ruso
        before = snapshot(self.catalog)
        path = self.catalog / "packs" / "travel" / "phrases-ru-RU.json"
        expected = catalog.read_document(path)
        expected["phrases"][1]["target"] = "Где вокзал?"
        expected["phrases"][1]["romanization"] = "Gde vokzal?"

        code, _ = self.apply_findings([finding("1000-a1-viajes-002", "ru-RU", "Где вокзал?")])

        self.assertEqual(0, code)
        expected_text = json.dumps(expected, ensure_ascii=False, indent=2) + "\n"
        self.assertEqual(expected_text.encode("utf-8"), path.read_bytes())
        after = snapshot(self.catalog)
        changed = [name for name in before if before[name] != after[name]]
        self.assertEqual([str(path.relative_to(self.catalog))], changed)
        self.assertEqual(before.keys(), after.keys())

    def test_given_a_document_with_windows_line_endings_when_applying_then_they_are_kept(self):
        # Requirement: Aplicación de correcciones (keeps the format)
        path = self.catalog / "phrases-it-IT.json"
        path.write_bytes(path.read_bytes().replace(b"\n", b"\r\n"))

        self.apply_findings([finding("0000-a1-saludos-001", "it-IT", "Ciao.")])

        content = path.read_bytes()
        self.assertIn(b"Ciao.", content)
        self.assertEqual(content.count(b"\n"), content.count(b"\r\n"))

    def test_given_an_applied_correction_when_asking_what_to_review_then_the_phrase_is_not_pending(self):
        # Requirement: Aplicación de correcciones (the result counts as reviewed)
        self.apply_findings([finding("1000-a1-viajes-002", "it-IT", "Ciao.")])

        rows = {row["id"]: row for row in catalog.load_rows(self.catalog)}
        self.assertEqual("Ciao.", rows["1000-a1-viajes-002"]["texts"]["it-IT"])
        self.assertEqual([], catalog.pending_review([rows["1000-a1-viajes-002"]], self.reviewed))

    def test_given_an_improvement_when_applying_without_asking_for_it_then_nothing_changes(self):
        # Requirement: Aplicación de correcciones (improvements only on request)
        before = snapshot(self.catalog)

        code, _ = self.apply_findings([finding("1000-a1-viajes-001", "it-IT", "Ciao.", severity="mejora")])

        self.assertEqual(0, code)
        self.assertEqual(before, snapshot(self.catalog))

    def test_given_an_improvement_when_asking_for_improvements_then_it_is_applied(self):
        # Requirement: Aplicación de correcciones (improvements only on request)
        self.apply_findings(
            [finding("1000-a1-viajes-001", "it-IT", "Ciao.", severity="mejora")], "--improvements"
        )

        self.assertEqual("Ciao.", self.document("it-IT", "travel")["phrases"][0]["target"])

    def test_given_an_error_and_an_improvement_on_the_same_text_when_applying_both_then_the_error_wins(self):
        findings = [
            finding("1000-a1-viajes-001", "it-IT", "Error fix."),
            finding("1000-a1-viajes-001", "it-IT", "Nicer.", severity="mejora"),
        ]

        self.apply_findings(findings, "--improvements")

        self.assertEqual("Error fix.", self.document("it-IT", "travel")["phrases"][0]["target"])

    def test_given_a_finding_without_proposal_when_applying_then_the_text_is_kept_and_not_marked_reviewed(self):
        before = snapshot(self.catalog)

        code, output = self.apply_findings([finding("1000-a1-viajes-001", "it-IT", "  ")])

        self.assertEqual(0, code)
        self.assertEqual(before, snapshot(self.catalog))
        self.assertIn("1 without proposal", output)
        self.assertFalse(self.reviewed.exists())

    def test_given_a_text_edited_by_hand_after_the_review_when_applying_again_then_the_edit_is_kept(self):
        # Scenario: Hallazgo de un texto que ya cambió
        self.apply_findings([finding("1000-a1-viajes-001", "it-IT", "Ciao.")])
        report = catalog.read_jsonl(self.report)
        path = self.catalog / "packs" / "travel" / "phrases-it-IT.json"
        document = catalog.read_document(path)
        document["phrases"][0]["target"] = "Salve."
        catalog.write_document(path, document)
        before = snapshot(self.catalog)

        code, output = self.apply_findings(report)

        self.assertEqual(0, code)
        self.assertEqual(before, snapshot(self.catalog))
        self.assertIn("1 outdated", output)

    def test_given_two_different_errors_on_the_same_text_when_applying_then_it_is_reported_and_not_reviewed(self):
        # Requirement: Hallazgos ligados al texto revisado (conflicting proposals are reviewed again)
        findings = [
            finding("1000-a1-viajes-001", "it-IT", "Ciao."),
            finding("1000-a1-viajes-001", "it-IT", "Salve."),
        ]

        code, output = self.apply_findings(findings)

        self.assertEqual(0, code)
        self.assertIn("1000-a1-viajes-001 it-IT", output)
        rows = {row["id"]: row for row in catalog.load_rows(self.catalog)}
        self.assertEqual(
            [rows["1000-a1-viajes-001"]],
            catalog.pending_review([rows["1000-a1-viajes-001"]], self.reviewed),
        )

    def test_given_an_unknown_id_when_applying_then_it_fails_and_nothing_changes(self):
        # Scenario: Id inexistente
        before = snapshot(self.catalog)
        findings = [
            finding("1000-a1-viajes-001", "it-IT", "Ciao."),
            finding("1000-a1-viajes-999", "it-IT", "Ciao."),
        ]

        code, output = self.apply_findings(findings)

        self.assertNotEqual(0, code)
        self.assertIn("1000-a1-viajes-999", output)
        self.assertEqual(before, snapshot(self.catalog))
        self.assertFalse(self.reviewed.exists())

    def test_given_an_unknown_language_when_applying_then_it_fails_and_nothing_changes(self):
        # Requirement: Aplicación de correcciones (unknown language aborts)
        before = snapshot(self.catalog)
        findings = [
            finding("1000-a1-viajes-001", "it-IT", "Ciao."),
            finding("1000-a1-viajes-001", "pt-BR", "Oi.", severity="mejora"),
        ]

        code, _ = self.apply_findings(findings)

        self.assertNotEqual(0, code)
        self.assertEqual(before, snapshot(self.catalog))
        self.assertFalse(self.reviewed.exists())


class ApplyToRowsTest(ContentTestCase):

    def test_given_an_unknown_id_when_applying_to_rows_then_it_fails_and_nothing_changes(self):
        # Scenario: Id inexistente
        catalog.write_jsonl(self.rows, [make_row("2000-a1-correo-001")])
        before = snapshot(self.root)
        findings = [
            finding("2000-a1-correo-001", "it-IT", "Ciao."),
            finding("2000-a1-correo-002", "it-IT", "Ciao."),
        ]

        code, _ = self.apply_findings(findings, "--rows", self.rows)

        self.assertNotEqual(0, code)
        self.assertEqual(before["rows.jsonl"], self.rows.read_bytes())
        self.assertFalse(self.reviewed.exists())

    def test_given_a_row_regenerated_with_the_same_id_when_applying_the_old_finding_then_it_is_skipped(self):
        # Scenario: Hallazgo de un texto que ya cambió
        old = make_row("2000-a1-correo-001")
        stale = {**finding(old["id"], "pt-PT", "Texto antigo."), "fingerprint": catalog.fingerprint(old["texts"])}
        regenerated = make_row(old["id"], texts={"es-ES": "Otra frase distinta."})
        catalog.write_jsonl(self.rows, [regenerated])

        code, output = self.apply_findings([stale], "--rows", self.rows)

        self.assertEqual(0, code)
        self.assertEqual([regenerated], catalog.read_jsonl(self.rows))
        self.assertFalse(self.reviewed.exists())
        self.assertIn("1 outdated", output)

    def test_given_a_reviewed_row_with_an_error_when_applying_and_writing_the_pack_then_it_is_not_sent_again(self):
        # Scenario: Corrección de una fila aún no escrita
        rows = pack_rows()
        catalog.write_jsonl(self.rows, rows)
        catalog.mark_reviewed(self.reviewed, rows)
        phrase_id = "2000-b1-oficina-007"

        applied, _ = self.apply_findings([finding(phrase_id, "pt-PT", "Texto corrigido.")], "--rows", self.rows)
        written, _ = self.write_pack()

        self.assertEqual((0, 0), (applied, written))
        phrases = {phrase["id"]: phrase for phrase in self.document("pt-PT")["phrases"]}
        self.assertEqual("Texto corrigido.", phrases[phrase_id]["target"])
        self.assertEqual([], catalog.pending_review(catalog.load_rows(self.catalog), self.reviewed))


class WritePackTest(ContentTestCase):

    def test_given_480_of_500_rows_when_writing_the_pack_then_nothing_is_written_and_the_gaps_are_listed(self):
        # Scenario: Paquete incompleto
        rows = [
            row
            for row in pack_rows()
            if not (row["level"] == "B2" and row["topic"] == "correo")
        ]
        catalog.write_jsonl(self.rows, rows)

        code, output = self.write_pack()

        self.assertEqual(480, len(rows))
        self.assertNotEqual(0, code)
        self.assertEqual({}, snapshot(self.catalog))
        self.assertIn("20 phrases missing", output)
        self.assertIn("B2 correo: 20", output)

    def test_given_a_row_without_one_language_when_writing_the_pack_then_it_counts_as_missing(self):
        # Requirement: Un paquete se escribe completo
        rows = pack_rows()
        rows[0]["texts"]["de-DE"] = ""
        catalog.write_jsonl(self.rows, rows)

        code, output = self.write_pack()

        self.assertNotEqual(0, code)
        self.assertEqual({}, snapshot(self.catalog))
        self.assertIn("A1 reuniones: 1", output)

    def test_given_rows_outside_the_brief_when_writing_the_pack_then_it_fails_without_writing(self):
        # Requirement: Un paquete se escribe completo (ids <bloque>-<nivel>-<tema>-<nnn>)
        extras = {
            "other block": make_row("3000-a1-correo-001", topic="correo"),
            "id not matching its topic": make_row("2000-a1-correo-021", topic="oficina"),
            "one too many": make_row("2000-a1-correo-021", topic="correo"),
            "repeated id": make_row("2000-a1-correo-001", topic="correo"),
        }
        for name, extra in extras.items():
            with self.subTest(name):
                catalog.write_jsonl(self.rows, pack_rows() + [extra])

                code, output = self.write_pack()

                self.assertNotEqual(0, code)
                self.assertIn(extra["id"][:12], output)
                self.assertEqual({}, snapshot(self.catalog))

    def test_given_a_pack_already_written_when_writing_it_again_then_it_fails_and_nothing_changes(self):
        # Scenario: Paquete ya escrito
        catalog.write_jsonl(self.rows, pack_rows())
        self.write_pack()
        before = snapshot(self.catalog)
        catalog.write_jsonl(self.rows, [{**row, "texts": {**row["texts"], "it-IT": "Altro."}} for row in pack_rows()])

        code, output = self.write_pack()

        self.assertNotEqual(0, code)
        self.assertEqual(before, snapshot(self.catalog))
        self.assertIn("already written", output)

    def test_given_the_500_rows_when_writing_the_pack_then_seven_documents_share_the_ids(self):
        # Scenario: Paquete completo
        catalog.write_jsonl(self.rows, list(reversed(pack_rows())))

        code, _ = self.write_pack()

        self.assertEqual(0, code)
        self.assertEqual(7, len(snapshot(self.catalog)))
        ids = [phrase["id"] for phrase in self.document("es-ES")["phrases"]]
        self.assertEqual([row["id"] for row in pack_rows()], ids)
        for locale in LOCALES:
            with self.subTest(locale):
                document = self.document(locale)
                self.assertEqual(1, document["schemaVersion"])
                self.assertEqual(locale, document["targetLocale"])
                self.assertEqual(ids, [phrase["id"] for phrase in document["phrases"]])
                expected_keys = ["id", "level", "topic", "target"]
                if locale == "ru-RU":
                    expected_keys.append("romanization")
                self.assertTrue(all(list(phrase) == expected_keys for phrase in document["phrases"]))
        self.assertTrue(all(phrase_id.startswith("2000-") for phrase_id in ids))
        self.assertTrue(all(phrase["romanization"] for phrase in self.document("ru-RU")["phrases"]))


if __name__ == "__main__":
    unittest.main()

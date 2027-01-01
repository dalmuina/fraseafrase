import contextlib
import io
import sys
import tempfile
import unittest
from pathlib import Path
from types import SimpleNamespace
from unittest import mock

import support  # noqa: F401  (makes scripts/content importable)

import batches
from fake_api import Failure, FakeClient, Reply, prompt_of


def make_request(name, output_tokens=1000, system="guide"):
    return batches.Request(
        label=name,
        model="claude-sonnet-5-5",
        effort="low",
        system=system,
        prompt=name,
        schema={},
        result_key="items",
        output_tokens=output_tokens,
        max_tokens=2000,
        meta={"name": name},
    )


def answer(params):
    return {"items": [prompt_of(params)]}


class BatchTestCase(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.directory = Path(temporary.name) / "run"
        self.output = io.StringIO()
        redirect = contextlib.redirect_stdout(self.output)
        redirect.__enter__()
        self.addCleanup(redirect.__exit__, None, None, None)
        self.handled = []

    def handle(self, meta, data):
        self.handled.append(meta["name"])
        return True

    def run_(self):
        return batches.Run(self.directory, sleep=lambda seconds: None)


class SpendingTest(BatchTestCase):
    def test_given_no_spending_cap_when_submitting_then_it_shows_the_estimate_and_sends_nothing(self):
        # Scenario: Sin tope de gasto
        client = FakeClient(answer)

        outcome = batches.submit(self.run_(), [[make_request("a")]], None, lambda: client, self.handle)

        self.assertIsNone(outcome)
        self.assertEqual([], client.sent)
        self.assertIn("Estimated cost: 0.0050 $", self.output.getvalue())

    def test_given_an_estimate_above_the_cap_when_authorizing_then_it_fails(self):
        # Scenario: Estimación por encima del tope
        with self.assertRaises(batches.BudgetError):
            batches.authorize(1.20, 1.00)

    def test_given_an_estimate_within_the_cap_when_authorizing_then_it_is_allowed(self):
        # Scenario: Estimación por encima del tope (boundary: the cap may equal the estimate)
        self.assertTrue(batches.authorize(1.00, 1.00))

    def test_given_requests_above_the_cap_when_submitting_then_nothing_is_sent(self):
        # Scenario: Estimación por encima del tope
        client = FakeClient(answer)

        with self.assertRaises(batches.BudgetError):
            batches.submit(self.run_(), [[make_request("a", output_tokens=1_000_000)]], 1.0, lambda: client, self.handle)

        self.assertEqual([], client.sent)

    def test_given_a_request_when_estimating_then_it_uses_batch_prices(self):
        # Requirement: Ningún gasto sin autorización
        request = make_request("", output_tokens=1_000_000, system="x" * 3_000_000)

        # (1M input tokens * 2 $ + 1M output tokens * 10 $) / 2
        self.assertAlmostEqual(6.0, batches.estimate_cost([request]), places=2)

    def test_given_only_the_anthropic_key_when_creating_the_client_then_it_fails(self):
        # Scenario: Falta la clave
        with self.assertRaises(batches.MissingKeyError):
            batches.create_client({"ANTHROPIC_API_KEY": "other"})

    def test_given_the_review_key_when_creating_the_client_then_it_is_passed_explicitly(self):
        # Scenario: Falta la clave (the key is only read from FRASEAFRASE_REVIEW_API_KEY)
        sdk = SimpleNamespace(Anthropic=mock.Mock(return_value="client"))

        with mock.patch.dict(sys.modules, {"anthropic": sdk}):
            client = batches.create_client({"FRASEAFRASE_REVIEW_API_KEY": "review", "ANTHROPIC_API_KEY": "other"})

        self.assertEqual("client", client)
        sdk.Anthropic.assert_called_once_with(api_key="review")

    def test_given_no_key_when_submitting_with_a_cap_then_nothing_is_sent(self):
        # Scenario: Falta la clave
        with self.assertRaises(batches.MissingKeyError):
            batches.submit(
                self.run_(),
                [[make_request("a")]],
                5.0,
                lambda: batches.create_client({"ANTHROPIC_API_KEY": "other"}),
                self.handle,
            )

        self.assertEqual([], self.handled)


class ResumeTest(BatchTestCase):
    def test_given_an_interrupted_batch_when_relaunched_then_it_is_recovered_and_not_sent_again(self):
        # Scenario: Corte mientras se espera un lote
        client = FakeClient(answer)
        client.interrupted = True
        with self.assertRaises(KeyboardInterrupt):
            batches.submit(self.run_(), [[make_request("a"), make_request("b")]], 5.0, lambda: client, self.handle)
        client.interrupted = False

        relaunched = self.run_()
        outcome = relaunched.recover(lambda: client, self.handle)

        self.assertEqual(["a", "b"], self.handled)
        self.assertEqual(2, outcome.succeeded)
        self.assertEqual(1, len(client.sent))
        self.assertEqual([], relaunched.pending([make_request("a"), make_request("b")]))

    def test_given_a_recovered_batch_when_relaunched_again_then_there_is_nothing_to_recover(self):
        # Scenario: Corte mientras se espera un lote
        client = FakeClient(answer)
        batches.submit(self.run_(), [[make_request("a")]], 5.0, lambda: client, self.handle)

        self.assertIsNone(self.run_().recover(self.fail, self.handle))

    def test_given_two_requests_without_credit_when_relaunched_then_only_those_are_sent(self):
        # Scenario: Saldo agotado a mitad
        requests = [make_request(name) for name in "abcde"]
        broke = FakeClient(lambda params: Failure() if prompt_of(params) in "de" else answer(params))
        outcome = batches.submit(self.run_(), [requests], 5.0, lambda: broke, self.handle)
        self.assertEqual(3, outcome.succeeded)
        self.assertEqual(2, len(outcome.failed))
        recharged = FakeClient(answer)

        relaunched = self.run_()
        batches.submit(relaunched, [relaunched.pending(requests)], 5.0, lambda: recharged, self.handle)

        self.assertEqual(["d", "e"], [prompt_of(sent["params"]) for sent in recharged.sent_requests])

    def test_given_a_cut_refused_or_invalid_answer_when_collecting_then_it_is_not_a_result(self):
        # Requirement: Reanudación sin pagar dos veces
        replies = {
            "cut": Reply('{"items": []}', stop_reason="max_tokens"),
            "refused": Reply('{"items": []}', stop_reason="refusal"),
            "broken": Reply('{"items": ['),
            "shapeless": Reply('{"other": 1}'),
        }
        requests = [make_request(name) for name in replies]
        client = FakeClient(lambda params: replies[prompt_of(params)])

        run = self.run_()
        outcome = batches.submit(run, [requests], 5.0, lambda: client, self.handle)

        self.assertEqual([], self.handled)
        self.assertEqual(4, len(outcome.failed))
        self.assertEqual(requests, run.pending(requests))

    def test_given_results_when_collecting_then_it_prints_the_real_usage(self):
        # Requirement: Ningún gasto sin autorización (design: every run prints the real usage)
        client = FakeClient(answer)

        batches.submit(self.run_(), [[make_request("a")]], 5.0, lambda: client, self.handle)

        self.assertIn("1000 input and 500 output tokens", self.output.getvalue())

    def test_given_a_request_when_sent_then_it_asks_for_structured_output_with_explicit_effort(self):
        # Design: Modelos y coste
        client = FakeClient(answer)

        batches.submit(self.run_(), [[make_request("a")]], 5.0, lambda: client, self.handle)

        sent = client.sent_requests[0]
        self.assertRegex(sent["custom_id"], r"^[a-zA-Z0-9_-]{1,64}$")
        self.assertEqual("claude-sonnet-5-5", sent["params"]["model"])
        self.assertEqual("guide", sent["params"]["system"])
        self.assertEqual(2000, sent["params"]["max_tokens"])
        self.assertEqual(
            {"effort": "low", "format": {"type": "json_schema", "schema": {}}}, sent["params"]["output_config"]
        )


if __name__ == "__main__":
    unittest.main()

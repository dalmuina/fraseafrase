"""A fake of the Message Batches part of the Anthropic client. No test ever calls the real API."""

import json
from types import SimpleNamespace


class Failure:
    """The request ends as `errored`, e.g. for lack of credit."""

    def __init__(self, error_type="billing_error"):
        self.error_type = error_type


class Reply:
    """A succeeded request with a raw text and stop reason."""

    def __init__(self, text, stop_reason="end_turn"):
        self.text = text
        self.stop_reason = stop_reason


class FakeClient:
    """[responder] receives the params of a request and returns a dict (the JSON answer), a Reply or a Failure."""

    def __init__(self, responder):
        self.responder = responder
        self.sent = []
        self.interrupted = False
        self._batches = {}
        self.messages = SimpleNamespace(
            batches=SimpleNamespace(create=self._create, retrieve=self._retrieve, results=self._results)
        )

    @property
    def sent_requests(self):
        return [request for batch in self.sent for request in batch]

    def _create(self, requests):
        batch_id = f"msgbatch_{len(self.sent) + 1}"
        self.sent.append(list(requests))
        self._batches[batch_id] = list(requests)
        return SimpleNamespace(id=batch_id, processing_status="in_progress")

    def _retrieve(self, batch_id):
        if self.interrupted:
            raise KeyboardInterrupt
        return SimpleNamespace(id=batch_id, processing_status="ended")

    def _results(self, batch_id):
        for request in self._batches[batch_id]:
            yield SimpleNamespace(custom_id=request["custom_id"], result=self._result(request["params"]))

    def _result(self, params):
        answer = self.responder(params)
        if isinstance(answer, Failure):
            error = SimpleNamespace(type=answer.error_type, message="Your credit balance is too low")
            return SimpleNamespace(type="errored", error=SimpleNamespace(type="error", error=error))
        if not isinstance(answer, Reply):
            answer = Reply(json.dumps(answer, ensure_ascii=False))
        message = SimpleNamespace(
            content=[SimpleNamespace(type="thinking", thinking=""), SimpleNamespace(type="text", text=answer.text)],
            stop_reason=answer.stop_reason,
            usage=SimpleNamespace(input_tokens=1000, output_tokens=500),
        )
        return SimpleNamespace(type="succeeded", message=message)


def prompt_of(params):
    return params["messages"][0]["content"]

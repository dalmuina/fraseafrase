"""Cost estimate, spending cap, batch submission and resumption.

A run directory keeps `state.json` (the open batch and what each of its requests was) and
`results.jsonl` (one correct result per `custom_id`).
"""

import hashlib
import json
import os
import time
from dataclasses import dataclass, field
from pathlib import Path

import catalog

API_KEY_VARIABLE = "FRASEAFRASE_REVIEW_API_KEY"
# Dollars per million input and output tokens. Batches cost half.
PRICES = {"claude-sonnet-5-5": (2.0, 10.0), "claude-opus-5-5": (4.0, 20.0)}
BATCH_DISCOUNT = 0.5
CHARACTERS_PER_TOKEN = 3
POLL_SECONDS = 30


class BudgetError(Exception):
    pass


class MissingKeyError(Exception):
    pass


@dataclass(frozen=True)
class Request:
    """One request of a batch.

    [result_key] is the list the JSON answer must contain, [output_tokens] the expected output including
    reasoning (only for the estimate), and [meta] what is needed to use the answer after a restart.
    """

    label: str
    model: str
    effort: str
    system: str
    prompt: str
    schema: dict
    result_key: str
    output_tokens: int
    max_tokens: int
    meta: dict

    @property
    def params(self):
        return {
            "model": self.model,
            "max_tokens": self.max_tokens,
            "system": self.system,
            "messages": [{"role": "user", "content": self.prompt}],
            "output_config": {"effort": self.effort, "format": {"type": "json_schema", "schema": self.schema}},
        }

    @property
    def custom_id(self):
        """Readable label plus the fingerprint of the request; at most 64 characters of `[a-zA-Z0-9_-]`."""
        content = json.dumps(self.params, ensure_ascii=False, sort_keys=True)
        digest = hashlib.sha256(content.encode("utf-8")).hexdigest()[:16]
        label = "".join(char if char.isascii() and char.isalnum() or char in "_-" else "-" for char in self.label)
        return f"{label[:47]}-{digest}"


@dataclass
class Outcome:
    succeeded: int = 0
    failed: list = field(default_factory=list)
    input_tokens: int = 0
    output_tokens: int = 0
    cost: float = 0.0


def _cost(model, input_tokens, output_tokens):
    input_price, output_price = PRICES[model]
    return (input_tokens * input_price + output_tokens * output_price) / 1_000_000 * BATCH_DISCOUNT


def estimate_cost(requests):
    total = 0.0
    for request in requests:
        characters = len(request.system) + len(request.prompt) + len(json.dumps(request.schema))
        total += _cost(request.model, characters / CHARACTERS_PER_TOKEN, request.output_tokens)
    return total


def authorize(estimate, max_cost):
    """False without a cap (nothing must be sent); raises when the estimate exceeds the cap."""
    if max_cost is None:
        return False
    if estimate > max_cost:
        raise BudgetError(f"The estimate ({estimate:.4f} $) exceeds the cap ({max_cost:.4f} $), nothing sent")
    return True


def create_client(env=None):
    """The API client, with the key of this tool only: `ANTHROPIC_API_KEY` is never used."""
    key = (os.environ if env is None else env).get(API_KEY_VARIABLE)
    if not key:
        raise MissingKeyError(f"{API_KEY_VARIABLE} is not set, nothing sent")
    import anthropic  # imported here so that the local commands and the tests do not need the SDK

    return anthropic.Anthropic(api_key=key)


def _replace_file(path, text):
    """Writes through a temporary file, so that an interruption never leaves a half written file."""
    path.parent.mkdir(parents=True, exist_ok=True)
    temporary = path.with_suffix(".tmp")
    temporary.write_text(text, encoding="utf-8", newline="\n")
    os.replace(temporary, path)


class Run:
    """The saved state of one command over one target.

    `handle(meta, data)` receives every correct answer and returns False to reject it. It must be
    idempotent: an interruption while collecting makes it receive some answers again.
    """

    def __init__(self, directory, sleep=time.sleep):
        self.directory = Path(directory)
        self._state = self.directory / "state.json"
        self._results = self.directory / "results.jsonl"
        self._sleep = sleep

    def results(self):
        """`{custom_id: data}` of the correct results received so far."""
        if not self._results.exists():
            return {}
        return {entry["custom_id"]: entry["data"] for entry in catalog.read_jsonl(self._results)}

    def pending(self, requests):
        """The requests without a correct result."""
        done = self.results()
        return [request for request in requests if request.custom_id not in done]

    def recover(self, connect, handle):
        """Collects the batch left open by an interrupted execution; None if there is none."""
        if not self._state.exists():
            return None
        state = json.loads(self._state.read_text(encoding="utf-8"))
        print(f"Recovering the open batch {state['batch_id']}")
        outcome = Outcome()
        self._collect(connect(), state, handle, outcome)
        _print_outcome(outcome)
        return outcome

    def send(self, client, groups, handle):
        """Sends one batch per group, waiting for each one before sending the next."""
        outcome = Outcome()
        for requests in filter(None, groups):
            batch = client.messages.batches.create(
                requests=[{"custom_id": request.custom_id, "params": request.params} for request in requests]
            )
            state = {
                "batch_id": batch.id,
                "requests": {
                    request.custom_id: {"model": request.model, "result_key": request.result_key, "meta": request.meta}
                    for request in requests
                },
            }
            _replace_file(self._state, json.dumps(state, ensure_ascii=False))
            print(f"Batch {batch.id} sent with {len(requests)} requests, waiting")
            self._collect(client, state, handle, outcome)
        _print_outcome(outcome)
        return outcome

    def _collect(self, client, state, handle, outcome):
        batch_id = state["batch_id"]
        while client.messages.batches.retrieve(batch_id).processing_status != "ended":
            self._sleep(POLL_SECONDS)
        for response in client.messages.batches.results(batch_id):
            sent = state["requests"][response.custom_id]
            data, problem = self._read(response.result, sent, outcome)
            if problem is None and not handle(sent["meta"], data):
                problem = "unusable answer"
            if problem is None:
                self._save(response.custom_id, data)
                outcome.succeeded += 1
            else:
                outcome.failed.append((response.custom_id, problem))
        self._state.unlink()

    def _read(self, result, sent, outcome):
        """`(data, None)` for a correct answer, `(None, problem)` otherwise. Adds up the billed usage."""
        if result.type != "succeeded":
            error = getattr(result, "error", None)
            return None, f"{error.error.type}: {error.error.message}" if error else result.type
        message = result.message
        usage = message.usage
        outcome.input_tokens += usage.input_tokens
        outcome.output_tokens += usage.output_tokens
        outcome.cost += _cost(sent["model"], usage.input_tokens, usage.output_tokens)
        if message.stop_reason != "end_turn":
            return None, f"stop reason {message.stop_reason}"
        try:
            data = json.loads("".join(block.text for block in message.content if block.type == "text"))
        except json.JSONDecodeError:
            return None, "invalid JSON"
        if not isinstance(data, dict) or not isinstance(data.get(sent["result_key"]), list):
            return None, f"answer without a `{sent['result_key']}` list"
        return data, None

    def _save(self, custom_id, data):
        results = self.results()
        results[custom_id] = data
        lines = [json.dumps({"custom_id": key, "data": value}, ensure_ascii=False) for key, value in results.items()]
        _replace_file(self._results, "".join(line + "\n" for line in lines))


def _print_outcome(outcome):
    print(
        f"{outcome.succeeded} requests succeeded, {len(outcome.failed)} failed. Real usage: "
        f"{outcome.input_tokens} input and {outcome.output_tokens} output tokens, {outcome.cost:.4f} $"
    )
    for custom_id, problem in outcome.failed:
        print(f"  {custom_id}: {problem}")


def submit(run, groups, max_cost, connect, handle):
    """Shows the estimate and sends the batches only if [max_cost] covers it. None when nothing is sent."""
    requests = [request for group in groups for request in group]
    estimate = estimate_cost(requests)
    print(f"{len(requests)} requests to send. Estimated cost: {estimate:.4f} $")
    if not authorize(estimate, max_cost):
        print("Nothing sent: pass --max-cost with the most you accept to spend, in dollars")
        return None
    return run.send(connect(), groups, handle)

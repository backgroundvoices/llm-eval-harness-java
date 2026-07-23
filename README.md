# LLM Eval Harness — Spring Boot + Spring AI

A small but complete **evaluation harness** for LLM features: run a system against a
**labeled golden set**, score it on **exact-match accuracy** *and* an **LLM-as-judge**
quality metric, **A/B** two configurations, and **gate a release** on a minimum score.
Built with **Spring Boot** + **Spring AI**, running **100% locally and for free** on
[Ollama](https://ollama.com).

Evals are what separate "the demo worked" from "we can ship and keep shipping." Once
you can *measure* an LLM feature, you can improve it deliberately: change one thing,
re-run, see the delta, and refuse to ship a regression. This repo is that loop, small
enough to read in one sitting.

## What you'll learn

- **A golden set** — labeled examples (input → the answer a human says is correct),
  versioned in `golden-set.json`.
- **Accuracy** — exact-match on a structured decision.
- **LLM-as-judge** — a second model scores a quality dimension a label can't capture
  (here: is the rationale *faithful* to the input, or did it invent signals?), against
  an explicit rubric, so it becomes a trackable metric.
- **A/B evaluation** — run two configs (here, two prompts) over the same set and read
  the delta.
- **A regression gate** — a build-failing test that blocks a change scoring below the
  release floor.

## How it works

```mermaid
flowchart TB
  G[("golden-set.json<br/>labeled examples")]:::store --> EV
  subgraph EV["evaluate(config)"]
    direction TB
    S["system under test<br/>TriageClassifier · qwen2.5:3b"]:::llm
    J["LLM-as-judge<br/>faithfulness rubric"]:::llm
    S --> J
  end
  EV --> C["Scorecard<br/>accuracy · faithfulness · per-slice · misses"]:::io

  V1["config A (v1 prompt)"]:::code --> AB
  V2["config B (v2 prompt)"]:::code --> AB
  AB["A/B: two scorecards + delta"]:::io --> GATE{"release gate<br/>accuracy ≥ floor?"}:::gate
  GATE -->|pass| SHIP["ship"]:::io
  GATE -->|fail| BLOCK["block release"]:::danger

  classDef io fill:#16202b,stroke:#16202b,color:#ffffff;
  classDef llm fill:#0f766e,stroke:#0b5c56,color:#ffffff;
  classDef code fill:#334155,stroke:#1e293b,color:#ffffff;
  classDef store fill:#b45309,stroke:#8a3f07,color:#ffffff;
  classDef gate fill:#ffffff,stroke:#94a3b8,color:#334155;
  classDef danger fill:#b91c1c,stroke:#7f1d1d,color:#ffffff;
```

The example **system under test** is a fraud-triage classifier (approve / review /
block) — but the harness doesn't care what the SUT is. Swap `TriageClassifier` for any
system that turns an input into a checkable output and the rest works unchanged.

## The pieces

| Concept | Class |
|---|---|
| Golden set (labeled data) | `GoldenSet` + `golden-set.json` |
| System under test | `TriageClassifier` (two prompt configs = the A and B) |
| Accuracy + per-slice + misses | `Evaluator` → `Scorecard` |
| LLM-as-judge (faithfulness) | `LlmJudge` (structured verdict against a rubric) |
| A/B comparison + delta | `Evaluator.compare(...)` |
| Regression gate | `Evaluator.passesGate(...)`; enforced in `EvaluatorTest` |

## Prerequisites

- **JDK 17+** (built for 17; verified on JDK 25). **No Gradle install needed** — the
  repo ships the Gradle wrapper (`./gradlew`).
- **[Ollama](https://ollama.com)** running with the chat model:

```bash
ollama serve
ollama pull qwen2.5:3b
```

## Run it

```bash
# The demo — A/B both prompts over the golden set, print scorecards + delta, gate:
./gradlew bootRun

# The regression gate as a test — fails the build if the shipping config regresses:
./gradlew test
```

Example demo output:

```
── scorecard: v1-baseline ──
  accuracy       62%  (8 examples)
  faithfulness   0.8x  (LLM-as-judge, 0-1)
  by expected    {approve=.., review=.., block=..}
  misses
    - g4: expected review, got approve
── scorecard: v2-guarded ──
  accuracy       ...
A/B delta (v2 − v1):  accuracy +..%   faithfulness +...
RELEASE GATE  (candidate v2-guarded, min accuracy 60%):  PASS — safe to ship
```

(Exact numbers vary run to run — it's a small 3B model on a tiny set. The point is the
*harness*: it measures, compares, and gates.)

## Wire the gate into CI

`./gradlew test` runs `EvaluatorTest`, which evaluates the shipping config and fails if
accuracy drops below the floor. Run it in CI (with Ollama available, or point Spring AI
at a hosted model) and a prompt or model change that quietly regresses quality can't be
merged. That's the whole value proposition of an eval harness: quality becomes a gate,
not a vibe.

## Where to go next

- **More golden data & slices** — the metric is only as trustworthy as the set; grow
  it and track per-slice accuracy (it's already broken out by expected label).
- **More metrics** — add precision@k for a retrieval system, or more judge rubrics
  (helpfulness, safety).
- **A/B models, not just prompts** — point config A at one model and config B at
  another; the harness compares them the same way.
- **Persist scorecards** — write each run to disk keyed by config + golden-set version,
  and diff over time to catch drift.

## License

MIT — see [LICENSE](LICENSE). Use it, fork it, teach with it.

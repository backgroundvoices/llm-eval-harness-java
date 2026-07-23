package com.example.eval;

/** The system-under-test's output: a structured triage decision. */
public record TriageDecision(Action action, String rationale) {

    public enum Action {
        approve,
        review,
        block
    }
}

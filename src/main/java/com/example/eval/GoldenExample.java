package com.example.eval;

/** One labeled example: an input and the action a human says is correct. */
public record GoldenExample(String id, String transaction, TriageDecision.Action expected) {
}

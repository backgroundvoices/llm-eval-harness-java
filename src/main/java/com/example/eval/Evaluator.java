package com.example.eval;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.example.eval.TriageClassifier.PromptConfig;
import com.example.eval.TriageDecision.Action;

/**
 * The eval engine: run a config against the golden set to produce a {@link Scorecard}
 * (accuracy + faithfulness + per-slice breakdown + the actual misses), compare two
 * configs A/B, and gate a release on a minimum score.
 */
@Service
public class Evaluator {

    private final TriageClassifier classifier;
    private final LlmJudge judge;

    public Evaluator(TriageClassifier classifier, LlmJudge judge) {
        this.classifier = classifier;
        this.judge = judge;
    }

    public Scorecard evaluate(PromptConfig config, List<GoldenExample> golden) {
        int correct = 0;
        double faithfulnessSum = 0;
        Map<Action, int[]> perExpected = new EnumMap<>(Action.class); // [correct, total]
        List<String> misses = new ArrayList<>();

        for (GoldenExample example : golden) {
            TriageDecision decision = classifier.classify(example.transaction(), config);

            int[] tally = perExpected.computeIfAbsent(example.expected(), k -> new int[2]);
            tally[1]++;
            if (decision.action() == example.expected()) {
                correct++;
                tally[0]++;
            } else {
                misses.add(example.id() + ": expected " + example.expected() + ", got " + decision.action());
            }
            faithfulnessSum += judge.faithfulness(example.transaction(), decision);
        }

        Map<Action, String> byExpected = new EnumMap<>(Action.class);
        perExpected.forEach((action, tally) -> byExpected.put(action, tally[0] + "/" + tally[1]));

        int n = golden.size();
        return new Scorecard(config.name(), n, correct / (double) n, faithfulnessSum / n, byExpected, misses);
    }

    /** An A/B comparison of two configs on the same golden set. */
    public record ABResult(Scorecard a, Scorecard b) {
        public double accuracyDelta() {
            return b.accuracy() - a.accuracy();
        }

        public double faithfulnessDelta() {
            return b.faithfulness() - a.faithfulness();
        }
    }

    public ABResult compare(PromptConfig a, PromptConfig b, List<GoldenExample> golden) {
        return new ABResult(evaluate(a, golden), evaluate(b, golden));
    }

    /** Release gate: a candidate must meet a minimum accuracy to ship. */
    public boolean passesGate(Scorecard candidate, double minAccuracy) {
        return candidate.accuracy() >= minAccuracy;
    }
}

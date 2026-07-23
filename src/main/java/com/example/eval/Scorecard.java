package com.example.eval;

import java.util.List;
import java.util.Map;

/** The result of evaluating one config against the golden set. */
public record Scorecard(
        String config,
        int n,
        double accuracy,
        double faithfulness,
        Map<TriageDecision.Action, String> byExpected,
        List<String> misses) {

    public String pretty() {
        StringBuilder sb = new StringBuilder();
        sb.append("── scorecard: ").append(config).append(" ──\n");
        sb.append(String.format("  accuracy       %.0f%%  (%d examples)%n", accuracy * 100, n));
        sb.append(String.format("  faithfulness   %.2f   (LLM-as-judge, 0-1)%n", faithfulness));
        sb.append("  by expected    ").append(byExpected).append("\n");
        if (!misses.isEmpty()) {
            sb.append("  misses\n");
            for (String miss : misses) {
                sb.append("    - ").append(miss).append("\n");
            }
        }
        return sb.toString();
    }
}

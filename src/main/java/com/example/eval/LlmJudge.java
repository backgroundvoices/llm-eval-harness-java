package com.example.eval;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Service;

/**
 * LLM-as-judge. Accuracy checks whether the action was right; this checks a quality
 * dimension a label can't capture — is the rationale FAITHFUL to the transaction, or
 * did it invent signals? The judge scores against an explicit rubric and returns a
 * number, so it becomes a metric you can track and A/B like any other.
 */
@Service
public class LlmJudge {

    /** The judge's structured verdict — a number is only useful with its reason. */
    public record Judgment(int score, String reason) {
    }

    private static final String RUBRIC = """
            You are grading a fraud-triage decision for FAITHFULNESS. Score 0-100 how
            well the analyst's rationale is supported by the transaction:
            - 100: every signal the rationale cites actually appears in the transaction
              and genuinely supports the action.
            - 50: partially supported, or vague.
            - 0: the rationale cites signals that are NOT in the transaction (invented),
              or contradicts it.
            Judge only faithfulness of the rationale to the transaction — not whether you
            personally agree with the action. Return the score and a one-line reason.""";

    private final ChatClient chatClient;

    public LlmJudge(ChatModel chatModel) {
        this.chatClient = ChatClient.builder(chatModel).build();
    }

    // LESSON (from real runs): the judge earns its keep AND shows its limits.
    // Accuracy was 88-100%, but faithfulness scored ~0.44 — the model picks the right
    // action with weakly-supported rationales, a gap accuracy can't see. But both
    // configs scored an identical 0.44: a 3B model is a NOISY judge. In practice use a
    // stronger/larger model as the judge than the one under test, and calibrate the
    // judge against a few human-scored examples before trusting its numbers.
    /** Faithfulness of the decision's rationale to the transaction, as 0.0–1.0. */
    public double faithfulness(String transaction, TriageDecision decision) {
        Judgment judgment = chatClient.prompt()
                .system(RUBRIC)
                .user("Transaction:\n" + transaction
                        + "\n\nAnalyst decision: " + decision.action()
                        + "\nAnalyst rationale: " + decision.rationale())
                .call()
                .entity(Judgment.class);
        return Math.max(0, Math.min(100, judgment.score())) / 100.0;
    }
}

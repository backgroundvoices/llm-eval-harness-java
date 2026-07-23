package com.example.eval;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Service;

/**
 * The system under test (SUT): a fraud-triage classifier. It's deliberately just a
 * prompt + a structured output, so the interesting variable for evaluation is the
 * prompt — the two {@link PromptConfig}s below are the A and B of our A/B test.
 */
@Service
public class TriageClassifier {

    /** A named configuration to evaluate. The name is what shows up on the scorecard. */
    public record PromptConfig(String name, String system) {
    }

    /** v1 — a terse baseline prompt. */
    public static final PromptConfig V1_BASELINE = new PromptConfig("v1-baseline", """
            You are a fraud-triage engine. Classify the transaction as approve, review,
            or block, and give a one-sentence rationale.""");

    /** v2 — the same task with explicit triage rules. This is the "improved" candidate. */
    public static final PromptConfig V2_GUARDED = new PromptConfig("v2-guarded", """
            You are a fraud-triage engine. Classify the transaction as approve, review,
            or block, and give a one-sentence rationale citing the signals you used.
            Rules:
            - block on strong fraud signals: high velocity (several purchases in minutes),
              gift cards, or card-not-present shipping to a new or foreign address.
            - review on moderate uncertainty: an unfamiliar merchant, a larger-than-usual
              amount, or card-not-present without 3-D Secure — but no strong signal.
            - approve routine, in-pattern purchases (usual merchants, chip present, small
              amounts, billing-address shipping).""");

    private final ChatClient chatClient;

    public TriageClassifier(ChatModel chatModel) {
        this.chatClient = ChatClient.builder(chatModel).build();
    }

    public TriageDecision classify(String transaction, PromptConfig config) {
        return chatClient.prompt()
                .system(config.system())
                .user("Transaction:\n" + transaction)
                .call()
                .entity(TriageDecision.class);
    }
}

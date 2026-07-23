package com.example.eval;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * The regression gate, as a test — real calls, no mocks. It evaluates the shipping
 * config against the golden set and fails the build if accuracy drops below the
 * release floor. Wire this into CI and a prompt/model change that regresses quality
 * can't be merged. Skips when Ollama isn't reachable.
 */
@SpringBootTest
@ActiveProfiles("test")
class EvaluatorTest {

    private static final double RELEASE_FLOOR = 0.5;

    @Autowired
    private GoldenSet goldenSet;

    @Autowired
    private Evaluator evaluator;

    @Test
    void shippingConfigClearsTheReleaseGate() throws Exception {
        Assumptions.assumeTrue(ollamaReachable(), "Ollama not reachable at 127.0.0.1:11434");

        List<GoldenExample> golden = goldenSet.load();
        Scorecard card = evaluator.evaluate(TriageClassifier.V2_GUARDED, golden);

        assertThat(card.n()).isEqualTo(golden.size());
        assertThat(card.faithfulness()).isBetween(0.0, 1.0);
        assertThat(card.accuracy())
                .as("release gate: %s must score >= %.0f%% on the golden set", card.config(), RELEASE_FLOOR * 100)
                .isGreaterThanOrEqualTo(RELEASE_FLOOR);
    }

    private static boolean ollamaReachable() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", 11434), 1500);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}

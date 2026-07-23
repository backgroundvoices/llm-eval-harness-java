package com.example.eval;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;

@SpringBootApplication
public class EvalHarnessApplication {

    private static final double RELEASE_MIN_ACCURACY = 0.60;

    public static void main(String[] args) {
        SpringApplication.run(EvalHarnessApplication.class, args);
    }

    /**
     * Demo: A/B the baseline prompt against the guarded prompt over the golden set,
     * print both scorecards and the delta, then gate the candidate on a minimum score.
     * This is the whole eval-driven loop: change one thing, re-run, see the delta, gate.
     */
    @Bean
    @Profile("!test")
    CommandLineRunner demo(GoldenSet goldenSet, Evaluator evaluator) {
        return args -> {
            List<GoldenExample> golden = goldenSet.load();
            System.out.println("\nevaluating " + golden.size() + " golden examples across two configs...\n");

            Evaluator.ABResult ab = evaluator.compare(
                    TriageClassifier.V1_BASELINE, TriageClassifier.V2_GUARDED, golden);

            System.out.println(ab.a().pretty());
            System.out.println(ab.b().pretty());
            System.out.printf("A/B delta (v2 − v1):  accuracy %+.0f%%   faithfulness %+.2f%n%n",
                    ab.accuracyDelta() * 100, ab.faithfulnessDelta());

            boolean pass = evaluator.passesGate(ab.b(), RELEASE_MIN_ACCURACY);
            System.out.printf("RELEASE GATE  (candidate %s, min accuracy %.0f%%):  %s%n",
                    ab.b().config(), RELEASE_MIN_ACCURACY * 100,
                    pass ? "PASS — safe to ship" : "FAIL — block the release");
        };
    }
}

package io.github.basmulder03.villagesim.wear;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WearRulesTest {
    @Test
    void trafficWearsTheGroupInTwoStages() {
        assertEquals(0, WearRules.stage(0, 11));
        assertEquals(1, WearRules.stage(0, 12));
        assertEquals(2, WearRules.stage(1, 48));
    }

    @Test
    void unusedPathsGrowBackSlowly() {
        int score = 60;
        int stage = 2;
        int days = 0;
        while (stage > 0) {
            score = WearRules.score(score, 0);
            stage = WearRules.stage(stage, score);
            days++;
        }
        assertEquals(4, days);
    }

    @Test
    void aStageHoldsWhileTrafficOnlyDips() {
        assertEquals(1, WearRules.stage(1, 7));
        assertEquals(2, WearRules.stage(2, 30));
        assertEquals(1, WearRules.stage(0, 30));
    }
}

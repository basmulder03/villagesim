package io.github.basmulder03.villagesim.village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class ProgressTest {
    @Test
    void aPointBuysOnePerkOnce() {
        Progress progress = Progress.NONE.learn(Progress.Perk.TRADER);
        assertEquals(Progress.NONE, progress);
        progress = progress.reached(Set.of(Progress.Milestone.RICH, Progress.Milestone.SCHOOL))
                .learn(Progress.Perk.TRADER).learn(Progress.Perk.TRADER);
        assertTrue(progress.has(Progress.Perk.TRADER));
        assertEquals(1, progress.points());
    }
}

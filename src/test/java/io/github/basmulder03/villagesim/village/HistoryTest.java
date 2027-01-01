package io.github.basmulder03.villagesim.village;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class HistoryTest {
    @Test
    void theUsualDayFollowsWhatWasGathered() {
        History history = History.NONE.gathered(1, "wheat", 10).gathered(1, "wheat", 2);
        assertEquals(Map.of(), history.rate());
        history = history.gathered(2, "wheat", 4);
        assertEquals(Map.of("wheat", 12), history.rate());
        assertEquals(Map.of("wheat", 8), history.on(3).rate());
        assertEquals(Map.of("wheat", 8), history.on(3).on(9).rate());
    }

    @Test
    void daysAwayAreWholeAndBounded() {
        assertEquals(0, History.NONE.daysAway(1_000_000));
        assertEquals(2, History.NONE.seenAt(100).daysAway(100 + 2 * History.DAY + 5));
        assertEquals(History.MAX_DAYS, History.NONE.seenAt(100).daysAway(100_000_000));
    }
}

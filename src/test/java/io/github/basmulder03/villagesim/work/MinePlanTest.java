package io.github.basmulder03.villagesim.work;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import org.junit.jupiter.api.Test;

class MinePlanTest {
    /** The miner can walk to every place it digs from, and reaches what it digs from there. */
    @Test
    void everySliceIsDugFromGroundAlreadyOpen() {
        var open = new HashSet<MinePlan.Spot>();
        open.add(new MinePlan.Spot(0, 0, 0));
        for (MinePlan.Slice slice : MinePlan.slices()) {
            MinePlan.Spot stand = slice.stand();
            assertTrue(open.contains(stand), "cannot stand at " + stand);
            assertTrue(slice.open().stream().anyMatch(spot -> Math.abs(spot.forward() - stand.forward())
                    + Math.abs(spot.side() - stand.side()) == 1), "not next to " + stand);
            open.addAll(slice.open());
        }
    }

    @Test
    void noFloorIsDugAwayLater() {
        var floor = new HashSet<MinePlan.Spot>();
        for (MinePlan.Slice slice : MinePlan.slices()) {
            assertTrue(slice.open().stream().noneMatch(floor::contains), "a floor is dug out");
            floor.addAll(slice.floor());
        }
    }
}

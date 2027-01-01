package io.github.basmulder03.villagesim.path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RegionGraphTest {
    private final Set<Cell> blocked = new HashSet<>();
    /** A flat floor of 96 by 96 with a wall wherever {@link #blocked} says. */
    private final RegionGraph graph = new RegionGraph(cell -> cell.y() == 1 && cell.x() >= 0 && cell.x() < 96
            && cell.z() >= 0 && cell.z() < 96 && !blocked.contains(cell));

    @Test
    void crossesSections() {
        List<Cell> route = graph.route(new Cell(2, 1, 2), new Cell(90, 1, 90), 1000);
        assertEquals(new Cell(90, 1, 90), route.getLast());
        assertTrue(route.size() > 5);
    }

    @Test
    void goesThroughTheOnlyGapAndNoticesWhenItCloses() {
        for (int z = 0; z < 96; z++) {
            if (z != 80) {
                blocked.add(new Cell(40, 1, z));
            }
        }
        List<Cell> route = graph.route(new Cell(2, 1, 2), new Cell(90, 1, 2), 1000);
        assertTrue(route.stream().anyMatch(cell -> cell.x() >= 32 && cell.x() < 48 && cell.z() >= 64), "" + route);

        blocked.add(new Cell(40, 1, 80));
        graph.changed(40, 1, 80);
        assertTrue(graph.route(new Cell(2, 1, 2), new Cell(90, 1, 2), 1000).isEmpty());
    }

    @Test
    void aStepUpOrDownIsWalkable() {
        RegionGraph stairs = new RegionGraph(cell -> cell.z() == 0 && cell.x() >= 0 && cell.x() < 40
                && cell.y() == cell.x() / 2);
        assertFalse(stairs.route(new Cell(0, 0, 0), new Cell(39, 19, 0), 100).isEmpty());
    }

    @Test
    void openingsThatLeadElsewhereAreAllTried() {
        // A wall just inside the second section splits its border with the first in two.
        for (int x = 16; x < 96; x++) {
            blocked.add(new Cell(x, 1, 8));
        }
        assertFalse(graph.route(new Cell(2, 1, 2), new Cell(20, 1, 12), 1000).isEmpty());
        assertFalse(graph.route(new Cell(2, 1, 2), new Cell(20, 1, 4), 1000).isEmpty());
    }
}

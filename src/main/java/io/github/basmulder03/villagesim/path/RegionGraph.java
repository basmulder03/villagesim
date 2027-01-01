package io.github.basmulder03.villagesim.path;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;

/**
 * The walkable space as a graph: every 16x16x16 section is split into regions of connected cells, and A* runs over
 * regions. Sections are built when first needed and dropped when a block in them changes.
 */
public final class RegionGraph {
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int NONE = -1;

    /** Region of every cell of one section, and per region the steps that leave the section. */
    private record Section(short[] regions, List<List<Cell>> exits) {
    }

    private record Region(Cell section, int index) {
    }

    private record Node(Region region, Cell entry, double walked, double estimate, Node previous) {
    }

    /** Whether a villager can stand with its feet in the cell. */
    private final Predicate<Cell> standable;
    private final Map<Cell, Section> sections = new HashMap<>();

    public RegionGraph(Predicate<Cell> standable) {
        this.standable = standable;
    }

    /**
     * The way from one standable cell to another: the cells where it passes into each next region, ending with the
     * goal. Empty when there is none within {@code maxRegions} regions.
     */
    public List<Cell> route(Cell from, Cell to, int maxRegions) {
        Region start = region(from);
        Region goal = region(to);
        if (start == null || goal == null) {
            return List.of();
        }
        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(Node::estimate));
        Map<Region, Double> best = new HashMap<>();
        open.add(new Node(start, from, 0, from.distance(to), null));
        best.put(start, 0.0);
        int expanded = 0;
        while (!open.isEmpty() && expanded++ < maxRegions) {
            Node node = open.poll();
            if (node.region().equals(goal)) {
                List<Cell> route = new ArrayList<>(List.of(to));
                for (Node step = node; step.previous() != null; step = step.previous()) {
                    route.add(step.entry());
                }
                Collections.reverse(route);
                return route;
            }
            for (Cell exit : section(node.region().section()).exits().get(node.region().index())) {
                Region next = region(exit);
                if (next == null) {
                    continue;
                }
                double walked = node.walked() + node.entry().distance(exit);
                if (walked < best.getOrDefault(next, Double.MAX_VALUE)) {
                    best.put(next, walked);
                    open.add(new Node(next, exit, walked, walked + exit.distance(to), node));
                }
            }
        }
        return List.of();
    }

    /** A block changed: the cells it supports or blocks may lie in the section above or below it. */
    public void changed(int x, int y, int z) {
        for (int dy = -1; dy <= 2; dy++) {
            sections.remove(sectionOf(new Cell(x, y + dy, z)));
        }
    }

    /** A chunk came or went. */
    public void changedChunk(int chunkX, int chunkZ) {
        sections.keySet().removeIf(section -> section.x() == chunkX && section.z() == chunkZ);
    }

    public void clear() {
        sections.clear();
    }

    public int builtSections() {
        return sections.size();
    }

    private static Cell sectionOf(Cell cell) {
        return new Cell(cell.x() >> 4, cell.y() >> 4, cell.z() >> 4);
    }

    private static int index(Cell cell) {
        return (cell.y() & 15) << 8 | (cell.z() & 15) << 4 | cell.x() & 15;
    }

    private Region region(Cell cell) {
        Cell section = sectionOf(cell);
        int region = section(section).regions()[index(cell)];
        return region == NONE ? null : new Region(section, region);
    }

    private Section section(Cell at) {
        Section built = sections.get(at);
        if (built == null) {
            built = build(at);
            sections.put(at, built);
        }
        return built;
    }

    private Section build(Cell at) {
        short[] regions = new short[4096];
        Arrays.fill(regions, (short) NONE);
        boolean[] walkable = new boolean[4096];
        for (int i = 0; i < 4096; i++) {
            walkable[i] = standable.test(new Cell((at.x() << 4) + (i & 15), (at.y() << 4) + (i >> 8),
                    (at.z() << 4) + (i >> 4 & 15)));
        }
        List<List<Cell>> exits = new ArrayList<>();
        for (int i = 0; i < 4096; i++) {
            if (!walkable[i] || regions[i] != NONE) {
                continue;
            }
            short region = (short) exits.size();
            // Steps out of the section, grouped by neighbouring section; one crossing per group of touching cells.
            Map<Cell, List<Cell>> leaving = new HashMap<>();
            ArrayDeque<Cell> open = new ArrayDeque<>();
            Cell first = new Cell((at.x() << 4) + (i & 15), (at.y() << 4) + (i >> 8), (at.z() << 4) + (i >> 4 & 15));
            regions[i] = region;
            open.add(first);
            while (!open.isEmpty()) {
                Cell cell = open.poll();
                for (int[] side : SIDES) {
                    for (int dy = -1; dy <= 1; dy++) {
                        Cell next = new Cell(cell.x() + side[0], cell.y() + dy, cell.z() + side[1]);
                        if (!sectionOf(next).equals(at)) {
                            if (standable.test(next)) {
                                leaving.computeIfAbsent(sectionOf(next), key -> new ArrayList<>()).add(next);
                            }
                        } else if (walkable[index(next)] && regions[index(next)] == NONE) {
                            regions[index(next)] = region;
                            open.add(next);
                        }
                    }
                }
            }
            List<Cell> crossings = new ArrayList<>();
            leaving.values().forEach(cells -> crossings.addAll(openings(cells)));
            exits.add(crossings);
        }
        return new Section(regions, exits);
    }

    /** The middle cell of each separate opening, as two openings may lead to different regions. */
    private static List<Cell> openings(List<Cell> cells) {
        cells.sort(Comparator.comparingInt(Cell::x).thenComparingInt(Cell::z).thenComparingInt(Cell::y));
        List<Cell> middles = new ArrayList<>();
        int start = 0;
        for (int i = 1; i <= cells.size(); i++) {
            if (i == cells.size() || cells.get(i).distance(cells.get(i - 1)) > 1.5) {
                middles.add(cells.get((start + i - 1) / 2));
                start = i;
            }
        }
        return middles;
    }
}

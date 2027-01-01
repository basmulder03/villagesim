package io.github.basmulder03.villagesim.work;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The shape of a mine, as plain numbers: a supported staircase down, a gallery, and side branches. Everything is
 * relative to the entrance: forward, to the side and up.
 */
public final class MinePlan {
    public static final int DEPTH = 12;
    public static final int GALLERY = 12;
    public static final int BRANCH = 8;

    public record Spot(int forward, int side, int up) {
        Spot plus(int f, int s, int u) {
            return new Spot(forward + f, side + s, up + u);
        }
    }

    public enum Part {
        FENCE, PLANKS, TORCH
    }

    /**
     * One step of digging, done from {@code stand}.
     *
     * @param open  the cells that become part of the mine
     * @param floor the cells that have to be solid
     * @param build what goes into some of the open cells
     */
    public record Slice(Spot stand, List<Spot> open, List<Spot> floor, Map<Spot, Part> build) {
    }

    private MinePlan() {
    }

    /** The slices in the order they are dug; each stands in one dug before it, or at the entrance. */
    public static List<Slice> slices() {
        List<Slice> slices = new ArrayList<>();
        Spot walk = new Spot(0, 0, 0);
        for (int i = 1; i <= DEPTH; i++) {
            // Stairs need a block more headroom, or stepping up bumps into the roof.
            slices.add(wide(walk, new Spot(i, 0, -i), 4, i % 4 == 0, i % 4 == 2));
            walk = new Spot(i, 0, -i);
        }
        for (int g = 0; g < GALLERY; g++) {
            Spot next = new Spot(DEPTH + 1 + g, 0, -DEPTH);
            slices.add(wide(walk, next, 3, g % 4 == 3, g % 4 == 2));
            walk = next;
        }
        for (int g = 1; g < GALLERY; g += 4) {
            for (int side : new int[] {-1, 1}) {
                Spot from = new Spot(DEPTH + 1 + g, side, -DEPTH);
                for (int n = 1; n <= BRANCH; n++) {
                    Spot cell = from.plus(0, side, 0);
                    slices.add(new Slice(from, List.of(cell.plus(0, 0, 1), cell), List.of(cell.plus(0, 0, -1)),
                            n % 4 == 3 ? Map.of(cell, Part.TORCH) : Map.of()));
                    from = cell;
                }
            }
        }
        return slices;
    }

    /** A three wide slice, with a wooden frame or a torch at one side. */
    private static Slice wide(Spot stand, Spot middle, int height, boolean support, boolean torch) {
        List<Spot> open = new ArrayList<>();
        List<Spot> floor = new ArrayList<>();
        Map<Spot, Part> build = new LinkedHashMap<>();
        // From the roof down, so nothing is left hanging over the miner.
        for (int up = height - 1; up >= 0; up--) {
            for (int side = -1; side <= 1; side++) {
                open.add(middle.plus(0, side, up));
            }
        }
        for (int side = -1; side <= 1; side++) {
            floor.add(middle.plus(0, side, -1));
        }
        if (support) {
            for (int up = 0; up < height - 1; up++) {
                build.put(middle.plus(0, -1, up), Part.FENCE);
                build.put(middle.plus(0, 1, up), Part.FENCE);
            }
            for (int side = -1; side <= 1; side++) {
                build.put(middle.plus(0, side, height - 1), Part.PLANKS);
            }
        } else if (torch) {
            build.put(middle.plus(0, 1, 0), Part.TORCH);
        }
        return new Slice(stand, open, floor, build);
    }
}

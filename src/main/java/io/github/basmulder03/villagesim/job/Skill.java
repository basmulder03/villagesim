package io.github.basmulder03.villagesim.job;

/** Skill has no maximum; every level needs more experience than the one before. */
public final class Skill {
    private static final int FIRST_LEVEL = 100;

    private Skill() {
    }

    /** Level 1 at 100 experience, 2 at 400, 3 at 900, and so on. */
    public static int level(int experience) {
        return (int) Math.sqrt(Math.max(0, experience) / (double) FIRST_LEVEL);
    }
}

package io.github.basmulder03.villagesim.wear;

/** How ground wears: plain arithmetic, applied once per in-game day. */
public final class WearRules {
    /** Stage 1 is trampled ground, stage 2 a path. */
    public static final int PATH = 2;
    private static final int LIGHT_SCORE = 12;
    private static final int HEAVY_SCORE = 48;

    private WearRules() {
    }

    /** Old traffic counts for half as much every day, so unused ground recovers. */
    public static int score(int before, int stepsToday) {
        return before / 2 + stepsToday;
    }

    /** A worn block holds its stage until traffic drops to half of what made it, so it does not flicker. */
    public static int stage(int current, int score) {
        if (score >= HEAVY_SCORE || current == PATH && score >= HEAVY_SCORE / 2) {
            return PATH;
        }
        return score >= LIGHT_SCORE || current >= 1 && score >= LIGHT_SCORE / 2 ? 1 : 0;
    }
}

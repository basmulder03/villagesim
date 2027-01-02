package io.github.basmulder03.villagesim.raid;

/** The sums behind raids, without a game. */
public final class RaidRules {
    private static final int MAX_RAIDERS = 12;
    private static final int COINS_PER_RAIDER = 10;
    private static final int MOST_OF_TREASURY = 10;

    /** Who comes. Every fourth raid is a necromancer's; coastal villages also get pirates. */
    public enum Kind { UNDEAD, NECROMANCER, PIRATES }

    private static final int ROUND = 4;

    private RaidRules() {
    }

    /** How many raiders a village of this size draws. */
    public static int raiders(int villagers) {
        return Math.min(MAX_RAIDERS, 2 + villagers / 4);
    }

    public static Kind kind(long day, int every, boolean coastal) {
        long turn = day / every % ROUND;
        if (turn == 0) {
            return Kind.NECROMANCER;
        }
        return turn == 2 && coastal ? Kind.PIRATES : Kind.UNDEAD;
    }

    /** How many raid nights fall in the {@code days} days before {@code today}, leaving out one already fought. */
    public static int missed(long today, int days, int every, long raided) {
        int nights = 0;
        for (long day = Math.max(1, today - days); day < today; day++) {
            if (day % every == 0 && day != raided) {
                nights++;
            }
        }
        return nights;
    }

    /**
     * What an unwatched raid costs: nothing when the guards are a match for it, and never more than a tenth of the
     * treasury.
     *
     * @param defence how many raiders the guards can hold off
     */
    public static long coinsLost(int raiders, int defence, long treasury) {
        return Math.max(0, Math.min((long) (raiders - defence) * COINS_PER_RAIDER, treasury / MOST_OF_TREASURY));
    }

    /** Whether the raid takes a life: half of it or more got through, and the village can spare one. */
    public static boolean kills(int raiders, int defence, int villagers) {
        return (raiders - defence) * 2 >= raiders && villagers > Raids.MIN_VILLAGERS;
    }
}

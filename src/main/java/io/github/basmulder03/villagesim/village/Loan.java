package io.github.basmulder03.villagesim.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * A player's debt to a village bank.
 *
 * @param borrowed coins taken out and not yet repaid
 * @param owed     what is due now, interest included
 * @param days     how long the loan has run
 */
public record Loan(long borrowed, long owed, int days) {
    public static final Codec<Loan> CODEC = RecordCodecBuilder.create(loan -> loan.group(
            Codec.LONG.fieldOf("borrowed").forGetter(Loan::borrowed),
            Codec.LONG.fieldOf("owed").forGetter(Loan::owed),
            Codec.INT.fieldOf("days").forGetter(Loan::days))
            .apply(loan, Loan::new));

    public static final int TERM_DAYS = 10;

    /** Two in a hundred a day, rounded up, until the debt is twice what was borrowed. */
    public Loan dayLater() {
        return new Loan(borrowed, Math.max(owed, Math.min(borrowed * 2, owed + (owed * 2 + 99) / 100)), days + 1);
    }

    public boolean overdue() {
        return days > TERM_DAYS;
    }

    public Loan plus(long coins) {
        return new Loan(borrowed + coins, owed + coins, days);
    }

    /** Interest is paid off first. Null when nothing is left. */
    public Loan repaid(long coins) {
        long left = owed - coins;
        return left <= 0 ? null : new Loan(Math.min(borrowed, left), left, days);
    }

    /** How much a player of this standing may owe, and never more than half of what the bank has. */
    public static long limit(Reputation.Rank rank, long treasury) {
        long byName = switch (rank) {
            case OUTLAW -> 0;
            case STRANGER -> 50;
            case FRIEND -> 200;
            case HERO -> 500;
        };
        return Math.min(byName, treasury / 2);
    }
}

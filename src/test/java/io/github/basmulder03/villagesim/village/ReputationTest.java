package io.github.basmulder03.villagesim.village;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ReputationTest {
    @Test
    void ranksAndRecovery() {
        assertEquals(Reputation.Rank.OUTLAW, Reputation.rank(-30));
        assertEquals(Reputation.Rank.STRANGER, Reputation.rank(19));
        assertEquals(Reputation.Rank.FRIEND, Reputation.rank(20));
        assertEquals(Reputation.Rank.HERO, Reputation.rank(60));
        assertEquals(-100, Reputation.clamp(-130));
        assertEquals(-4, Reputation.recovered(-5));
        assertEquals(5, Reputation.recovered(5));
    }
}

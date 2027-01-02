package io.github.basmulder03.villagesim.raid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RaidRulesTest {
    @Test
    void onlyRaidNightsGoneByCount() {
        assertEquals(2, RaidRules.missed(12, 7, 5, 0));
        assertEquals(1, RaidRules.missed(12, 7, 5, 10));
        assertEquals(0, RaidRules.missed(3, 7, 5, 0), "there is no day zero to raid");
        assertEquals(0, RaidRules.missed(10, 4, 5, 0), "tonight's raid is still to come");
    }

    @Test
    void everyFourthRaidHasANecromancerAndCoastsGetPirates() {
        assertEquals(RaidRules.Kind.UNDEAD, RaidRules.kind(5, 5, false));
        assertEquals(RaidRules.Kind.PIRATES, RaidRules.kind(10, 5, true));
        assertEquals(RaidRules.Kind.UNDEAD, RaidRules.kind(10, 5, false));
        assertEquals(RaidRules.Kind.NECROMANCER, RaidRules.kind(20, 5, true));
    }

    @Test
    void lossesAreCapped() {
        assertEquals(0, RaidRules.coinsLost(4, 4, 1000));
        assertEquals(40, RaidRules.coinsLost(4, 0, 1000));
        assertEquals(5, RaidRules.coinsLost(12, 0, 50));
        assertEquals(0, RaidRules.coinsLost(4, 0, -20));
        assertTrue(RaidRules.kills(4, 2, 5));
        assertFalse(RaidRules.kills(4, 3, 5));
        assertFalse(RaidRules.kills(4, 0, 3), "a small village was thinned out");
    }
}

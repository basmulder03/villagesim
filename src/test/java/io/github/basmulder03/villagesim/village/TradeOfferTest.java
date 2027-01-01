package io.github.basmulder03.villagesim.village;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TradeOfferTest {
    @Test
    void onlyWholeLotsAboveTheKeepAmountSell() {
        TradeOffer wheat = new TradeOffer("minecraft:wheat", 4, 1, 32);
        assertEquals(0, wheat.lots(20, 32));
        assertEquals(0, wheat.lots(35, 32));
        assertEquals(2, wheat.lots(43, 32));
    }

    @Test
    void incomeTaxRoundsToTheNearestCoin() {
        assertEquals(0, Economy.tax(4));
        assertEquals(1, Economy.tax(8));
        assertEquals(1, Economy.tax(12));
    }
}

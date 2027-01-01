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

    @Test
    void aGluttedMarketPaysLessButNeverUnderHalfOrNothing() {
        TradeOffer offer = new TradeOffer("minecraft:wheat", 4, 10, 0);
        assertEquals(100, offer.pay(10, 0));
        assertEquals(80, offer.pay(10, 20));
        assertEquals(50, offer.pay(10, 500));
        assertEquals(1, new TradeOffer("minecraft:wheat", 4, 1, 0).pay(1, 90));
    }
}

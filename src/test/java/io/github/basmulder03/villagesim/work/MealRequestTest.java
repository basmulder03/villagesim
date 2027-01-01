package io.github.basmulder03.villagesim.work;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MealRequestTest {
    @Test
    void aStoredMealIsDelivered() {
        assertEquals(MealRequest.DELIVER, MealRequest.of(true, false, false, false));
    }

    @Test
    void theCookThenTheFarmerThenThePlayer() {
        assertEquals(MealRequest.COOKING, MealRequest.of(false, true, true, false));
        assertEquals(MealRequest.GROWING, MealRequest.of(false, false, true, true));
        assertEquals(MealRequest.ASK_PLAYER, MealRequest.of(false, true, false, true));
        assertEquals(MealRequest.ASK_PLAYER, MealRequest.of(false, false, true, false));
    }
}

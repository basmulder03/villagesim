package io.github.basmulder03.villagesim.work;

/** Where a hungry villager's request for a meal stands: who has to act next. */
public enum MealRequest {
    /** A meal is stored; it only has to reach the villager. */
    DELIVER,
    /** The cook can make one from what is stored. */
    COOKING,
    /** The cook waits for the farmer to bring ingredients. */
    GROWING,
    /** Nobody in the village can help. */
    ASK_PLAYER;

    public static MealRequest of(boolean mealStored, boolean ingredientsStored, boolean cook, boolean farmer) {
        if (mealStored) {
            return DELIVER;
        }
        if (cook && ingredientsStored) {
            return COOKING;
        }
        return cook && farmer ? GROWING : ASK_PLAYER;
    }
}

package io.github.basmulder03.villagesim.wardrobe;

import java.util.Locale;

/** The layers a villager is dressed in, in drawing order. */
public enum Slot {
    SKIN, LEGS, SHOES, TOP, HAIR, GLASSES, HAT;

    public boolean isClothing() {
        return this == LEGS || this == SHOES || this == TOP || this == HAT;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}

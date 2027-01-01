package io.github.basmulder03.villagesim.wardrobe;

import java.util.Locale;

/** The layers a villager is dressed in, in drawing order. */
public enum Slot {
    SKIN, LEGS, SHOES, TOP, HAIR, GLASSES, EARRINGS, PENDANT, WRIST, HAT;

    /** Glasses and jewellery are shapes of the model; the other slots are textures drawn over the skin. */
    public boolean isShaped() {
        return this == GLASSES || this == EARRINGS || this == PENDANT || this == WRIST;
    }

    public boolean isClothing() {
        return this == LEGS || this == SHOES || this == TOP || this == HAT;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}

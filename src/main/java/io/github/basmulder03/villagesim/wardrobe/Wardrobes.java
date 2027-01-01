package io.github.basmulder03.villagesim.wardrobe;

import io.github.basmulder03.villagesim.data.JsonData;

/** The wardrobes of the loaded datapacks, by theme (the file name). */
public final class Wardrobes {
    public static final String DEFAULT = "default";
    public static final JsonData<Wardrobe> DATA = new JsonData<>("wardrobe", Wardrobe.CODEC);

    private Wardrobes() {
    }

    public static Wardrobe get(String theme) {
        return DATA.all().getOrDefault(theme, DATA.all().getOrDefault(DEFAULT, Wardrobe.EMPTY));
    }
}

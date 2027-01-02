package io.github.basmulder03.villagesim.life;

import java.util.List;
import net.minecraft.util.RandomSource;

/** First names for villagers. */
public final class Names {
    private static final List<String> FEMALE = List.of("Ada", "Alys", "Beatrix", "Brida", "Cecily", "Edith", "Elke",
            "Freya", "Greta", "Hilda", "Ida", "Isolde", "Liv", "Mabel", "Maud", "Nell", "Odile", "Rosa", "Sanne",
            "Wilma");
    private static final List<String> MALE = List.of("Aldo", "Bram", "Cedric", "Dirk", "Edwin", "Floris", "Gerrit",
            "Hugo", "Ivo", "Joris", "Kasper", "Leif", "Milo", "Noud", "Osric", "Piet", "Roderick", "Sten", "Teun",
            "Wim");

    private Names() {
    }

    public static String pick(RandomSource random, boolean female) {
        List<String> names = female ? FEMALE : MALE;
        return names.get(random.nextInt(names.size()));
    }
}

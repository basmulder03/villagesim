package io.github.basmulder03.villagesim.building;

import java.util.Locale;
import java.util.Optional;

/** The kinds of building a structure token can mark. What each needs is in {@code data/villagesim/building}. */
public enum BuildingType {
    TOWN_HALL, HOME, STORAGE, MARKET, CHURCH, SCHOOL, LIBRARY, UNIVERSITY;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<BuildingType> byId(String id) {
        for (BuildingType type : values()) {
            if (type.id().equals(id)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}

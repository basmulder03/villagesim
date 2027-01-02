package io.github.basmulder03.villagesim.wardrobe;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;

/** The pieces one villager wears. Saved and synced as text such as {@code legs=trousers_brown;top=tunic_red}. */
public record Outfit(Map<Slot, String> pieces) {
    public static final Outfit NONE = new Outfit(Map.of());

    public Outfit {
        EnumMap<Slot, String> copy = new EnumMap<>(Slot.class);
        copy.putAll(pieces);
        pieces = Collections.unmodifiableMap(copy);
    }

    public Outfit with(Slot slot, String piece) {
        EnumMap<Slot, String> worn = new EnumMap<>(Slot.class);
        worn.putAll(pieces);
        worn.put(slot, piece);
        return new Outfit(worn);
    }

    /** Changes clothes: legs, shoes, top, hat and gear come from the other outfit; face, hair and glasses stay. */
    public Outfit wearing(Outfit clothes) {
        EnumMap<Slot, String> worn = new EnumMap<>(Slot.class);
        pieces.forEach((slot, piece) -> {
            if (!slot.isClothing()) {
                worn.put(slot, piece);
            }
        });
        clothes.pieces().forEach((slot, piece) -> {
            if (slot.isClothing()) {
                worn.put(slot, piece);
            }
        });
        return new Outfit(worn);
    }

    public String encode() {
        return pieces.entrySet().stream()
                .map(piece -> piece.getKey().key() + "=" + piece.getValue())
                .collect(Collectors.joining(";"));
    }

    /** Skips anything it does not know, and names that could not be part of a texture path. */
    public static Outfit decode(String text) {
        EnumMap<Slot, String> pieces = new EnumMap<>(Slot.class);
        for (String part : text.split(";")) {
            String[] entry = part.split("=", 2);
            if (entry.length == 2 && entry[1].matches("[a-z0-9_]+")) {
                for (Slot slot : Slot.values()) {
                    if (slot.key().equals(entry[0])) {
                        pieces.put(slot, entry[1]);
                    }
                }
            }
        }
        return new Outfit(pieces);
    }
}

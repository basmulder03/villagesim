package io.github.basmulder03.villagesim.wardrobe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * The clothing of one theme, from {@code data/<namespace>/wardrobe/<theme>.json}. A slot with a chance below 1 is
 * sometimes left empty.
 */
public record Wardrobe(Map<String, Float> chances, Map<String, List<Piece>> slots) {
    /** @param sex "female" or "male"; absent means either */
    public record Piece(String name, Optional<String> sex) {
        static final Codec<Piece> CODEC = RecordCodecBuilder.create(piece -> piece.group(
                Codec.STRING.fieldOf("name").forGetter(Piece::name),
                Codec.STRING.optionalFieldOf("sex").forGetter(Piece::sex))
                .apply(piece, Piece::new));

        boolean fits(boolean female) {
            return sex.map(value -> value.equals(female ? "female" : "male")).orElse(true);
        }
    }

    public static final Codec<Wardrobe> CODEC = RecordCodecBuilder.create(wardrobe -> wardrobe.group(
            Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("chances", Map.of())
                    .forGetter(Wardrobe::chances),
            Codec.unboundedMap(Codec.STRING, Piece.CODEC.listOf()).fieldOf("slots").forGetter(Wardrobe::slots))
            .apply(wardrobe, Wardrobe::new));

    public static final Wardrobe EMPTY = new Wardrobe(Map.of(), Map.of());

    public Outfit pick(boolean female, RandomGenerator random) {
        EnumMap<Slot, String> pieces = new EnumMap<>(Slot.class);
        for (Slot slot : Slot.values()) {
            List<Piece> fitting = slots.getOrDefault(slot.key(), List.of()).stream()
                    .filter(piece -> piece.fits(female)).toList();
            if (!fitting.isEmpty() && random.nextFloat() < chances.getOrDefault(slot.key(), 1F)) {
                pieces.put(slot, fitting.get(random.nextInt(fitting.size())).name());
            }
        }
        return new Outfit(pieces);
    }
}

package io.github.basmulder03.villagesim.building;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.basmulder03.villagesim.data.JsonData;
import java.util.List;

/**
 * What a room must have to count as a building.
 *
 * @param minFloor free cells with something solid under them
 * @param lights   blocks that give light
 */
public record Requirements(int minFloor, int lights, List<Needed> blocks) {
    /** @param match a block id, or a block tag starting with {@code #} */
    public record Needed(String match, int count) {
        static final Codec<Needed> CODEC = RecordCodecBuilder.create(needed -> needed.group(
                Codec.STRING.fieldOf("match").forGetter(Needed::match),
                Codec.intRange(1, 1000).optionalFieldOf("count", 1).forGetter(Needed::count))
                .apply(needed, Needed::new));
    }

    public static final Codec<Requirements> CODEC = RecordCodecBuilder.create(requirements -> requirements.group(
            Codec.intRange(0, 10000).optionalFieldOf("min_floor", 0).forGetter(Requirements::minFloor),
            Codec.intRange(0, 1000).optionalFieldOf("lights", 0).forGetter(Requirements::lights),
            Needed.CODEC.listOf().optionalFieldOf("blocks", List.of()).forGetter(Requirements::blocks))
            .apply(requirements, Requirements::new));

    public static final JsonData<Requirements> DATA = new JsonData<>("building", CODEC);
}

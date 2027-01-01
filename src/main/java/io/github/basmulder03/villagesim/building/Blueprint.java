package io.github.basmulder03.villagesim.building;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.basmulder03.villagesim.data.JsonData;
import java.util.List;
import java.util.Map;

/**
 * A building the builder can put up, from {@code data/villagesim/blueprint}.
 *
 * @param palette one character to a block state; {@code .} is air and a space is left as it is
 * @param levels  per level its layers from the ground up, each a list of rows from the front (door side) back
 */
public record Blueprint(Map<String, String> palette, List<List<List<String>>> levels) {
    public static final Codec<Blueprint> CODEC = RecordCodecBuilder.create(blueprint -> blueprint.group(
            Codec.unboundedMap(Codec.STRING, Codec.STRING).fieldOf("palette").forGetter(Blueprint::palette),
            Codec.STRING.listOf().listOf().listOf().fieldOf("levels").forGetter(Blueprint::levels))
            .apply(blueprint, Blueprint::new));

    public static final JsonData<Blueprint> DATA = new JsonData<>("blueprint", CODEC);

    /** Columns and rows of the footprint. */
    public int width() {
        return levels.getFirst().getFirst().getFirst().length();
    }

    public int depth() {
        return levels.getFirst().getFirst().size();
    }

    /** What level (from 1) has in this cell: a block state, {@code minecraft:air}, or null to leave it alone. */
    public String at(int level, int x, int y, int z) {
        List<List<String>> layers = levels.get(level - 1);
        if (y >= layers.size()) {
            return null;
        }
        char key = layers.get(y).get(z).charAt(x);
        return key == ' ' ? null : key == '.' ? "minecraft:air" : palette.get(String.valueOf(key));
    }
}

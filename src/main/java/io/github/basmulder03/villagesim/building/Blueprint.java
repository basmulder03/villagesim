package io.github.basmulder03.villagesim.building;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.basmulder03.villagesim.data.JsonData;
import java.util.HashMap;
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

    private static final int MAX_SIDE = 24;
    private static final int MAX_LEVELS = 5;
    private static Map<String, Blueprint> community = Map.of();

    /** Every building that can be ordered: the datapack's, and fetched ones that do not share a name with them. */
    public static Map<String, Blueprint> all() {
        Map<String, Blueprint> all = new HashMap<>(community);
        all.putAll(DATA.all());
        return all;
    }

    public static Blueprint byName(String name) {
        Blueprint ours = DATA.all().get(name);
        return ours != null ? ours : community.get(name);
    }

    public static void community(Map<String, Blueprint> fetched) {
        community = Map.copyOf(fetched);
    }

    /** Within size limits, every layer the same footprint and every character in the palette. */
    public boolean wellFormed() {
        if (levels.isEmpty() || levels.size() > MAX_LEVELS || levels.getFirst().isEmpty()
                || levels.getFirst().getFirst().isEmpty() || width() < 1 || width() > MAX_SIDE || depth() > MAX_SIDE) {
            return false;
        }
        return levels.stream().allMatch(layers -> layers.size() <= MAX_SIDE && layers.stream().allMatch(
                rows -> rows.size() == depth() && rows.stream().allMatch(row -> row.length() == width()
                        && row.chars().allMatch(key -> key == ' ' || key == '.'
                                || palette.containsKey(String.valueOf((char) key))))));
    }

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

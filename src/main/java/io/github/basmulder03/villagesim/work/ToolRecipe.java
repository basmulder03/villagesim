package io.github.basmulder03.villagesim.work;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.basmulder03.villagesim.data.JsonData;
import java.util.Map;

/**
 * One thing villagers can make for their work, from {@code data/villagesim/toolmaking}; a mod's tool needs only a file.
 *
 * @param wood  planks needed; one log stands for four
 * @param cost  what else is needed, by item id or {@code #tag}
 * @param self  whether anyone makes it for themselves; else only a blacksmith does
 * @param level the blacksmith skill it takes
 */
public record ToolRecipe(String result, int count, int wood, Map<String, Integer> cost, boolean self, int level) {
    public static final Codec<ToolRecipe> CODEC = RecordCodecBuilder.create(recipe -> recipe.group(
            Codec.STRING.fieldOf("result").forGetter(ToolRecipe::result),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(ToolRecipe::count),
            Codec.intRange(0, 64).optionalFieldOf("wood", 0).forGetter(ToolRecipe::wood),
            Codec.unboundedMap(Codec.STRING, Codec.intRange(1, 64)).optionalFieldOf("cost", Map.of())
                    .forGetter(ToolRecipe::cost),
            Codec.BOOL.optionalFieldOf("self", false).forGetter(ToolRecipe::self),
            Codec.intRange(0, 1000).optionalFieldOf("level", 0).forGetter(ToolRecipe::level))
            .apply(recipe, ToolRecipe::new));

    public static final JsonData<ToolRecipe> DATA = new JsonData<>("toolmaking", CODEC);
}

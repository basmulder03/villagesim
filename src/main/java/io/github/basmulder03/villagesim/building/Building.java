package io.github.basmulder03.villagesim.building;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;

/**
 * A room of a village, identified by the position of its token.
 *
 * @param type  a {@link BuildingType} id; kept as text so data from a newer version is not lost
 * @param min   lowest corner of the free space inside
 * @param max   highest corner of the free space inside
 * @param valid whether it met its requirements when last checked
 */
public record Building(String type, BlockPos token, BlockPos min, BlockPos max, boolean valid) {
    public static final Codec<Building> CODEC = RecordCodecBuilder.create(building -> building.group(
            Codec.STRING.fieldOf("type").forGetter(Building::type),
            BlockPos.CODEC.fieldOf("token").forGetter(Building::token),
            BlockPos.CODEC.fieldOf("min").forGetter(Building::min),
            BlockPos.CODEC.fieldOf("max").forGetter(Building::max),
            Codec.BOOL.fieldOf("valid").forGetter(Building::valid))
            .apply(building, Building::new));
}

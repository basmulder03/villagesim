package io.github.basmulder03.villagesim.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;

/** One village. Every change to these fields needs a step in {@code VillageFormat}. */
public record Village(UUID id, String name, BlockPos center) {
    public static final Codec<Village> CODEC = RecordCodecBuilder.create(village -> village.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(Village::id),
            Codec.STRING.fieldOf("name").forGetter(Village::name),
            BlockPos.CODEC.fieldOf("center").forGetter(Village::center))
            .apply(village, Village::new));
}

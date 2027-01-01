package io.github.basmulder03.villagesim.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;

/**
 * An ordered building. What is left to do is read from the world, so no progress is stored.
 *
 * @param origin   the front middle cell, at ground level
 * @param rotation quarter turns clockwise from a front facing north
 * @param done     built; kept so it can be upgraded
 */
public record Site(String blueprint, int level, BlockPos origin, int rotation, boolean done) {
    public static final Codec<Site> CODEC = RecordCodecBuilder.create(site -> site.group(
            Codec.STRING.fieldOf("blueprint").forGetter(Site::blueprint),
            Codec.INT.fieldOf("level").forGetter(Site::level),
            BlockPos.CODEC.fieldOf("origin").forGetter(Site::origin),
            Codec.INT.fieldOf("rotation").forGetter(Site::rotation),
            Codec.BOOL.fieldOf("done").forGetter(Site::done))
            .apply(site, Site::new));
}

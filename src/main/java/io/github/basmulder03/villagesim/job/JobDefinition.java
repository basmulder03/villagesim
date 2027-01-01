package io.github.basmulder03.villagesim.job;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.basmulder03.villagesim.data.JsonData;

/**
 * @param workStart time of day, in ticks after sunrise, when work begins
 * @param workEnd   when it ends; earlier than the start for night shifts
 * @param tool      item held while working
 * @param wardrobe  theme in {@code data/villagesim/wardrobe}
 * @param salary    coins a day at skill level 0
 * @param strikes   whether unpaid workers stop, instead of working slower
 */
public record JobDefinition(int workStart, int workEnd, String tool, String wardrobe, int salary, boolean strikes) {
    public static final int DAY_TICKS = 24000;

    public static final Codec<JobDefinition> CODEC = RecordCodecBuilder.create(job -> job.group(
            Codec.intRange(0, DAY_TICKS - 1).fieldOf("work_start").forGetter(JobDefinition::workStart),
            Codec.intRange(0, DAY_TICKS - 1).fieldOf("work_end").forGetter(JobDefinition::workEnd),
            Codec.STRING.fieldOf("tool").forGetter(JobDefinition::tool),
            Codec.STRING.fieldOf("wardrobe").forGetter(JobDefinition::wardrobe),
            Codec.intRange(0, 10000).optionalFieldOf("salary", 10).forGetter(JobDefinition::salary),
            Codec.BOOL.optionalFieldOf("strikes", false).forGetter(JobDefinition::strikes))
            .apply(job, JobDefinition::new));

    public static final JsonData<JobDefinition> DATA = new JsonData<>("job", CODEC);

    public boolean worksAt(long time) {
        int now = (int) Math.floorMod(time, (long) DAY_TICKS);
        return workStart <= workEnd ? now >= workStart && now < workEnd : now >= workStart || now < workEnd;
    }
}

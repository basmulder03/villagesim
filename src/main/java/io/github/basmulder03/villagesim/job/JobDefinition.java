package io.github.basmulder03.villagesim.job;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.basmulder03.villagesim.data.JsonData;
import java.util.Map;
import java.util.Optional;

/**
 * One job file. A specialty only states what differs from its parent; see {@link Profession} for the fields.
 *
 * @param activities priority by activity, higher first; 0 takes away one the parent has
 */
public record JobDefinition(Optional<Integer> workStart, Optional<Integer> workEnd, Optional<String> tool,
        Optional<String> wardrobe, Optional<String> gear,
        Optional<String> ammo, Optional<Integer> salary, Optional<Boolean> strikes, Optional<Boolean> schooling,
        Optional<Boolean> university,
        Optional<Integer> health, Optional<Integer> damage, Optional<Integer> armor,
        Map<Activity, Integer> activities) {
    private static final Codec<Integer> TIME = Codec.intRange(0, Profession.DAY_TICKS - 1);

    public static final Codec<JobDefinition> CODEC = RecordCodecBuilder.create(job -> job.group(
            TIME.optionalFieldOf("work_start").forGetter(JobDefinition::workStart),
            TIME.optionalFieldOf("work_end").forGetter(JobDefinition::workEnd),
            Codec.STRING.optionalFieldOf("tool").forGetter(JobDefinition::tool),
            Codec.STRING.optionalFieldOf("wardrobe").forGetter(JobDefinition::wardrobe),
            Codec.STRING.optionalFieldOf("gear").forGetter(JobDefinition::gear),
            Codec.STRING.optionalFieldOf("ammo").forGetter(JobDefinition::ammo),
            Codec.intRange(0, 10000).optionalFieldOf("salary").forGetter(JobDefinition::salary),
            Codec.BOOL.optionalFieldOf("strikes").forGetter(JobDefinition::strikes),
            Codec.BOOL.optionalFieldOf("schooling").forGetter(JobDefinition::schooling),
            Codec.BOOL.optionalFieldOf("university").forGetter(JobDefinition::university),
            Codec.intRange(1, 1024).optionalFieldOf("health").forGetter(JobDefinition::health),
            Codec.intRange(0, 1024).optionalFieldOf("damage").forGetter(JobDefinition::damage),
            Codec.intRange(0, 30).optionalFieldOf("armor").forGetter(JobDefinition::armor),
            Codec.unboundedMap(Activity.CODEC, Codec.intRange(0, 1000))
                    .optionalFieldOf("activities", Map.of()).forGetter(JobDefinition::activities))
            .apply(job, JobDefinition::new));

    public static final JsonData<JobDefinition> DATA = new JsonData<>("job", CODEC);
}

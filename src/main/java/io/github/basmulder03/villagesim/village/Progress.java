package io.github.basmulder03.villagesim.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * The village's skill tree. Every milestone reached gives a point, which stays even if the village shrinks again;
 * a point buys one perk.
 */
public record Progress(Set<String> milestones, Set<String> perks) {
    public enum Milestone {
        FIVE_VILLAGERS, TEN_VILLAGERS, TWENTY_VILLAGERS, FIVE_BUILDINGS, RICH, RAID_SURVIVED, SCHOOL, CHURCH;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Perk {
        /** The merchant pays a fifth more. */
        TRADER,
        /** Builders and miners work a quarter faster. */
        BUILDER,
        /** Each harvest gives one more. */
        FARMER,
        /** Lessons count double. */
        SCHOLAR,
        /** Guards hit harder. */
        DEFENDER;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Optional<Perk> byId(String id) {
            for (Perk perk : values()) {
                if (perk.id().equals(id)) {
                    return Optional.of(perk);
                }
            }
            return Optional.empty();
        }
    }

    public static final Codec<Progress> CODEC = RecordCodecBuilder.create(progress -> progress.group(
            Codec.STRING.listOf().fieldOf("milestones").forGetter(p -> List.copyOf(p.milestones())),
            Codec.STRING.listOf().fieldOf("perks").forGetter(p -> List.copyOf(p.perks())))
            .apply(progress, (milestones, perks) -> new Progress(new HashSet<>(milestones), new HashSet<>(perks))));

    public static final Progress NONE = new Progress(Set.of(), Set.of());

    public Progress {
        milestones = Set.copyOf(milestones);
        perks = Set.copyOf(perks);
    }

    public int points() {
        return milestones.size() - perks.size();
    }

    public boolean has(Perk perk) {
        return perks.contains(perk.id());
    }

    public Progress reached(Set<Milestone> more) {
        Set<String> all = new HashSet<>(milestones);
        more.forEach(milestone -> all.add(milestone.id()));
        return new Progress(all, perks);
    }

    /** Unchanged without a point to spend or when already learnt. */
    public Progress learn(Perk perk) {
        if (points() <= 0 || has(perk)) {
            return this;
        }
        Set<String> all = new HashSet<>(perks);
        all.add(perk.id());
        return new Progress(milestones, all);
    }
}

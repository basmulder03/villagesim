package io.github.basmulder03.villagesim.job;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Locale;

/** What a villager's AI can choose to do. Job files give each a priority; {@code work.Tasks} carries them out. */
public enum Activity {
    FIGHT, SHOOT, PATROL, EQUIP, EAT, SHOP, SERVE, SMITH, CONSOLE, LEARN, TEACH, LIBRARY, MAP(true), LECTURE, ENCHANT,
    HARVEST(true), CHOP(true), COLLECT(true), COOK(true), BUILD(true), MINE(true);

    /** Gathering and crafting: pointless without a storage to take the result to and a free pocket. */
    private final boolean needsStorage;

    Activity() {
        this(false);
    }

    Activity(boolean needsStorage) {
        this.needsStorage = needsStorage;
    }

    public boolean needsStorage() {
        return needsStorage;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static final Codec<Activity> CODEC = Codec.STRING.comapFlatMap(id -> {
        for (Activity activity : values()) {
            if (activity.id().equals(id)) {
                return DataResult.success(activity);
            }
        }
        return DataResult.error(() -> "Unknown activity: " + id);
    }, Activity::id);
}

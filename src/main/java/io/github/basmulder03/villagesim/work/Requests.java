package io.github.basmulder03.villagesim.work;

import io.github.basmulder03.villagesim.job.JobType;
import io.github.basmulder03.villagesim.registry.ModEntities;
import io.github.basmulder03.villagesim.village.Housing;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The open requests of a village. They are not stored: a hungry villager is the request, so one can never go stale.
 * Server side.
 */
public final class Requests {
    private static final int CHECK_TICKS = 600;
    private static final int REMIND_TICKS = 24000;
    private static final Map<UUID, Integer> REMINDED = new HashMap<>();
    private static final Map<UUID, Integer> WARNED = new HashMap<>();
    private static final Map<UUID, Integer> ASKED = new HashMap<>();

    private Requests() {
    }

    /** Loaded villagers of the village. shortcut: gathered anew each call; cache per tick if profiles show it. */
    static List<? extends VillagerEntity> villagers(ServerLevel level, Village village) {
        return level.getEntities(ModEntities.VILLAGER.get(),
                villager -> villager.isAlive() && !villager.isMerchant() && village.claims(villager.blockPosition()));
    }

    public static List<? extends VillagerEntity> hungry(ServerLevel level, Village village) {
        return villagers(level, village).stream().filter(VillagerEntity::isHungry).toList();
    }

    public static MealRequest status(ServerLevel level, Village village) {
        List<BlockPos> storage = Tasks.storage(level, village);
        List<? extends VillagerEntity> villagers = villagers(level, village);
        return MealRequest.of(storage.stream().anyMatch(pos -> Tasks.meal(level, pos).isPresent()),
                storage.stream().anyMatch(pos -> Tasks.canCook(level, pos)),
                villagers.stream().anyMatch(v -> v.job().orElse(null) == JobType.COOK),
                villagers.stream().anyMatch(v -> v.job().orElse(null) == JobType.FARMER));
    }

    /** What is asked for and who has to act, for the command and the reminder. */
    public static Component describe(ServerLevel level, Village village) {
        int hungry = hungry(level, village).size();
        return hungry == 0 ? Component.translatable("message.villagesim.requests_none", village.name())
                : Component.translatable("message.villagesim.requests", village.name(), hungry,
                        Component.translatable("request.villagesim." + status(level, village).name().toLowerCase(
                                java.util.Locale.ROOT)));
    }

    /** The player is the last resort: the owner hears about it, at most once a day. */
    public static void tick(ServerTickEvent.Post event) {
        int now = event.getServer().getTickCount();
        if (now % CHECK_TICKS != 0) {
            return;
        }
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (Village village : VillageStore.all(level)) {
                if (level.isLoaded(village.center())) {
                    Housing.assign(level, village, villagers(level, village));
                }
                ServerPlayer owner = village.owner()
                        .map(id -> event.getServer().getPlayerList().getPlayer(id)).orElse(null);
                long owed = villagers(level, village).stream().mapToLong(VillagerEntity::owed).sum();
                if (owner != null && owed > 0
                        && now - WARNED.getOrDefault(village.id(), -REMIND_TICKS) >= REMIND_TICKS) {
                    WARNED.put(village.id(), now);
                    owner.sendSystemMessage(Component.translatable("message.villagesim.arrears", village.name(), owed));
                }
                long bare = villagers(level, village).stream().filter(Tools::lacks).count();
                if (owner != null && bare > 0
                        && now - ASKED.getOrDefault(village.id(), -REMIND_TICKS) >= REMIND_TICKS) {
                    ASKED.put(village.id(), now);
                    owner.sendSystemMessage(Component.translatable("message.villagesim.tools", village.name(), bare));
                }
                if (owner != null && now - REMINDED.getOrDefault(village.id(), -REMIND_TICKS) >= REMIND_TICKS
                        && !hungry(level, village).isEmpty() && status(level, village) == MealRequest.ASK_PLAYER) {
                    REMINDED.put(village.id(), now);
                    owner.sendSystemMessage(describe(level, village));
                }
            }
        }
    }

    public static void reset(ServerStoppedEvent event) {
        REMINDED.clear();
        WARNED.clear();
        ASKED.clear();
    }
}

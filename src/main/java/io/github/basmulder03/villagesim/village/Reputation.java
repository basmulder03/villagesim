package io.github.basmulder03.villagesim.village;

import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** What a village thinks of a player, from -100 to 100. */
public final class Reputation {
    public static final int FED = 2;
    public static final int HURT = -5;
    public static final int KILLED = -20;
    private static final int DAY = 24000;
    private static long day = -1;

    public enum Rank {
        OUTLAW, STRANGER, FRIEND, HERO
    }

    private Reputation() {
    }

    public static Rank rank(int score) {
        if (score <= -30) {
            return Rank.OUTLAW;
        }
        if (score >= 60) {
            return Rank.HERO;
        }
        return score >= 20 ? Rank.FRIEND : Rank.STRANGER;
    }

    public static int clamp(int score) {
        return Math.max(-100, Math.min(100, score));
    }

    /** A day later: a bad name wears off, a good one stays. */
    public static int recovered(int score) {
        return score < 0 ? score + 1 : score;
    }

    public static int of(Village village, UUID player) {
        return village.reputation().getOrDefault(player, 0);
    }

    public static boolean outlaw(Village village, UUID player) {
        return rank(of(village, player)) == Rank.OUTLAW;
    }

    public static Component describe(Village village, UUID player) {
        int score = of(village, player);
        return Component.translatable("message.villagesim.reputation", village.name(), score,
                Component.translatable("rank.villagesim." + rank(score).name().toLowerCase(java.util.Locale.ROOT)));
    }

    /** Changes the standing with the village the villager is in, and says so when it changes the rank or drops. */
    public static void change(VillagerEntity villager, ServerPlayer player, int by) {
        ServerLevel level = (ServerLevel) villager.level();
        VillageStore.at(level, villager.blockPosition()).ifPresent(village -> {
            int before = of(village, player.getUUID());
            int after = clamp(before + by);
            Map<UUID, Integer> standing = new HashMap<>(village.reputation());
            standing.put(player.getUUID(), after);
            Village changed = village.withReputation(standing);
            VillageStore.save(level.getServer(), changed);
            if (by < 0 || rank(before) != rank(after)) {
                player.sendSystemMessage(describe(changed, player.getUUID()));
            }
        });
    }

    public static void hurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof VillagerEntity villager
                && event.getSource().getEntity() instanceof ServerPlayer player) {
            change(villager, player, HURT);
        }
    }

    public static void killed(LivingDeathEvent event) {
        if (event.getEntity() instanceof VillagerEntity villager
                && event.getSource().getEntity() instanceof ServerPlayer player) {
            change(villager, player, KILLED);
        }
    }

    public static void tick(ServerTickEvent.Post event) {
        long now = event.getServer().overworld().getGameTime() / DAY;
        if (day >= 0 && now != day) {
            for (ServerLevel level : event.getServer().getAllLevels()) {
                for (Village village : VillageStore.all(level)) {
                    if (village.reputation().values().stream().anyMatch(score -> score < 0)) {
                        Map<UUID, Integer> standing = new HashMap<>(village.reputation());
                        standing.replaceAll((player, score) -> recovered(score));
                        VillageStore.save(level.getServer(), village.withReputation(standing));
                    }
                }
            }
        }
        day = now;
    }

    public static void reset(ServerStoppedEvent event) {
        day = -1;
    }
}

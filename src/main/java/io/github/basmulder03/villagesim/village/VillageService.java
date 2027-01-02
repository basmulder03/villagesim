package io.github.basmulder03.villagesim.village;

import io.github.basmulder03.villagesim.config.ServerConfig;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import java.util.Collections;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/** The rules for founding and changing villages. Server side. */
public final class VillageService {
    /** @param message what to tell the player */
    public record Result(boolean allowed, Component message) {
    }

    private VillageService() {
    }

    /**
     * A town hall token was accepted. Inside a village the player belongs to, it moves the village's center there; on
     * free land
     * it founds a village owned by the player.
     */
    public static Result placeTownHall(ServerLevel level, BlockPos pos, UUID player, boolean operator) {
        Optional<Village> here = VillageStore.at(level, pos);
        if (here.isPresent()) {
            Village village = here.get();
            if (village.owner().isEmpty()) {
                village = village.withOwner(player);
            } else if (village.role(player) == Village.Role.VISITOR && !operator) {
                return refused("message.villagesim.not_your_village", village.name());
            }
            VillageStore.save(level.getServer(), village.withCenter(pos));
            return allowed("message.villagesim.town_hall_moved", village.name());
        }
        int radius = ServerConfig.CLAIM_RADIUS.get();
        Set<Long> claim = Claims.around(pos, pos, radius);
        Optional<Village> neighbour = overlapping(level, claim, null);
        if (neighbour.isPresent()) {
            return refused("message.villagesim.too_close", neighbour.get().name());
        }
        return VillageStore.create(level, defaultName(pos), pos, Optional.of(player), claim)
                .map(village -> allowed("message.villagesim.founded", village.name()))
                .orElseGet(() -> refused("commands.villagesim.index_unreadable"));
    }

    /** Extends a claim over a new building. Refused, changing nothing, when it would reach another village. */
    public static boolean expand(ServerLevel level, Village village, BlockPos first, BlockPos second) {
        Set<Long> added = Claims.around(first, second, 1);
        if (overlapping(level, added, village.id()).isPresent()) {
            return false;
        }
        VillageStore.save(level.getServer(), village.withChunks(added));
        return true;
    }

    private static Optional<Village> overlapping(ServerLevel level, Set<Long> claim, UUID except) {
        return VillageStore.all(level).stream()
                .filter(village -> !village.id().equals(except))
                .filter(village -> !Collections.disjoint(village.chunks(), claim))
                .findFirst();
    }

    private static String defaultName(BlockPos pos) {
        return "Village %d/%d".formatted(pos.getX(), pos.getZ());
    }

    private static Result allowed(String key, Object... arguments) {
        return new Result(true, Component.translatable(key, arguments));
    }

    private static Result refused(String key, Object... arguments) {
        return new Result(false, Component.translatable(key, arguments));
    }
}

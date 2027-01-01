package io.github.basmulder03.villagesim.work;

import io.github.basmulder03.villagesim.building.BuildingType;
import io.github.basmulder03.villagesim.registry.Made;
import io.github.basmulder03.villagesim.village.Economy;
import io.github.basmulder03.villagesim.village.TradeOffer;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.villager.VillagerAction;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Off work, a villager with wages buys some of the village's surplus at the market, once a day. The goods are used
 * up. shortcut: who shopped today is forgotten at a restart, and there are no stalls or shopkeeper yet.
 */
public final class Market {
    private static final int DAY = 24000;
    private static final Map<UUID, Long> SHOPPED = new HashMap<>();

    private Market() {
    }

    static Optional<Task> shop(VillagerEntity villager, ServerLevel level, Village village, Set<BlockPos> unreachable) {
        long day = level.getGameTime() / DAY;
        if (villager.isBaby() || villager.coins() == 0 || SHOPPED.getOrDefault(villager.getUUID(), -1L) == day) {
            return Optional.empty();
        }
        Optional<BlockPos> market = village.buildings().stream()
                .filter(building -> building.valid() && building.type().equals(BuildingType.MARKET.id()))
                .map(building -> building.token()).filter(pos -> !unreachable.contains(pos)).findFirst();
        if (market.isEmpty() || offer(villager, level, village).isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Task("shop", market::get, VillagerAction.TALK, 40,
                () -> offer(villager, level, village).isPresent(), () -> {
                    TradeOffer offer = offer(villager, level, village).orElseThrow();
                    if (Economy.buyGoods(villager, offer.price())) {
                        take(level, Tasks.storage(level, village), offer);
                        SHOPPED.put(villager.getUUID(), day);
                    }
                }));
    }

    /** Something affordable that the village has more of than it keeps. */
    private static Optional<TradeOffer> offer(VillagerEntity villager, ServerLevel level, Village village) {
        List<BlockPos> storage = Tasks.storage(level, village);
        return TradeOffer.DATA.all().values().stream()
                .filter(offer -> villager.coins() >= offer.price() + Economy.salesTax(offer.price())
                        && offer.lots(Trade.count(level, storage, offer), Trade.kept(village, offer)) > 0)
                .min(java.util.Comparator.comparing(TradeOffer::item));
    }

    private static void take(ServerLevel level, List<BlockPos> storage, TradeOffer offer) {
        int left = offer.per();
        for (BlockPos pos : storage) {
            Container chest = Tasks.chest(level, pos);
            for (int slot = 0; slot < chest.getContainerSize() && left > 0; slot++) {
                if (Made.is(chest.getItem(slot)) && BuiltInRegistries.ITEM.getKey(chest.getItem(slot).getItem())
                        .toString().equals(offer.item())) {
                    left -= chest.removeItem(slot, left).getCount();
                }
            }
        }
    }

    public static void reset(ServerStoppedEvent event) {
        SHOPPED.clear();
    }
}

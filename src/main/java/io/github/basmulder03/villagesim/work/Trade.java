package io.github.basmulder03.villagesim.work;

import io.github.basmulder03.villagesim.building.BuildingType;
import io.github.basmulder03.villagesim.registry.Made;
import io.github.basmulder03.villagesim.registry.ModEntities;
import io.github.basmulder03.villagesim.village.Progress;
import io.github.basmulder03.villagesim.village.TradeOffer;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The travelling merchant: visits every other day and buys villager-made surplus. Server side. */
public final class Trade {
    public static final int STAY_TICKS = 2400;
    /** What a visiting trader pays for a place at the market. */
    public static final int STALL_FEE = 5;
    private static final int DAY = 24000;
    private static final Map<UUID, Long> VISITED = new HashMap<>();

    private Trade() {
    }

    /** How much of an item the village holds on to. */
    public static int kept(Village village, TradeOffer offer) {
        return village.keep().getOrDefault(offer.item(), offer.keep());
    }

    /** What the merchant would pay now. */
    public static long worth(ServerLevel level, Village village) {
        List<BlockPos> storage = Tasks.storage(level, village);
        return TradeOffer.DATA.all().values().stream()
                .mapToLong(offer -> offer.pay(offer.lots(count(level, storage, offer), kept(village, offer)),
                        village.glut().getOrDefault(offer.item(), 0)))
                .sum();
    }

    /** Buys the surplus out of storage and pays the treasury. Returns the coins paid. */
    public static long sell(ServerLevel level, Village village) {
        List<BlockPos> storage = Tasks.storage(level, village);
        long coins = 0;
        // Half of what was sold before is forgotten by each visit.
        Map<String, Integer> glut = new HashMap<>();
        village.glut().forEach((item, lots) -> {
            if (lots > 1) {
                glut.put(item, lots / 2);
            }
        });
        for (TradeOffer offer : TradeOffer.DATA.all().values()) {
            int lots = offer.lots(count(level, storage, offer), kept(village, offer));
            int left = lots * offer.per();
            for (BlockPos pos : storage) {
                Container chest = Tasks.chest(level, pos);
                for (int slot = 0; slot < chest.getContainerSize() && left > 0; slot++) {
                    if (is(chest.getItem(slot), offer)) {
                        left -= chest.removeItem(slot, left).getCount();
                    }
                }
            }
            long paid = offer.pay(lots, village.glut().getOrDefault(offer.item(), 0));
            coins += village.progress().has(Progress.Perk.TRADER) ? paid * 6 / 5 : paid;
            if (lots > 0) {
                glut.merge(offer.item(), lots, Integer::sum);
            }
        }
        Village after = village.withGlut(glut);
        VillageStore.save(level.getServer(), coins > 0 ? after.withTransaction(coins, "sale", "the merchant") : after);
        return coins;
    }

    /** A merchant walks to the storage and does business; with nothing to buy it has no task. */
    static Optional<Task> visit(VillagerEntity merchant, ServerLevel level, Village village,
            java.util.Set<BlockPos> unreachable) {
        if (worth(level, village) == 0) {
            return Optional.empty();
        }
        return Tasks.storage(level, village).stream().filter(pos -> !unreachable.contains(pos)).findFirst()
                .map(pos -> new Task("trade", () -> pos, io.github.basmulder03.villagesim.villager.VillagerAction.WORK,
                        60, () -> true,
                        () -> VillageStore.find(level.getServer(), village.id())
                                .ifPresent(current -> sell(level, current))));
    }

    /** Puts a merchant next to the village center. Empty when there is no room to stand there. */
    public static Optional<VillagerEntity> arrive(ServerLevel level, Village village) {
        return spot(level, village.center()).map(pos -> {
            VillagerEntity merchant = new VillagerEntity(ModEntities.VILLAGER.get(), level);
            merchant.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            merchant.setFemale(level.getRandom().nextBoolean());
            merchant.makeMerchant(STAY_TICKS);
            level.addFreshEntity(merchant);
            if (village.buildings().stream()
                    .anyMatch(building -> building.valid() && building.type().equals(BuildingType.MARKET.id()))) {
                VillageStore.save(level.getServer(),
                        village.withTransaction(STALL_FEE, "stall_fee", "the merchant"));
            }
            level.players().stream().filter(player -> village.claims(player.blockPosition()))
                    .forEach(player -> player.sendSystemMessage(
                            Component.translatable("message.villagesim.merchant_arrived", village.name())));
            return merchant;
        });
    }

    public static void tick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 100 != 0) {
            return;
        }
        for (ServerLevel level : event.getServer().getAllLevels()) {
            long time = WorkGoal.time(level);
            long day = time / DAY;
            if (day % 2 == 0 || time % DAY < 1000 || time % DAY > 6000) {
                continue;
            }
            for (Village village : VillageStore.all(level)) {
                if (VISITED.getOrDefault(village.id(), -1L) != day && level.isLoaded(village.center())
                        && worth(level, village) > 0 && level.getEntities(ModEntities.VILLAGER.get(),
                                v -> v.isMerchant() && village.claims(v.blockPosition())).isEmpty()) {
                    arrive(level, village).ifPresent(merchant -> VISITED.put(village.id(), day));
                }
            }
        }
    }

    public static void reset(ServerStoppedEvent event) {
        VISITED.clear();
    }

    /** The free spot to stand on nearest to the center. */
    private static Optional<BlockPos> spot(ServerLevel level, BlockPos center) {
        return BlockPos.betweenClosedStream(center.offset(-4, -3, -4), center.offset(4, 1, 4))
                .filter(pos -> level.getBlockState(pos.below())
                        .isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)
                        && level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir())
                .map(BlockPos::immutable)
                .min(java.util.Comparator.comparingDouble(pos -> pos.distSqr(center)));
    }

    static int count(ServerLevel level, List<BlockPos> storage, TradeOffer offer) {
        int count = 0;
        for (BlockPos pos : storage) {
            Container chest = Tasks.chest(level, pos);
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                if (is(chest.getItem(slot), offer)) {
                    count += chest.getItem(slot).getCount();
                }
            }
        }
        return count;
    }

    private static boolean is(ItemStack stack, TradeOffer offer) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return Made.is(stack) && id.toString().equals(offer.item());
    }
}

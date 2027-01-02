package io.github.basmulder03.villagesim.work;

import io.github.basmulder03.villagesim.job.JobType;
import io.github.basmulder03.villagesim.raid.Raids;
import io.github.basmulder03.villagesim.registry.Made;
import io.github.basmulder03.villagesim.village.Economy;
import io.github.basmulder03.villagesim.village.History;
import io.github.basmulder03.villagesim.village.Site;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Makes up for the days a village was not loaded: gathers at its usual rate, eats, pays, and lets the builder and
 * miner get on, all limited by what is in storage and the treasury. Nobody is harmed by being away.
 */
public final class Offline {
    private static final int CHECK_TICKS = 100;
    private static final int NOTE_TICKS = 1200;
    private static final int MEALS_A_DAY = 2;
    private static final int BUILT_A_DAY = 100;
    private static final int DUG_A_DAY = 60;
    // Seen loaded once; entities follow the chunks a little later, so the next check acts.
    private static final Set<UUID> SIGHTED = new HashSet<>();

    /** What the catching up amounted to. */
    public record Report(int days, int gathered, int meals, int worked) {
    }

    private Offline() {
    }

    /** Notes what a villager gathered, for the village it stands in. */
    static void gathered(VillagerEntity villager, List<ItemStack> stacks) {
        ServerLevel level = (ServerLevel) villager.level();
        VillageStore.at(level, villager.blockPosition()).ifPresent(village -> {
            History history = village.history();
            for (ItemStack stack : stacks) {
                if (!stack.isEmpty()) {
                    history = history.gathered(level.getGameTime() / History.DAY,
                            BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount());
                }
            }
            VillageStore.save(level.getServer(), village.withHistory(history));
        });
    }

    public static void tick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % CHECK_TICKS != 0) {
            return;
        }
        for (ServerLevel level : event.getServer().getAllLevels()) {
            long now = level.getGameTime();
            for (Village village : VillageStore.all(level)) {
                if (!level.isLoaded(village.center())) {
                    SIGHTED.remove(village.id());
                    continue;
                }
                if (SIGHTED.add(village.id())) {
                    continue;
                }
                History history = village.history();
                int days = history.daysAway(now);
                if (days > 0) {
                    if (Requests.villagers(level, village).isEmpty()) {
                        continue;
                    }
                    // Raids first: the dead gather nothing, and what is stolen cannot pay salaries.
                    Raids.Toll toll = Raids.unwatched(level, village, Requests.villagers(level, village), days);
                    Village after = VillageStore.find(level.getServer(), village.id()).orElseThrow();
                    Report report = catchUp(level, after, days);
                    Requests.villagers(level, after).forEach(villager -> villager.live(days * History.DAY));
                    if (toll.raids() > 0) {
                        level.players().stream().filter(player -> village.claims(player.blockPosition()))
                                .forEach(player -> player.sendSystemMessage(Component.translatable(
                                        "message.villagesim.raided_away", village.name(), toll.raids(), toll.coins(),
                                        toll.deaths())));
                    }
                    level.players().stream().filter(player -> village.claims(player.blockPosition()))
                            .forEach(player -> player.sendSystemMessage(Component.translatable(
                                    "message.villagesim.caught_up", village.name(), report.days(), report.gathered(),
                                    report.meals(), report.worked())));
                } else if (history.seen() != 0 && now - history.seen() < NOTE_TICKS) {
                    continue;
                }
                VillageStore.find(level.getServer(), village.id()).ifPresent(current -> VillageStore.save(
                        level.getServer(), current.withHistory(
                                current.history().on(now / History.DAY).seenAt(now))));
            }
        }
    }

    public static Report catchUp(ServerLevel level, Village village, int days) {
        List<BlockPos> storage = Tasks.storage(level, village);
        List<? extends VillagerEntity> villagers = Requests.villagers(level, village);
        int gathered = 0;
        int meals = 0;
        int worked = 0;
        // The day it was left on counts as a day, even though nothing closed it.
        var rate = village.history().on(level.getGameTime() / History.DAY).rate();
        for (int day = 0; day < days; day++) {
            for (var entry : rate.entrySet()) {
                gathered += store(level, storage, entry.getKey(), entry.getValue());
            }
            for (VillagerEntity villager : villagers) {
                for (int meal = 0; meal < MEALS_A_DAY && !villager.isBaby(); meal++) {
                    if (eat(level, storage, villager, villagers)) {
                        meals++;
                    }
                }
                if (villager.job().isPresent()) {
                    Economy.paySalary(villager);
                }
            }
            for (VillagerEntity villager : villagers) {
                JobType job = villager.job().orElse(null);
                if (job == JobType.BUILDER) {
                    worked += build(level, village, storage, villager);
                } else if (job == JobType.MINER) {
                    worked += mine(level, village, storage, villager);
                }
            }
        }
        return new Report(days, gathered, meals, worked);
    }

    /** Adds to the chests as far as there is room; returns how many went in. */
    private static int store(ServerLevel level, List<BlockPos> storage, String id, int count) {
        Item item = BuiltInRegistries.ITEM.stream()
                .filter(candidate -> BuiltInRegistries.ITEM.getKey(candidate).toString().equals(id))
                .findFirst().orElse(null);
        int left = item == null ? 0 : count;
        int stored = 0;
        while (left > 0) {
            ItemStack stack = Made.mark(new ItemStack(item));
            stack.setCount(Math.min(left, stack.getMaxStackSize()));
            left -= stack.getCount();
            stored += stack.getCount() - put(level, storage, stack).getCount();
        }
        return stored;
    }

    private static ItemStack put(ServerLevel level, List<BlockPos> storage, ItemStack stack) {
        for (BlockPos pos : storage) {
            if (!stack.isEmpty()) {
                stack = HopperBlockEntity.addItem(null, Tasks.chest(level, pos), stack, null);
            }
        }
        return stack;
    }

    private static boolean eat(ServerLevel level, List<BlockPos> storage, VillagerEntity villager,
            List<? extends VillagerEntity> villagers) {
        if (villagers.stream().anyMatch(cook -> cook.job().orElse(null) == JobType.COOK)
                && storage.stream().noneMatch(pos -> Tasks.meal(level, pos).isPresent())) {
            storage.stream().filter(pos -> Tasks.canCook(level, pos)).findFirst()
                    .ifPresent(pos -> put(level, storage, Tasks.cookOne(level, pos)));
        }
        for (BlockPos pos : storage) {
            var slot = Tasks.meal(level, pos);
            if (slot.isPresent()) {
                Tasks.chest(level, pos).removeItem(slot.get(), 1);
                villager.setSinceMeal(0);
                Economy.buyMeal(villager);
                return true;
            }
        }
        return false;
    }

    private static int build(ServerLevel level, Village village, List<BlockPos> storage, VillagerEntity builder) {
        int built = 0;
        for (Site site : village.sites()) {
            if (site.done()) {
                continue;
            }
            for (Builds.Step step : Builds.pending(level, site)) {
                if (built >= BUILT_A_DAY || !level.isLoaded(step.pos()) || !Builds.placeable(level, step)) {
                    continue;
                }
                Item item = step.state().getBlock().asItem();
                if (!step.state().isAir() && !take(level, storage, builder, item)) {
                    continue;
                }
                Builds.place(builder, level, step);
                built++;
            }
        }
        return built;
    }

    private static int mine(ServerLevel level, Village village, List<BlockPos> storage, VillagerEntity miner) {
        int done = 0;
        for (Site site : village.sites()) {
            if (site.done() || !site.blueprint().equals(Mining.MINE)) {
                continue;
            }
            while (done < DUG_A_DAY) {
                var next = Mining.next(level, site);
                if (next.isEmpty() || !level.isLoaded(next.get().pos())) {
                    break;
                }
                Mining.Work work = next.get();
                if (work.item() == null) {
                    Mining.mine(miner, level, work.pos());
                    for (int slot = 0; slot < miner.getInventory().getContainerSize(); slot++) {
                        miner.getInventory().setItem(slot, put(level, storage, miner.getInventory().getItem(slot)));
                    }
                } else if (take(level, storage, miner, work.item())) {
                    miner.getInventory().removeItemType(work.item(), 1);
                    level.setBlockAndUpdate(work.pos(), work.state());
                } else {
                    break;
                }
                done++;
            }
        }
        return done;
    }

    /** Moves one item from storage into the villager's pockets, unless it already has one. */
    private static boolean take(ServerLevel level, List<BlockPos> storage, VillagerEntity villager, Item item) {
        if (villager.getInventory().countItem(item) > 0) {
            return true;
        }
        for (BlockPos pos : storage) {
            if (Tasks.chest(level, pos).countItem(item) > 0) {
                Builds.fetch(Tasks.chest(level, pos), villager.getInventory(), item, 1);
                return villager.getInventory().countItem(item) > 0;
            }
        }
        return false;
    }

    public static void reset(ServerStoppedEvent event) {
        SIGHTED.clear();
    }
}

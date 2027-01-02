package io.github.basmulder03.villagesim.work;

import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.villager.VillagerAction;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** The cartographer turns paper into a map of the village, and keeps one in storage. */
final class Cartography {
    private static final int DRAW_TICKS = 200;
    /** Vanilla draws a sixteenth of the columns each time. */
    private static final int PASSES = 16;

    private Cartography() {
    }

    static Optional<Task> draw(VillagerEntity villager, ServerLevel level, Village village, List<BlockPos> storage,
            int experience) {
        String name = village.name();
        if (storage.stream().anyMatch(pos -> slot(Tasks.chest(level, pos), stack -> isMapOf(stack, name)) >= 0)) {
            return Optional.empty();
        }
        return storage.stream().filter(pos -> slot(Tasks.chest(level, pos), stack -> stack.is(Items.PAPER)) >= 0)
                .findFirst()
                .map(pos -> new Task("draw map", () -> pos, VillagerAction.WORK, DRAW_TICKS,
                        () -> slot(Tasks.chest(level, pos), stack -> stack.is(Items.PAPER)) >= 0, () -> {
                            Container chest = Tasks.chest(level, pos);
                            int paper = slot(chest, stack -> stack.is(Items.PAPER));
                            ItemStack map = map(level, village);
                            chest.removeItem(paper, 1);
                            int free = slot(chest, ItemStack::isEmpty);
                            if (free >= 0) {
                                chest.setItem(free, map);
                            } else {
                                villager.getInventory().addItem(map);
                            }
                            villager.addExperience(experience);
                        }));
    }

    private static ItemStack map(ServerLevel level, Village village) {
        BlockPos center = village.center();
        ItemStack map = MapItem.create(level, center.getX(), center.getZ(), (byte) 0, true, false);
        map.set(DataComponents.CUSTOM_NAME, Component.translatable("item.villagesim.village_map", village.name()));
        var data = MapItem.getSavedData(map, level);
        var surveyor = FakePlayerFactory.getMinecraft(level);
        surveyor.setPos(data.centerX, center.getY(), data.centerZ);
        for (int pass = 0; pass < PASSES; pass++) {
            ((MapItem) map.getItem()).update(level, surveyor, data);
        }
        return map;
    }

    private static boolean isMapOf(ItemStack stack, String village) {
        return stack.is(Items.FILLED_MAP) && Component.translatable("item.villagesim.village_map", village)
                .equals(stack.get(DataComponents.CUSTOM_NAME));
    }

    private static int slot(Container chest, java.util.function.Predicate<ItemStack> wanted) {
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            if (wanted.test(chest.getItem(slot))) {
                return slot;
            }
        }
        return -1;
    }
}

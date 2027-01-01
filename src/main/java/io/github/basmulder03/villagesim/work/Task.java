package io.github.basmulder03.villagesim.work;

import io.github.basmulder03.villagesim.villager.VillagerAction;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;

/**
 * One piece of work: walk to a spot, act there for a while, then change the world.
 *
 * @param at    where it happens now; moves when the target is an entity
 * @param ticks how long an unskilled villager takes
 * @param there whether it still needs doing
 */
public record Task(String name, Supplier<BlockPos> at, VillagerAction action, int ticks, BooleanSupplier there,
        Runnable finish) {
}

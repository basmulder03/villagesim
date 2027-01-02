package io.github.basmulder03.villagesim.work;

import io.github.basmulder03.villagesim.villager.VillagerAction;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * One piece of work: walk to a spot, act there for a while, then change the world.
 *
 * @param at       where it happens now; moves when the target is an entity
 * @param ticks    how long an unskilled villager takes
 * @param there    whether it still needs doing
 * @param reach    how close to the spot the villager has to be
 * @param watching who the work is about, or null for work on a block
 */
public record Task(String name, Supplier<BlockPos> at, VillagerAction action, int ticks, BooleanSupplier there,
        Runnable finish, double reach, Entity watching) {
    private static final double ARMS_LENGTH = 2.5;

    public Task(String name, Supplier<BlockPos> at, VillagerAction action, int ticks, BooleanSupplier there,
            Runnable finish) {
        this(name, at, action, ticks, there, finish, ARMS_LENGTH, null);
    }

    /** The same work with its eyes on someone, from up to {@code distance} away. */
    Task watching(Entity who, double distance) {
        return new Task(name, at, action, ticks, there, finish, distance, who);
    }

    Task watching(Entity who) {
        return watching(who, reach);
    }

    /** Where to look: someone's eyes, not the ground they stand on. */
    public Vec3 lookAt() {
        return watching != null ? watching.getEyePosition() : Vec3.atCenterOf(at.get());
    }
}

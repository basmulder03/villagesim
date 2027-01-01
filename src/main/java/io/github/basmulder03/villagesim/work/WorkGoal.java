package io.github.basmulder03.villagesim.work;

import io.github.basmulder03.villagesim.job.JobDefinition;
import io.github.basmulder03.villagesim.job.JobType;
import io.github.basmulder03.villagesim.villager.VillagerAction;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** During work hours: fetch a task, walk there, do it. */
public final class WorkGoal extends Goal {
    private static final double REACH_SQR = 2.5 * 2.5;
    private static final int GIVE_UP_TICKS = 300;
    private static final int SEARCH_TICKS = 40;
    private static final int FORGET_UNREACHABLE_TICKS = 1200;

    private final VillagerEntity villager;
    private final Set<BlockPos> unreachable = new HashSet<>();
    private Task task;
    private int wait;
    private int walked;
    private int left;

    public WorkGoal(VillagerEntity villager) {
        this.villager = villager;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public static long time(ServerLevel level) {
        //? if >=26.1 {
        /*return level.getDefaultClockTime();
        *///?} else {
        return level.getDayTime();
        //?}
    }

    /** For the debug view: the current task, if any. */
    public Optional<Task> task() {
        return Optional.ofNullable(task);
    }

    @Override
    public boolean canUse() {
        if (--wait > 0) {
            return false;
        }
        // A guard cannot take two seconds to notice an enemy.
        boolean guard = villager.job().orElse(null) == JobType.GUARD;
        wait = reducedTickDelay(guard ? SEARCH_TICKS / 4 : SEARCH_TICKS);
        if (villager.tickCount % FORGET_UNREACHABLE_TICKS < SEARCH_TICKS) {
            unreachable.clear();
        }
        boolean onDuty = onDuty(villager);
        if (villager.job().isPresent()) {
            hold(onDuty ? tool(JobDefinition.DATA.all().get(villager.job().get().id())) : ItemStack.EMPTY);
        }
        task = Tasks.find(villager, unreachable, onDuty).orElse(null);
        return task != null;
    }

    /** An adult with a job, in its work hours. */
    static boolean onDuty(VillagerEntity villager) {
        if (villager.isBaby() || villager.job().isEmpty()) {
            return false;
        }
        JobDefinition definition = JobDefinition.DATA.all().get(villager.job().get().id());
        return definition != null && definition.worksAt(time((ServerLevel) villager.level()))
                && !(definition.strikes() && villager.owed() > 0);
    }

    @Override
    public void start() {
        walked = 0;
        left = 0;
    }

    @Override
    public boolean canContinueToUse() {
        return task != null && task.there().getAsBoolean();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        // The selector may tick once more after the task is done, before it asks canContinueToUse.
        if (task == null) {
            return;
        }
        BlockPos at = task.at().get();
        Vec3 center = Vec3.atCenterOf(at);
        villager.getLookControl().setLookAt(center.x, center.y, center.z);
        if (left > 0) {
            if (--left == 0) {
                task.finish().run();
                // The next blow follows at once; other work starts after a short breather.
                wait = task.action() == VillagerAction.FIGHT ? 0 : 5;
                task = null;
            }
        } else if (villager.position().distanceToSqr(center) <= REACH_SQR) {
            villager.getNavigation().stop();
            // Who is owed salary drags their feet.
            left = Math.max(5, task.ticks() * 10 / (10 + villager.skillLevel())) * (villager.owed() > 0 ? 2 : 1);
            villager.perform(task.action(), left);
        } else if (++walked > GIVE_UP_TICKS) {
            unreachable.add(at);
            task = null;
        } else if (walked % 10 == 1) {
            if (task.name().equals("deliver")) {
                villager.perform(VillagerAction.CARRY, 20);
            }
            villager.getNavigation().moveTo(center.x, center.y, center.z, 1);
        }
    }

    @Override
    public void stop() {
        task = null;
        villager.getNavigation().stop();
        VillagerAction action = villager.action();
        if (action == VillagerAction.WORK || action == VillagerAction.CARRY || action == VillagerAction.FIGHT) {
            villager.perform(VillagerAction.IDLE, 0);
        }
    }

    private void hold(ItemStack stack) {
        if (!ItemStack.isSameItem(villager.getMainHandItem(), stack)) {
            villager.setItemSlot(EquipmentSlot.MAINHAND, stack);
        }
    }

    private static ItemStack tool(JobDefinition definition) {
        ResourceLocation id = ResourceLocation.parse(definition.tool());
        //? if >=26.1 {
        /*return new ItemStack(BuiltInRegistries.ITEM.getValue(id));
        *///?} else {
        return new ItemStack(BuiltInRegistries.ITEM.get(id));
        //?}
    }
}

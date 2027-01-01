package io.github.basmulder03.villagesim.villager;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/** Keeps a villager in place while an action that cannot be done walking is running. */
final class StayPutGoal extends Goal {
    private final VillagerEntity villager;

    StayPutGoal(VillagerEntity villager) {
        this.villager = villager;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return switch (villager.action()) {
            case SLEEP, EAT, TALK, MOURN -> true;
            default -> false;
        };
    }
}

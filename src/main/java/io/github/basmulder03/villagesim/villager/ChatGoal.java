package io.github.basmulder03.villagesim.villager;

import net.minecraft.world.entity.ai.goal.Goal;

/** Now and then, two idle villagers standing close stop for a chat. */
final class ChatGoal extends Goal {
    private static final int CHANCE = 400;
    private static final double RANGE = 4;
    private final VillagerEntity villager;

    ChatGoal(VillagerEntity villager) {
        this.villager = villager;
    }

    @Override
    public boolean canUse() {
        return villager.action() == VillagerAction.IDLE && villager.getRandom().nextInt(CHANCE) == 0;
    }

    @Override
    public void start() {
        villager.level()
                .getEntitiesOfClass(VillagerEntity.class, villager.getBoundingBox().inflate(RANGE),
                        other -> other != villager && other.action() == VillagerAction.IDLE)
                .stream().findFirst().ifPresent(other -> {
                    int ticks = 60 + villager.getRandom().nextInt(80);
                    villager.chatWith(other, ticks);
                    other.chatWith(villager, ticks);
                });
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }
}

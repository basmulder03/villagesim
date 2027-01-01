package io.github.basmulder03.villagesim.village;

import io.github.basmulder03.villagesim.job.JobDefinition;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import net.minecraft.server.level.ServerLevel;

/** Money moving between treasuries and villagers. Server side. */
public final class Economy {
    public static final int MEAL_PRICE = 2;

    private Economy() {
    }

    /** A day's pay: the job's salary plus one per skill level. False if the treasury could not pay it. */
    public static boolean paySalary(VillagerEntity villager) {
        JobDefinition job = villager.job().map(type -> JobDefinition.DATA.all().get(type.id())).orElse(null);
        if (job == null) {
            return false;
        }
        ServerLevel level = (ServerLevel) villager.level();
        int salary = job.salary() + villager.skillLevel();
        return VillageStore.at(level, villager.blockPosition()).filter(village -> village.treasury() >= salary)
                .map(village -> {
                    VillageStore.save(level.getServer(),
                            village.withTransaction(-salary, "salary", villager.getName().getString()));
                    villager.addCoins(salary);
                    return true;
                }).orElse(false);
    }

    /** A meal from storage. Who cannot pay eats for free, or villagers without a job would starve. */
    public static void buyMeal(VillagerEntity villager) {
        ServerLevel level = (ServerLevel) villager.level();
        int price = Math.min(MEAL_PRICE, villager.coins());
        if (price > 0) {
            VillageStore.at(level, villager.blockPosition()).ifPresent(village -> {
                VillageStore.save(level.getServer(),
                        village.withTransaction(price, "meal", villager.getName().getString()));
                villager.addCoins(-price);
            });
        }
    }
}

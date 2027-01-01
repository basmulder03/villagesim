package io.github.basmulder03.villagesim.village;

import io.github.basmulder03.villagesim.job.JobDefinition;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import net.minecraft.server.level.ServerLevel;

/** Money moving between treasuries and villagers. Server side. */
public final class Economy {
    public static final int MEAL_PRICE = 2;
    public static final int RENT = 2;
    private static final int TAX_PERCENT = 10;

    private Economy() {
    }

    /**
     * A day's pay: the job's salary plus one per skill level, less income tax, then the rent of a villager with a
     * home. False if the treasury could not pay it.
     */
    public static boolean paySalary(VillagerEntity villager) {
        JobDefinition job = villager.job().map(type -> JobDefinition.DATA.all().get(type.id())).orElse(null);
        if (job == null) {
            return false;
        }
        ServerLevel level = (ServerLevel) villager.level();
        int salary = job.salary() + villager.skillLevel();
        return VillageStore.at(level, villager.blockPosition()).filter(village -> village.treasury() >= salary)
                .map(village -> {
                    String who = villager.getName().getString();
                    int tax = tax(salary);
                    Village paid = village.withTransaction(-salary, "salary", who).withTransaction(tax, "tax", who);
                    villager.addCoins(salary - tax);
                    int rent = villager.home().isPresent() ? Math.min(RENT, villager.coins()) : 0;
                    if (rent > 0) {
                        paid = paid.withTransaction(rent, "rent", who);
                        villager.addCoins(-rent);
                    }
                    VillageStore.save(level.getServer(), paid);
                    return true;
                }).orElse(false);
    }

    static int tax(int salary) {
        return (salary * TAX_PERCENT + 50) / 100;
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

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
     * Payday: a day's salary (the job's plus one per skill level) falls due, and is paid as far as the treasury
     * goes; the rest stays owed. A villager with a home then pays rent. False if there is no village to pay it.
     */
    public static boolean paySalary(VillagerEntity villager) {
        JobDefinition job = villager.job().map(type -> JobDefinition.DATA.all().get(type.id())).orElse(null);
        ServerLevel level = (ServerLevel) villager.level();
        if (job == null || VillageStore.at(level, villager.blockPosition()).isEmpty()) {
            return false;
        }
        villager.setOwed(villager.owed() + job.salary() + villager.skillLevel());
        settle(villager);
        int rent = villager.home().isPresent() ? Math.min(RENT, villager.coins()) : 0;
        if (rent > 0) {
            transfer(villager, rent, "rent");
        }
        return true;
    }

    /** Pays what is still owed, less income tax, as far as the treasury goes. */
    public static void settle(VillagerEntity villager) {
        ServerLevel level = (ServerLevel) villager.level();
        VillageStore.at(level, villager.blockPosition()).ifPresent(village -> {
            int amount = (int) Math.min(villager.owed(), village.treasury());
            if (amount > 0) {
                String who = villager.getName().getString();
                int tax = tax(amount);
                VillageStore.save(level.getServer(),
                        village.withTransaction(-amount, "salary", who).withTransaction(tax, "tax", who));
                villager.setOwed(villager.owed() - amount);
                villager.addCoins(amount - tax);
            }
        });
    }

    /** The villager pays the treasury it stands in. */
    private static void transfer(VillagerEntity villager, int coins, String reason) {
        ServerLevel level = (ServerLevel) villager.level();
        VillageStore.at(level, villager.blockPosition()).ifPresent(village -> {
            VillageStore.save(level.getServer(),
                    village.withTransaction(coins, reason, villager.getName().getString()));
            villager.addCoins(-coins);
        });
    }

    static int tax(int salary) {
        return (salary * TAX_PERCENT + 50) / 100;
    }

    /** What a buyer pays at a market stall for goods worth {@code price}: sales tax on top, at least a coin. */
    public static int salesTax(int price) {
        return Math.max(1, tax(price));
    }

    /** Pays the treasury for goods; false when the villager cannot afford them. */
    public static boolean buyGoods(VillagerEntity villager, int price) {
        int tax = salesTax(price);
        if (villager.coins() < price + tax) {
            return false;
        }
        transfer(villager, price, "goods");
        transfer(villager, tax, "sales_tax");
        return true;
    }

    /** A meal from storage. Who cannot pay eats for free, or villagers without a job would starve. */
    public static void buyMeal(VillagerEntity villager) {
        int price = Math.min(MEAL_PRICE, villager.coins());
        if (price > 0) {
            transfer(villager, price, "meal");
        }
    }
}

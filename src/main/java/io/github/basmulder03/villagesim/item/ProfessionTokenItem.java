package io.github.basmulder03.villagesim.item;

import io.github.basmulder03.villagesim.job.JobType;
import net.minecraft.world.item.Item;

/** Right-click a villager with it to give that job; the villager handles the click. */
public final class ProfessionTokenItem extends Item {
    private final JobType job;

    public ProfessionTokenItem(JobType job, Properties properties) {
        super(properties);
        this.job = job;
    }

    public JobType job() {
        return job;
    }
}

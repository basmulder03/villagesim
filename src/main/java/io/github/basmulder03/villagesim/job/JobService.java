package io.github.basmulder03.villagesim.job;

import io.github.basmulder03.villagesim.config.ServerConfig;
import io.github.basmulder03.villagesim.village.Reputation;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/** The rules for giving out jobs. Server side. */
public final class JobService {
    public record Result(boolean assigned, Component message) {
    }

    private JobService() {
    }

    /** Only someone belonging to the village the villager stands in, or an operator, may give it a job. */
    public static Result assign(VillagerEntity villager, JobType job, UUID player, boolean operator) {
        Optional<Village> village = VillageStore.at((ServerLevel) villager.level(), villager.blockPosition());
        if (village.isEmpty()) {
            return refused("message.villagesim.job_no_village");
        }
        if (village.get().role(player) == Village.Role.VISITOR && !operator) {
            return refused("message.villagesim.not_your_village", village.get().name());
        }
        if (Reputation.outlaw(village.get(), player) && !operator) {
            return refused("message.villagesim.outlaw", village.get().name());
        }
        if (villager.isMerchant()) {
            return refused("message.villagesim.merchant");
        }
        if (villager.isBaby()) {
            return refused("message.villagesim.job_child");
        }
        if (villager.job().equals(Optional.of(job))) {
            return refused("message.villagesim.job_already", name(job));
        }
        // Specialising within the branch one already works in needs no more schooling.
        if (!operator && ServerConfig.REQUIRE_SCHOOLING.get() && !villager.isSchooled()
                && Profession.of(job).map(Profession::schooling).orElse(false)
                && !villager.job().map(old -> old.root() == job.root()).orElse(false)) {
            return refused("message.villagesim.job_unschooled", name(job));
        }
        if (!operator && ServerConfig.REQUIRE_SCHOOLING.get() && !villager.isGraduated()
                && Profession.of(job).map(Profession::university).orElse(false)) {
            return refused("message.villagesim.job_ungraduated", name(job));
        }
        villager.setJob(job);
        return new Result(true, Component.translatable("message.villagesim.job_given", name(job)));
    }

    public static Component describe(VillagerEntity villager) {
        return villager.job()
                .map(job -> Component.translatable("message.villagesim.job", name(job), villager.skillLevel(),
                        villager.coins()))
                .orElseGet(() -> Component.translatable("message.villagesim.job_none"));
    }

    private static Component name(JobType job) {
        return Component.translatable("job.villagesim." + job.id());
    }

    private static Result refused(String key, Object... arguments) {
        return new Result(false, Component.translatable(key, arguments));
    }
}

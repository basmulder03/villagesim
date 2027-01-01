package io.github.basmulder03.villagesim.job;

import java.util.Locale;
import java.util.Optional;

/** The professions a token can give. Their hours, tool and clothing theme are in {@code data/villagesim/job}. */
public enum JobType {
    FARMER, LUMBERJACK, COOK, COURIER, GUARD, BUILDER, MINER;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<JobType> byId(String id) {
        for (JobType job : values()) {
            if (job.id().equals(id)) {
                return Optional.of(job);
            }
        }
        return Optional.empty();
    }
}

package io.github.basmulder03.villagesim.job;

import java.util.Locale;
import java.util.Optional;

/**
 * The tree of professions: a profession with a parent is a specialty of it, and does all its parent does unless
 * its file in {@code data/villagesim/job} says otherwise. Each has its own token.
 */
public enum JobType {
    FARMER, LUMBERJACK, COOK, COURIER, GUARD, BUILDER, MINER, BLACKSMITH, PRIEST, TEACHER, LIBRARIAN,
    CARTOGRAPHER, PROFESSOR, ENCHANTER,
    KNIGHT(GUARD), ARCHER(GUARD);

    private final JobType parent;

    JobType() {
        this(null);
    }

    JobType(JobType parent) {
        this.parent = parent;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Optional<JobType> parent() {
        return Optional.ofNullable(parent);
    }

    /** Whether this is {@code other} or one of its specialties. */
    public boolean is(JobType other) {
        return this == other || parent != null && parent.is(other);
    }

    public JobType root() {
        return parent == null ? this : parent.root();
    }

    /** From the root down, such as {@code guard/archer}. */
    public String path() {
        return parent == null ? id() : parent.path() + "/" + id();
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

package io.github.basmulder03.villagesim.work;

import io.github.basmulder03.villagesim.building.Building;
import io.github.basmulder03.villagesim.building.BuildingType;
import io.github.basmulder03.villagesim.job.JobType;
import io.github.basmulder03.villagesim.village.Progress;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.villager.VillagerAction;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * School and university: children and the unemployed take lessons while a teacher or professor works, quicker with
 * a kept library.
 */
public final class Study {
    private static final int LESSON_TICKS = 600;
    private static final int FROM = 1000;
    private static final int TO = 10000;

    private Study() {
    }

    static Optional<Task> lesson(VillagerEntity pupil, ServerLevel level, Village village) {
        long time = WorkGoal.time(level) % 24000;
        // School first, then the university.
        BuildingType where = pupil.isSchooled() ? BuildingType.UNIVERSITY : BuildingType.SCHOOL;
        JobType teacher = pupil.isSchooled() ? JobType.PROFESSOR : JobType.TEACHER;
        if (pupil.job().isPresent() || pupil.isGraduated() || time < FROM || time >= TO
                || !working(level, village, teacher)) {
            return Optional.empty();
        }
        return attend(level, village, where, "learn", LESSON_TICKS, () -> {
            boolean library = working(level, village, JobType.LIBRARIAN)
                    && building(village, BuildingType.LIBRARY).isPresent();
            int learnt = library ? LESSON_TICKS * 2 : LESSON_TICKS;
            pupil.study(village.progress().has(Progress.Perk.SCHOLAR) ? learnt * 2 : learnt);
        });
    }

    /** Standing at work in a building, which is all a teacher or librarian has to do. */
    static Optional<Task> attend(ServerLevel level, Village village, BuildingType type, String name, int ticks,
            Runnable finish) {
        return building(village, type).map(at -> {
            BlockPos middle = new BlockPos((at.min().getX() + at.max().getX()) / 2, at.min().getY(),
                    (at.min().getZ() + at.max().getZ()) / 2);
            return new Task(name, () -> middle, VillagerAction.TALK, ticks,
                    () -> building(village, type).isPresent(), finish);
        });
    }

    private static Optional<Building> building(Village village, BuildingType type) {
        return village.buildings().stream()
                .filter(building -> building.valid() && building.type().equals(type.id())).findFirst();
    }

    private static boolean working(ServerLevel level, Village village, JobType job) {
        return Requests.villagers(level, village).stream()
                .anyMatch(villager -> villager.job().orElse(null) == job && WorkGoal.onDuty(villager));
    }
}

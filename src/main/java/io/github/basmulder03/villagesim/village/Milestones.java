package io.github.basmulder03.villagesim.village;

import io.github.basmulder03.villagesim.VillageSim;
import io.github.basmulder03.villagesim.building.BuildingType;
import io.github.basmulder03.villagesim.registry.ModEntities;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.work.WorkGoal;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
//? if >=26.1 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

/** Notes what villages have achieved, and shows their owners the matching advancements. */
public final class Milestones {
    private static final int CHECK_TICKS = 200;
    private static final long RICH_COINS = 2000;

    private Milestones() {
    }

    public static void tick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % CHECK_TICKS != 0) {
            return;
        }
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (Village village : VillageStore.all(level)) {
                if (level.isPositionEntityTicking(village.center())) {
                    check(level, village);
                }
            }
        }
    }

    public static void check(ServerLevel level, Village village) {
        Progress progress = village.progress().reached(reached(level, village));
        if (!progress.equals(village.progress())) {
            VillageStore.save(level.getServer(), village.withProgress(progress));
        }
        village.owner().map(id -> level.getServer().getPlayerList().getPlayer(id))
                .ifPresent(owner -> progress.milestones().forEach(milestone -> award(owner, milestone)));
    }

    private static Set<Progress.Milestone> reached(ServerLevel level, Village village) {
        Set<Progress.Milestone> reached = EnumSet.noneOf(Progress.Milestone.class);
        int villagers = level.getEntities(ModEntities.VILLAGER.get(), villager -> villager.isAlive()
                && !villager.isMerchant() && village.claims(villager.blockPosition())).size();
        long buildings = village.buildings().stream().filter(building -> building.valid()).count();
        add(reached, Progress.Milestone.FIVE_VILLAGERS, villagers >= 5);
        add(reached, Progress.Milestone.TEN_VILLAGERS, villagers >= 10);
        add(reached, Progress.Milestone.TWENTY_VILLAGERS, villagers >= 20);
        add(reached, Progress.Milestone.FIVE_BUILDINGS, buildings >= 5);
        add(reached, Progress.Milestone.RICH, village.treasury() >= RICH_COINS);
        // Still there the day after a raid.
        add(reached, Progress.Milestone.RAID_SURVIVED, villagers > 0 && village.history().raided() > 0
                && WorkGoal.time(level) / History.DAY > village.history().raided());
        add(reached, Progress.Milestone.SCHOOL, has(village, BuildingType.SCHOOL));
        add(reached, Progress.Milestone.CHURCH, has(village, BuildingType.CHURCH));
        return reached;
    }

    private static void add(Set<Progress.Milestone> reached, Progress.Milestone milestone, boolean met) {
        if (met) {
            reached.add(milestone);
        }
    }

    private static boolean has(Village village, BuildingType type) {
        return village.buildings().stream()
                .anyMatch(building -> building.valid() && building.type().equals(type.id()));
    }

    private static void award(ServerPlayer owner, String milestone) {
        //? if >=26.1 {
        /*var id = Identifier.fromNamespaceAndPath(VillageSim.MOD_ID, "village/" + milestone);
        var advancement = owner.level().getServer().getAdvancements().get(id);
        *///?} else {
        var id = ResourceLocation.fromNamespaceAndPath(VillageSim.MOD_ID, "village/" + milestone);
        var advancement = owner.server.getAdvancements().get(id);
        //?}
        if (advancement != null) {
            owner.getAdvancements().award(advancement, "done");
        }
    }
}

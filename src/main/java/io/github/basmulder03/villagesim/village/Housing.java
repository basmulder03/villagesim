package io.github.basmulder03.villagesim.village;

import io.github.basmulder03.villagesim.building.Building;
import io.github.basmulder03.villagesim.building.BuildingType;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

/** Who lives where: one resident per bed of a valid home. */
public final class Housing {
    private Housing() {
    }

    /**
     * Frees villagers from homes that are gone and gives the homeless a free bed.
     * shortcut: only loaded villagers are counted, so a bed can be let twice while its resident is unloaded.
     */
    public static void assign(ServerLevel level, Village village, List<? extends VillagerEntity> villagers) {
        Map<BlockPos, Integer> free = new HashMap<>();
        for (Building building : village.buildings()) {
            if (building.valid() && building.type().equals(BuildingType.HOME.id())) {
                free.put(building.token(), beds(level, building));
            }
        }
        for (VillagerEntity villager : villagers) {
            villager.home().ifPresent(home -> {
                if (free.getOrDefault(home, 0) > 0) {
                    free.merge(home, -1, Integer::sum);
                } else {
                    villager.setHome(null);
                }
            });
        }
        for (VillagerEntity villager : villagers) {
            if (villager.home().isEmpty()) {
                free.entrySet().stream().filter(home -> home.getValue() > 0).findFirst().ifPresent(home -> {
                    villager.setHome(home.getKey());
                    home.setValue(home.getValue() - 1);
                });
            }
        }
    }

    private static int beds(ServerLevel level, Building building) {
        int beds = 0;
        for (BlockPos pos : BlockPos.betweenClosed(building.min(), building.max())) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD) {
                beds++;
            }
        }
        return beds;
    }
}

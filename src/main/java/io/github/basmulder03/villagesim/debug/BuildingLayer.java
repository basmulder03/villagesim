package io.github.basmulder03.villagesim.debug;

import io.github.basmulder03.villagesim.building.Building;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Shows the space of each nearby building, green when it meets its requirements and red when not. */
public final class BuildingLayer {
    private static final double RANGE = 64;
    private static final int VALID = 0xFF55FF66;
    private static final int INVALID = 0xFFFF5555;

    private BuildingLayer() {
    }

    public static List<DebugShape> shapes(ServerLevel level, ServerPlayer player) {
        List<DebugShape> shapes = new ArrayList<>();
        for (Village village : VillageStore.all(level)) {
            for (Building building : village.buildings()) {
                if (!building.token().closerToCenterThan(player.position(), RANGE)) {
                    continue;
                }
                int colour = building.valid() ? VALID : INVALID;
                Vec3 min = Vec3.atLowerCornerOf(building.min());
                Vec3 max = Vec3.atLowerCornerOf(building.max().offset(1, 1, 1));
                shapes.add(DebugShape.box(min, max, colour));
                shapes.add(DebugShape.line(Vec3.atCenterOf(building.token()),
                        min.add(max).scale(0.5), colour));
                shapes.add(DebugShape.label(new Vec3((min.x + max.x) / 2, max.y + 0.5, (min.z + max.z) / 2),
                        "%s (%s)".formatted(building.type(), village.name()), colour));
            }
        }
        return shapes;
    }
}

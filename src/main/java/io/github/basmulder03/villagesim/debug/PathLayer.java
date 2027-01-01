package io.github.basmulder03.villagesim.debug;

import io.github.basmulder03.villagesim.path.Routes;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** The long route of each nearby villager: a line through its waypoints and a post on every one still ahead. */
public final class PathLayer {
    private static final double RANGE = 96;
    private static final int ROUTE = 0xFFFF8800;

    private PathLayer() {
    }

    public static List<DebugShape> shapes(ServerLevel level, ServerPlayer player) {
        List<DebugShape> shapes = new ArrayList<>();
        for (VillagerEntity villager : level.getEntitiesOfClass(VillagerEntity.class,
                player.getBoundingBox().inflate(RANGE), v -> !v.route().isEmpty())) {
            Vec3 from = villager.position().add(0, 0.3, 0);
            for (BlockPos waypoint : villager.route()) {
                Vec3 to = Vec3.atBottomCenterOf(waypoint).add(0, 0.3, 0);
                shapes.add(DebugShape.line(from, to, ROUTE));
                shapes.add(DebugShape.line(to, to.add(0, 1, 0), ROUTE));
                from = to;
            }
            shapes.add(DebugShape.label(villager.position().add(0, villager.getBbHeight() + 1.3, 0),
                    "route %d, %d sections".formatted(villager.route().size(), Routes.builtSections(level)), ROUTE));
        }
        return shapes;
    }
}

package io.github.basmulder03.villagesim.debug;

import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Over each nearby villager: what it is doing, and a line to where it is walking. */
public final class VillagerLayer {
    private static final double RANGE = 64;
    private static final int TEXT = 0xFF66FF66;
    private static final int PATH = 0xFFFF66FF;

    private VillagerLayer() {
    }

    public static List<DebugShape> shapes(ServerLevel level, ServerPlayer player) {
        List<DebugShape> shapes = new ArrayList<>();
        for (VillagerEntity villager : level.getEntitiesOfClass(VillagerEntity.class,
                player.getBoundingBox().inflate(RANGE))) {
            Vec3 above = villager.position().add(0, villager.getBbHeight() + 0.5, 0);
            shapes.add(DebugShape.label(above, "%s %s".formatted(villager.isFemale() ? "F" : "M",
                    villager.action()), TEXT));
            var path = villager.getNavigation().getPath();
            if (path != null && !path.isDone()) {
                Vec3 from = villager.position().add(0, 0.1, 0);
                for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
                    Vec3 to = Vec3.atBottomCenterOf(path.getNodePos(i)).add(0, 0.1, 0);
                    shapes.add(DebugShape.line(from, to, PATH));
                    from = to;
                }
            }
        }
        return shapes;
    }
}

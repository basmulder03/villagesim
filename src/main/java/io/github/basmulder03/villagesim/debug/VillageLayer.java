package io.github.basmulder03.villagesim.debug;

import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageFormat;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Shows each nearby village: the chunk around its center, the center block, and its name and schema version. */
public final class VillageLayer {
    private static final double RANGE = 256;
    private static final int BOUNDS = 0xFF33DDFF;
    private static final int CENTER = 0xFFFFDD33;

    private VillageLayer() {
    }

    public static List<DebugShape> shapes(ServerLevel level, ServerPlayer player) {
        return shapes(level, player.position());
    }

    public static List<DebugShape> shapes(ServerLevel level, Vec3 viewer) {
        List<DebugShape> shapes = new ArrayList<>();
        for (Village village : VillageStore.all(level)) {
            BlockPos center = village.center();
            if (Math.hypot(center.getX() - viewer.x, center.getZ() - viewer.z) > RANGE) {
                continue;
            }
            int x = center.getX() & ~15;
            int z = center.getZ() & ~15;
            shapes.add(DebugShape.box(new Vec3(x, center.getY() - 1, z), new Vec3(x + 16, center.getY() + 8, z + 16),
                    BOUNDS));
            shapes.add(DebugShape.box(Vec3.atLowerCornerOf(center), Vec3.atLowerCornerOf(center.offset(1, 1, 1)),
                    CENTER));
            shapes.add(DebugShape.line(Vec3.atBottomCenterOf(center).add(0, 1, 0),
                    Vec3.atBottomCenterOf(center).add(0, 3.5, 0), CENTER));
            shapes.add(DebugShape.label(Vec3.atBottomCenterOf(center).add(0, 4, 0), "%s (v%d, %s)".formatted(
                    village.name(), VillageFormat.MIGRATIONS.currentVersion(),
                    village.id().toString().substring(0, 8)), CENTER));
        }
        return shapes;
    }
}

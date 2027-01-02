package io.github.basmulder03.villagesim.debug;

import io.github.basmulder03.villagesim.village.Claims;
import io.github.basmulder03.villagesim.village.Reputation;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Shows each nearby village: the outline of its claim, the center block, and its name and short id. */
public final class VillageLayer {
    private static final double RANGE = 256;
    private static final int BOUNDS = 0xFF33DDFF;
    private static final int CENTER = 0xFFFFDD33;

    private VillageLayer() {
    }

    public static List<DebugShape> shapes(ServerLevel level, ServerPlayer player) {
        List<DebugShape> shapes = new ArrayList<>(shapes(level, player.position()));
        VillageStore.at(level, player.blockPosition()).ifPresent(village -> shapes.add(DebugShape.label(
                Vec3.atBottomCenterOf(village.center()).add(0, 4.4, 0),
                "your reputation " + Reputation.of(village, player.getUUID()), CENTER)));
        return shapes;
    }

    public static List<DebugShape> shapes(ServerLevel level, Vec3 viewer) {
        List<DebugShape> shapes = new ArrayList<>();
        for (Village village : VillageStore.all(level)) {
            BlockPos center = village.center();
            if (Math.hypot(center.getX() - viewer.x, center.getZ() - viewer.z) > RANGE) {
                continue;
            }
            border(shapes, village, center.getY() + 0.1);
            shapes.add(DebugShape.box(Vec3.atLowerCornerOf(center), Vec3.atLowerCornerOf(center.offset(1, 1, 1)),
                    CENTER));
            shapes.add(DebugShape.line(Vec3.atBottomCenterOf(center).add(0, 1, 0),
                    Vec3.atBottomCenterOf(center).add(0, 3.5, 0), CENTER));
            shapes.add(DebugShape.label(Vec3.atBottomCenterOf(center).add(0, 4, 0),
                    "%s (%s, %d chunks, %s, treasury %d)".formatted(
                    village.name(), village.id().toString().substring(0, 8), village.chunks().size(),
                    village.owner().isPresent() ? "owned" : "no owner", village.treasury()), CENTER));
            if (!village.history().rate().isEmpty()) {
                shapes.add(DebugShape.label(Vec3.atBottomCenterOf(center).add(0, 3.2, 0),
                        "a usual day " + village.history().rate(), CENTER));
            }
            if (!village.glut().isEmpty()) {
                shapes.add(DebugShape.label(Vec3.atBottomCenterOf(center).add(0, 3.6, 0),
                        "sold lately " + village.glut(), CENTER));
            }
        }
        return shapes;
    }

    /** The outline of the claim: every chunk side that no other claimed chunk shares. */
    private static void border(List<DebugShape> shapes, Village village, double y) {
        for (long chunk : village.chunks()) {
            int chunkX = Claims.chunkX(chunk);
            int chunkZ = Claims.chunkZ(chunk);
            double x = chunkX << 4;
            double z = chunkZ << 4;
            if (!village.chunks().contains(Claims.key(chunkX, chunkZ - 1))) {
                shapes.add(DebugShape.line(new Vec3(x, y, z), new Vec3(x + 16, y, z), BOUNDS));
            }
            if (!village.chunks().contains(Claims.key(chunkX, chunkZ + 1))) {
                shapes.add(DebugShape.line(new Vec3(x, y, z + 16), new Vec3(x + 16, y, z + 16), BOUNDS));
            }
            if (!village.chunks().contains(Claims.key(chunkX - 1, chunkZ))) {
                shapes.add(DebugShape.line(new Vec3(x, y, z), new Vec3(x, y, z + 16), BOUNDS));
            }
            if (!village.chunks().contains(Claims.key(chunkX + 1, chunkZ))) {
                shapes.add(DebugShape.line(new Vec3(x + 16, y, z), new Vec3(x + 16, y, z + 16), BOUNDS));
            }
        }
    }
}

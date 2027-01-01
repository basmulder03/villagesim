package io.github.basmulder03.villagesim.debug;

import io.github.basmulder03.villagesim.village.Site;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.work.Builds;
import io.github.basmulder03.villagesim.work.Mining;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Every block still to be built nearby, outlined. */
public final class BuildLayer {
    private static final double RANGE = 64;
    private static final int PLANNED = 0xFF55AAFF;

    private BuildLayer() {
    }

    public static List<DebugShape> shapes(ServerLevel level, ServerPlayer player) {
        List<DebugShape> shapes = new ArrayList<>();
        for (Village village : VillageStore.all(level)) {
            for (Site site : village.sites()) {
                if (!site.done() && site.origin().closerToCenterThan(player.position(), RANGE)) {
                    List<BlockPos> cells = site.blueprint().equals(Mining.MINE) ? Mining.planned(level, site)
                            : Builds.pending(level, site).stream().map(Builds.Step::pos).toList();
                    cells.forEach(pos -> shapes.add(DebugShape.box(Vec3.atLowerCornerOf(pos).add(0.05, 0.05, 0.05),
                            Vec3.atLowerCornerOf(pos).add(0.95, 0.95, 0.95), PLANNED)));
                }
            }
        }
        return shapes;
    }
}

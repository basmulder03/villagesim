package io.github.basmulder03.villagesim.debug;

import io.github.basmulder03.villagesim.wear.Wear;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** The most trodden ground nearby: a flat outline per block, brighter the more worn, and its traffic. */
public final class WearLayer {
    private static final double RANGE = 32;
    private static final int SHOWN = 100;
    private static final int[] COLOURS = {0xFF888888, 0xFFCC9966, 0xFFFFCC66};

    private WearLayer() {
    }

    public static List<DebugShape> shapes(ServerLevel level, ServerPlayer player) {
        List<DebugShape> shapes = new ArrayList<>();
        Wear.spots(level).stream()
                .filter(spot -> spot.pos().closerToCenterThan(player.position(), RANGE))
                .sorted(Comparator.comparingInt((io.github.basmulder03.villagesim.village.data.WearStore.Spot spot) ->
                        spot.score()).reversed())
                .limit(SHOWN)
                .forEach(spot -> {
                    Vec3 corner = Vec3.atLowerCornerOf(spot.pos());
                    shapes.add(DebugShape.box(corner.add(0.1, 1.01, 0.1), corner.add(0.9, 1.05, 0.9),
                            COLOURS[spot.stage()]));
                    shapes.add(DebugShape.label(corner.add(0.5, 1.4, 0.5), String.valueOf(spot.score()),
                            COLOURS[spot.stage()]));
                });
        return shapes;
    }
}

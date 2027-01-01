package io.github.basmulder03.villagesim.debug;

import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import io.github.basmulder03.villagesim.work.Requests;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Over each nearby hungry villager: its request and who has to act. */
public final class RequestLayer {
    private static final double RANGE = 64;
    private static final int TEXT = 0xFFFFCC33;

    private RequestLayer() {
    }

    public static List<DebugShape> shapes(ServerLevel level, ServerPlayer player) {
        List<DebugShape> shapes = new ArrayList<>();
        for (VillagerEntity villager : level.getEntitiesOfClass(VillagerEntity.class,
                player.getBoundingBox().inflate(RANGE), VillagerEntity::isHungry)) {
            VillageStore.at(level, villager.blockPosition()).ifPresent(village -> {
                Vec3 above = villager.position().add(0, villager.getBbHeight() + 0.9, 0);
                shapes.add(DebugShape.label(above, "meal: " + Requests.status(level, village), TEXT));
            });
        }
        return shapes;
    }
}

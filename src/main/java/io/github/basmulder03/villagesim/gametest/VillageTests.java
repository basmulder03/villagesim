package io.github.basmulder03.villagesim.gametest;

import io.github.basmulder03.villagesim.debug.DebugShape;
import io.github.basmulder03.villagesim.debug.VillageLayer;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Test bodies shared by both versions; each version registers them its own way. */
final class VillageTests {
    private VillageTests() {
    }

    static void villageIsStoredAndRemoved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Village village = VillageStore.create(level, "Test", helper.absolutePos(BlockPos.ZERO));
        check(VillageStore.all(level).contains(village), "created village is not listed");
        // Writes the files, as a server save does.
        level.getDataStorage()
                //? if >=26.1 {
                /*.saveAndJoin();
                *///?} else {
                .save();
                //?}
        check(VillageStore.find(level, village.id()).orElseThrow().equals(village), "village changed after save");
        check(VillageStore.remove(level, village.id()), "village was not removed");
        check(!VillageStore.all(level).contains(village), "removed village is still listed");
        helper.succeed();
    }

    static void villageLayerLabelsNearbyVillages(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Village village = VillageStore.create(level, "Layer", helper.absolutePos(BlockPos.ZERO));
        Vec3 near = Vec3.atCenterOf(village.center());
        check(VillageLayer.shapes(level, near).stream()
                .anyMatch(shape -> shape.kind() == DebugShape.Kind.LABEL && shape.text().startsWith("Layer (v1")),
                "nearby village has no label");
        check(VillageLayer.shapes(level, near.add(10_000, 0, 0)).stream()
                .noneMatch(shape -> shape.text().startsWith("Layer")), "distant village is shown");
        VillageStore.remove(level, village.id());
        helper.succeed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}

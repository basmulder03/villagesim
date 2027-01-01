package io.github.basmulder03.villagesim.gametest;

import io.github.basmulder03.villagesim.debug.DebugShape;
import io.github.basmulder03.villagesim.debug.VillageLayer;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageFormat;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Test bodies shared by both versions; each version registers them its own way. */
final class VillageTests {
    private VillageTests() {
    }

    static void villageIsStoredAndRemoved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        Village village = VillageStore.create(level, "Test", helper.absolutePos(BlockPos.ZERO)).orElseThrow();
        check(VillageStore.all(level).contains(village), "created village is not listed");
        VillageStore.flush(server);
        // Reads the file itself: the store would answer from its cache.
        check(readFile(VillageStore.file(server, village.id())).equals(Optional.of(village)),
                "the file does not hold the village");
        check(VillageStore.remove(server, village.id()), "village was not removed");
        check(!VillageStore.all(level).contains(village), "removed village is still listed");
        helper.succeed();
    }

    private static Optional<Village> readFile(Path file) {
        try {
            CompoundTag root = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
            //? if >=26.1 {
            /*return VillageFormat.read(root.getCompoundOrEmpty("data"));
            *///?} else {
            return VillageFormat.read(root.getCompound("data"));
            //?}
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void villageLayerLabelsNearbyVillages(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Village village = VillageStore.create(level, "Layer", helper.absolutePos(BlockPos.ZERO)).orElseThrow();
        Vec3 near = Vec3.atCenterOf(village.center());
        check(VillageLayer.shapes(level, near).stream()
                .anyMatch(shape -> shape.kind() == DebugShape.Kind.LABEL && shape.text().startsWith("Layer (")),
                "nearby village has no label");
        check(VillageLayer.shapes(level, near.add(10_000, 0, 0)).stream()
                .noneMatch(shape -> shape.text().startsWith("Layer")), "distant village is shown");
        VillageStore.remove(level.getServer(), village.id());
        helper.succeed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}

package io.github.basmulder03.villagesim.gametest;

import io.github.basmulder03.villagesim.debug.DebugShape;
import io.github.basmulder03.villagesim.debug.VillageLayer;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageFormat;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.registry.ModEntities;
import io.github.basmulder03.villagesim.villager.VillagerAction;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import io.github.basmulder03.villagesim.wardrobe.Slot;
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
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
//? if >=26.1 {
/*import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
*///?} else {
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
//?}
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

    static void vanillaVillagerIsReplaced(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        //? if >=26.1 {
        /*Villager vanilla = new Villager(EntityTypes.VILLAGER, level);
        *///?} else {
        Villager vanilla = new Villager(EntityType.VILLAGER, level);
        //?}
        BlockPos at = helper.absolutePos(new BlockPos(1, 1, 0));
        vanilla.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        vanilla.setCustomName(Component.literal("Bob"));
        vanilla.setNoGravity(true);
        level.addFreshEntity(vanilla);
        helper.succeedWhen(() -> {
            AABB around = new AABB(at).inflate(2);
            expect(helper, level.getEntitiesOfClass(Villager.class, around).isEmpty(), "vanilla villager remains");
            expect(helper, level.getEntitiesOfClass(VillagerEntity.class, around).stream()
                    .anyMatch(ours -> ours.hasCustomName() && "Bob".equals(ours.getCustomName().getString())),
                    "no mod villager with the same name");
        });
    }

    static void actionsEndAndSync(GameTestHelper helper) {
        VillagerEntity villager = new VillagerEntity(ModEntities.VILLAGER.get(), helper.getLevel());
        BlockPos at = helper.absolutePos(new BlockPos(1, 1, 0));
        villager.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        villager.setNoGravity(true);
        helper.getLevel().addFreshEntity(villager);
        villager.perform(VillagerAction.EAT, 5);
        check(villager.action() == VillagerAction.EAT, "action did not start");
        helper.succeedWhen(() -> {
            expect(helper, villager.action() == VillagerAction.IDLE, "action did not end");
            expect(helper, villager.outfit().pieces().containsKey(Slot.TOP), "villager was not dressed");
            villager.discard();
        });
    }

    /** A check that {@code succeedWhen} retries. */
    private static void expect(GameTestHelper helper, boolean condition, String message) {
        //? if >=26.1 {
        /*helper.assertTrue(condition, Component.literal(message));
        *///?} else {
        helper.assertTrue(condition, message);
        //?}
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}

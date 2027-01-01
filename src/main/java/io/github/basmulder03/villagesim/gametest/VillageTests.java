package io.github.basmulder03.villagesim.gametest;

import com.mojang.authlib.GameProfile;
import io.github.basmulder03.villagesim.VillageSim;
import io.github.basmulder03.villagesim.registry.ModBlocks;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
//? if >=26.1 {
/*import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
*///?}
import io.github.basmulder03.villagesim.debug.DebugShape;
import io.github.basmulder03.villagesim.debug.VillageLayer;
import io.github.basmulder03.villagesim.village.Claims;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.VillageService;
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
import java.util.UUID;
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
        Village village = create(level, "Test", helper.absolutePos(BlockPos.ZERO));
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
        Village village = create(level, "Layer", helper.absolutePos(BlockPos.ZERO));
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

    /** Founding, refusing a neighbour, moving the town hall, roles and claim growth, far from the other tests. */
    static void townHallRules(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(BlockPos.ZERO).offset(4000, 0, 4000);
        UUID founder = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();

        check(VillageService.placeTownHall(level, at, founder, false).allowed(), "could not found a village");
        Village village = VillageStore.at(level, at).orElseThrow();
        check(village.role(founder) == Village.Role.OWNER && village.chunks().size() == 25, "wrong founding claim");
        check(!VillageService.placeTownHall(level, at.offset(2, 0, 0), stranger, false).allowed(),
                "a stranger moved the town hall");
        check(!VillageService.placeTownHall(level, at.offset(64, 0, 0), stranger, false).allowed(),
                "a claim overlapping another was accepted");
        check(VillageService.placeTownHall(level, at.offset(20, 0, 0), founder, false).allowed(),
                "the owner could not move the town hall");
        check(VillageStore.at(level, at).orElseThrow().center().equals(at.offset(20, 0, 0)), "center did not move");

        VillageStore.save(level.getServer(), VillageStore.at(level, at).orElseThrow().withMember(stranger, true));
        check(VillageService.placeTownHall(level, at, stranger, false).allowed(), "a member may move the town hall");

        village = VillageStore.at(level, at).orElseThrow();
        check(VillageService.expand(level, village, at.offset(60, 0, 0), at.offset(70, 0, 5)), "claim did not grow");
        check(VillageStore.at(level, at).orElseThrow().chunks().size() > 25, "no chunks were added");

        VillageStore.remove(level.getServer(), village.id());
        townHallBlock(helper);
        helper.succeed();
    }

    /** The real place and break events, and the hand-written loot table, tag and recipe. */
    private static void townHallBlock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ground = helper.absolutePos(BlockPos.ZERO).offset(-4000, 0, -4000);
        BlockPos at = ground.above();
        level.setBlockAndUpdate(ground, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());

        FakePlayer founder = player(level, "founder");
        ItemStack stack = new ItemStack(ModBlocks.TOWN_HALL.get());
        founder.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.useOn(new UseOnContext(founder, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false)));
        Village village = VillageStore.at(level, at).orElseThrow();
        check(village.role(founder.getUUID()) == Village.Role.OWNER, "placing a town hall did not found a village");

        FakePlayer visitor = player(level, "visitor");
        command(visitor, at, "villagesim village rename Stolen");
        check(VillageStore.at(level, at).orElseThrow().name().equals(village.name()), "a visitor renamed the village");
        command(founder, at, "villagesim village rename Oakford");
        check(VillageStore.at(level, at).orElseThrow().name().equals("Oakford"), "the owner could not rename");

        visitor.gameMode.destroyBlock(at);
        check(level.getBlockState(at).is(ModBlocks.TOWN_HALL.get()), "a visitor broke the town hall");

        BlockState state = level.getBlockState(at);
        check(state.is(BlockTags.MINEABLE_WITH_AXE), "the axe tag did not load");
        check(Block.getDrops(state, level, at, null).stream().anyMatch(drop -> drop.is(state.getBlock().asItem())),
                "the town hall drops nothing");
        check(hasRecipe(level, "town_hall"), "the recipe did not load");

        founder.gameMode.destroyBlock(at);
        check(level.getBlockState(at).isAir(), "the owner could not break the town hall");
        VillageStore.remove(level.getServer(), village.id());
    }

    private static void command(FakePlayer player, BlockPos standingAt, String command) {
        player.setPos(Vec3.atCenterOf(standingAt));
        player.level().getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack(), command);
    }

    private static FakePlayer player(ServerLevel level, String name) {
        FakePlayer player = FakePlayerFactory.get(level,
                new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        player.setPos(Vec3.atCenterOf(BlockPos.ZERO));
        return player;
    }

    private static boolean hasRecipe(ServerLevel level, String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(VillageSim.MOD_ID, path);
        //? if >=26.1 {
        /*return level.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, id)).isPresent();
        *///?} else {
        return level.getServer().getRecipeManager().byKey(id).isPresent();
        //?}
    }

    private static Village create(ServerLevel level, String name, BlockPos at) {
        return VillageStore.create(level, name, at, Optional.empty(), Claims.around(at, at, 0)).orElseThrow();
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

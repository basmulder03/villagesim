package io.github.basmulder03.villagesim.gametest;

//? if >=26.1 {
/*import net.minecraft.world.item.DyeColor;
*///?}
import io.github.basmulder03.villagesim.job.Profession;
import io.github.basmulder03.villagesim.job.JobService;
import io.github.basmulder03.villagesim.job.JobType;
import java.util.Objects;
import io.github.basmulder03.villagesim.block.StructureTokenBlock;
import io.github.basmulder03.villagesim.building.Building;
import io.github.basmulder03.villagesim.building.BuildingType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import com.mojang.authlib.GameProfile;
import io.github.basmulder03.villagesim.VillageSim;
import io.github.basmulder03.villagesim.registry.ModBlocks;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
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
import io.github.basmulder03.villagesim.village.data.WalletStore;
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
        helper.succeed();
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

    /** Tokens next to a door: recognition, requirements, permissions, and the hand-written data files. */
    static void structureTokens(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO).offset(-4000, 10, -4000);
        FakePlayer founder = player(level, "founder");
        FakePlayer visitor = player(level, "visitor");

        BlockPos home = origin.offset(20, 0, 0);
        room(level, home);
        check(!hang(level, founder, home, BuildingType.HOME), "a home was accepted with no village");

        room(level, origin);
        level.setBlockAndUpdate(origin.offset(1, 1, 1), Blocks.LECTERN.defaultBlockState());
        check(hang(level, founder, origin, BuildingType.TOWN_HALL), "the token could not be hung");
        BlockPos token = tokenAt(origin);
        check(VillageStore.at(level, token).isEmpty(), "an unfinished town hall founded a village");
        check(!level.getBlockState(token).getValue(StructureTokenBlock.VALID), "the token is not red");
        level.setBlockAndUpdate(origin.offset(2, 1, 1), Blocks.CHEST.defaultBlockState());
        use(level, founder, token);
        Village village = VillageStore.at(level, token).orElseThrow();
        check(village.role(founder.getUUID()) == Village.Role.OWNER, "the founder is not the owner");
        check(village.buildings().size() == 1 && village.buildings().get(0).valid(), "town hall not recorded");
        check(level.getBlockState(token).getValue(StructureTokenBlock.VALID), "the token stayed red");

        command(visitor, token, "villagesim village rename Stolen");
        check(VillageStore.at(level, token).orElseThrow().name().equals(village.name()), "a visitor renamed");
        command(founder, token, "villagesim village rename Oakford");
        check(VillageStore.at(level, token).orElseThrow().name().equals("Oakford"), "the owner could not rename");

        professionToken(helper, level, founder, visitor, token);
        money(level, founder, visitor, token);

        level.setBlockAndUpdate(home.offset(1, 1, 1), redBed().defaultBlockState()
                .setValue(BedBlock.PART, BedPart.HEAD));
        check(!hang(level, visitor, home, BuildingType.HOME), "a visitor added a building");
        level.setBlockAndUpdate(tokenAt(home), Blocks.AIR.defaultBlockState());
        check(hang(level, founder, home, BuildingType.HOME), "the owner could not add a home");
        BlockPos homeToken = tokenAt(home);
        check(building(level, homeToken).valid(), "the home is not valid");

        BlockPos roof = home.offset(2, 3, 2);
        level.setBlockAndUpdate(roof, Blocks.AIR.defaultBlockState());
        use(level, founder, homeToken);
        check(!level.getBlockState(homeToken).getValue(StructureTokenBlock.VALID), "a room with a hole counted");
        level.setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
        use(level, founder, homeToken);
        check(building(level, homeToken).valid(), "the repaired home is not valid");

        visitor.gameMode.destroyBlock(homeToken);
        check(!level.getBlockState(homeToken).isAir(), "a visitor took a token");
        check(Block.getDrops(level.getBlockState(homeToken), level, homeToken, null).size() == 1, "no drop");
        for (BuildingType type : BuildingType.values()) {
            check(hasRecipe(level, type.id() + "_token"), "a token recipe did not load");
        }
        for (String piece : java.util.List.of("notice_board", "village_ledger", "street_lamp", "bench")) {
            check(hasRecipe(level, piece), "no recipe for " + piece);
        }
        level.setBlockAndUpdate(home.offset(2, 1, 0), Blocks.AIR.defaultBlockState());
        use(level, founder, homeToken);
        check(!level.getBlockState(homeToken).getValue(StructureTokenBlock.VALID), "a home with no door counted");
        level.setBlockAndUpdate(tokenAt(home).south(), Blocks.AIR.defaultBlockState());
        check(level.getBlockState(homeToken).isAir(), "the token stayed without its wall");
        founder.gameMode.destroyBlock(token);
        check(level.getBlockState(token).isAir() && VillageStore.find(level.getServer(), village.id())
                .orElseThrow().buildings().stream().noneMatch(b -> b.token().equals(token)), "token not removed");

        VillageStore.remove(level.getServer(), village.id());
        helper.succeed();
    }

    /** Giving a job: who may, what changes, and that the recipe loaded. */
    private static void professionToken(GameTestHelper helper, ServerLevel level, FakePlayer owner,
            FakePlayer visitor, BlockPos inVillage) {
        VillagerEntity villager = helper.spawnWithNoFreeWill(ModEntities.VILLAGER.get(), new BlockPos(1, 1, 0));
        check(!JobService.assign(villager, JobType.FARMER, owner.getUUID(), false).assigned(),
                "a job was given outside a village");
        BlockPos home = villager.blockPosition();
        villager.setPos(Vec3.atBottomCenterOf(inVillage));
        check(!JobService.assign(villager, JobType.FARMER, visitor.getUUID(), false).assigned(),
                "a visitor gave a job");
        String face = villager.outfit().pieces().get(Slot.SKIN);
        check(JobService.assign(villager, JobType.FARMER, owner.getUUID(), false).assigned(), "no job given");
        check(villager.job().equals(Optional.of(JobType.FARMER)), "the job was not kept");
        check("straw".equals(villager.outfit().pieces().get(Slot.HAT)), "a farmer has no straw hat");
        check(Objects.equals(face, villager.outfit().pieces().get(Slot.SKIN)), "the face changed with the job");
        for (JobType job : JobType.values()) {
            check(Profession.of(job).isPresent(), "a job definition did not load");
            check(hasRecipe(level, job.id() + "_token"), "a profession token recipe did not load");
        }
        villager.discard();
        villager.setPos(Vec3.atBottomCenterOf(home));
    }

    /** Deposits and withdrawals through the commands: nobody else's money, and never below zero. */
    private static void money(ServerLevel level, FakePlayer owner, FakePlayer visitor, BlockPos inVillage) {
        var server = level.getServer();
        long start = VillageStore.at(level, inVillage).orElseThrow().treasury();
        long wallet = WalletStore.balance(server, owner.getUUID()).orElseThrow();
        WalletStore.add(server, owner.getUUID(), 20);
        command(owner, inVillage, "villagesim village treasury deposit 15");
        command(owner, inVillage, "villagesim village treasury deposit 1000000");
        command(visitor, inVillage, "villagesim village treasury withdraw 5");
        command(owner, inVillage, "villagesim village treasury withdraw 4");
        command(owner, inVillage, "villagesim village treasury withdraw 1000000");
        check(VillageStore.at(level, inVillage).orElseThrow().treasury() == start + 11, "wrong treasury");
        check(WalletStore.balance(server, owner.getUUID()).orElseThrow() == wallet + 9, "wrong wallet");
        WalletStore.add(server, owner.getUUID(), -9);
        // A stranger may borrow up to 50, and pays it back from the wallet.
        long before = WalletStore.balance(server, visitor.getUUID()).orElseThrow();
        long held = VillageStore.at(level, inVillage).orElseThrow().treasury();
        command(visitor, inVillage, "villagesim village loan take 51");
        command(visitor, inVillage, "villagesim village loan take 30");
        check(WalletStore.balance(server, visitor.getUUID()).orElseThrow() == before + 30, "no loan, or too large");
        command(visitor, inVillage, "villagesim village loan repay 100");
        Village after = VillageStore.at(level, inVillage).orElseThrow();
        check(after.loans().isEmpty() && after.treasury() == held
                && WalletStore.balance(server, visitor.getUUID()).orElseThrow() == before, "not repaid");
    }

    private static Block redBed() {
        //? if >=26.1 {
        /*return Blocks.BED.pick(DyeColor.RED);
        *///?} else {
        return Blocks.RED_BED;
        //?}
    }

    /** A closed stone room of 5x5 outside and 3x2x3 inside, with a door in its north wall and a torch. */
    private static void room(ServerLevel level, BlockPos origin) {
        for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(4, 3, 4))) {
            boolean shell = pos.getX() == origin.getX() || pos.getX() == origin.getX() + 4
                    || pos.getY() == origin.getY() || pos.getY() == origin.getY() + 3
                    || pos.getZ() == origin.getZ() || pos.getZ() == origin.getZ() + 4;
            level.setBlockAndUpdate(pos, (shell ? Blocks.STONE : Blocks.AIR).defaultBlockState());
        }
        // Rooms of 3x3 floor; the town hall needs more, so it gets a longer one below.
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(1, 0, 4), origin.offset(3, 3, 7))) {
            boolean shell = pos.getY() == origin.getY() || pos.getY() == origin.getY() + 3
                    || pos.getZ() == origin.getZ() + 7;
            level.setBlockAndUpdate(pos, (shell ? Blocks.STONE : Blocks.AIR).defaultBlockState());
        }
        for (int z = 4; z <= 7; z++) {
            for (int y = 1; y <= 2; y++) {
                level.setBlockAndUpdate(origin.offset(0, y, z), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(origin.offset(4, y, z), Blocks.STONE.defaultBlockState());
            }
        }
        BlockState door = Blocks.OAK_DOOR.defaultBlockState();
        level.setBlock(origin.offset(2, 1, 0), door, Block.UPDATE_CLIENTS);
        level.setBlock(origin.offset(2, 2, 0), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER),
                Block.UPDATE_CLIENTS);
        level.setBlockAndUpdate(origin.offset(3, 1, 3), Blocks.TORCH.defaultBlockState());
    }

    /** Outside, beside the door, on the north wall. */
    private static BlockPos tokenAt(BlockPos origin) {
        return origin.offset(1, 2, -1);
    }

    /** Whether a token is there after the player tried to hang it. */
    private static boolean hang(ServerLevel level, FakePlayer player, BlockPos origin, BuildingType type) {
        BlockPos wall = tokenAt(origin).south();
        player.setPos(Vec3.atCenterOf(tokenAt(origin).north()));
        ItemStack stack = new ItemStack(ModBlocks.token(type));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(wall), Direction.NORTH, wall, false)));
        return StructureTokenBlock.is(level.getBlockState(tokenAt(origin)), type);
    }

    private static void use(ServerLevel level, FakePlayer player, BlockPos token) {
        level.getBlockState(token).useWithoutItem(level, player,
                new BlockHitResult(Vec3.atCenterOf(token), Direction.NORTH, token, false));
    }

    private static Building building(ServerLevel level, BlockPos token) {
        return VillageStore.all(level).stream().flatMap(village -> village.buildings().stream())
                .filter(building -> building.token().equals(token)).findFirst().orElseThrow();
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

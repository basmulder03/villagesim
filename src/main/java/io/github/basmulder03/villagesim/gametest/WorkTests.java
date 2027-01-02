package io.github.basmulder03.villagesim.gametest;

import io.github.basmulder03.villagesim.building.Building;
import io.github.basmulder03.villagesim.building.Blueprint;
import io.github.basmulder03.villagesim.building.BuildingType;
import io.github.basmulder03.villagesim.community.Community;
import java.util.ArrayList;
import io.github.basmulder03.villagesim.block.StructureTokenBlock;
import io.github.basmulder03.villagesim.registry.ModBlocks;
import io.github.basmulder03.villagesim.job.JobType;
import io.github.basmulder03.villagesim.life.Families;
import io.github.basmulder03.villagesim.registry.Made;
import io.github.basmulder03.villagesim.path.Routes;
import io.github.basmulder03.villagesim.raid.RaidRules;
import io.github.basmulder03.villagesim.raid.Raids;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import io.github.basmulder03.villagesim.registry.ModEntities;
import io.github.basmulder03.villagesim.village.Claims;
import io.github.basmulder03.villagesim.village.Milestones;
import io.github.basmulder03.villagesim.village.Progress;
import io.github.basmulder03.villagesim.village.Economy;
import io.github.basmulder03.villagesim.village.Housing;
import io.github.basmulder03.villagesim.work.Trade;
import io.github.basmulder03.villagesim.wear.Wear;
import io.github.basmulder03.villagesim.village.Reputation;
import io.github.basmulder03.villagesim.village.Site;
import io.github.basmulder03.villagesim.work.Builds;
import io.github.basmulder03.villagesim.work.MinePlan;
import io.github.basmulder03.villagesim.work.Mining;
import io.github.basmulder03.villagesim.work.Offline;
import io.github.basmulder03.villagesim.village.History;
import java.util.Map;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;
import io.github.basmulder03.villagesim.village.data.WalletStore;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import io.github.basmulder03.villagesim.work.MealRequest;
import io.github.basmulder03.villagesim.work.Requests;
import io.github.basmulder03.villagesim.work.Task;
import io.github.basmulder03.villagesim.work.Tasks;
import io.github.basmulder03.villagesim.work.WorkGoal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
//? if >=26.1 {
/*import net.minecraft.world.entity.EntityTypes;
*///?} else {
import net.minecraft.world.entity.EntityType;
//?}

/**
 * One test per job. Each runs its tasks directly, without waiting for the walk, in a small scene above the test:
 * a floor, a storage chest and the worker. Everything happens in one tick and is removed again.
 */
final class WorkTests {
    private record Scene(ServerLevel level, BlockPos floor, ChestBlockEntity chest, VillagerEntity worker,
            Village village) {
        Optional<Task> task() {
            return Tasks.find(worker, Set.of(), true);
        }

        /** Does whatever there is to do, and returns the names of the tasks. */
        List<String> work() {
            var done = new java.util.ArrayList<String>();
            for (int i = 0; i < 8; i++) {
                Optional<Task> task = task();
                if (task.isEmpty()) {
                    break;
                }
                done.add(task.get().name());
                task.get().finish().run();
            }
            return done;
        }

        int stored(Item item) {
            return chest.countItem(item);
        }

        void end() {
            worker.discard();
            chest.clearContent();
            VillageStore.remove(level.getServer(), village.id());
            BlockPos.betweenClosed(floor.offset(-4, 0, -4), floor.offset(4, 8, 4))
                    .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            helperCleanup(level, floor);
        }
    }

    private WorkTests() {
    }

    private static void helperCleanup(ServerLevel level, BlockPos floor) {
        level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(floor).inflate(8))
                .forEach(ItemEntity::discard);
    }

    static void farmer(GameTestHelper helper) {
        Scene scene = scene(helper, 20, JobType.FARMER);
        BlockPos crop = scene.floor().offset(2, 1, 0);
        scene.level().setBlockAndUpdate(crop.below(), Blocks.FARMLAND.defaultBlockState());
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        scene.level().setBlockAndUpdate(crop, wheat.getStateForAge(wheat.getMaxAge()));
        // A novice takes the iron hoe and leaves the diamond one.
        scene.chest().setItem(10, new ItemStack(Items.DIAMOND_HOE));
        scene.chest().setItem(11, new ItemStack(Items.IRON_HOE));
        List<String> done = scene.work();
        check(done.equals(List.of("equip", "harvest", "deliver")), "farmer did " + done);
        var hoe = scene.worker().tool();
        check(hoe.is(Items.IRON_HOE) && hoe.getDamageValue() == 1, "the farmer's tool is " + hoe + ", unworn");
        check(scene.stored(Items.DIAMOND_HOE) == 1, "a novice took the diamond hoe");
        check(scene.level().getBlockState(crop).equals(wheat.getStateForAge(0)), "the field was not replanted");
        check(scene.stored(Items.WHEAT) == 1, "no wheat in storage");
        check(scene.worker().getInventory().isEmpty(), "the farmer kept something");
        new WorkGoal(scene.worker()).tick(); // must cope with having no task
        check(Made.is(scene.chest().getItem(0)), "the harvest is not marked as villager-made");
        scene.end();
        helper.succeed();
    }

    static void lumberjack(GameTestHelper helper) {
        Scene scene = scene(helper, 30, JobType.LUMBERJACK);
        ServerLevel level = scene.level();
        BlockPos base = scene.floor().offset(2, 1, 0);
        level.setBlockAndUpdate(base.below(), Blocks.DIRT.defaultBlockState());
        for (int y = 0; y < 3; y++) {
            level.setBlockAndUpdate(base.above(y), Blocks.OAK_LOG.defaultBlockState());
        }
        check(scene.task().isEmpty(), "a bare pillar of logs was taken for a tree");
        level.setBlockAndUpdate(base.above(3),
                Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, false));
        level.setBlockAndUpdate(base.east(), Blocks.OAK_PLANKS.defaultBlockState());
        check(scene.task().isEmpty(), "logs against planks were taken for a tree");
        level.setBlockAndUpdate(base.east(), Blocks.AIR.defaultBlockState());
        List<String> done = scene.work();
        // Then makes a wooden axe out of one of the logs.
        check(done.equals(List.of("chop", "deliver", "craft")), "lumberjack did " + done);
        check(scene.worker().tool().is(Items.WOODEN_AXE), "no wooden axe was made");
        check(level.getBlockState(base).is(Blocks.OAK_SAPLING), "no sapling planted");
        check(scene.stored(Items.OAK_LOG) == 2, "the logs are not in storage");
        scene.end();
        helper.succeed();
    }

    static void cook(GameTestHelper helper) {
        Scene scene = scene(helper, 40, JobType.COOK);
        check(scene.task().isEmpty(), "cooked from an empty chest");
        scene.chest().setItem(0, new ItemStack(Items.WHEAT, 7));
        List<String> done = scene.work();
        check(done.equals(List.of("cook", "cook")), "cook did " + done);
        check(scene.stored(Items.BREAD) == 2 && scene.stored(Items.WHEAT) == 1, "wrong amounts after cooking");
        scene.end();
        helper.succeed();
    }

    static void courier(GameTestHelper helper) {
        Scene scene = scene(helper, 50, JobType.COURIER);
        ServerLevel level = scene.level();
        BlockPos at = scene.floor().offset(2, 1, 0);
        ItemEntity item = new ItemEntity(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5,
                new ItemStack(Items.APPLE, 4));
        level.addFreshEntity(item);
        check(scene.task().isEmpty(), "took an item that was only just dropped");
        item.makeFakeItem(); // makes it old
        List<String> done = scene.work();
        check(done.equals(List.of("collect", "deliver")), "courier did " + done);
        check(!item.isAlive() && scene.stored(Items.APPLE) == 4, "the apples are not in storage");
        scene.end();
        helper.succeed();
    }

    static void guard(GameTestHelper helper) {
        Scene scene = scene(helper, 60, JobType.GUARD);
        //? if >=26.1 {
        /*Monster zombie = (Monster) EntityTypes.ZOMBIE.create(scene.level(),
                net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        *///?} else {
        Monster zombie = EntityType.ZOMBIE.create(scene.level());
        //?}
        BlockPos at = scene.floor().offset(2, 1, 0);
        zombie.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        scene.level().addFreshEntity(zombie);
        float before = zombie.getHealth();
        Task task = scene.task().orElseThrow();
        task.finish().run();
        check(task.name().equals("fight") && zombie.getHealth() < before, "the zombie was not hit");
        zombie.discard();
        check(!task.there().getAsBoolean(), "the fight went on without an enemy");
        archer(scene);
        scene.end();
        helper.succeed();
    }

    /** Specialising keeps the experience; an archer shoots from a distance and a knight is tougher. */
    private static void archer(Scene scene) {
        VillagerEntity worker = scene.worker();
        worker.addExperience(400);
        worker.setJob(JobType.ARCHER);
        check(worker.skillLevel() >= 2, "specialising lost the experience");
        worker.setTool(new ItemStack(Items.BOW));
        worker.setAmmo(new ItemStack(Items.ARROW, 2));
        //? if >=26.1 {
        /*Monster far = (Monster) EntityTypes.ZOMBIE.create(scene.level(),
                net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        *///?} else {
        Monster far = EntityType.ZOMBIE.create(scene.level());
        //?}
        BlockPos at = scene.floor().offset(4, 1, 0);
        far.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        scene.level().addFreshEntity(far);
        Task shot = scene.task().orElseThrow();
        check(shot.name().equals("shoot") && shot.reach() > 4, "the archer did " + shot.name());
        shot.finish().run();
        check(worker.tool().getDamageValue() == 1, "the bow did not wear");
        check(worker.ammo().getCount() == 1, "the arrow was not used up");
        var arrows = scene.level().getEntitiesOfClass(net.minecraft.world.entity.Entity.class,
                new net.minecraft.world.phys.AABB(scene.floor()).inflate(8),
                entity -> entity.getType().getDescriptionId().endsWith(".arrow"));
        check(arrows.size() == 1, "no arrow was shot");
        arrows.forEach(net.minecraft.world.entity.Entity::discard);
        far.discard();
        worker.setJob(JobType.KNIGHT);
        check(worker.getMaxHealth() == 30 && worker.getArmorValue() == 8, "a knight is no tougher");
        worker.setJob(JobType.FARMER);
        check(worker.skillLevel() == 0 && worker.getMaxHealth() == 20, "another branch kept the guard's strength");
    }

    static void raid(GameTestHelper helper) {
        // Only its own chunk is claimed, so the raiders arrive where they can be found.
        Scene scene = scene(helper, 130, JobType.GUARD, 0);
        ServerLevel level = scene.level();
        int came = Raids.start(level, scene.village(), RaidRules.Kind.UNDEAD);
        check(came >= 1 && Raids.raiders(level).size() == came, "no raiders came: " + came);
        Village raided = VillageStore.find(level.getServer(), scene.village().id()).orElseThrow();
        check(raided.history().raided() == WorkGoal.time(level) / History.DAY, "the raid was not noted");
        // A raider out of the guard's reach and sight still draws the guard.
        var raider = Raids.raiders(level).getFirst();
        BlockPos behind = scene.floor().offset(4, 1, 0);
        level.setBlockAndUpdate(behind.west(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(behind.west().above(), Blocks.STONE.defaultBlockState());
        raider.setPos(Vec3.atBottomCenterOf(behind));
        String task = scene.task().orElseThrow().name();
        check(task.equals("fight"), "the guard did " + task);
        Raids.end(level);
        check(Raids.raiders(level).isEmpty(), "raiders stayed");
        Raids.start(level, scene.village(), RaidRules.Kind.NECROMANCER);
        int before = Raids.raiders(level).size();
        Raids.raise(level);
        check(Raids.raiders(level).size() == before + 1, "the necromancer raised no dead");
        Raids.end(level);
        scene.end();
        helper.succeed();
    }

    /** A blacksmith forges a stone hoe for a farmer, who swaps the wooden one for it. */
    static void smith(GameTestHelper helper) {
        Scene scene = scene(helper, 140, JobType.BLACKSMITH);
        VillagerEntity farmer = new VillagerEntity(ModEntities.VILLAGER.get(), scene.level());
        farmer.setPos(scene.worker().position());
        farmer.setNoGravity(true);
        scene.level().addFreshEntity(farmer);
        farmer.setJob(JobType.FARMER);
        farmer.setTool(new ItemStack(Items.WOODEN_HOE));
        scene.chest().setItem(0, new ItemStack(Items.COBBLESTONE, 2));
        scene.chest().setItem(1, new ItemStack(Items.IRON_INGOT, 2));
        scene.chest().setItem(2, new ItemStack(Items.OAK_PLANKS, 1));
        List<String> done = scene.work();
        // A novice smith cannot forge iron yet.
        check(done.equals(List.of("forge")), "smith did " + done);
        check(scene.stored(Items.STONE_HOE) == 1 && scene.stored(Items.IRON_INGOT) == 2
                && scene.stored(Items.COBBLESTONE) == 0, "wrong materials were used");
        Tasks.find(farmer, Set.of(), true).orElseThrow().finish().run();
        check(farmer.tool().is(Items.STONE_HOE) && scene.stored(Items.WOODEN_HOE) == 1, "the hoes were not swapped");
        farmer.discard();
        scene.end();
        helper.succeed();
    }

    /** Four unguarded villagers, away over many raid nights: one dies, no more. */
    static void raidUnwatched(GameTestHelper helper) {
        Scene scene = scene(helper, 150, JobType.FARMER);
        ServerLevel level = scene.level();
        var villagers = new java.util.ArrayList<>(java.util.List.of(scene.worker()));
        for (int i = 0; i < 3; i++) {
            VillagerEntity other = new VillagerEntity(ModEntities.VILLAGER.get(), level);
            other.setPos(scene.worker().position());
            other.setNoGravity(true);
            level.addFreshEntity(other);
            villagers.add(other);
        }
        long before = scene.village().treasury();
        // The test world may be too young for a raid night; the sums are unit tested.
        Raids.Toll toll = Raids.unwatched(level, scene.village(), villagers, 100000);
        long treasury = VillageStore.find(level.getServer(), scene.village().id()).orElseThrow().treasury();
        check(toll.coins() == before - treasury, "the treasury does not match " + toll);
        check(toll.deaths() <= 1 && villagers.stream().filter(VillagerEntity::isAlive).count() == 4 - toll.deaths(),
                "too many died " + toll);
        villagers.forEach(VillagerEntity::discard);
        scene.end();
        helper.succeed();
    }

    /** A couple with a bed to spare and food in storage has a child, who grows up. */
    static void children(GameTestHelper helper) {
        Scene scene = scene(helper, 160, JobType.FARMER);
        ServerLevel level = scene.level();
        BlockPos token = scene.floor().offset(2, 2, 2);
        BlockPos from = scene.floor().offset(0, 1, 2);
        for (int x = 0; x < 3; x++) {
            level.setBlock(from.offset(x, 0, 0), redBed().defaultBlockState()
                    .setValue(BedBlock.PART, BedPart.HEAD), Block.UPDATE_CLIENTS);
        }
        Village village = scene.village().withBuildings(java.util.List.of(scene.village().buildings().getFirst(),
                new Building(BuildingType.HOME.id(), token, from, from.offset(2, 1, 0), true)));
        VillageStore.save(level.getServer(), village);
        VillagerEntity mother = scene.worker();
        VillagerEntity father = new VillagerEntity(ModEntities.VILLAGER.get(), level);
        father.setPos(mother.position());
        father.setNoGravity(true);
        level.addFreshEntity(father);
        mother.setFemale(true);
        father.setFemale(false);
        mother.setHome(token);
        father.setHome(token);
        check(Families.births(level, village, 1).isEmpty(), "a child was born to a village without food");
        scene.chest().setItem(0, new ItemStack(Items.BREAD, 1));
        var born = Families.births(level, village, 1);
        check(born.size() == 1, "no child");
        VillagerEntity child = born.getFirst();
        check(child.isBaby() && child.isChildOf(mother) && child.isChildOf(father), "not their child");
        check(Families.births(level, village, 1).isEmpty(), "more children than beds");
        child.live(History.DAY * 3);
        check(!child.isBaby() && child.age() == 3, "the child did not grow up");
        child.live(History.DAY * 300);
        check(!child.isAlive(), "nobody dies of old age");
        child.discard();
        father.discard();
        for (int x = 0; x < 3; x++) {
            level.removeBlock(from.offset(x, 0, 0), false);
        }
        scene.end();
        helper.succeed();
    }

    /** A death: the child mourns, the church digs a grave, and the priest consoles. */
    static void death(GameTestHelper helper) {
        Scene scene = scene(helper, 170, JobType.PRIEST);
        ServerLevel level = scene.level();
        BlockPos token = scene.floor().offset(3, 2, -3);
        level.setBlock(token, ModBlocks.token(BuildingType.CHURCH).defaultBlockState()
                .setValue(StructureTokenBlock.FACING, Direction.SOUTH), Block.UPDATE_CLIENTS);
        BlockPos hall = scene.floor().offset(-4, 1, -4);
        VillageStore.save(level.getServer(), scene.village().withBuildings(java.util.List.of(
                scene.village().buildings().getFirst(),
                new Building(BuildingType.CHURCH.id(), token, hall, hall, true))));
        VillagerEntity parent = new VillagerEntity(ModEntities.VILLAGER.get(), level);
        VillagerEntity child = new VillagerEntity(ModEntities.VILLAGER.get(), level);
        for (VillagerEntity villager : java.util.List.of(parent, child)) {
            villager.setPos(scene.worker().position());
            villager.setNoGravity(true);
            level.addFreshEntity(villager);
        }
        child.setParents(parent.getUUID(), parent.getUUID());
        check(scene.task().isEmpty(), "consoled before anyone died");
        parent.die(level.damageSources().genericKill());
        check(child.isGrieving(), "the child does not mourn");
        check(BlockPos.betweenClosedStream(scene.floor().offset(-4, 1, -4), scene.floor().offset(4, 1, 4))
                .anyMatch(pos -> level.getBlockState(pos).is(Blocks.SPRUCE_SIGN)), "no grave");
        check(scene.work().equals(java.util.List.of("console")), "the priest did not console");
        check(!child.isGrieving(), "still mourning");
        parent.discard();
        child.discard();
        BlockPos.betweenClosed(scene.floor().offset(-4, 1, -4), scene.floor().offset(4, 2, 4))
                .forEach(pos -> level.removeBlock(pos, false));
        scene.end();
        helper.succeed();
    }

    /** A jobless villager learns while a teacher works, and an apprentice learns faster beside a master. */
    static void school(GameTestHelper helper) {
        Scene scene = scene(helper, 180, JobType.TEACHER);
        ServerLevel level = scene.level();
        BlockPos room = scene.floor().offset(1, 1, 1);
        VillageStore.save(level.getServer(), scene.village().withBuildings(java.util.List.of(
                scene.village().buildings().getFirst(),
                new Building(BuildingType.SCHOOL.id(), room, room, room, true))));
        VillagerEntity pupil = new VillagerEntity(ModEntities.VILLAGER.get(), level);
        pupil.setPos(scene.worker().position());
        pupil.setNoGravity(true);
        level.addFreshEntity(pupil);
        // The test world's clock is at morning or not; lessons are only given by day.
        check(!pupil.isSchooled(), "born schooled");
        pupil.study(6000);
        check(pupil.isSchooled(), "lessons did not count");
        check(scene.task().map(task -> task.name().equals("teach")).orElse(false), "the teacher does not teach");
        scene.worker().addExperience(900);
        pupil.setJob(JobType.TEACHER);
        pupil.addExperience(50);
        check(pupil.skillLevel() == 1, "the apprentice learnt no faster beside a master");
        pupil.discard();
        scene.end();
        helper.succeed();
    }

    /** A milestone gives the village a point, and every advancement file loads. */
    static void milestones(GameTestHelper helper) {
        Scene scene = scene(helper, 190, JobType.FARMER);
        ServerLevel level = scene.level();
        Village village = scene.village().withTransaction(5000, "test", "");
        VillageStore.save(level.getServer(), village);
        Milestones.check(level, village);
        Village after = VillageStore.find(level.getServer(), village.id()).orElseThrow();
        check(after.progress().milestones().contains("rich") && after.progress().points() >= 1,
                "no point for " + after.progress());
        for (Progress.Milestone milestone : Progress.Milestone.values()) {
            //? if >=26.1 {
            /*var id = net.minecraft.resources.Identifier.fromNamespaceAndPath("villagesim",
                    "village/" + milestone.id());
            *///?} else {
            var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("villagesim",
                    "village/" + milestone.id());
            //?}
            check(level.getServer().getAdvancements().get(id) != null, "no advancement " + milestone.id());
        }
        scene.end();
        helper.succeed();
    }

    /** Paper in storage becomes one map of the village, with the ground drawn on it. */
    static void cartographer(GameTestHelper helper) {
        Scene scene = scene(helper, 200, JobType.CARTOGRAPHER);
        scene.chest().setItem(0, new ItemStack(Items.PAPER, 2));
        check(scene.work().equals(java.util.List.of("draw map")), "no single map was drawn");
        check(scene.stored(Items.FILLED_MAP) == 1 && scene.stored(Items.PAPER) == 1, "wrong things in storage");
        ItemStack map = ItemStack.EMPTY;
        for (int slot = 0; slot < scene.chest().getContainerSize(); slot++) {
            if (scene.chest().getItem(slot).is(Items.FILLED_MAP)) {
                map = scene.chest().getItem(slot);
            }
        }
        byte[] colors = MapItem.getSavedData(map, scene.level()).colors;
        boolean drawn = false;
        for (byte color : colors) {
            drawn |= color != 0;
        }
        check(drawn, "the map is blank");
        scene.end();
        helper.succeed();
    }

    /** A fetched building can be ordered; one with a command block in it cannot. */
    static void community(GameTestHelper helper) {
        try {
            java.nio.file.Path folder = java.nio.file.Files.createTempDirectory("community");
            java.nio.file.Files.writeString(folder.resolve("hut.json"),
                    "{\"palette\":{\"P\":\"minecraft:oak_planks\"},\"levels\":[[[\"PP\"]]]}");
            java.nio.file.Files.writeString(folder.resolve("trap.json"),
                    "{\"palette\":{\"C\":\"minecraft:command_block\"},\"levels\":[[[\"C\"]]]}");
            Community.load(folder);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        check(Blueprint.byName("hut") != null, "the fetched building is missing");
        check(Blueprint.byName("trap") == null, "a command block was let in");
        check(Blueprint.byName("house") != null, "the datapack buildings are gone");
        Blueprint.community(java.util.Map.of());
        helper.succeed();
    }

    /** Lapis and plain gear in storage become an enchanted tool; only graduates may do it. */
    static void enchanter(GameTestHelper helper) {
        Scene scene = scene(helper, 210, JobType.ENCHANTER);
        scene.chest().setItem(0, new ItemStack(Items.IRON_PICKAXE));
        check(scene.task().isEmpty(), "enchanted without lapis");
        scene.chest().setItem(1, new ItemStack(Items.LAPIS_LAZULI, 4));
        check(scene.work().equals(java.util.List.of("enchant")), "nothing was enchanted, or more than once");
        check(scene.chest().getItem(0).isEnchanted(), "the pickaxe has no enchantment");
        check(scene.stored(Items.LAPIS_LAZULI) == 1, "wrong lapis left");
        VillagerEntity pupil = scene.worker();
        check(!pupil.isGraduated(), "born a graduate");
        pupil.study(18000);
        check(pupil.isGraduated() && pupil.isSchooled(), "lessons did not count");
        scene.end();
        helper.succeed();
    }

    static void meals(GameTestHelper helper) {
        Scene scene = scene(helper, 70, JobType.COURIER);
        VillagerEntity guest = new VillagerEntity(ModEntities.VILLAGER.get(), scene.level());
        BlockPos at = scene.floor().offset(2, 1, 0);
        guest.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        guest.setNoGravity(true);
        scene.level().addFreshEntity(guest);
        guest.setSinceMeal(VillagerEntity.HUNGRY_AFTER);
        check(Requests.status(scene.level(), scene.village()) == MealRequest.ASK_PLAYER, "nobody to ask");
        scene.chest().setItem(0, new ItemStack(Items.BREAD, 2));
        check(Requests.status(scene.level(), scene.village()) == MealRequest.DELIVER, "stored bread unused");
        // Payday, then a paid meal.
        guest.setJob(JobType.FARMER);
        check(Economy.paySalary(guest) && guest.coins() == 9, "no salary was paid, or no tax taken");
        List<String> done = scene.work();
        check(done.equals(List.of("fetch meal", "serve")), "courier did " + done);
        Village paid = VillageStore.find(scene.level().getServer(), scene.village().id()).orElseThrow();
        check(guest.coins() == 9 - Economy.MEAL_PRICE
                && paid.treasury() == Village.STARTING_TREASURY - 9 + Economy.MEAL_PRICE && paid.log().size() == 3,
                "the money does not add up");
        var server = scene.level().getServer();
        java.util.UUID player = java.util.UUID.randomUUID();
        check(WalletStore.add(server, player, 5) && !WalletStore.add(server, player, -6)
                && WalletStore.balance(server, player).equals(Optional.of(5L)), "the wallet does not add up");
        check(!guest.isHungry() && scene.stored(Items.BREAD) == 1, "the guest was not fed");
        // With no courier on duty the villager goes itself.
        scene.worker().discard();
        guest.setSinceMeal(VillagerEntity.HUNGRY_AFTER);
        Task own = Tasks.find(guest, Set.of(), false).orElseThrow();
        own.finish().run();
        check(!guest.isHungry() && scene.stored(Items.BREAD) == 0, "the villager did not fetch a meal");
        // Hurting a villager costs standing with the village, through the damage event.
        var attacker = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(scene.level());
        //? if >=26.1 {
        /*guest.hurtServer(scene.level(), scene.level().damageSources().playerAttack(attacker), 1);
        *///?} else {
        guest.hurt(scene.level().damageSources().playerAttack(attacker), 1);
        //?}
        Village after = VillageStore.at(scene.level(), guest.blockPosition()).orElseThrow();
        check(Reputation.of(after, attacker.getUUID()) == Reputation.HURT, "hurting cost nothing");
        guest.discard();
        scene.end();
        helper.succeed();
    }

    static void trade(GameTestHelper helper) {
        Scene scene = scene(helper, 80, JobType.COURIER);
        ServerLevel level = scene.level();
        scene.worker().discard();
        // A home with one bed, let to one of two villagers, who pays rent from then on.
        BlockPos bed = scene.floor().offset(2, 1, 2);
        level.setBlock(bed, redBed().defaultBlockState().setValue(BedBlock.PART, BedPart.HEAD),
                Block.UPDATE_CLIENTS);
        Village village = scene.village().withBuildings(List.of(scene.village().buildings().get(0),
                new Building(BuildingType.HOME.id(), bed.north(), bed, bed, true)));
        VillageStore.save(level.getServer(), village);
        VillagerEntity first = new VillagerEntity(ModEntities.VILLAGER.get(), level);
        VillagerEntity second = new VillagerEntity(ModEntities.VILLAGER.get(), level);
        Housing.assign(level, village, List.of(first, second));
        check(first.home().isPresent() && second.home().isEmpty(), "one bed, one resident");
        first.setPos(Vec3.atBottomCenterOf(scene.floor().above()));
        first.setJob(JobType.FARMER);
        check(Economy.paySalary(first) && first.coins() == 9 - Economy.RENT, "no rent was paid");
        // An empty treasury: the salary stays owed, and is paid once there is money.
        Village poor = VillageStore.find(level.getServer(), village.id()).orElseThrow();
        VillageStore.save(level.getServer(), poor.withTransaction(-poor.treasury(), "withdrawal", "test"));
        int coins = first.coins();
        Economy.paySalary(first);
        check(first.owed() == 10 && first.coins() == Math.max(0, coins - Economy.RENT), "the salary was not owed");
        VillageStore.save(level.getServer(), VillageStore.find(level.getServer(), village.id()).orElseThrow()
                .withTransaction(100, "deposit", "test"));
        coins = first.coins();
        Economy.settle(first);
        check(first.owed() == 0 && first.coins() == coins + 9, "the debt was not paid off");
        // The merchant buys only what is above the keep amount.
        village = VillageStore.find(level.getServer(), village.id()).orElseThrow().withKeep("minecraft:wheat", 10);
        VillageStore.save(level.getServer(), village);
        scene.chest().setItem(0, Made.mark(new ItemStack(Items.WHEAT, 23)));
        long before = village.treasury();
        VillagerEntity merchant = Trade.arrive(level, village).orElseThrow();
        check(merchant.isMerchant() && Requests.hungry(level, village).isEmpty(), "not a merchant");
        Task task = Tasks.find(merchant, Set.of(), false).orElseThrow();
        task.finish().run();
        check(scene.stored(Items.WHEAT) == 11, "sold the wrong amount");
        check(VillageStore.find(level.getServer(), village.id()).orElseThrow().treasury() == before + 3,
                "the treasury was not paid");
        check(Tasks.find(merchant, Set.of(), false).isEmpty(), "still trading");
        merchant.discard();
        level.removeBlock(bed, false);
        // A player's own stock is not for sale.
        scene.chest().setItem(20, new ItemStack(Items.APPLE, 64));
        Trade.sell(scene.level(), VillageStore.find(scene.level().getServer(), scene.village().id()).orElseThrow());
        check(scene.chest().countItem(Items.APPLE) == 64, "unmarked goods were sold");
        // Off work with wages, a villager buys surplus at the market: price and tax to the treasury.
        var server = scene.level().getServer();
        Village now = VillageStore.find(server, scene.village().id()).orElseThrow();
        BlockPos stall = scene.floor().above();
        List<Building> buildings = new ArrayList<>(now.buildings());
        buildings.add(new Building(BuildingType.MARKET.id(), stall, stall, stall, true));
        VillageStore.save(server, now.withBuildings(buildings));
        scene.chest().setItem(21, Made.mark(new ItemStack(Items.WHEAT, 64)));
        VillagerEntity shopper = scene.worker();
        shopper.addCoins(10);
        long takings = VillageStore.find(server, now.id()).orElseThrow().treasury();
        int wheat = scene.chest().countItem(Items.WHEAT);
        Tasks.find(shopper, Set.of(), false).orElseThrow().finish().run();
        check(shopper.coins() == 8 && VillageStore.find(server, now.id()).orElseThrow().treasury() == takings + 2
                && scene.chest().countItem(Items.WHEAT) == wheat - 4, "the purchase does not add up");
        check(Tasks.find(shopper, Set.of(), false).isEmpty(), "shopped twice in a day");
        scene.end();
        helper.succeed();
    }

    /** A long walled walk in the world: the route goes through the only door, and notices when it is bricked up. */
    static void route(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos from = helper.absolutePos(new BlockPos(0, 90, 0));
        BlockPos.betweenClosed(from.offset(-1, -1, -3), from.offset(40, 2, 3)).forEach(pos -> {
            boolean floor = pos.getY() == from.getY() - 1;
            boolean wall = pos.getX() == from.getX() + 20;
            level.setBlock(pos, (floor || wall ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_ALL);
        });
        BlockPos door = from.offset(20, 0, 2);
        level.setBlock(door, Blocks.OAK_DOOR.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(door.above(), Blocks.OAK_DOOR.defaultBlockState()
                .setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
        BlockPos to = from.offset(38, 0, 0);
        List<BlockPos> found = Routes.find(level, from, to).orElseThrow();
        check(!found.isEmpty() && found.getLast().equals(to), "no route through the door: " + found);
        level.setBlock(door.above(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(door, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        check(Routes.find(level, from, to).orElseThrow().isEmpty(), "the route goes through a wall");
        BlockPos.betweenClosed(from.offset(-1, -1, -3), from.offset(40, 2, 3))
                .forEach(pos -> level.removeBlock(pos, false));
        helper.succeed();
    }

    /** Traffic wears grass in a claim into a path; a block the player changed is left alone. */
    static void wear(GameTestHelper helper) {
        Scene scene = scene(helper, 100, JobType.COURIER);
        ServerLevel level = scene.level();
        BlockPos busy = scene.floor().offset(2, 0, 2);
        BlockPos paved = busy.east();
        level.setBlockAndUpdate(busy, Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(paved, Blocks.GRASS_BLOCK.defaultBlockState());
        VillagerEntity walker = scene.worker();
        walker.setOnGround(true);
        for (int i = 0; i < 60; i++) {
            for (BlockPos pos : List.of(busy, paved)) {
                walker.setPos(Vec3.atBottomCenterOf(pos.above()));
                Wear.step(walker);
            }
        }
        level.setBlockAndUpdate(paved, Blocks.STONE.defaultBlockState());
        Wear.update(level);
        check(level.getBlockState(busy).is(Blocks.DIRT_PATH) && Wear.stage(level, busy) == 2, "no path was worn");
        check(level.getBlockState(paved).is(Blocks.STONE), "a changed block was overwritten");
        for (int day = 0; day < 6; day++) {
            Wear.update(level);
        }
        check(level.getBlockState(busy).is(Blocks.GRASS_BLOCK), "the unused path did not grow back");
        scene.end();
        helper.succeed();
    }

    /** A house goes up from storage, is recognised by its shape, and is upgraded without touching player blocks. */
    static void builder(GameTestHelper helper) {
        Scene scene = scene(helper, 110, JobType.BUILDER);
        ServerLevel level = scene.level();
        BlockPos.betweenClosed(scene.floor().offset(-4, 0, 3), scene.floor().offset(4, 0, 9))
                .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        Site site = new Site("house", 1, scene.floor().offset(0, 1, 3), 0, false);
        Village village = scene.village().withSites(List.of(site));
        VillageStore.save(level.getServer(), village);
        check(scene.task().isEmpty() && !Builds.missing(level, village).isEmpty(), "built out of nothing");
        stock(scene, Builds.needed(level, site));
        check(Builds.missing(level, village).isEmpty(), "still missing " + Builds.missing(level, village));
        runAll(scene, 400);
        check(Builds.pending(level, site).isEmpty(), "unfinished: " + Builds.pending(level, site));
        check(VillageStore.find(level.getServer(), village.id()).orElseThrow().sites().getFirst().done(),
                "the site is not done");
        BlockPos door = site.origin();
        check(level.getBlockState(door).is(Blocks.OAK_DOOR) && level.getBlockState(door.above()).is(Blocks.OAK_DOOR),
                "no door");
        check(level.getBlockState(door.offset(1, 0, 2)).is(redBed()) && level.getBlockState(door.offset(1, 0, 3))
                .is(redBed()), "no bed");
        // Level 2 swaps blocks of level 1, but leaves a block the player changed.
        BlockPos changed = door.offset(-2, 0, 2);
        level.setBlockAndUpdate(changed, Blocks.GOLD_BLOCK.defaultBlockState());
        Site raised = new Site("house", 2, site.origin(), 0, false);
        VillageStore.save(level.getServer(), VillageStore.find(level.getServer(), village.id()).orElseThrow()
                .withSites(List.of(raised)));
        scene.chest().clearContent();
        stock(scene, Builds.needed(level, raised));
        runAll(scene, 400);
        check(Builds.pending(level, raised).isEmpty(), "upgrade unfinished: " + Builds.pending(level, raised));
        check(level.getBlockState(changed).is(Blocks.GOLD_BLOCK), "a player block was replaced");
        check(level.getBlockState(door.offset(-2, 0, 0)).is(Blocks.OAK_LOG), "no corner post");
        BlockPos.betweenClosed(scene.floor().offset(-4, 0, 3), scene.floor().offset(4, 6, 9))
                .forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
        scene.end();
        helper.succeed();
    }

    /** The miner digs a whole mine through stone, sealing water and lava and leaving a player block. */
    static void miner(GameTestHelper helper) {
        Scene scene = scene(helper, 200, JobType.MINER);
        ServerLevel level = scene.level();
        BlockPos floor = scene.floor();
        BlockPos low = floor.offset(-11, -14, 2);
        BlockPos high = floor.offset(11, 0, 28);
        BlockPos.betweenClosed(low, high)
                .forEach(pos -> level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS));
        Site site = new Site(Mining.MINE, 1, floor.offset(0, 1, 3), 0, false);
        Village village = scene.village().withSites(List.of(site));
        VillageStore.save(level.getServer(), village);
        BlockPos water = site.origin().offset(2, -3, 3);
        BlockPos lava = site.origin().offset(0, -8, 5);
        BlockPos chest = site.origin().offset(0, -2, 3);
        BlockPos ore = site.origin().offset(-2, -5, 5);
        level.setBlock(water, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(lava, Blocks.LAVA.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(chest.offset(0, 0, 0), Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(ore, Blocks.IRON_ORE.defaultBlockState(), Block.UPDATE_CLIENTS);
        check(!Builds.missing(level, village).isEmpty(), "no materials asked for");
        stock(scene, Map.of(Items.OAK_FENCE, 128, Items.OAK_PLANKS, 64, Items.TORCH, 64, Items.COBBLESTONE, 32));
        scene.worker().setTool(new ItemStack(Items.NETHERITE_PICKAXE));
        runAll(scene, 3000);
        check(Mining.next(level, site).isEmpty(), "unfinished: " + Mining.next(level, site));
        check(VillageStore.find(level.getServer(), village.id()).orElseThrow().sites().getFirst().done(),
                "the mine is not done");
        for (MinePlan.Slice slice : MinePlan.slices()) {
            for (MinePlan.Spot spot : slice.open()) {
                BlockPos pos = Mining.position(site, spot);
                check(level.getFluidState(pos).isEmpty(), "fluid in the mine at " + spot);
                for (Direction direction : Direction.values()) {
                    check(level.getFluidState(pos.relative(direction)).isEmpty(), "fluid beside " + spot);
                }
            }
        }
        check(level.getBlockState(chest).is(Blocks.CHEST), "a chest was dug up");
        check(!level.getBlockState(ore).is(Blocks.IRON_ORE), "ore in the wall was left");
        check(level.getBlockState(Mining.position(site, new MinePlan.Spot(4, -1, -4))).is(Blocks.OAK_FENCE),
                "no support");
        BlockPos.betweenClosed(low, high)
                .forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
        VillagerEntity wounded = scene.worker();
        wounded.setHealth(10);
        wounded.tickCount = 600;
        wounded.aiStep();
        check(wounded.getHealth() == 11, "wounds do not heal");
        scene.end();
        helper.succeed();
    }

    /** Two days away: gathers at its usual rate, eats, is paid, and the builder gets on. */
    static void offline(GameTestHelper helper) {
        Scene scene = scene(helper, 120, JobType.BUILDER);
        ServerLevel level = scene.level();
        BlockPos.betweenClosed(scene.floor().offset(-4, 0, 3), scene.floor().offset(4, 0, 9))
                .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        Site site = new Site("house", 1, scene.floor().offset(0, 1, 3), 0, false);
        Village village = scene.village().withSites(List.of(site))
                .withHistory(new History(1, -1, Map.of("minecraft:wheat", 12), Map.of(), 0));
        VillageStore.save(level.getServer(), village);
        stock(scene, Builds.needed(level, site));
        scene.chest().setItem(20, new ItemStack(Items.BREAD, 3));
        scene.worker().setSinceMeal(VillagerEntity.HUNGRY_AFTER);
        int before = Builds.pending(level, site).size();
        Offline.Report report = Offline.catchUp(level, village, 2);
        check(report.gathered() == 24 && scene.chest().countItem(Items.WHEAT) == 24, "wrong harvest " + report);
        check(report.meals() == 3 && !scene.worker().isHungry(), "wrong meals " + report);
        check(report.worked() > 0 && Builds.pending(level, site).size() == before - report.worked(),
                "nothing built " + report);
        check(scene.worker().coins() > 0, "not paid");
        BlockPos.betweenClosed(scene.floor().offset(-4, 0, 3), scene.floor().offset(4, 6, 9))
                .forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
        scene.end();
        helper.succeed();
    }

    /** Fills the chest with what is needed, in full stacks. */
    private static void stock(Scene scene, Map<Item, Integer> needed) {
        int slot = 0;
        for (var entry : needed.entrySet()) {
            int most = new ItemStack(entry.getKey()).getMaxStackSize();
            for (int left = entry.getValue(); left > 0; left -= most) {
                scene.chest().setItem(slot++, new ItemStack(entry.getKey(), Math.min(left, most)));
            }
        }
    }

    private static void runAll(Scene scene, int limit) {
        for (int i = 0; i < limit; i++) {
            Optional<Task> task = scene.task();
            if (task.isEmpty()) {
                return;
            }
            task.get().finish().run();
        }
    }

    private static Block redBed() {
        //? if >=26.1 {
        /*return Blocks.BED.pick(net.minecraft.world.item.DyeColor.RED);
        *///?} else {
        return Blocks.RED_BED;
        //?}
    }

    private static Scene scene(GameTestHelper helper, int height, JobType job) {
        return scene(helper, height, job, 1);
    }

    /** @param margin chunks claimed around the scene's own */
    private static Scene scene(GameTestHelper helper, int height, JobType job, int margin) {
        ServerLevel level = helper.getLevel();
        // Tests are placed at random: keep the scene in the structure's own chunk, where entities are found.
        BlockPos corner = helper.absolutePos(new BlockPos(0, height, 0));
        BlockPos floor = new BlockPos((corner.getX() & ~15) + 7, corner.getY(), (corner.getZ() & ~15) + 6);
        // A test that failed never removed its village, which would then claim its neighbours' ground.
        VillageStore.all(level).stream().filter(village -> village.name().startsWith("Work "))
                .forEach(village -> VillageStore.remove(level.getServer(), village.id()));
        BlockPos.betweenClosed(floor.offset(-4, 0, -4), floor.offset(4, 0, 4))
                .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        BlockPos chest = floor.offset(-2, 1, 0);
        level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        Village village = VillageStore.create(level, "Work " + job.id(), floor, Optional.empty(),
                Claims.around(floor, floor, margin)).orElseThrow();
        village = village.withBuildings(List.of(
                new Building(BuildingType.STORAGE.id(), chest.north(), chest, chest, true)));
        VillageStore.save(level.getServer(), village);
        VillagerEntity worker = new VillagerEntity(ModEntities.VILLAGER.get(), level);
        worker.setPos(floor.getX() + 0.5, floor.getY() + 1, floor.getZ() + 0.5);
        worker.setNoGravity(true);
        level.addFreshEntity(worker);
        worker.setJob(job);
        return new Scene(level, floor, (ChestBlockEntity) level.getBlockEntity(chest), worker, village);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}

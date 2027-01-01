package io.github.basmulder03.villagesim.work;

import io.github.basmulder03.villagesim.VillageSim;
import io.github.basmulder03.villagesim.building.Building;
import io.github.basmulder03.villagesim.building.BuildingType;
import io.github.basmulder03.villagesim.job.JobType;
import io.github.basmulder03.villagesim.registry.Made;
import io.github.basmulder03.villagesim.village.Economy;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.villager.VillagerAction;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.EventHooks;

/** What there is to do for each job, within the village the villager stands in. Server side. */
public final class Tasks {
    private static final int RADIUS = 16;
    private static final int HEIGHT = 4;
    private static final int MAX_LOGS = 64;
    /** Items lying this long are nobody's any more; younger ones may be a player's. */
    private static final int ABANDONED_TICKS = 600;
    private static final int XP = 10;

    /** What villagers eat. */
    public static final TagKey<Item> MEALS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(VillageSim.MOD_ID, "meals"));

    /** What the cook can make out of the storage. shortcut: fixed list, move to data files with requests (E4). */
    private record Dish(Item from, int count, Item to) {
    }

    private static final List<Dish> DISHES = List.of(new Dish(Items.WHEAT, 3, Items.BREAD),
            new Dish(Items.POTATO, 1, Items.BAKED_POTATO), new Dish(Items.BEEF, 1, Items.COOKED_BEEF),
            new Dish(Items.PORKCHOP, 1, Items.COOKED_PORKCHOP), new Dish(Items.CHICKEN, 1, Items.COOKED_CHICKEN),
            new Dish(Items.MUTTON, 1, Items.COOKED_MUTTON), new Dish(Items.COD, 1, Items.COOKED_COD),
            new Dish(Items.SALMON, 1, Items.COOKED_SALMON));

    private Tasks() {
    }

    /** The next thing to do, skipping spots that turned out to be unreachable. Empty when there is nothing. */
    public static Optional<Task> find(VillagerEntity villager, Set<BlockPos> unreachable, boolean onDuty) {
        ServerLevel level = (ServerLevel) villager.level();
        Optional<Village> village = VillageStore.at(level, villager.blockPosition());
        if (village.isEmpty()) {
            return Optional.empty();
        }
        Village here = village.get();
        if (villager.isMerchant()) {
            return Trade.visit(villager, level, here, unreachable);
        }
        JobType duty = onDuty ? villager.job().orElse(null) : null;
        // An enemy comes before a meal.
        Optional<Task> fight = duty == JobType.GUARD ? fight(villager, level, here) : Optional.empty();
        if (fight.isPresent()) {
            return fight;
        }
        if (villager.isHungry() && duty != JobType.COURIER && !courierOnDuty(level, here)) {
            Optional<Task> meal = fetchOwnMeal(villager, level, storage(level, here), unreachable);
            if (meal.isPresent()) {
                return meal;
            }
        }
        if (duty == null) {
            return Market.shop(villager, level, here, unreachable);
        }
        if (duty == JobType.GUARD) {
            return Optional.empty();
        }
        // Nothing is gathered with nowhere to put it.
        List<BlockPos> storage = storage(level, here).stream().filter(pos -> !unreachable.contains(pos)).toList();
        if (duty == JobType.COURIER) {
            Optional<Task> meal = serve(villager, level, here, storage);
            if (meal.isPresent()) {
                return meal;
            }
        }
        Optional<Task> work = Optional.empty();
        if (!storage.isEmpty() && hasFreeSlot(villager.getInventory())) {
            work = switch (duty) {
                case FARMER -> harvest(villager, level, here, unreachable);
                case LUMBERJACK -> chop(villager, level, here, unreachable);
                case COURIER -> collect(villager, level, here, unreachable);
                case COOK -> cook(villager, level, storage);
                case BUILDER -> Builds.next(villager, level, here, storage, unreachable);
                case MINER -> Builds.mine(villager, level, here, storage, unreachable);
                case GUARD -> Optional.empty();
            };
        }
        return work.or(() -> deposit(villager, level, storage));
    }

    private static boolean courierOnDuty(ServerLevel level, Village village) {
        return Requests.villagers(level, village).stream()
                .anyMatch(v -> v.job().orElse(null) == JobType.COURIER && WorkGoal.onDuty(v));
    }

    /** With no courier around, a hungry villager goes to the storage itself. */
    private static Optional<Task> fetchOwnMeal(VillagerEntity villager, ServerLevel level, List<BlockPos> storage,
            Set<BlockPos> unreachable) {
        return nearest(villager, storage.stream()
                .filter(pos -> !unreachable.contains(pos) && meal(level, pos).isPresent()))
                .map(pos -> new Task("fetch meal", () -> pos, VillagerAction.WORK, 10,
                        () -> villager.isHungry() && meal(level, pos).isPresent(), () -> {
                            Container chest = chest(level, pos);
                            villager.eat(chest.removeItem(meal(level, pos).orElseThrow(), 1));
                            Economy.buyMeal(villager);
                        }));
    }

    /** The courier takes a meal from storage to whoever is hungry, itself included. */
    private static Optional<Task> serve(VillagerEntity courier, ServerLevel level, Village village,
            List<BlockPos> storage) {
        Optional<? extends VillagerEntity> hungry = Requests.hungry(level, village).stream()
                .min(Comparator.comparingDouble(courier::distanceToSqr));
        if (hungry.isEmpty()) {
            return Optional.empty();
        }
        VillagerEntity to = hungry.get();
        SimpleContainer carried = courier.getInventory();
        for (int slot = 0; slot < carried.getContainerSize(); slot++) {
            if (carried.getItem(slot).is(MEALS)) {
                int held = slot;
                return Optional.of(new Task("serve", to::blockPosition, VillagerAction.WORK, 10,
                        () -> to.isAlive() && to.isHungry(), () -> {
                            to.eat(carried.removeItem(held, 1));
                            Economy.buyMeal(to);
                            courier.addExperience(XP);
                        }));
            }
        }
        if (!hasFreeSlot(carried)) {
            return Optional.empty();
        }
        return nearest(courier, storage.stream().filter(pos -> meal(level, pos).isPresent()))
                .map(pos -> new Task("fetch meal", () -> pos, VillagerAction.WORK, 10,
                        () -> meal(level, pos).isPresent(), () -> carried.addItem(
                                chest(level, pos).removeItem(meal(level, pos).orElseThrow(), 1))));
    }

    /** The slot of a chest that holds a meal. */
    static Optional<Integer> meal(ServerLevel level, BlockPos pos) {
        Container chest = chest(level, pos);
        if (chest != null) {
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                if (chest.getItem(slot).is(MEALS)) {
                    return Optional.of(slot);
                }
            }
        }
        return Optional.empty();
    }

    static boolean canCook(ServerLevel level, BlockPos pos) {
        return dish(level, pos).isPresent();
    }

    /** Chests of the village's storage rooms. */
    static List<BlockPos> storage(ServerLevel level, Village village) {
        List<BlockPos> chests = new ArrayList<>();
        for (Building building : village.buildings()) {
            if (building.valid() && building.type().equals(BuildingType.STORAGE.id())) {
                for (BlockPos pos : BlockPos.betweenClosed(building.min(), building.max())) {
                    if (level.isLoaded(pos) && chest(level, pos) != null) {
                        chests.add(pos.immutable());
                    }
                }
            }
        }
        return chests;
    }

    /** A chest or barrel, not a furnace. */
    static Container chest(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest ? chest : null;
    }

    static Optional<Task> deposit(VillagerEntity villager, ServerLevel level, List<BlockPos> storage) {
        SimpleContainer carried = villager.getInventory();
        return nearest(villager, storage.stream().filter(pos -> {
            Container chest = chest(level, pos);
            for (int slot = 0; slot < carried.getContainerSize(); slot++) {
                if (!carried.getItem(slot).isEmpty() && chest != null && fits(chest, carried.getItem(slot))) {
                    return true;
                }
            }
            return false;
        })).map(pos -> new Task("deliver", () -> pos, VillagerAction.WORK, 20,
                () -> chest(level, pos) != null, () -> {
                    Container chest = chest(level, pos);
                    for (int slot = 0; slot < carried.getContainerSize(); slot++) {
                        carried.setItem(slot,
                                HopperBlockEntity.addItem(null, chest, carried.getItem(slot), null));
                    }
                }));
    }

    private static Optional<Task> harvest(VillagerEntity villager, ServerLevel level, Village village,
            Set<BlockPos> unreachable) {
        if (!EventHooks.canEntityGrief(level, villager)) {
            return Optional.empty();
        }
        Predicate<BlockPos> ripe = pos -> level.getBlockState(pos).getBlock() instanceof CropBlock crop
                && crop.isMaxAge(level.getBlockState(pos));
        return search(villager, level, village, unreachable, ripe)
                .map(pos -> new Task("harvest", () -> pos, VillagerAction.WORK, 40, () -> ripe.test(pos), () -> {
                    BlockState state = level.getBlockState(pos);
                    CropBlock crop = (CropBlock) state.getBlock();
                    List<ItemStack> drops = Made.mark(Block.getDrops(state, level, pos, null, villager,
                            villager.getMainHandItem()));
                    // One seed goes back into the ground.
                    drops.stream().filter(stack -> stack.is(crop.asItem())).findFirst()
                            .ifPresent(stack -> stack.shrink(1));
                    level.destroyBlock(pos, false, villager);
                    level.setBlockAndUpdate(pos, crop.getStateForAge(0));
                    Offline.gathered(villager, drops);
                    keep(villager, drops);
                    villager.addExperience(XP);
                }));
    }

    private static Optional<Task> chop(VillagerEntity villager, ServerLevel level, Village village,
            Set<BlockPos> unreachable) {
        if (!EventHooks.canEntityGrief(level, villager)) {
            return Optional.empty();
        }
        Predicate<BlockPos> trunk = pos -> level.getBlockState(pos).is(BlockTags.LOGS)
                && level.getBlockState(pos.below()).is(BlockTags.DIRT) && !tree(level, village, pos).isEmpty();
        return search(villager, level, village, unreachable, trunk)
                .map(pos -> new Task("chop", () -> pos, VillagerAction.WORK, 100, () -> trunk.test(pos), () -> {
                    Block log = level.getBlockState(pos).getBlock();
                    for (BlockPos part : tree(level, village, pos)) {
                        List<ItemStack> felled = Made.mark(Block.getDrops(level.getBlockState(part), level,
                                part, null, villager, villager.getMainHandItem()));
                        Offline.gathered(villager, felled);
                        keep(villager, felled);
                        level.destroyBlock(part, false, villager);
                    }
                    replant(level, pos, log);
                    villager.addExperience(XP);
                }));
    }

    /**
     * The logs of the natural tree standing at {@code base}; empty when it may be something a player built.
     * shortcut: a bare log structure that reaches into natural leaves still counts as a tree.
     */
    private static List<BlockPos> tree(ServerLevel level, Village village, BlockPos base) {
        Set<BlockPos> logs = new HashSet<>();
        List<BlockPos> open = new ArrayList<>(List.of(base.immutable()));
        boolean leaves = false;
        while (!open.isEmpty()) {
            BlockPos log = open.removeLast();
            if (!logs.add(log)) {
                continue;
            }
            if (logs.size() > MAX_LOGS || inBuilding(village, log)) {
                return List.of();
            }
            for (BlockPos next : BlockPos.betweenClosed(log.offset(-1, -1, -1), log.offset(1, 1, 1))) {
                BlockState state = level.getBlockState(next);
                if (state.is(BlockTags.PLANKS) || state.is(BlockTags.DOORS) || state.is(BlockTags.STAIRS)
                        || state.is(BlockTags.SLABS)) {
                    return List.of();
                }
                leaves |= state.getBlock() instanceof LeavesBlock && !state.getValue(LeavesBlock.PERSISTENT);
                if (state.is(BlockTags.LOGS) && next.getY() >= base.getY()) {
                    open.add(next.immutable());
                }
            }
        }
        return leaves ? List.copyOf(logs) : List.of();
    }

    /** Within a block of a recorded room, so its walls count too. */
    private static boolean inBuilding(Village village, BlockPos pos) {
        return village.buildings().stream().anyMatch(building ->
                pos.getX() >= building.min().getX() - 1 && pos.getX() <= building.max().getX() + 1
                        && pos.getY() >= building.min().getY() - 1 && pos.getY() <= building.max().getY() + 1
                        && pos.getZ() >= building.min().getZ() - 1 && pos.getZ() <= building.max().getZ() + 1);
    }

    private static void replant(ServerLevel level, BlockPos pos, Block log) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(log);
        ResourceLocation sapling = ResourceLocation.fromNamespaceAndPath(id.getNamespace(),
                id.getPath().replace("_log", "_sapling"));
        //? if >=26.1 {
        /*BlockState state = BuiltInRegistries.BLOCK.getValue(sapling).defaultBlockState();
        *///?} else {
        BlockState state = BuiltInRegistries.BLOCK.get(sapling).defaultBlockState();
        //?}
        if (state.is(BlockTags.SAPLINGS) && level.getBlockState(pos).is(Blocks.AIR) && state.canSurvive(level, pos)) {
            level.setBlockAndUpdate(pos, state);
        }
    }

    private static Optional<Task> collect(VillagerEntity villager, ServerLevel level, Village village,
            Set<BlockPos> unreachable) {
        return level.getEntitiesOfClass(ItemEntity.class, villager.getBoundingBox().inflate(RADIUS, HEIGHT, RADIUS),
                        item -> item.getAge() >= ABANDONED_TICKS && village.claims(item.blockPosition())
                                && !unreachable.contains(item.blockPosition())
                                && villager.getInventory().canAddItem(item.getItem()))
                .stream().min(Comparator.comparingDouble(villager::distanceToSqr))
                .map(item -> new Task("collect", item::blockPosition, VillagerAction.WORK, 10, item::isAlive, () -> {
                    ItemStack left = villager.getInventory().addItem(item.getItem().copy());
                    if (left.isEmpty()) {
                        item.discard();
                    } else {
                        item.setItem(left);
                    }
                    villager.addExperience(XP);
                }));
    }

    /** Cooks in the storage itself. shortcut: no kitchen or furnace yet. */
    private static Optional<Task> cook(VillagerEntity villager, ServerLevel level, List<BlockPos> storage) {
        return nearest(villager, storage.stream().filter(pos -> dish(level, pos).isPresent()))
                .map(pos -> new Task("cook", () -> pos, VillagerAction.WORK, 60,
                        () -> dish(level, pos).isPresent(), () -> {
                            keep(villager, List.of(HopperBlockEntity.addItem(null, chest(level, pos),
                                    cookOne(level, pos), null)));
                            villager.addExperience(XP);
                        }));
    }

    /** Takes the ingredients of one dish out of the chest and returns the dish; only when it can cook. */
    static ItemStack cookOne(ServerLevel level, BlockPos pos) {
        Dish dish = dish(level, pos).orElseThrow();
        take(chest(level, pos), dish.from(), dish.count());
        return Made.mark(new ItemStack(dish.to()));
    }

    private static Optional<Dish> dish(ServerLevel level, BlockPos pos) {
        Container chest = chest(level, pos);
        return chest == null ? Optional.empty() : DISHES.stream()
                .filter(dish -> chest.countItem(dish.from()) >= dish.count()).findFirst();
    }

    private static void take(Container chest, Item item, int count) {
        for (int slot = 0; slot < chest.getContainerSize() && count > 0; slot++) {
            if (chest.getItem(slot).is(item)) {
                count -= chest.removeItem(slot, count).getCount();
            }
        }
    }

    /** Creepers are left alone, like iron golems do: a fight next to one damages the village. */
    private static Optional<Task> fight(VillagerEntity villager, ServerLevel level, Village village) {
        return level.getEntitiesOfClass(Monster.class, villager.getBoundingBox().inflate(RADIUS, HEIGHT, RADIUS),
                        monster -> monster.isAlive() && !(monster instanceof Creeper)
                                && village.claims(monster.blockPosition()) && villager.hasLineOfSight(monster))
                .stream().min(Comparator.comparingDouble(villager::distanceToSqr))
                .map(monster -> new Task("fight", monster::blockPosition, VillagerAction.FIGHT, 15,
                        monster::isAlive, () -> {
                            //? if >=26.1 {
                            /*villager.doHurtTarget(level, monster);
                            *///?} else {
                            villager.doHurtTarget(monster);
                            //?}
                            villager.addExperience(XP / 2);
                        }));
    }

    /** The nearest matching block around the villager that the village claims. */
    private static Optional<BlockPos> search(VillagerEntity villager, ServerLevel level, Village village,
            Set<BlockPos> unreachable, Predicate<BlockPos> wanted) {
        BlockPos center = villager.blockPosition();
        // shortcut: scans about 10k blocks per search; keep an index per village if the server feels it (E5).
        Predicate<BlockPos> here = pos -> village.claims(pos) && level.isLoaded(pos) && !unreachable.contains(pos)
                && wanted.test(pos);
        //? if >=26.1 {
        /*for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(center, RADIUS, HEIGHT, RADIUS)) {
            if (here.test(pos)) {
                return Optional.of(pos.immutable());
            }
        }
        return Optional.empty();
        *///?} else {
        return BlockPos.findClosestMatch(center, RADIUS, HEIGHT, here).map(BlockPos::immutable);
        //?}
    }

    private static Optional<BlockPos> nearest(VillagerEntity villager, java.util.stream.Stream<BlockPos> spots) {
        return spots.min(Comparator.comparingDouble(pos -> pos.distSqr(villager.blockPosition())));
    }

    private static boolean hasFreeSlot(SimpleContainer inventory) {
        return inventory.getItems().stream().anyMatch(ItemStack::isEmpty);
    }

    private static boolean fits(Container chest, ItemStack stack) {
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            ItemStack in = chest.getItem(slot);
            if (in.isEmpty() || ItemStack.isSameItemSameComponents(in, stack) && in.getCount() < in.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    /** Puts things in the villager's pockets; what does not fit falls on the ground. */
    private static void keep(VillagerEntity villager, List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            ItemStack left = villager.getInventory().addItem(stack);
            if (!left.isEmpty()) {
                Block.popResource(villager.level(), villager.blockPosition(), left);
            }
        }
    }
}

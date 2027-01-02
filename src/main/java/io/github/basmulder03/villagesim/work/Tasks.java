package io.github.basmulder03.villagesim.work;

import io.github.basmulder03.villagesim.VillageSim;
import io.github.basmulder03.villagesim.building.Building;
import io.github.basmulder03.villagesim.building.BuildingType;
import io.github.basmulder03.villagesim.job.Activity;
import io.github.basmulder03.villagesim.job.JobType;
import io.github.basmulder03.villagesim.job.Profession;
import io.github.basmulder03.villagesim.raid.Raids;
import io.github.basmulder03.villagesim.registry.Made;
import io.github.basmulder03.villagesim.village.Economy;
import io.github.basmulder03.villagesim.village.Progress;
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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
//? if >=26.1 {
/*import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
*///?} else {
import net.minecraft.world.entity.projectile.AbstractArrow;
//?}
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ArrowItem;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/** What there is to do for each job, within the village the villager stands in. Server side. */
public final class Tasks {
    private static final int RADIUS = 16;
    private static final int HEIGHT = 4;
    private static final int MAX_LOGS = 64;
    /** Items lying this long are nobody's any more; younger ones may be a player's. */
    private static final int ABANDONED_TICKS = 600;
    private static final int XP = 10;
    /** Closer than this, an archer fights hand to hand. */
    private static final double TOO_CLOSE = 3;
    private static final int RAID_RADIUS = 64;
    private static final List<Activity> OFF_DUTY = List.of(Activity.EAT, Activity.LEARN, Activity.SHOP);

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
        Profession job = onDuty ? villager.job().flatMap(Profession::of).orElse(null) : null;
        List<BlockPos> storage = storage(level, here).stream().filter(pos -> !unreachable.contains(pos)).toList();
        // The most urgent activity that has something to do wins.
        for (Activity activity : job == null ? OFF_DUTY : job.plan()) {
            if (activity.needsStorage() && (storage.isEmpty() || !hasFreeSlot(villager.getInventory()))) {
                continue;
            }
            Optional<Task> task = switch (activity) {
                case FIGHT -> fight(villager, level, here);
                case SHOOT -> shoot(villager, level, here);
                case PATROL -> patrol(villager, level, here, unreachable);
                case EQUIP -> Tools.equip(villager, level, storage);
                case EAT -> eat(villager, level, here, storage, unreachable);
                case SHOP -> Market.shop(villager, level, here, unreachable);
                case SMITH -> Tools.smith(villager, level, here, storage);
                case CONSOLE -> console(villager, level, here);
                case LEARN -> Study.lesson(villager, level, here);
                case MAP -> Cartography.draw(villager, level, here, storage, XP);
                case TEACH -> Study.attend(level, here, BuildingType.SCHOOL, "teach", 200,
                        () -> villager.addExperience(XP));
                case LECTURE -> Study.attend(level, here, BuildingType.UNIVERSITY, "lecture", 200,
                        () -> villager.addExperience(XP));
                case ENCHANT -> Enchanting.enchant(villager, level, storage, XP);
                case LIBRARY -> Study.attend(level, here, BuildingType.LIBRARY, "library", 200,
                        () -> villager.addExperience(XP));
                case SERVE -> serve(villager, level, here, storage);
                case HARVEST -> harvest(villager, level, here, unreachable);
                case CHOP -> chop(villager, level, here, unreachable);
                case COLLECT -> collect(villager, level, here, unreachable);
                case COOK -> cook(villager, level, storage);
                case BUILD -> Builds.next(villager, level, here, storage, unreachable);
                case MINE -> Builds.mine(villager, level, here, storage, unreachable);
            };
            if (task.isPresent()) {
                return task;
            }
        }
        return job == null ? Optional.empty() : deposit(villager, level, storage);
    }

    /** The priest goes to whoever is mourning. */
    private static Optional<Task> console(VillagerEntity priest, ServerLevel level, Village village) {
        return Requests.villagers(level, village).stream()
                .filter(other -> other != priest && other.isGrieving())
                .min(Comparator.comparingDouble(priest::distanceToSqr))
                .map(other -> new Task("console", other::blockPosition, VillagerAction.TALK, 100,
                        () -> other.isAlive() && other.isGrieving(), () -> {
                            other.console();
                            priest.addExperience(XP);
                        }));
    }

    /** The job's damage, and more with the defender perk. */
    private static double damage(VillagerEntity villager, Village village) {
        double base = villager.job().flatMap(Profession::of).map(Profession::damage).orElse(1);
        return village.progress().has(Progress.Perk.DEFENDER) ? base + 2 : base;
    }

    /** A hungry villager goes to the storage itself, unless a courier is around to bring the meal. */
    private static Optional<Task> eat(VillagerEntity villager, ServerLevel level, Village village,
            List<BlockPos> storage, Set<BlockPos> unreachable) {
        return villager.isHungry() && !courierOnDuty(level, village)
                ? fetchOwnMeal(villager, level, storage, unreachable) : Optional.empty();
    }

    private static boolean courierOnDuty(ServerLevel level, Village village) {
        return Requests.villagers(level, village).stream()
                .anyMatch(v -> v.job().orElse(null) == JobType.COURIER && WorkGoal.onDuty(v));
    }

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
                        }).watching(to));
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
    public static Optional<Integer> meal(ServerLevel level, BlockPos pos) {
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
    public static List<BlockPos> storage(ServerLevel level, Village village) {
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
                    if (village.progress().has(Progress.Perk.FARMER)) {
                        drops.stream().filter(stack -> !stack.isEmpty()).findFirst()
                                .ifPresent(stack -> stack.grow(1));
                    }
                    level.destroyBlock(pos, false, villager);
                    level.setBlockAndUpdate(pos, crop.getStateForAge(0));
                    Offline.gathered(villager, drops);
                    keep(villager, drops);
                    Tools.use(villager);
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
                        Tools.use(villager);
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

    /**
     * The nearest enemy in sight, or else a raider anywhere in the village. Creepers are left alone, like iron golems
     * do: a fight next to one damages the village.
     */
    private static Optional<Monster> enemy(VillagerEntity villager, ServerLevel level, Village village) {
        return nearestMonster(villager, level, village, villager.getBoundingBox().inflate(RADIUS, HEIGHT, RADIUS),
                        villager::hasLineOfSight)
                .or(() -> nearestMonster(villager, level, village,
                        villager.getBoundingBox().inflate(RAID_RADIUS, RADIUS, RAID_RADIUS), Raids::isRaider));
    }

    private static Optional<Monster> nearestMonster(VillagerEntity villager, ServerLevel level, Village village,
            AABB box, Predicate<Monster> wanted) {
        return level.getEntitiesOfClass(Monster.class, box,
                        monster -> monster.isAlive() && !(monster instanceof Creeper)
                                && village.claims(monster.blockPosition()) && wanted.test(monster))
                .stream().min(Comparator.comparingDouble(villager::distanceToSqr));
    }

    private static Optional<Task> fight(VillagerEntity villager, ServerLevel level, Village village) {
        return enemy(villager, level, village)
                .map(monster -> new Task("fight", monster::blockPosition, VillagerAction.FIGHT, 15,
                        monster::isAlive, () -> {
                            villager.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(damage(villager, village));
                            //? if >=26.1 {
                            /*villager.doHurtTarget(level, monster);
                            *///?} else {
                            villager.doHurtTarget(monster);
                            //?}
                            Tools.use(villager);
                            villager.addExperience(XP / 2);
                        }).watching(monster));
    }

    /** Only from a distance and with nobody of the village in the way; otherwise the next activity takes over. */
    private static Optional<Task> shoot(VillagerEntity villager, ServerLevel level, Village village) {
        return enemy(villager, level, village)
                .filter(monster -> !villager.tool().isEmpty() && !villager.ammo().isEmpty()
                        && clearShot(villager, level, monster))
                .map(monster -> new Task("shoot", monster::blockPosition, VillagerAction.SHOOT, 30,
                        () -> monster.isAlive() && villager.hasLineOfSight(monster)
                                && clearShot(villager, level, monster),
                        () -> {
                            ItemStack ammo = villager.ammo();
                            if (villager.tool().isEmpty() || ammo.isEmpty()) {
                                return;
                            }
                            ArrowItem kind = ammo.getItem() instanceof ArrowItem other
                                    ? other : (ArrowItem) Items.ARROW;
                            AbstractArrow arrow = kind.createArrow(level, ammo, villager, villager.tool());
                            double x = monster.getX() - villager.getX();
                            double z = monster.getZ() - villager.getZ();
                            // Aimed a little high, to make up for the drop.
                            arrow.shoot(x, monster.getY(0.33) - arrow.getY() + Math.sqrt(x * x + z * z) * 0.2, z,
                                    1.6F, 6F / (1 + villager.skillLevel() * 0.25F));
                            level.addFreshEntity(arrow);
                            ammo.shrink(1);
                            Tools.use(villager);
                            villager.addExperience(XP / 2);
                        }).watching(monster, RADIUS));
    }

    private static boolean clearShot(VillagerEntity villager, ServerLevel level, Monster monster) {
        if (villager.distanceToSqr(monster) <= TOO_CLOSE * TOO_CLOSE || !villager.hasLineOfSight(monster)) {
            return false;
        }
        Vec3 from = villager.getEyePosition();
        Vec3 to = monster.getEyePosition();
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1),
                other -> other != villager && (other instanceof VillagerEntity || other instanceof Player)
                        && other.getBoundingBox().inflate(0.5).clip(from, to).isPresent()).isEmpty();
    }

    /** With no enemy in sight, walks from building to building and looks around. */
    private static Optional<Task> patrol(VillagerEntity villager, ServerLevel level, Village village,
            Set<BlockPos> unreachable) {
        List<BlockPos> posts = village.buildings().stream().map(Building::token)
                .filter(pos -> level.isLoaded(pos) && !unreachable.contains(pos)
                        && pos.distSqr(villager.blockPosition()) > 16)
                .toList();
        if (posts.isEmpty()) {
            return Optional.empty();
        }
        BlockPos post = posts.get(villager.getRandom().nextInt(posts.size()));
        return Optional.of(new Task("patrol", () -> post, VillagerAction.IDLE, 60,
                // The patrol breaks off as soon as there is someone to fight.
                () -> villager.tickCount % 10 != 0 || enemy(villager, level, village).isEmpty(), () -> {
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

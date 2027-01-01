package io.github.basmulder03.villagesim.work;

import com.mojang.logging.LogUtils;
import io.github.basmulder03.villagesim.building.Blueprint;
import io.github.basmulder03.villagesim.village.Site;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.villager.VillagerAction;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.slf4j.Logger;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

/**
 * The builder's work on ordered sites. It only ever replaces air, plants, and blocks of the level below, so nothing a
 * player put there is lost.
 */
public final class Builds {
    private static final int LOAD = 16;
    private static final Logger LOGGER = LogUtils.getLogger();

    /** One block still to be set. {@code state} is air where an upgrade opens something up. */
    public record Step(BlockPos pos, BlockState state) {
    }

    private Builds() {
    }

    public static BlockPos position(Site site, Blueprint blueprint, int x, int y, int z) {
        return site.origin().offset(new BlockPos(x - blueprint.width() / 2, y, z).rotate(rotation(site)));
    }

    public static Rotation rotation(Site site) {
        return Rotation.values()[Math.floorMod(site.rotation(), 4)];
    }

    /** What is left to do on a site, from the ground up, whatever stands on others last within a layer. */
    public static List<Step> pending(ServerLevel level, Site site) {
        Blueprint blueprint = Blueprint.DATA.all().get(site.blueprint());
        List<Step> steps = new ArrayList<>();
        if (blueprint == null || site.level() < 1 || site.level() > blueprint.levels().size()) {
            return steps;
        }
        for (int y = 0; y < blueprint.levels().get(site.level() - 1).size(); y++) {
            List<Step> loose = new ArrayList<>();
            for (int z = 0; z < blueprint.depth(); z++) {
                for (int x = 0; x < blueprint.width(); x++) {
                    String wanted = blueprint.at(site.level(), x, y, z);
                    if (wanted == null) {
                        continue;
                    }
                    BlockPos pos = position(site, blueprint, x, y, z);
                    BlockState state = state(wanted).rotate(level, pos, rotation(site));
                    BlockState now = level.getBlockState(pos);
                    if (now.getBlock() == state.getBlock() || !replaceable(site, blueprint, now, x, y, z)
                            || state.isAir() && now.isAir()) {
                        continue;
                    }
                    (state.isCollisionShapeFullBlock(level, pos) || state.isAir() ? steps : loose)
                            .add(new Step(pos, state));
                }
            }
            steps.addAll(loose);
        }
        return steps;
    }

    /** What the builder still needs for the site, item by item. */
    public static Map<Item, Integer> needed(ServerLevel level, Site site) {
        Map<Item, Integer> needed = new LinkedHashMap<>();
        pending(level, site).stream().map(step -> step.state().getBlock().asItem()).filter(item -> item != Items.AIR)
                .forEach(item -> needed.merge(item, 1, Integer::sum));
        return needed;
    }

    /** The materials no storage or builder holds, as one line per site. */
    public static List<Component> missing(ServerLevel level, Village village) {
        List<Component> lines = new ArrayList<>();
        for (Site site : village.sites()) {
            if (site.done()) {
                continue;
            }
            List<String> lacking = new ArrayList<>();
            Map<Item, Integer> wanted = site.blueprint().equals(Mining.MINE) ? Mining.needed(level, site)
                    : needed(level, site);
            wanted.forEach((item, count) -> {
                int held = Tasks.storage(level, village).stream()
                        .mapToInt(pos -> Tasks.chest(level, pos).countItem(item)).sum()
                        + Requests.villagers(level, village).stream()
                                .mapToInt(villager -> villager.getInventory().countItem(item)).sum();
                if (held < count) {
                    lacking.add((count - held) + "x " + BuiltInRegistries.ITEM.getKey(item).getPath());
                }
            });
            if (!lacking.isEmpty()) {
                lines.add(Component.translatable("message.villagesim.build_needs", site.blueprint(),
                        String.join(", ", lacking)));
            }
        }
        return lines;
    }

    static Optional<Task> next(VillagerEntity builder, ServerLevel level, Village village, List<BlockPos> storage,
            Set<BlockPos> unreachable) {
        for (Site site : village.sites()) {
            // Mines are the miner's; a blueprint that no longer exists waits for its datapack.
            if (site.done() || !Blueprint.DATA.all().containsKey(site.blueprint())) {
                continue;
            }
            List<Step> steps = pending(level, site);
            if (steps.isEmpty()) {
                finished(level, village, site);
                continue;
            }
            SimpleContainer carried = builder.getInventory();
            for (Step step : steps) {
                BlockPos stand = outside(level, site, step.pos());
                if (unreachable.contains(stand) || !placeable(level, step)) {
                    continue;
                }
                Item item = step.state().getBlock().asItem();
                if (step.state().isAir() || item == Items.AIR || carried.countItem(item) > 0) {
                    return Optional.of(new Task("build", () -> stand, VillagerAction.WORK, 10,
                            () -> level.getBlockState(step.pos()).getBlock() != step.state().getBlock(),
                            () -> place(builder, level, step)));
                }
                Optional<BlockPos> chest = storage.stream()
                        .filter(pos -> Tasks.chest(level, pos).countItem(item) > 0).findFirst();
                if (chest.isPresent()) {
                    int count = (int) Math.min(LOAD,
                            steps.stream().filter(other -> other.state().getBlock().asItem() == item).count());
                    return Optional.of(new Task("fetch material", chest::get, VillagerAction.WORK, 10,
                            () -> Tasks.chest(level, chest.get()).countItem(item) > 0,
                            () -> fetch(Tasks.chest(level, chest.get()), carried, item, count)));
                }
            }
        }
        return Optional.empty();
    }

    static Optional<Task> mine(VillagerEntity miner, ServerLevel level, Village village, List<BlockPos> storage,
            Set<BlockPos> unreachable) {
        for (Site site : village.sites()) {
            if (site.done() || !site.blueprint().equals(Mining.MINE)) {
                continue;
            }
            if (Mining.next(level, site).isEmpty()) {
                finished(level, village, site);
                continue;
            }
            Optional<Task> task = Mining.task(miner, level, site, storage, unreachable);
            if (task.isPresent()) {
                return task;
            }
        }
        return Optional.empty();
    }

    static void fetch(Container chest, SimpleContainer carried, Item item, int count) {
        for (int slot = 0; slot < chest.getContainerSize() && count > 0; slot++) {
            if (chest.getItem(slot).is(item) && carried.canAddItem(chest.getItem(slot))) {
                ItemStack taken = chest.removeItem(slot, count);
                count -= taken.getCount();
                carried.addItem(taken);
            }
        }
    }

    static void place(VillagerEntity builder, ServerLevel level, Step step) {
        BlockState state = step.state();
        Item item = state.getBlock().asItem();
        if (!state.isAir() && item != Items.AIR) {
            if (builder.getInventory().removeItemType(item, 1).isEmpty()) {
                return;
            }
        }
        // Whatever stood there (a plant, or the level below) is taken along.
        level.destroyBlock(step.pos(), true, builder);
        level.setBlock(step.pos(), state, Block.UPDATE_ALL);
        if (state.getBlock() instanceof DoorBlock) {
            level.setBlock(second(step), state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        } else if (state.getBlock() instanceof BedBlock) {
            level.setBlock(second(step), state.setValue(BedBlock.PART, BedPart.HEAD), Block.UPDATE_ALL);
        }
        builder.addExperience(1);
    }

    /** Whether the block would stay there, with nobody and no player's block in its way. */
    static boolean placeable(ServerLevel level, Step step) {
        return (step.state().isAir() || step.state().canSurvive(level, step.pos()))
                && level.isUnobstructed(step.state(), step.pos(), CollisionContext.empty())
                && (second(step) == null || level.getBlockState(second(step)).canBeReplaced());
    }

    /** The cell a door or bed also takes, or null. */
    private static BlockPos second(Step step) {
        if (step.state().getBlock() instanceof DoorBlock) {
            return step.pos().above();
        }
        return step.state().getBlock() instanceof BedBlock
                ? step.pos().relative(step.state().getValue(BedBlock.FACING)) : null;
    }

    private static void finished(ServerLevel level, Village village, Site site) {
        VillageStore.find(level.getServer(), village.id()).ifPresent(current -> {
            VillageStore.save(level.getServer(), current.withSites(current.sites().stream()
                    .map(other -> other.equals(site)
                            ? new Site(site.blueprint(), site.level(), site.origin(), site.rotation(), true) : other)
                    .toList()));
            level.players().stream().filter(player -> current.claims(player.blockPosition()))
                    .forEach(player -> player.sendSystemMessage(
                            Component.translatable("message.villagesim.build_done", site.blueprint())));
        });
    }

    /** Where to stand for a block: on the ring around the footprint, so the builder is never walled in. */
    private static BlockPos outside(ServerLevel level, Site site, BlockPos block) {
        Blueprint blueprint = Blueprint.DATA.all().get(site.blueprint());
        BlockPos a = position(site, blueprint, 0, 0, 0);
        BlockPos b = position(site, blueprint, blueprint.width() - 1, 0, blueprint.depth() - 1);
        int minX = Math.min(a.getX(), b.getX()) - 1;
        int maxX = Math.max(a.getX(), b.getX()) + 1;
        int minZ = Math.min(a.getZ(), b.getZ()) - 1;
        int maxZ = Math.max(a.getZ(), b.getZ()) + 1;
        List<BlockPos> ring = new ArrayList<>();
        for (int x = minX; x <= maxX; x++) {
            ring.add(new BlockPos(x, site.origin().getY(), minZ));
            ring.add(new BlockPos(x, site.origin().getY(), maxZ));
        }
        for (int z = minZ + 1; z < maxZ; z++) {
            ring.add(new BlockPos(minX, site.origin().getY(), z));
            ring.add(new BlockPos(maxX, site.origin().getY(), z));
        }
        return ring.stream().min(Comparator.comparingDouble(pos -> pos.distSqr(block))).orElseThrow();
    }

    private static boolean replaceable(Site site, Blueprint blueprint, BlockState now, int x, int y, int z) {
        if (now.canBeReplaced()) {
            return true;
        }
        if (site.level() < 2) {
            return false;
        }
        String before = blueprint.at(site.level() - 1, x, y, z);
        return before != null && now.getBlock() == state(before).getBlock();
    }

    private static BlockState state(String text) {
        try {
            //? if >=26.1 {
            /*return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, text, false).blockState();
            *///?} else {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false).blockState();
            //?}
        } catch (CommandSyntaxException e) {
            LOGGER.error("Blueprint block {} does not exist", text, e);
            return Blocks.AIR.defaultBlockState();
        }
    }
}

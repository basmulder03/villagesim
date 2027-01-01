package io.github.basmulder03.villagesim.work;

import io.github.basmulder03.villagesim.VillageSim;
import io.github.basmulder03.villagesim.registry.Made;
import io.github.basmulder03.villagesim.village.Site;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.villager.VillagerAction;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The miner's work on a mine site. Only natural blocks are dug, and nothing is dug while water or lava touches it:
 * the fluid is sealed with cobblestone first. Without the material to seal or support, the miner stops.
 */
public final class Mining {
    /** The site blueprint name of a mine. */
    public static final String MINE = "mine";
    public static final TagKey<Block> MINEABLE = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(VillageSim.MOD_ID, "mineable"));
    private static final int LOAD = 16;
    // The common tag by name: 26.3 deprecates NeoForge's constant for it.
    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("c", "ores"));

    /** One block to change: dug when {@code item} is null, else placed. */
    public record Work(BlockPos stand, BlockPos pos, BlockState state, Item item) {
    }

    private Mining() {
    }

    public static BlockPos position(Site site, MinePlan.Spot spot) {
        return site.origin().offset(new BlockPos(spot.side(), spot.up(), spot.forward()).rotate(Builds.rotation(site)));
    }

    /** The first thing left to do, or empty when the mine is finished. */
    public static Optional<Work> next(ServerLevel level, Site site) {
        for (MinePlan.Slice slice : MinePlan.slices()) {
            BlockPos stand = position(site, slice.stand());
            // Seal first: a cell and everything around it has to be dry.
            for (MinePlan.Spot spot : slice.open()) {
                BlockPos pos = position(site, spot);
                for (Direction direction : Direction.values()) {
                    if (!level.getFluidState(pos.relative(direction)).isEmpty()) {
                        return Optional.of(seal(stand, pos.relative(direction)));
                    }
                }
                if (!level.getFluidState(pos).isEmpty()) {
                    return Optional.of(seal(stand, pos));
                }
            }
            for (MinePlan.Spot spot : slice.open()) {
                BlockPos pos = position(site, spot);
                BlockState state = level.getBlockState(pos);
                MinePlan.Part part = slice.build().get(spot);
                if (!state.isAir() && (part == null || !state.is(block(part))) && diggable(level, pos, state)) {
                    return Optional.of(dig(stand, pos));
                }
                // Ore showing in the walls, roof or floor is taken too; the floor is filled again below.
                for (Direction direction : Direction.values()) {
                    BlockPos beside = pos.relative(direction);
                    if (level.getBlockState(beside).is(ORES)) {
                        return Optional.of(dig(stand, beside));
                    }
                }
            }
            for (MinePlan.Spot spot : slice.floor()) {
                BlockPos pos = position(site, spot);
                if (level.getBlockState(pos).canBeReplaced()) {
                    return Optional.of(seal(stand, pos));
                }
            }
            for (Map.Entry<MinePlan.Spot, MinePlan.Part> part : slice.build().entrySet()) {
                BlockPos pos = position(site, part.getKey());
                Block block = block(part.getValue());
                if (level.getBlockState(pos).canBeReplaced()) {
                    return Optional.of(new Work(stand, pos, block.defaultBlockState(), block.asItem()));
                }
            }
        }
        return Optional.empty();
    }

    /** Supports and torches the plan still has to place. */
    static Map<Item, Integer> needed(ServerLevel level, Site site) {
        Map<Item, Integer> needed = new LinkedHashMap<>();
        for (MinePlan.Slice slice : MinePlan.slices()) {
            slice.build().forEach((spot, part) -> {
                if (!level.getBlockState(position(site, spot)).is(block(part))) {
                    needed.merge(block(part).asItem(), 1, Integer::sum);
                }
            });
        }
        return needed;
    }

    /** The cells of the plan that are not open yet, for the debug view. */
    public static List<BlockPos> planned(ServerLevel level, Site site) {
        List<BlockPos> planned = new ArrayList<>();
        MinePlan.slices().forEach(slice -> slice.open().stream().map(spot -> position(site, spot))
                .filter(pos -> !level.getBlockState(pos).isAir()).forEach(planned::add));
        return planned;
    }

    /** Empty when there is nothing to do here, also when material is missing. */
    static Optional<Task> task(VillagerEntity miner, ServerLevel level, Site site, List<BlockPos> storage,
            Set<BlockPos> unreachable) {
        Optional<Work> next = next(level, site);
        if (next.isEmpty() || unreachable.contains(next.get().stand())) {
            return Optional.empty();
        }
        Work work = next.get();
        SimpleContainer carried = miner.getInventory();
        Item item = work.item();
        if (item == null) {
            return Optional.of(new Task("mine", work::stand, VillagerAction.WORK, 20,
                    () -> !level.getBlockState(work.pos()).isAir(), () -> mine(miner, level, work.pos())));
        }
        if (carried.countItem(item) > 0) {
            return Optional.of(new Task("support", work::stand, VillagerAction.WORK, 10,
                    () -> level.getBlockState(work.pos()).canBeReplaced(), () -> {
                        if (!carried.removeItemType(item, 1).isEmpty()) {
                            level.setBlockAndUpdate(work.pos(), work.state());
                        }
                    }));
        }
        return storage.stream().filter(pos -> Tasks.chest(level, pos).countItem(item) > 0).findFirst()
                .map(chest -> new Task("fetch material", () -> chest, VillagerAction.WORK, 10,
                        () -> Tasks.chest(level, chest).countItem(item) > 0,
                        () -> Builds.fetch(Tasks.chest(level, chest), carried, item, LOAD)));
    }

    static void mine(VillagerEntity miner, ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        List<ItemStack> drops = Block.getDrops(state, level, pos, null, miner, new ItemStack(Items.IRON_PICKAXE));
        level.destroyBlock(pos, false, miner);
        Offline.gathered(miner, drops);
        for (ItemStack drop : Made.mark(drops)) {
            ItemStack left = miner.getInventory().addItem(drop);
            if (!left.isEmpty()) {
                Block.popResource(level, pos, left);
            }
        }
        miner.addExperience(1);
    }

    private static Work dig(BlockPos stand, BlockPos pos) {
        return new Work(stand, pos, Blocks.AIR.defaultBlockState(), null);
    }

    private static Work seal(BlockPos stand, BlockPos pos) {
        return new Work(stand, pos, Blocks.COBBLESTONE.defaultBlockState(), Items.COBBLESTONE);
    }

    private static Block block(MinePlan.Part part) {
        return switch (part) {
            case FENCE -> Blocks.OAK_FENCE;
            case PLANKS -> Blocks.OAK_PLANKS;
            case TORCH -> Blocks.TORCH;
        };
    }

    /** Natural ground and plants; never containers, bedrock or anything a player built. */
    private static boolean diggable(ServerLevel level, BlockPos pos, BlockState state) {
        return !state.hasBlockEntity() && state.getDestroySpeed(level, pos) >= 0
                && (state.is(MINEABLE) || state.canBeReplaced());
    }
}

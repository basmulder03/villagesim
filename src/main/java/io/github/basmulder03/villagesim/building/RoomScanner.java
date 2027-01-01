package io.github.basmulder03.villagesim.building;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Finds the closed space that contains a position. */
public final class RoomScanner {
    /** @param inside the free cells; @param edge the blocks closing them in */
    public record Room(Set<BlockPos> inside, Set<BlockPos> edge, BlockPos min, BlockPos max) {
    }

    private RoomScanner() {
    }

    /** Empty when the start is solid, or the space is larger than {@code limit} cells (so it is not closed). */
    public static Optional<Room> scan(Level level, BlockPos start, int limit) {
        if (!level.isLoaded(start) || closes(level, start)) {
            return Optional.empty();
        }
        Set<BlockPos> inside = new HashSet<>();
        Set<BlockPos> edge = new HashSet<>();
        Deque<BlockPos> open = new ArrayDeque<>();
        inside.add(start.immutable());
        open.add(start);
        BlockPos min = start;
        BlockPos max = start;
        while (!open.isEmpty()) {
            BlockPos cell = open.remove();
            min = BlockPos.min(min, cell);
            max = BlockPos.max(max, cell);
            for (Direction direction : Direction.values()) {
                BlockPos next = cell.relative(direction);
                if (inside.contains(next) || edge.contains(next)) {
                    continue;
                }
                if (!level.isLoaded(next)) {
                    return Optional.empty();
                }
                if (closes(level, next)) {
                    edge.add(next);
                } else if (inside.size() >= limit) {
                    return Optional.empty();
                } else {
                    inside.add(next);
                    open.add(next);
                }
            }
        }
        return Optional.of(new Room(inside, edge, min.immutable(), max.immutable()));
    }

    /** Whether a block can be part of a room's walls, floor or roof. Furniture such as beds and chests is not. */
    private static boolean closes(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isCollisionShapeFullBlock(level, pos) || state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS)
                || state.is(BlockTags.STAIRS) || state.is(BlockTags.SLABS) || state.is(BlockTags.FENCES)
                || state.is(BlockTags.FENCE_GATES) || state.is(BlockTags.WALLS)
                || state.getBlock() instanceof IronBarsBlock;
    }
}

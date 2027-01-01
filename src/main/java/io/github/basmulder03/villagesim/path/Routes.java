package io.github.basmulder03.villagesim.path;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Long routes through the world: one {@link RegionGraph} per dimension, with a limit per tick. Server side. */
public final class Routes {
    /** Searches allowed in one tick; the rest wait for a later one. */
    private static final int PER_TICK = 4;
    private static final int MAX_REGIONS = 4000;
    private static final Map<ResourceKey<Level>, RegionGraph> GRAPHS = new HashMap<>();
    private static int searches;

    private Routes() {
    }

    /**
     * Waypoints from beside one position to beside another. Empty list: there is no way. No value: the budget of
     * this tick is used up, ask again.
     */
    public static Optional<List<BlockPos>> find(ServerLevel level, BlockPos from, BlockPos to) {
        if (searches >= PER_TICK) {
            return Optional.empty();
        }
        searches++;
        Optional<Cell> start = stand(level, from, from);
        Optional<Cell> goal = stand(level, to, from);
        if (start.isEmpty() || goal.isEmpty()) {
            return Optional.of(List.of());
        }
        return Optional.of(graph(level).route(start.get(), goal.get(), MAX_REGIONS).stream()
                .map(cell -> new BlockPos(cell.x(), cell.y(), cell.z())).toList());
    }

    public static int builtSections(ServerLevel level) {
        return graph(level).builtSections();
    }

    private static RegionGraph graph(ServerLevel level) {
        return GRAPHS.computeIfAbsent(level.dimension(),
                key -> new RegionGraph(cell -> standable(level, new BlockPos(cell.x(), cell.y(), cell.z()))));
    }

    /** Where to stand for something at {@code at}, which may itself be solid; the side nearest {@code from} wins. */
    private static Optional<Cell> stand(ServerLevel level, BlockPos at, BlockPos from) {
        return BlockPos.betweenClosedStream(at.offset(-1, -2, -1), at.offset(1, 1, 1))
                .filter(pos -> standable(level, pos))
                .map(BlockPos::immutable)
                .min(Comparator.<BlockPos>comparingDouble(pos -> pos.distSqr(at))
                        .thenComparingDouble(pos -> pos.distSqr(from)))
                .map(pos -> new Cell(pos.getX(), pos.getY(), pos.getZ()));
    }

    static boolean standable(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockPos below = pos.below();
        VoxelShape floor = level.getBlockState(below).getCollisionShape(level, below);
        // Nothing to stand on, or a fence or wall, which is too high to step onto.
        return !floor.isEmpty() && floor.max(Direction.Axis.Y) <= 1
                && passable(level, pos, 0.5) && passable(level, pos.above(), 0);
    }

    /** Free of fluid and of anything higher than {@code allowed}; villagers open wooden doors. */
    private static boolean passable(ServerLevel level, BlockPos pos, double allowed) {
        BlockState state = level.getBlockState(pos);
        if (!state.getFluidState().isEmpty()) {
            return false;
        }
        VoxelShape shape = state.getCollisionShape(level, pos);
        return shape.isEmpty() || DoorBlock.isWoodenDoor(state) || shape.max(Direction.Axis.Y) <= allowed;
    }

    public static void onBlockChange(BlockEvent.NeighborNotifyEvent event) {
        if (event.getLevel() instanceof ServerLevel level && GRAPHS.containsKey(level.dimension())) {
            BlockPos pos = event.getPos();
            graph(level).changed(pos.getX(), pos.getY(), pos.getZ());
        }
    }

    public static void onChunkLoad(ChunkEvent.Load event) {
        chunkChanged(event.getLevel(), event.getChunk().getPos().getWorldPosition());
    }

    public static void onChunkUnload(ChunkEvent.Unload event) {
        chunkChanged(event.getLevel(), event.getChunk().getPos().getWorldPosition());
    }

    private static void chunkChanged(LevelAccessor accessor, BlockPos corner) {
        if (accessor instanceof ServerLevel level && GRAPHS.containsKey(level.dimension())) {
            graph(level).changedChunk(corner.getX() >> 4, corner.getZ() >> 4);
        }
    }

    public static void tick(ServerTickEvent.Pre event) {
        searches = 0;
    }

    public static void reset(ServerStoppedEvent event) {
        GRAPHS.clear();
    }
}

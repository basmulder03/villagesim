package io.github.basmulder03.villagesim.block;

import io.github.basmulder03.villagesim.building.BuildingService;
import io.github.basmulder03.villagesim.building.BuildingType;
import io.github.basmulder03.villagesim.command.VillageSimCommand;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
//? if >=26.1 {
/*import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.block.state.properties.EnumProperty;
*///?} else {
import net.minecraft.world.level.block.state.properties.DirectionProperty;
//?}

/**
 * A sign hung on the wall next to a door that says what the room behind it is. Right-click to have it checked again.
 * Red means the room does not meet the requirements.
 */
public final class StructureTokenBlock extends Block {
    //? if >=26.1 {
    /*public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    *///?} else {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    //?}
    public static final BooleanProperty VALID = BooleanProperty.create("valid");
    private static final Map<Direction, VoxelShape> SHAPES = Map.of(
            Direction.NORTH, Block.box(3, 3, 15, 13, 13, 16), Direction.SOUTH, Block.box(3, 3, 0, 13, 13, 1),
            Direction.WEST, Block.box(15, 3, 3, 16, 13, 13), Direction.EAST, Block.box(0, 3, 3, 1, 13, 13));

    private final BuildingType type;

    public StructureTokenBlock(BuildingType type, Properties properties) {
        super(properties);
        this.type = type;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(VALID, false));
    }

    public BuildingType type() {
        return type;
    }

    public static boolean is(BlockState state, BuildingType type) {
        return state.getBlock() instanceof StructureTokenBlock token && token.type == type;
    }

    /** The lower half of the door in the same wall, directly beside the block the token hangs on. */
    public static Optional<BlockPos> doorBeside(BlockGetter level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof StructureTokenBlock)) {
            return Optional.empty();
        }
        Direction facing = state.getValue(FACING);
        BlockPos wall = pos.relative(facing.getOpposite());
        for (BlockPos beside : new BlockPos[] {wall.relative(facing.getClockWise()),
                wall.relative(facing.getCounterClockWise())}) {
            BlockState door = level.getBlockState(beside);
            if (door.getBlock() instanceof DoorBlock) {
                return Optional.of(door.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? beside.below() : beside);
            }
        }
        return Optional.empty();
    }

    /** Turns the token red or back. */
    public static void show(ServerLevel level, BlockPos pos, boolean valid) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof StructureTokenBlock && state.getValue(VALID) != valid) {
            level.setBlock(pos, state.setValue(VALID, valid), UPDATE_CLIENTS);
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, VALID);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (face.getAxis().isVertical()) {
            return null;
        }
        BlockState state = defaultBlockState().setValue(FACING, face);
        BlockPos pos = context.getClickedPos();
        return state.canSurvive(context.getLevel(), pos) && doorBeside(context.getLevel(), pos, state).isPresent()
                ? state : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos wall = pos.relative(facing.getOpposite());
        return level.getBlockState(wall).isFaceSturdy(level, wall, facing);
    }

    /** Falls off when its wall goes. Without its door it stays and turns red at the next check. */
    @Override
    //? if >=26.1 {
    /*protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation,
            boolean movedByPiston) {
    *///?} else {
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from,
            boolean movedByPiston) {
    //?}
        if (!level.isClientSide() && !state.canSurvive(level, pos)) {
            level.destroyBlock(pos, true);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(BuildingService.register(server, pos, type, player.getUUID(),
                    VillageSimCommand.allowed(serverPlayer.createCommandSourceStack())).message());
        }
        return InteractionResult.SUCCESS;
    }
}

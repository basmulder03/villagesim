package io.github.basmulder03.villagesim.life;

import io.github.basmulder03.villagesim.block.StructureTokenBlock;
import io.github.basmulder03.villagesim.building.Building;
import io.github.basmulder03.villagesim.building.BuildingType;
import io.github.basmulder03.villagesim.registry.ModEntities;
import io.github.basmulder03.villagesim.village.History;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
//? if >=26.1 {
/*import net.minecraft.world.level.block.entity.SignTextSlot;
*///?}

/** What a village does about a death: the family mourns, and a church buries the dead beside it. */
public final class Deaths {
    private static final int MOURNING = 2 * History.DAY;
    private static final int ROWS = 4;
    private static final int GRAVES_A_ROW = 6;

    private Deaths() {
    }

    public static void on(ServerLevel level, VillagerEntity dead) {
        Optional<Village> village = VillageStore.at(level, dead.blockPosition());
        if (village.isEmpty()) {
            return;
        }
        level.getEntities(ModEntities.VILLAGER.get(), other -> other != dead && other.isAlive()
                        && (other.isChildOf(dead) || dead.isChildOf(other)
                        || dead.home().isPresent() && other.home().equals(dead.home())))
                .forEach(relative -> relative.mourn(MOURNING));
        village.get().buildings().stream()
                .filter(building -> building.valid() && building.type().equals(BuildingType.CHURCH.id()))
                .findFirst().ifPresent(church -> bury(level, village.get(), church, dead));
        village.get().owner().map(id -> level.getServer().getPlayerList().getPlayer(id))
                .ifPresent((ServerPlayer owner) -> owner.sendSystemMessage(Component.translatable(
                        "message.villagesim.died", dead.getName(), village.get().name())));
    }

    /**
     * Puts a headstone with a name sign in the first free spot of the rows in front of the church token. With no spot
     * left there is no grave.
     */
    private static void bury(ServerLevel level, Village village, Building church, VillagerEntity dead) {
        var state = level.getBlockState(church.token());
        if (!(state.getBlock() instanceof StructureTokenBlock)) {
            return;
        }
        Direction out = state.getValue(StructureTokenBlock.FACING);
        Direction along = out.getClockWise();
        for (int row = 0; row < ROWS; row++) {
            for (int place = 1; place <= GRAVES_A_ROW; place++) {
                BlockPos column = church.token().relative(along, place * 2).relative(out, 2 + row * 3);
                BlockPos at = new BlockPos(column.getX(),
                        level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column).getY(),
                        column.getZ());
                BlockPos stone = at.relative(out.getOpposite());
                if (Math.abs(at.getY() - church.token().getY()) <= 4 && free(level, village, at)
                        && free(level, village, stone)) {
                    level.setBlock(stone, Blocks.MOSSY_COBBLESTONE_WALL.defaultBlockState(), Block.UPDATE_ALL);
                    level.setBlock(at, Blocks.SPRUCE_SIGN.defaultBlockState().setValue(
                            BlockStateProperties.ROTATION_16, (int) (out.toYRot() / 22.5F) & 15), Block.UPDATE_ALL);
                    if (level.getBlockEntity(at) instanceof SignBlockEntity sign) {
                        write(sign, Component.literal(dead.getName().getString()),
                                Component.translatable("message.villagesim.aged", dead.age()));
                    }
                    return;
                }
            }
        }
    }

    private static void write(SignBlockEntity sign, Component name, Component age) {
        //? if >=26.1 {
        /*sign.updateText(text -> {
            var lines = text.asMutable();
            lines.setLine(1, name);
            lines.setLine(2, age);
            return lines.asImmutable();
        }, SignTextSlot.FRONT);
        *///?} else {
        sign.updateText(text -> text.setMessage(1, name).setMessage(2, age), true);
        //?}
    }

    /** Open ground outside every building. */
    private static boolean free(ServerLevel level, Village village, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos).isAir()
                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                && village.buildings().stream().noneMatch(building -> pos.getX() >= building.min().getX() - 1
                        && pos.getX() <= building.max().getX() + 1 && pos.getZ() >= building.min().getZ() - 1
                        && pos.getZ() <= building.max().getZ() + 1);
    }
}

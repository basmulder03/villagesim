package io.github.basmulder03.villagesim.block;

import io.github.basmulder03.villagesim.village.data.VillageStore;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The heart of a village. Right-clicking it says which village this is. */
public final class TownHallBlock extends Block {
    public TownHallBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(VillageStore.at(server, pos)
                    .map(village -> Component.translatable("message.villagesim.info", village.name(),
                            village.chunks().size(), Component.translatable("role.villagesim."
                                    + village.role(player.getUUID()).name().toLowerCase(java.util.Locale.ROOT))))
                    .orElseGet(() -> Component.translatable("message.villagesim.no_village")));
        }
        return InteractionResult.SUCCESS;
    }
}

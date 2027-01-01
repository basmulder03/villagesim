package io.github.basmulder03.villagesim.building;

import io.github.basmulder03.villagesim.block.StructureTokenBlock;
import io.github.basmulder03.villagesim.command.VillageSimCommand;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.VillageService;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.level.BlockEvent;
//? if >=26.1 {
/*import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
*///?}

/** Applies the village rules when a structure token is hung or taken down. */
public final class TokenEvents {
    private TokenEvents() {
    }

    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof ServerPlayer player)
                || !(event.getPlacedBlock().getBlock() instanceof StructureTokenBlock token)) {
            return;
        }
        VillageService.Result result = BuildingService.register(level, event.getPos(), token.type(), player.getUUID(),
                VillageSimCommand.allowed(player.createCommandSourceStack()));
        player.sendSystemMessage(result.message());
        if (!result.allowed()) {
            event.setCanceled(true);
            // The client already took the token out of the hand.
            player.containerMenu.sendAllDataToRemote();
        }
    }

    /** The town hall token is the owner's; other tokens are the village's. Operators may take any. */
    //? if >=26.1 {
    /*public static void onBreak(BreakBlockEvent event) {
    *///?} else {
    public static void onBreak(BlockEvent.BreakEvent event) {
    //?}
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getPlayer() instanceof ServerPlayer player)
                || !(event.getState().getBlock() instanceof StructureTokenBlock token)) {
            return;
        }
        boolean operator = VillageSimCommand.allowed(player.createCommandSourceStack());
        boolean refused = VillageStore.at(level, event.getPos())
                .filter(village -> village.owner().isPresent() && !operator)
                .filter(village -> {
                    Village.Role role = village.role(player.getUUID());
                    return token.type() == BuildingType.TOWN_HALL ? role != Village.Role.OWNER
                            : role == Village.Role.VISITOR;
                })
                .map(village -> {
                    player.sendSystemMessage(
                            Component.translatable("message.villagesim.not_your_village", village.name()));
                    return true;
                })
                .orElse(false);
        if (refused) {
            event.setCanceled(true);
        } else {
            BuildingService.remove(level, event.getPos());
        }
    }
}

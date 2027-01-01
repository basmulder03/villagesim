package io.github.basmulder03.villagesim.village;

import io.github.basmulder03.villagesim.command.VillageSimCommand;
import io.github.basmulder03.villagesim.registry.ModBlocks;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.level.BlockEvent;
//? if >=26.1 {
/*import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
*///?}

/** Applies the village rules when a town hall is placed or broken. */
public final class TownHallEvents {
    private TownHallEvents() {
    }

    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof ServerPlayer player)
                || !event.getPlacedBlock().is(ModBlocks.TOWN_HALL.get())) {
            return;
        }
        VillageService.Result result = VillageService.placeTownHall(level, event.getPos(), player.getUUID(),
                VillageSimCommand.allowed(player.createCommandSourceStack()));
        tell(player, result.message());
        if (!result.allowed()) {
            event.setCanceled(true);
            // The client already took the block out of the hand.
            player.containerMenu.sendAllDataToRemote();
        }
    }

    /** Only the owner (or an operator) may break a town hall. */
    //? if >=26.1 {
    /*public static void onBreak(BreakBlockEvent event) {
    *///?} else {
    public static void onBreak(BlockEvent.BreakEvent event) {
    //?}
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getPlayer() instanceof ServerPlayer player)
                || !event.getState().is(ModBlocks.TOWN_HALL.get())) {
            return;
        }
        VillageStore.at(level, event.getPos())
                .filter(village -> village.owner().isPresent() && village.role(player.getUUID()) != Village.Role.OWNER)
                .filter(village -> !VillageSimCommand.allowed(player.createCommandSourceStack()))
                .ifPresent(village -> {
                    event.setCanceled(true);
                    tell(player, Component.translatable("message.villagesim.not_your_village", village.name()));
                });
    }

    private static void tell(ServerPlayer player, Component message) {
        //? if >=26.1 {
        /*player.sendSystemMessage(message);
        *///?} else {
        player.sendSystemMessage(message);
        //?}
    }
}

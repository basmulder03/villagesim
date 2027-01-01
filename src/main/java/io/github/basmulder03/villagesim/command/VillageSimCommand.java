package io.github.basmulder03.villagesim.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.basmulder03.villagesim.debug.DebugLayers;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Operator commands: {@code /villagesim village create|list|remove} and {@code /villagesim debug <layer>}. */
public final class VillageSimCommand {
    private VillageSimCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("villagesim")
                //? if >=26.1 {
                /*.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                *///?} else {
                .requires(source -> source.hasPermission(2))
                //?}
                .then(Commands.literal("village")
                        .then(Commands.literal("create")
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(VillageSimCommand::create)))
                        .then(Commands.literal("list").executes(VillageSimCommand::list))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(VillageSimCommand::remove))))
                .then(Commands.literal("debug")
                        .then(Commands.argument("layer", StringArgumentType.word())
                                .suggests((context, builder) ->
                                        SharedSuggestionProvider.suggest(DebugLayers.names(), builder))
                                .executes(VillageSimCommand::debug))));
    }

    private static int debug(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        String layer = StringArgumentType.getString(context, "layer");
        if (!DebugLayers.names().contains(layer)) {
            source.sendFailure(Component.translatable("commands.villagesim.debug.unknown", layer));
            return 0;
        }
        String key = DebugLayers.toggle(player, layer)
                ? "commands.villagesim.debug.on" : "commands.villagesim.debug.off";
        source.sendSuccess(() -> Component.translatable(key, layer), false);
        return 1;
    }

    private static int create(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        Village village = VillageStore.create(source.getLevel(), StringArgumentType.getString(context, "name"),
                BlockPos.containing(source.getPosition()));
        source.sendSuccess(() -> Component.translatable("commands.villagesim.created",
                village.name(), village.center().toShortString()), true);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        List<Village> villages = VillageStore.all(source.getLevel());
        source.sendSuccess(() -> Component.translatable("commands.villagesim.count", villages.size()), false);
        villages.forEach(village -> source.sendSuccess(() -> Component.translatable("commands.villagesim.entry",
                village.name(), village.center().toShortString(), village.id().toString()), false));
        return villages.size();
    }

    private static int remove(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String name = StringArgumentType.getString(context, "name");
        long removed = VillageStore.all(source.getLevel()).stream()
                .filter(village -> village.name().equals(name))
                .filter(village -> VillageStore.remove(source.getLevel(), village.id()))
                .count();
        source.sendSuccess(() -> Component.translatable("commands.villagesim.removed", removed, name), true);
        return (int) removed;
    }
}

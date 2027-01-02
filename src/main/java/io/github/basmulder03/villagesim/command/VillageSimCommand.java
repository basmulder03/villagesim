package io.github.basmulder03.villagesim.command;

import io.github.basmulder03.villagesim.raid.RaidRules;
import io.github.basmulder03.villagesim.village.Progress;
import io.github.basmulder03.villagesim.raid.Raids;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.basmulder03.villagesim.block.StructureTokenBlock;
import io.github.basmulder03.villagesim.building.BuildingService;
import io.github.basmulder03.villagesim.config.ServerConfig;
import io.github.basmulder03.villagesim.debug.DebugLayers;
import io.github.basmulder03.villagesim.village.Claims;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.VillageService;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.village.TradeOffer;
import io.github.basmulder03.villagesim.building.Blueprint;
import io.github.basmulder03.villagesim.wear.Wear;
import io.github.basmulder03.villagesim.villager.VillagerAction;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** The {@code /villagesim} command tree. */
public final class VillageSimCommand {
    static final int MAX_NAME = 64;

    private VillageSimCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("villagesim")
                .then(Commands.literal("village")
                        // For everyone: about the village you stand in. Changes are checked against your role.
                        .then(Commands.literal("info").executes(VillageMemberCommands::info))
                        .then(Commands.literal("requests").executes(VillageMemberCommands::requests))
                        .then(Commands.literal("keep").executes(MoneyCommands::keepList)
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .then(Commands.argument("item", StringArgumentType.greedyString())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                                        TradeOffer.DATA.all().values().stream().map(TradeOffer::item),
                                                        builder))
                                                .executes(MoneyCommands::keep))))
                        .then(Commands.literal("build")
                                .then(Commands.argument("blueprint", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                                Blueprint.DATA.all().keySet(), builder))
                                        .executes(BuildCommands::order)))
                        .then(Commands.literal("upgrade").executes(BuildCommands::upgrade))
                        .then(Commands.literal("skills").executes(VillageMemberCommands::skills)
                                .then(Commands.literal("learn")
                                        .then(Commands.argument("perk", StringArgumentType.word())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                                        Arrays.stream(Progress.Perk.values()).map(Progress.Perk::id),
                                                        builder))
                                                .executes(VillageMemberCommands::learn))))
                        .then(Commands.literal("mine").executes(BuildCommands::mine))
                        .then(Commands.literal("treasury").executes(MoneyCommands::treasury)
                                .then(Commands.literal("deposit")
                                        .then(Commands.argument("coins", IntegerArgumentType.integer(1))
                                                .executes(context -> MoneyCommands.transfer(context, true))))
                                .then(Commands.literal("withdraw")
                                        .then(Commands.argument("coins", IntegerArgumentType.integer(1))
                                                .executes(context -> MoneyCommands.transfer(context, false)))))
                        .then(Commands.literal("loan").executes(MoneyCommands::loan)
                                .then(Commands.literal("take")
                                        .then(Commands.argument("coins", IntegerArgumentType.integer(1))
                                                .executes(MoneyCommands::borrow)))
                                .then(Commands.literal("repay")
                                        .then(Commands.argument("coins", IntegerArgumentType.integer(1))
                                                .executes(MoneyCommands::repay))))
                        .then(Commands.literal("rename")
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(VillageMemberCommands::rename)))
                        .then(Commands.literal("member")
                                .then(Commands.literal("add")
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(context -> VillageMemberCommands.member(context, true))))
                                .then(Commands.literal("remove")
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(context -> VillageMemberCommands.member(context, false)))))
                        // For operators.
                        .then(Commands.literal("create").requires(VillageSimCommand::allowed)
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(VillageSimCommand::create)))
                        .then(Commands.literal("list").requires(VillageSimCommand::allowed)
                                .executes(VillageSimCommand::list))
                        .then(Commands.literal("remove").requires(VillageSimCommand::allowed)
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(VillageSimCommand::remove))))
                .then(Commands.literal("wallet").executes(MoneyCommands::wallet)
                        // For operators, until there is a merchant to earn from.
                        .then(Commands.literal("add").requires(VillageSimCommand::allowed)
                                .then(Commands.argument("coins", IntegerArgumentType.integer(1))
                                        .executes(MoneyCommands::add))))
                // Calls the travelling merchant now, to the village you stand in.
                .then(Commands.literal("merchant").requires(VillageSimCommand::allowed)
                        .executes(MoneyCommands::merchant))
                // Sends a raid against the village you stand in now.
                .then(Commands.literal("raid").requires(VillageSimCommand::allowed)
                        .executes(context -> raid(context.getSource(), RaidRules.Kind.UNDEAD))
                        .then(Commands.literal("necromancer")
                                .executes(context -> raid(context.getSource(), RaidRules.Kind.NECROMANCER)))
                        .then(Commands.literal("pirates")
                                .executes(context -> raid(context.getSource(), RaidRules.Kind.PIRATES))))
                // Does the daily wearing of paths now.
                .then(Commands.literal("wear").requires(VillageSimCommand::allowed).executes(context -> {
                    Wear.update(context.getSource().getLevel());
                    context.getSource().sendSuccess(
                            () -> Component.translatable("commands.villagesim.wear"), false);
                    return 1;
                }))
                .then(Commands.literal("action").requires(VillageSimCommand::allowed)
                        .then(Commands.argument("action", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(VillagerAction.values())
                                                .map(value -> value.name().toLowerCase(Locale.ROOT)), builder))
                                .executes(VillageSimCommand::action)))
                .then(Commands.literal("building").requires(VillageSimCommand::allowed)
                        // Looks at the nearest token again, as right-clicking it would.
                        .then(Commands.literal("check").executes(VillageSimCommand::checkBuilding)))
                .then(Commands.literal("debug").requires(VillageSimCommand::allowed)
                        .then(Commands.argument("layer", StringArgumentType.word())
                                .suggests((context, builder) ->
                                        SharedSuggestionProvider.suggest(DebugLayers.names(), builder))
                                .executes(VillageSimCommand::debug))));
    }

    private static int raid(CommandSourceStack source, RaidRules.Kind kind) {
        var level = source.getLevel();
        var village = VillageStore.at(level, BlockPos.containing(source.getPosition()));
        if (village.isEmpty()) {
            source.sendFailure(Component.translatable("message.villagesim.no_village_here"));
            return 0;
        }
        int came = Raids.start(level, village.get(), kind);
        source.sendSuccess(() -> Component.translatable("message.villagesim.raid", village.get().name(), came),
                false);
        return came;
    }

    private static int checkBuilding(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        // The console counts as nobody in particular; the command is for operators anyway.
        UUID player = source.getPlayer() == null ? new UUID(0, 0) : source.getPlayer().getUUID();
        ServerLevel level = source.getLevel();
        BlockPos from = BlockPos.containing(source.getPosition());
        Optional<BlockPos> token = BlockPos.betweenClosedStream(from.offset(-8, -8, -8), from.offset(8, 8, 8))
                .filter(pos -> level.getBlockState(pos).getBlock() instanceof StructureTokenBlock)
                .map(BlockPos::immutable)
                .min(Comparator.comparingDouble(pos -> pos.distSqr(from)));
        if (token.isEmpty()) {
            source.sendFailure(Component.translatable("commands.villagesim.no_token"));
            return 0;
        }
        StructureTokenBlock block = (StructureTokenBlock) level.getBlockState(token.get()).getBlock();
        VillageService.Result result =
                BuildingService.register(level, token.get(), block.type(), player, true);
        source.sendSuccess(result::message, false);
        return result.allowed() ? 1 : 0;
    }

    /** Development aid: makes the nearest villager within 8 blocks do something, to look at the animation. */
    private static int action(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String wanted = StringArgumentType.getString(context, "action").toUpperCase(Locale.ROOT);
        Optional<VillagerAction> action = Arrays.stream(VillagerAction.values())
                .filter(value -> value.name().equals(wanted)).findFirst();
        if (action.isEmpty()) {
            source.sendFailure(Component.translatable("commands.villagesim.action.unknown", wanted));
            return 0;
        }
        Optional<VillagerEntity> nearest = source.getLevel()
                .getEntitiesOfClass(VillagerEntity.class, AABB.ofSize(source.getPosition(), 16, 16, 16)).stream()
                .min(Comparator.comparingDouble(villager -> villager.distanceToSqr(source.getPosition())));
        nearest.ifPresent(villager -> villager.perform(action.get(), 1200));
        source.sendSuccess(() -> Component.translatable("commands.villagesim.action.done",
                nearest.isPresent() ? 1 : 0), false);
        return nearest.isPresent() ? 1 : 0;
    }

    /** Operators only. Also checked while a debug layer is on, so a demoted operator stops receiving it. */
    public static boolean allowed(CommandSourceStack source) {
        //? if >=26.1 {
        /*return Commands.LEVEL_GAMEMASTERS.check(source.permissions());
        *///?} else {
        return source.hasPermission(2);
        //?}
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
        String name = StringArgumentType.getString(context, "name");
        if (name.length() > MAX_NAME) {
            source.sendFailure(Component.translatable("commands.villagesim.name_too_long", MAX_NAME));
            return 0;
        }
        BlockPos at = BlockPos.containing(source.getPosition());
        Optional<Village> created = VillageStore.create(source.getLevel(), name, at, Optional.empty(),
                Claims.around(at, at, ServerConfig.CLAIM_RADIUS.get()));
        if (created.isEmpty()) {
            source.sendFailure(Component.translatable("commands.villagesim.index_unreadable"));
            return 0;
        }
        Village village = created.get();
        source.sendSuccess(() -> Component.translatable("commands.villagesim.created",
                village.name(), village.center().toShortString()), true);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        Optional<Long> unreadable = VillageStore.unreadable(source.getServer());
        if (unreadable.isEmpty()) {
            source.sendFailure(Component.translatable("commands.villagesim.index_unreadable"));
            return 0;
        }
        List<Village> villages = VillageStore.all(source.getLevel());
        source.sendSuccess(() -> Component.translatable("commands.villagesim.count", villages.size()), false);
        villages.forEach(village -> source.sendSuccess(() -> Component.translatable("commands.villagesim.entry",
                village.name(), village.center().toShortString(), village.id().toString()), false));
        if (unreadable.get() > 0) {
            source.sendFailure(Component.translatable("commands.villagesim.unreadable", unreadable.get()));
        }
        return villages.size();
    }

    /** Accepts a name, or the start of an id (at least 8 characters) when names are shared. */
    private static int remove(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String wanted = StringArgumentType.getString(context, "name");
        List<Village> matches = VillageStore.all(source.getLevel()).stream()
                .filter(village -> village.name().equals(wanted)
                        || wanted.length() >= 8 && village.id().toString().startsWith(wanted))
                .toList();
        if (matches.size() > 1) {
            source.sendFailure(Component.translatable("commands.villagesim.ambiguous", matches.size(), wanted));
            return 0;
        }
        int removed = matches.size() == 1
                && VillageStore.remove(source.getServer(), matches.get(0).id()) ? 1 : 0;
        source.sendSuccess(() -> Component.translatable("commands.villagesim.removed", removed, wanted), true);
        return removed;
    }
}

package io.github.basmulder03.villagesim.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.basmulder03.villagesim.village.Progress;
import io.github.basmulder03.villagesim.village.Reputation;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.work.Builds;
import io.github.basmulder03.villagesim.work.Requests;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Commands about the village the player stands in. Renaming and members are for its owner (and operators). */
final class VillageMemberCommands {
    private VillageMemberCommands() {
    }

    static int info(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        return here(source).map(village -> {
            source.sendSuccess(() -> Component.translatable("message.villagesim.info", village.name(),
                    village.chunks().size(), Component.translatable("role.villagesim."
                            + village.role(player.getUUID()).name().toLowerCase(Locale.ROOT))), false);
            source.sendSuccess(() -> Reputation.describe(village, player.getUUID()), false);
            return 1;
        }).orElse(0);
    }

    static int skills(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        return here(source).map(village -> {
            Progress progress = village.progress();
            source.sendSuccess(() -> Component.translatable("message.villagesim.skills", village.name(),
                    progress.points()), false);
            for (Progress.Perk perk : Progress.Perk.values()) {
                source.sendSuccess(() -> Component.literal(progress.has(perk) ? "[x] " : "[ ] ")
                        .append(perk.id() + ": ")
                        .append(Component.translatable("perk.villagesim." + perk.id())), false);
            }
            return progress.points();
        }).orElse(0);
    }

    /** Only the village's own people spend its points. */
    static int learn(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        Optional<Village> village = here(source);
        Optional<Progress.Perk> perk = Progress.Perk.byId(StringArgumentType.getString(context, "perk"));
        if (village.isEmpty()) {
            return 0;
        }
        ServerPlayer player = source.getPlayer();
        boolean visitor = player == null || village.get().role(player.getUUID()) == Village.Role.VISITOR;
        if (visitor && !VillageSimCommand.allowed(source)) {
            source.sendFailure(Component.translatable("message.villagesim.not_your_village", village.get().name()));
            return 0;
        }
        Progress made = perk.map(village.get().progress()::learn).orElse(village.get().progress());
        if (made.equals(village.get().progress())) {
            source.sendFailure(Component.translatable("message.villagesim.skill_refused"));
            return 0;
        }
        VillageStore.save(source.getServer(), village.get().withProgress(made));
        source.sendSuccess(() -> Component.translatable("message.villagesim.skill_learnt", village.get().name(),
                perk.orElseThrow().id()), false);
        return 1;
    }

    static int requests(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        return here(source).map(village -> {
            source.sendSuccess(() -> Requests.describe(source.getLevel(), village), false);
            Builds.missing(source.getLevel(), village).forEach(line -> source.sendSuccess(() -> line, false));
            return 1;
        }).orElse(0);
    }

    static int rename(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String name = StringArgumentType.getString(context, "name");
        if (name.length() > VillageSimCommand.MAX_NAME) {
            source.sendFailure(Component.translatable("commands.villagesim.name_too_long",
                    VillageSimCommand.MAX_NAME));
            return 0;
        }
        return manage(source, village -> {
            VillageStore.save(source.getServer(), village.withName(name));
            source.sendSuccess(() -> Component.translatable("message.villagesim.renamed", name), true);
        });
    }

    static int member(CommandContext<CommandSourceStack> context, boolean add) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        return manage(source, village -> {
            VillageStore.save(source.getServer(), village.withMember(player.getUUID(), add));
            String key = add ? "message.villagesim.member_added" : "message.villagesim.member_removed";
            source.sendSuccess(() -> Component.translatable(key, player.getDisplayName(), village.name()), true);
        });
    }

    static Optional<Village> here(CommandSourceStack source) {
        Optional<Village> village = VillageStore.at(source.getLevel(), BlockPos.containing(source.getPosition()));
        if (village.isEmpty()) {
            source.sendFailure(Component.translatable("message.villagesim.stand_in_village"));
        }
        return village;
    }

    private static int manage(CommandSourceStack source, Consumer<Village> change) {
        Optional<Village> village = here(source);
        if (village.isEmpty()) {
            return 0;
        }
        ServerPlayer player = source.getPlayer();
        boolean owner = player != null && village.get().role(player.getUUID()) == Village.Role.OWNER;
        if (!owner && !VillageSimCommand.allowed(source)) {
            source.sendFailure(Component.translatable("message.villagesim.not_your_village", village.get().name()));
            return 0;
        }
        change.accept(village.get());
        return 1;
    }
}

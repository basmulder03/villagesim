package io.github.basmulder03.villagesim.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.basmulder03.villagesim.building.Blueprint;
import io.github.basmulder03.villagesim.village.Reputation;
import io.github.basmulder03.villagesim.village.Site;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.work.Builds;
import io.github.basmulder03.villagesim.work.MinePlan;
import io.github.basmulder03.villagesim.work.Mining;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Ordering buildings and upgrades, for the members of a village. */
final class BuildCommands {
    private static final double UPGRADE_RANGE = 8;

    private BuildCommands() {
    }

    /** Orders a building two blocks in front of the player, its door facing them. */
    static int order(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        String name = StringArgumentType.getString(context, "blueprint");
        Blueprint blueprint = Blueprint.DATA.all().get(name);
        if (blueprint == null) {
            return fail(source, "commands.villagesim.build.unknown", name);
        }
        Optional<Village> village = member(source, player);
        if (village.isEmpty()) {
            return 0;
        }
        Site site = site(source, name);
        List<BlockPos> corners = corners(site, blueprint);
        if (!corners.stream().allMatch(village.get()::claims)) {
            return fail(source, "message.villagesim.build_outside");
        }
        for (Site other : village.get().sites()) {
            Blueprint theirs = Blueprint.DATA.all().get(other.blueprint());
            if (theirs != null && overlap(corners, corners(other, theirs))) {
                return fail(source, "message.villagesim.build_overlap");
            }
        }
        List<Site> sites = new ArrayList<>(village.get().sites());
        sites.add(site);
        return save(source, village.get().withSites(sites), site);
    }

    /** Orders a mine whose entrance is two blocks ahead, leading away from the view. */
    static int mine(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        Optional<Village> village = member(source, source.getPlayerOrException());
        if (village.isEmpty()) {
            return 0;
        }
        Site site = site(source, Mining.MINE);
        if (!MinePlan.slices().stream().flatMap(slice -> slice.open().stream())
                .allMatch(spot -> village.get().claims(Mining.position(site, spot)))) {
            return fail(source, "message.villagesim.build_outside");
        }
        if (village.get().sites().stream().anyMatch(other -> !other.done() && other.blueprint().equals(Mining.MINE))) {
            return fail(source, "message.villagesim.build_overlap");
        }
        List<Site> sites = new ArrayList<>(village.get().sites());
        sites.add(site);
        VillageStore.save(source.getServer(), village.get().withSites(sites));
        source.sendSuccess(() -> Component.translatable("message.villagesim.mine_ordered"), false);
        return 1;
    }

    /** A new site two blocks ahead. The command's place and view, like the village it is looked up by. */
    private static Site site(CommandSourceStack source, String name) {
        BlockPos from = BlockPos.containing(source.getPosition());
        Direction facing = Direction.fromYRot(source.getRotation().y);
        // Blueprints have their door to the north, which suits a player looking south.
        int turns = Math.floorMod(facing.get2DDataValue() - Direction.SOUTH.get2DDataValue(), 4);
        return new Site(name, 1, from.relative(facing, 2), turns, false);
    }

    /** Raises the nearest finished building by one level. */
    static int upgrade(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        Optional<Village> village = member(source, player);
        if (village.isEmpty()) {
            return 0;
        }
        Optional<Site> nearest = village.get().sites().stream()
                .filter(site -> site.done() && Blueprint.DATA.all().containsKey(site.blueprint())
                        && site.level() < Blueprint.DATA.all().get(site.blueprint()).levels().size()
                        && site.origin().closerThan(BlockPos.containing(source.getPosition()), UPGRADE_RANGE))
                .min(Comparator.comparingDouble(
                        site -> site.origin().distSqr(BlockPos.containing(source.getPosition()))));
        if (nearest.isEmpty()) {
            return fail(source, "message.villagesim.build_nothing");
        }
        Site old = nearest.get();
        Site raised = new Site(old.blueprint(), old.level() + 1, old.origin(), old.rotation(), false);
        return save(source, village.get().withSites(village.get().sites().stream()
                .map(site -> site.equals(old) ? raised : site).toList()), raised);
    }

    private static int save(CommandSourceStack source, Village village, Site site) {
        VillageStore.save(source.getServer(), village);
        source.sendSuccess(() -> Component.translatable("message.villagesim.build_ordered", site.blueprint(),
                site.level()), false);
        Builds.missing(source.getLevel(), village).forEach(line -> source.sendSuccess(() -> line, false));
        return 1;
    }

    private static Optional<Village> member(CommandSourceStack source, ServerPlayer player) {
        return VillageMemberCommands.here(source).filter(village -> {
            if (Reputation.outlaw(village, player.getUUID()) && !VillageSimCommand.allowed(source)) {
                fail(source, "message.villagesim.outlaw", village.name());
                return false;
            }
            boolean allowed = village.role(player.getUUID()) != Village.Role.VISITOR
                    || VillageSimCommand.allowed(source);
            if (!allowed) {
                fail(source, "message.villagesim.not_your_village", village.name());
            }
            return allowed;
        });
    }

    /** Two opposite corners of the footprint, lowest first. */
    private static List<BlockPos> corners(Site site, Blueprint blueprint) {
        BlockPos a = Builds.position(site, blueprint, 0, 0, 0);
        BlockPos b = Builds.position(site, blueprint, blueprint.width() - 1, 0, blueprint.depth() - 1);
        return List.of(BlockPos.min(a, b), BlockPos.max(a, b));
    }

    private static boolean overlap(List<BlockPos> a, List<BlockPos> b) {
        return a.get(0).getX() <= b.get(1).getX() && b.get(0).getX() <= a.get(1).getX()
                && a.get(0).getZ() <= b.get(1).getZ() && b.get(0).getZ() <= a.get(1).getZ()
                && Math.abs(a.get(0).getY() - b.get(0).getY()) < 8;
    }

    private static int fail(CommandSourceStack source, String key, Object... arguments) {
        source.sendFailure(Component.translatable(key, arguments));
        return 0;
    }
}

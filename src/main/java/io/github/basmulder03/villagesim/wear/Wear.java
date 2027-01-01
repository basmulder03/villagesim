package io.github.basmulder03.villagesim.wear;

import io.github.basmulder03.villagesim.VillageSim;
import io.github.basmulder03.villagesim.config.ServerConfig;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.village.data.WearStore;
import io.github.basmulder03.villagesim.village.data.WearStore.Spot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Elephant paths: steps on grass are counted, once a day busy ground inside a village claim wears to a path, and a
 * path walks faster. Only grass the mod wore itself is ever changed back. Server side.
 */
public final class Wear {
    private static final int DAY = 24000;
    private static final ResourceLocation SPEED = ResourceLocation.fromNamespaceAndPath(VillageSim.MOD_ID, "path");
    private static final Block[] GROUND = {Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT, Blocks.DIRT_PATH};
    private static final double[] BONUS = {0, 0.1, 0.2};

    /** One dimension's counted ground. Steps of the current day are only in memory. */
    private static final class Ground {
        private final Map<BlockPos, Spot> spots = new HashMap<>();
        private final Map<BlockPos, Integer> steps = new HashMap<>();
        private boolean writable = true;
    }

    private static final Map<ResourceKey<Level>, Ground> LEVELS = new HashMap<>();
    private static final Map<Integer, BlockPos> LAST = new HashMap<>();
    private static long day = -1;

    private Wear() {
    }

    /** Called every tick for anyone who walks: counts each new block stepped on and sets the speed on it. */
    public static void step(LivingEntity walker) {
        if (!(walker.level() instanceof ServerLevel level) || !walker.onGround()) {
            return;
        }
        BlockPos under = BlockPos.containing(walker.getX(), walker.getY() - 0.2, walker.getZ());
        if (under.equals(LAST.put(walker.getId(), under))) {
            return;
        }
        Ground ground = ground(level);
        Spot spot = ground.spots.get(under);
        speed(walker, spot == null ? 0 : spot.stage());
        if (ServerConfig.WORN_PATHS.get() && (spot != null || level.getBlockState(under).is(Blocks.GRASS_BLOCK))) {
            ground.steps.merge(under, 1, Integer::sum);
        }
    }

    public static int stage(ServerLevel level, BlockPos pos) {
        Spot spot = ground(level).spots.get(pos);
        return spot == null ? 0 : spot.stage();
    }

    /** For the debug view. */
    public static List<Spot> spots(ServerLevel level) {
        Ground ground = ground(level);
        var all = new HashMap<>(ground.spots);
        ground.steps.forEach((pos, today) -> all.merge(pos, new Spot(pos, today, 0),
                (old, fresh) -> new Spot(pos, old.score() + today, old.stage())));
        return List.copyOf(all.values());
    }

    /** The daily update: today's steps join the score and ground inside a claim changes with it. */
    public static void update(ServerLevel level) {
        Ground ground = ground(level);
        var seen = new HashMap<>(ground.spots);
        ground.steps.keySet().forEach(pos -> seen.putIfAbsent(pos, new Spot(pos, 0, 0)));
        for (Spot spot : seen.values()) {
            BlockPos pos = spot.pos();
            if (!level.isLoaded(pos)) {
                continue;
            }
            // Someone else changed the block: it is theirs now.
            if (!level.getBlockState(pos).is(GROUND[spot.stage()]) || VillageStore.at(level, pos).isEmpty()) {
                ground.spots.remove(pos);
                continue;
            }
            int score = WearRules.score(spot.score(), ground.steps.getOrDefault(pos, 0));
            int stage = apply(level, pos, spot.stage(), WearRules.stage(spot.stage(), score));
            if (score == 0 && stage == 0) {
                ground.spots.remove(pos);
            } else {
                ground.spots.put(pos, new Spot(pos, score, stage));
            }
        }
        ground.steps.clear();
        save(level, ground);
    }

    /** Returns the stage the block has now: plants other than grass tufts stop it from wearing further. */
    private static int apply(ServerLevel level, BlockPos pos, int from, int to) {
        if (from == to) {
            return from;
        }
        BlockState above = level.getBlockState(pos.above());
        if (to > from && !above.isAir()) {
            if (!above.canBeReplaced() || !above.getFluidState().isEmpty()) {
                return from;
            }
            level.destroyBlock(pos.above(), false);
        }
        level.setBlockAndUpdate(pos, GROUND[to].defaultBlockState());
        return to;
    }

    private static void speed(LivingEntity walker, int stage) {
        AttributeInstance speed = walker.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        speed.removeModifier(SPEED);
        if (stage > 0 && ServerConfig.WORN_PATHS.get()) {
            speed.addTransientModifier(
                    new AttributeModifier(SPEED, BONUS[stage], AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private static Ground ground(ServerLevel level) {
        return LEVELS.computeIfAbsent(level.dimension(), key -> {
            Ground ground = new Ground();
            var saved = WearStore.read(level);
            ground.writable = saved.isPresent();
            saved.ifPresent(spots -> spots.stream().filter(spot -> spot.stage() >= 0 && spot.stage() < GROUND.length)
                    .forEach(spot -> ground.spots.put(spot.pos(), spot)));
            return ground;
        });
    }

    private static void save(ServerLevel level, Ground ground) {
        if (ground.writable) {
            WearStore.write(level, new ArrayList<>(ground.spots.values()));
        }
    }

    public static void tick(ServerTickEvent.Post event) {
        long now = event.getServer().overworld().getGameTime() / DAY;
        if (day >= 0 && now != day) {
            event.getServer().getAllLevels().forEach(Wear::update);
            LAST.clear();
        }
        day = now;
    }

    public static void playerTick(PlayerTickEvent.Post event) {
        if (!event.getEntity().isSpectator()) {
            step(event.getEntity());
        }
    }

    public static void reset(ServerStoppingEvent event) {
        LEVELS.clear();
        LAST.clear();
        day = -1;
    }
}

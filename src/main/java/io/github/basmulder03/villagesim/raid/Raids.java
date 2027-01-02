package io.github.basmulder03.villagesim.raid;

import io.github.basmulder03.villagesim.config.ServerConfig;
import io.github.basmulder03.villagesim.debug.DebugShape;
import io.github.basmulder03.villagesim.job.JobType;
import io.github.basmulder03.villagesim.life.Deaths;
import io.github.basmulder03.villagesim.registry.ModEntities;
import io.github.basmulder03.villagesim.village.History;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import io.github.basmulder03.villagesim.work.WorkGoal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
//? if >=26.1 {
/*import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
*///?} else {
import net.minecraft.world.entity.MobSpawnType;
//?}
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Raids on loaded villages: every few nights monsters come in from the edge of the claim and go for the villagers.
 * Some are led by a necromancer who raises more dead; pirates land from the water at coastal villages.
 * Guards and defences decide the outcome; whoever is left of the raiders leaves at dawn.
 */
public final class Raids {
    /** Entity tag that marks a raider; it is saved with the entity. */
    public static final String TAG = "villagesim_raider";
    private static final int CHECK_TICKS = 100;
    private static final int NIGHT_FROM = 13000;
    private static final int NIGHT_TO = 23000;
    /** Smaller villages are left alone, so a new one is not wiped out. */
    static final int MIN_VILLAGERS = 3;
    private static final double SIGHT = 64;
    private static final String NECROMANCER = "villagesim_necromancer";
    private static final int RAISE_TICKS = 200;
    /** A necromancer stops raising once this many raiders are around it. */
    private static final int HORDE = 8;
    private static final int NECROMANCER_HEALTH = 60;
    private static final int TEXT = 0xFFFF4444;

    private Raids() {
    }

    public static void tick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % CHECK_TICKS != 0) {
            return;
        }
        for (ServerLevel level : event.getServer().getAllLevels()) {
            long time = WorkGoal.time(level);
            long day = time / History.DAY;
            long hour = time % History.DAY;
            if (hour < NIGHT_FROM || hour >= NIGHT_TO) {
                end(level);
            } else if (ServerConfig.RAIDS.get() && level.getDifficulty() != Difficulty.PEACEFUL && day > 0
                    && day % ServerConfig.RAID_EVERY_DAYS.get() == 0) {
                for (Village village : VillageStore.all(level)) {
                    if (village.history().raided() != day && level.isPositionEntityTicking(village.center())
                            && villagers(level, village) >= MIN_VILLAGERS) {
                        start(level, village, RaidRules.kind(day, ServerConfig.RAID_EVERY_DAYS.get(),
                                landing(level, village).isPresent()));
                    }
                }
            }
            if (hour >= NIGHT_FROM && hour < NIGHT_TO && event.getServer().getTickCount() % RAISE_TICKS == 0) {
                raise(level);
            }
        }
    }

    private static int villagers(ServerLevel level, Village village) {
        return level.getEntities(ModEntities.VILLAGER.get(),
                villager -> villager.isAlive() && village.claims(villager.blockPosition())).size();
    }

    /** Sends a raid against the village now and notes the day; returns how many raiders came. */
    public static int start(ServerLevel level, Village village, RaidRules.Kind kind) {
        int wanted = RaidRules.raiders(villagers(level, village));
        Optional<BlockPos> shore = kind == RaidRules.Kind.PIRATES ? landing(level, village) : Optional.empty();
        int came = 0;
        for (int i = 0; i < wanted; i++) {
            BlockPos at = shore.orElseGet(() -> edge(level, village));
            Foe foe = shore.isPresent() ? Foe.PIRATE : i % 4 == 3 ? Foe.SKELETON : Foe.ZOMBIE;
            if (kind == RaidRules.Kind.NECROMANCER && i == 0) {
                foe = Foe.NECROMANCER;
            }
            if (level.isLoaded(at) && spawn(level, at, foe).isPresent()) {
                came++;
            }
        }
        VillageStore.save(level.getServer(),
                village.withHistory(village.history().raidedOn(WorkGoal.time(level) / History.DAY)));
        if (came > 0) {
            String key = switch (kind) {
                case UNDEAD -> "message.villagesim.raid";
                case NECROMANCER -> "message.villagesim.raid_necromancer";
                case PIRATES -> shore.isPresent() ? "message.villagesim.raid_pirates" : "message.villagesim.raid";
            };
            Component warning = Component.translatable(key, village.name(), came);
            level.players().stream()
                    .filter(player -> village.claims(player.blockPosition())
                            || village.owner().map(player.getUUID()::equals).orElse(false))
                    .forEach(player -> player.sendSystemMessage(warning));
        }
        return came;
    }

    /** Each living necromancer raises another of the dead beside it. */
    public static void raise(ServerLevel level) {
        List<Entity> raiders = raiders(level);
        for (Entity necromancer : raiders) {
            if (necromancer.isAlive() && tagged(necromancer, NECROMANCER)
                    && raiders.stream().filter(other -> other.distanceToSqr(necromancer) < 256).count() < HORDE) {
                spawn(level, necromancer.blockPosition(), Foe.ZOMBIE);
            }
        }
    }

    /** A spot on the ground just inside the claim, in a random direction from the center. */
    private static BlockPos edge(ServerLevel level, Village village) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                border(village, level.getRandom().nextDouble() * Math.PI * 2));
    }

    private static BlockPos border(Village village, double angle) {
        Vec3 step = new Vec3(Math.cos(angle) * 4, 0, Math.sin(angle) * 4);
        BlockPos at = village.center();
        for (int i = 1; village.claims(village.center().offset((int) (step.x * i), 0, (int) (step.z * i))); i++) {
            at = village.center().offset((int) (step.x * i), 0, (int) (step.z * i));
        }
        return at;
    }

    /**
     * Where pirates come ashore: the first dry ground inward from water at the claim's edge. Empty for a village
     * without a coast.
     */
    private static Optional<BlockPos> landing(ServerLevel level, Village village) {
        for (int direction = 0; direction < 16; direction++) {
            double angle = direction * Math.PI / 8;
            BlockPos border = border(village, angle);
            if (!level.isLoaded(border) || dry(level, border)) {
                continue;
            }
            double far = Math.sqrt(border.distSqr(village.center()));
            for (double distance = far - 4; distance > 4; distance -= 4) {
                BlockPos at = village.center().offset((int) (Math.cos(angle) * distance), 0,
                        (int) (Math.sin(angle) * distance));
                if (level.isLoaded(at) && dry(level, at)) {
                    return Optional.of(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at));
                }
            }
        }
        return Optional.empty();
    }

    private static boolean dry(ServerLevel level, BlockPos column) {
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        return level.getFluidState(top.below()).isEmpty();
    }

    private enum Foe { ZOMBIE, SKELETON, NECROMANCER, PIRATE }

    private static Optional<Monster> spawn(ServerLevel level, BlockPos at, Foe foe) {
        if (!level.getFluidState(at.below()).isEmpty()) {
            return Optional.empty();
        }
        //? if >=26.1 {
        /*EntityType<? extends Monster> type = switch (foe) {
            case ZOMBIE -> EntityTypes.ZOMBIE;
            case SKELETON -> EntityTypes.SKELETON;
            case NECROMANCER -> EntityTypes.EVOKER;
            case PIRATE -> EntityTypes.PILLAGER;
        };
        Monster raider = type.create(level, EntitySpawnReason.EVENT);
        *///?} else {
        EntityType<? extends Monster> type = switch (foe) {
            case ZOMBIE -> EntityType.ZOMBIE;
            case SKELETON -> EntityType.SKELETON;
            case NECROMANCER -> EntityType.EVOKER;
            case PIRATE -> EntityType.PILLAGER;
        };
        Monster raider = type.create(level);
        //?}
        if (raider == null) {
            return Optional.empty();
        }
        raider.setPos(Vec3.atBottomCenterOf(at));
        //? if >=26.1 {
        /*EventHooks.finalizeMobSpawn(raider, level, level.getCurrentDifficultyAt(at), EntitySpawnReason.EVENT, null);
        *///?} else {
        EventHooks.finalizeMobSpawn(raider, level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        //?}
        raider.setPersistenceRequired();
        raider.addTag(TAG);
        if (foe == Foe.NECROMANCER) {
            raider.addTag(NECROMANCER);
            raider.getAttribute(Attributes.MAX_HEALTH).setBaseValue(NECROMANCER_HEALTH);
            raider.setHealth(NECROMANCER_HEALTH);
        }
        if (foe == Foe.NECROMANCER || foe == Foe.PIRATE) {
            raider.setCustomName(Component.translatable("entity.villagesim." + foe.name().toLowerCase(Locale.ROOT)));
        }
        return level.addFreshEntity(raider) ? Optional.of(raider) : Optional.empty();
    }

    /** What raids did to a village while nobody was there. */
    public record Toll(int raids, long coins, int deaths) {
    }

    /**
     * Settles the raids of the days a village was not loaded. Losses are capped: at most one life for the whole
     * absence, never below {@value #MIN_VILLAGERS} villagers, and a tenth of the treasury a raid.
     */
    public static Toll unwatched(ServerLevel level, Village village, List<? extends VillagerEntity> villagers,
            int days) {
        long today = WorkGoal.time(level) / History.DAY;
        if (!ServerConfig.RAIDS.get() || level.getDifficulty() == Difficulty.PEACEFUL
                || villagers.size() < MIN_VILLAGERS) {
            return new Toll(0, 0, 0);
        }
        int raids = RaidRules.missed(today, days, ServerConfig.RAID_EVERY_DAYS.get(), village.history().raided());
        List<VillagerEntity> alive = new ArrayList<>(villagers);
        long coins = 0;
        int deaths = 0;
        for (int raid = 0; raid < raids; raid++) {
            int raiders = RaidRules.raiders(alive.size());
            int defence = alive.stream().mapToInt(Raids::defence).sum();
            long treasury = VillageStore.find(level.getServer(), village.id()).orElseThrow().treasury();
            long lost = RaidRules.coinsLost(raiders, defence, treasury);
            if (lost > 0) {
                VillageStore.save(level.getServer(), VillageStore.find(level.getServer(), village.id()).orElseThrow()
                        .withTransaction(-lost, "raid", ""));
                coins += lost;
            }
            // Arrows are spent whatever the outcome.
            alive.forEach(villager -> villager.ammo().shrink(raiders));
            if (deaths == 0 && RaidRules.kills(raiders, defence, alive.size())) {
                VillagerEntity victim = alive.stream().filter(villager -> defence(villager) == 0).findFirst()
                        .orElse(alive.getFirst());
                alive.remove(victim);
                Deaths.on(level, victim);
                victim.discard();
                deaths++;
            }
        }
        return new Toll(raids, coins, deaths);
    }

    /** How many raiders one villager holds off: none unless a guard, more for a specialist with skill and arms. */
    private static int defence(VillagerEntity villager) {
        JobType job = villager.job().orElse(null);
        if (job == null || !job.is(JobType.GUARD) || villager.isBaby()) {
            return 0;
        }
        boolean armed = !villager.tool().isEmpty() && (job != JobType.ARCHER || !villager.ammo().isEmpty());
        int strength = (job == JobType.GUARD ? 2 : 3) + villager.skillLevel();
        return armed ? strength : 1;
    }

    /** Goals are not saved, so a raider is pointed at the villagers every time it joins a level. */
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Monster raider && isRaider(raider)) {
            raider.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(SIGHT);
            raider.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(raider, VillagerEntity.class, false));
        }
    }

    public static boolean isRaider(Entity entity) {
        return tagged(entity, TAG);
    }

    private static boolean tagged(Entity entity, String tag) {
        //? if >=26.1 {
        /*return entity.entityTags().contains(tag);
        *///?} else {
        return entity.getTags().contains(tag);
        //?}
    }

    /** The raiders of every village leave. */
    public static void end(ServerLevel level) {
        raiders(level).forEach(Entity::discard);
    }

    public static List<Entity> raiders(ServerLevel level) {
        List<Entity> found = new ArrayList<>();
        level.getAllEntities().forEach(entity -> {
            if (isRaider(entity)) {
                found.add(entity);
            }
        });
        return found;
    }

    /** Debug view: each raider near the player, and whom it is after. */
    public static List<DebugShape> shapes(ServerLevel level, ServerPlayer player) {
        List<DebugShape> shapes = new ArrayList<>();
        for (Monster raider : level.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(SIGHT),
                Raids::isRaider)) {
            Vec3 above = raider.position().add(0, raider.getBbHeight() + 0.5, 0);
            shapes.add(DebugShape.label(above, tagged(raider, NECROMANCER) ? "necromancer" : "raider", TEXT));
            if (raider.getTarget() != null) {
                shapes.add(DebugShape.line(above, raider.getTarget().getEyePosition(), TEXT));
            }
        }
        return shapes;
    }
}

package io.github.basmulder03.villagesim.villager;

import io.github.basmulder03.villagesim.config.ServerConfig;
import io.github.basmulder03.villagesim.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
//? if >=26.1 {
/*import net.minecraft.world.entity.npc.villager.Villager;
*///?} else {
import net.minecraft.world.entity.npc.Villager;
//?}

/**
 * Replaces vanilla villagers, however they appear (world generation, curing, eggs, commands). The swap happens on the
 * next tick: entities may not be added while a chunk's entities are loading, and until then nothing is lost.
 */
public final class VillagerConversion {
    private static final List<Villager> PENDING = new ArrayList<>();

    private VillagerConversion() {
    }

    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Villager villager) {
            PENDING.add(villager);
        }
    }

    public static void onTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty() || !ServerConfig.CONVERT_VANILLA_VILLAGERS.get()) {
            PENDING.clear();
            return;
        }
        List<Villager> batch = List.copyOf(PENDING);
        PENDING.clear();
        batch.stream().filter(villager -> !villager.isRemoved()).forEach(VillagerConversion::replace);
    }

    public static void onStopped(ServerStoppedEvent event) {
        PENDING.clear();
    }

    /** The old villager is only removed once the new one is in the world. */
    public static void replace(Villager old) {
        VillagerEntity villager = new VillagerEntity(ModEntities.VILLAGER.get(), old.level());
        //? if >=26.1 {
        /*villager.snapTo(old.getX(), old.getY(), old.getZ(), old.getYRot(), old.getXRot());
        *///?} else {
        villager.moveTo(old.getX(), old.getY(), old.getZ(), old.getYRot(), old.getXRot());
        //?}
        villager.setYHeadRot(old.getYHeadRot());
        villager.setCustomName(old.getCustomName());
        villager.setCustomNameVisible(old.isCustomNameVisible());
        villager.setChild(old.isBaby());
        villager.setFemale(villager.getRandom().nextBoolean());
        villager.setNoAi(old.isNoAi());
        Entity vehicle = old.getVehicle();
        if (old.level().addFreshEntity(villager)) {
            old.stopRiding();
            old.discard();
            if (vehicle != null) {
                //? if >=26.1 {
                /*villager.startRiding(vehicle, true, true);
                *///?} else {
                villager.startRiding(vehicle, true);
                //?}
            }
        }
    }
}

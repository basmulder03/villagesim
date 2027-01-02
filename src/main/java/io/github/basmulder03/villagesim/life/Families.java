package io.github.basmulder03.villagesim.life;

import io.github.basmulder03.villagesim.building.Building;
import io.github.basmulder03.villagesim.building.BuildingType;
import io.github.basmulder03.villagesim.config.ServerConfig;
import io.github.basmulder03.villagesim.registry.ModEntities;
import io.github.basmulder03.villagesim.village.History;
import io.github.basmulder03.villagesim.village.Housing;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import io.github.basmulder03.villagesim.wardrobe.Slot;
import io.github.basmulder03.villagesim.wardrobe.Wardrobes;
import io.github.basmulder03.villagesim.work.Tasks;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Couples living in a home with a bed to spare have children, who live with them. Checked once a day, around noon.
 */
public final class Families {
    private static final int BIRTH_HOUR = 6000;

    private Families() {
    }

    public static void tick(ServerTickEvent.Post event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            if (level.getGameTime() % History.DAY != BIRTH_HOUR || !ServerConfig.CHILDREN.get()) {
                continue;
            }
            for (Village village : VillageStore.all(level)) {
                if (level.isPositionEntityTicking(village.center())) {
                    births(level, village, ServerConfig.BIRTH_CHANCE.get() / 100.0).forEach(child ->
                            village.owner().map(id -> event.getServer().getPlayerList().getPlayer(id))
                                    .ifPresent((ServerPlayer owner) -> owner.sendSystemMessage(
                                            Component.translatable("message.villagesim.born", village.name()))));
                }
            }
        }
    }

    /**
     * At most one child per home, and only while the village has something to eat.
     *
     * @param chance the chance of a child in each home that could have one
     */
    public static List<VillagerEntity> births(ServerLevel level, Village village, double chance) {
        List<VillagerEntity> born = new ArrayList<>();
        boolean food = Tasks.storage(level, village).stream().anyMatch(pos -> Tasks.meal(level, pos).isPresent());
        if (!food) {
            return born;
        }
        List<? extends VillagerEntity> villagers = level.getEntities(ModEntities.VILLAGER.get(),
                villager -> villager.isAlive() && !villager.isMerchant() && village.claims(villager.blockPosition()));
        for (Building home : village.buildings()) {
            if (!home.valid() || !home.type().equals(BuildingType.HOME.id())) {
                continue;
            }
            List<VillagerEntity> residents = new ArrayList<>();
            villagers.stream().filter(villager -> villager.home().equals(Optional.of(home.token())))
                    .forEach(residents::add);
            Optional<VillagerEntity> mother = residents.stream().filter(v -> !v.isBaby() && v.isFemale()).findFirst();
            Optional<VillagerEntity> father = residents.stream().filter(v -> !v.isBaby() && !v.isFemale()).findFirst();
            if (mother.isPresent() && father.isPresent() && residents.size() < Housing.beds(level, home)
                    && level.getRandom().nextDouble() < chance) {
                born.add(child(level, home, mother.get(), father.get()));
            }
        }
        return born;
    }

    private static VillagerEntity child(ServerLevel level, Building home, VillagerEntity mother,
            VillagerEntity father) {
        VillagerEntity child = new VillagerEntity(ModEntities.VILLAGER.get(), level);
        BlockPos at = mother.blockPosition();
        child.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        child.setFemale(level.getRandom().nextBoolean());
        child.setChild(true);
        child.setHome(home.token());
        child.setParents(mother.getUUID(), father.getUUID());
        child.dress(Wardrobes.DEFAULT);
        // Looks like a parent.
        String skin = (level.getRandom().nextBoolean() ? mother : father).outfit().pieces().get(Slot.SKIN);
        if (skin != null) {
            String tone = skin.substring(0, skin.lastIndexOf('_') + 1);
            child.setOutfit(child.outfit().with(Slot.SKIN, tone + (child.isFemale() ? "female" : "male")));
        }
        level.addFreshEntity(child);
        return child;
    }
}

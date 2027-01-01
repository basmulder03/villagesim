package io.github.basmulder03.villagesim.building;

import io.github.basmulder03.villagesim.block.StructureTokenBlock;
import io.github.basmulder03.villagesim.recognition.RecognitionPayload;
import io.github.basmulder03.villagesim.village.Claims;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.village.VillageService;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Registers the buildings that tokens mark, and keeps them up to date. Server side. */
public final class BuildingService {
    private static final double SHOW_RANGE = 48;
    private static int turn;

    private BuildingService() {
    }

    /**
     * A player hung a token, or asked it to look again. A valid town hall founds a village or moves its center; other
     * buildings need a village that claims, or borders, the token.
     */
    public static VillageService.Result register(ServerLevel level, BlockPos token, BuildingType type, UUID player,
            boolean operator) {
        Optional<Village> village = near(level, token);
        if (village.isPresent() && village.get().owner().isPresent()
                && village.get().role(player) == Village.Role.VISITOR && !operator) {
            return refused("message.villagesim.not_your_village", village.get().name());
        }
        if (village.isEmpty() && type != BuildingType.TOWN_HALL) {
            return refused("message.villagesim.no_village_here");
        }
        BuildingCheck.Report report = BuildingCheck.check(level, token, type);
        StructureTokenBlock.show(level, token, report.valid());

        Component message = report.valid()
                ? Component.translatable("message.villagesim.recognised", name(type))
                : problems(type, report.problems());
        if (type == BuildingType.TOWN_HALL && report.valid()) {
            VillageService.Result founded = VillageService.placeTownHall(level, token, player, operator);
            if (!founded.allowed()) {
                StructureTokenBlock.show(level, token, false);
                return founded;
            }
            village = VillageStore.at(level, token);
            message = founded.message();
        }
        if (village.isEmpty() || report.room().isEmpty()) {
            // Nothing to record yet; the token stays so the room can be finished.
            return new VillageService.Result(true, message);
        }
        RoomScanner.Room room = report.room().get();
        if (!VillageService.expand(level, village.get(), room.min(), room.max())) {
            return refused("message.villagesim.too_close_building");
        }
        store(level, village.get().id(),
                new Building(type.id(), token.immutable(), room.min(), room.max(), report.valid()));
        if (report.valid() && level.getPlayerByUUID(player) instanceof ServerPlayer viewer) {
            show(viewer, report);
        }
        return new VillageService.Result(true, message);
    }

    /** Forgets the building of a token that is gone. */
    public static void remove(ServerLevel level, BlockPos token) {
        for (Village village : VillageStore.all(level)) {
            if (village.buildings().stream().anyMatch(building -> building.token().equals(token))) {
                VillageStore.save(level.getServer(), village.withBuildings(village.buildings().stream()
                        .filter(building -> !building.token().equals(token)).toList()));
            }
        }
    }

    /**
     * Looks at one loaded building again each second, so changes to a room show up without heavy tick work.
     * shortcut: a village with many buildings notices slowly; listen to block changes if that matters.
     */
    public static void tick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 0) {
            return;
        }
        List<Runnable> checks = new ArrayList<>();
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (Village village : VillageStore.all(level)) {
                for (Building building : village.buildings()) {
                    if (level.isLoaded(building.token())) {
                        checks.add(() -> recheck(level, village.id(), building));
                    }
                }
            }
        }
        if (!checks.isEmpty()) {
            checks.get(Math.floorMod(turn++, checks.size())).run();
        }
    }

    static void recheck(ServerLevel level, UUID village, Building building) {
        Optional<BuildingType> type = BuildingType.byId(building.type());
        if (type.isEmpty()) {
            return;
        }
        if (!StructureTokenBlock.is(level.getBlockState(building.token()), type.get())) {
            remove(level, building.token());
            return;
        }
        BuildingCheck.Report report = BuildingCheck.check(level, building.token(), type.get());
        StructureTokenBlock.show(level, building.token(), report.valid());
        BlockPos min = report.room().map(RoomScanner.Room::min).orElse(building.min());
        BlockPos max = report.room().map(RoomScanner.Room::max).orElse(building.max());
        Building now = new Building(building.type(), building.token(), min, max, report.valid());
        if (!now.equals(building)) {
            store(level, village, now);
        }
        if (now.valid() && !building.valid()) {
            level.players().stream()
                    .filter(viewer -> building.token().closerToCenterThan(viewer.position(), SHOW_RANGE))
                    .forEach(viewer -> show(viewer, report));
        }
    }

    private static void show(ServerPlayer viewer, BuildingCheck.Report report) {
        report.room().ifPresent(room -> PacketDistributor.sendToPlayer(viewer,
                new RecognitionPayload(room.min(), room.max(), report.found())));
    }

    /** Replaces the record of the same token. A village has one town hall. */
    private static void store(ServerLevel level, UUID id, Building building) {
        VillageStore.find(level.getServer(), id).ifPresent(village -> {
            boolean hall = building.type().equals(BuildingType.TOWN_HALL.id());
            List<Building> buildings = new ArrayList<>(village.buildings());
            buildings.removeIf(old -> old.token().equals(building.token())
                    || hall && old.type().equals(building.type()));
            buildings.add(building);
            VillageStore.save(level.getServer(), village.withBuildings(buildings));
        });
    }

    /** The village claiming this position, or failing that a chunk next to it. */
    private static Optional<Village> near(ServerLevel level, BlockPos pos) {
        return VillageStore.at(level, pos).or(() -> {
            var around = Claims.around(pos, pos, 1);
            return VillageStore.all(level).stream()
                    .filter(village -> village.chunks().stream().anyMatch(around::contains))
                    .findFirst();
        });
    }

    private static Component name(BuildingType type) {
        return Component.translatable("building.villagesim." + type.id());
    }

    private static Component problems(BuildingType type, List<Component> problems) {
        MutableComponent text = Component.translatable("message.villagesim.not_recognised", name(type));
        problems.forEach(problem -> text.append("\n- ").append(problem));
        return text.withStyle(ChatFormatting.RED);
    }

    private static VillageService.Result refused(String key, Object... arguments) {
        return new VillageService.Result(false,
                Component.translatable(key, arguments).withStyle(ChatFormatting.RED));
    }
}

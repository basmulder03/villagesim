package io.github.basmulder03.villagesim.debug;

import io.github.basmulder03.villagesim.command.VillageSimCommand;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Server side of the debug view. A system makes itself visible by registering a layer here; shapes are only
 * collected for players who switched that layer on, so an unused layer costs nothing.
 */
public final class DebugLayers {
    private static final int INTERVAL_TICKS = 10;
    private static final Map<String, BiFunction<ServerLevel, ServerPlayer, List<DebugShape>>> LAYERS =
            new LinkedHashMap<>();
    private static final Map<UUID, Set<String>> ENABLED = new HashMap<>();

    private DebugLayers() {
    }

    public static void register(String name, BiFunction<ServerLevel, ServerPlayer, List<DebugShape>> shapes) {
        LAYERS.put(name, shapes);
    }

    public static Set<String> names() {
        return LAYERS.keySet();
    }

    /** Returns whether the layer is now on. The name must be registered. */
    public static boolean toggle(ServerPlayer player, String name) {
        Set<String> enabled = ENABLED.computeIfAbsent(player.getUUID(), id -> new LinkedHashSet<>());
        if (enabled.add(name)) {
            return true;
        }
        enabled.remove(name);
        PacketDistributor.sendToPlayer(player, new DebugShapesPayload(name, List.of()));
        return false;
    }

    public static void registerPayload(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(DebugShapesPayload.TYPE, DebugShapesPayload.CODEC,
                (payload, context) -> ReceivedShapes.accept(payload));
    }

    public static void tick(ServerTickEvent.Post event) {
        if (ENABLED.isEmpty() || event.getServer().getTickCount() % INTERVAL_TICKS != 0) {
            return;
        }
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (ServerPlayer player : level.players()) {
                Set<String> enabled = ENABLED.getOrDefault(player.getUUID(), Set.of());
                if (!enabled.isEmpty() && !VillageSimCommand.allowed(player.createCommandSourceStack())) {
                    enabled.forEach(name -> PacketDistributor.sendToPlayer(player,
                            new DebugShapesPayload(name, List.of())));
                    ENABLED.remove(player.getUUID());
                    continue;
                }
                for (String name : enabled) {
                    PacketDistributor.sendToPlayer(player,
                            new DebugShapesPayload(name, LAYERS.get(name).apply(level, player)));
                }
            }
        }
    }

    /** Switches everything off when the server stops, so the next world in the same game starts clean. */
    public static void reset(ServerStoppedEvent event) {
        ENABLED.clear();
    }
}

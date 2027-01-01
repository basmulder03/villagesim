package io.github.basmulder03.villagesim;

import io.github.basmulder03.villagesim.command.VillageSimCommand;
import io.github.basmulder03.villagesim.debug.DebugLayers;
import io.github.basmulder03.villagesim.debug.VillageLayer;
import io.github.basmulder03.villagesim.gametest.GameTests;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

/** Mod entry point, loaded on both sides. */
@Mod(VillageSim.MOD_ID)
public final class VillageSim {
    public static final String MOD_ID = "villagesim";

    public VillageSim(IEventBus modBus) {
        GameTests.register(modBus);
        NeoForge.EVENT_BUS.addListener(VillageSimCommand::register);
        DebugLayers.register("village", VillageLayer::shapes);
        modBus.addListener(DebugLayers::registerPayload);
        NeoForge.EVENT_BUS.addListener(DebugLayers::tick);
        NeoForge.EVENT_BUS.addListener(DebugLayers::reset);
    }
}

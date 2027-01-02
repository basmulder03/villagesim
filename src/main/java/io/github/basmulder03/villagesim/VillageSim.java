package io.github.basmulder03.villagesim;

import io.github.basmulder03.villagesim.command.VillageSimCommand;
import io.github.basmulder03.villagesim.building.BuildingService;
import io.github.basmulder03.villagesim.building.Requirements;
import io.github.basmulder03.villagesim.building.TokenEvents;
import io.github.basmulder03.villagesim.config.ServerConfig;
import io.github.basmulder03.villagesim.community.Community;
import io.github.basmulder03.villagesim.raid.Raids;
import io.github.basmulder03.villagesim.village.Milestones;
import io.github.basmulder03.villagesim.life.Families;
import io.github.basmulder03.villagesim.debug.BuildingLayer;
import io.github.basmulder03.villagesim.recognition.RecognitionPayload;
import io.github.basmulder03.villagesim.debug.DebugLayers;
import io.github.basmulder03.villagesim.debug.PathLayer;
import io.github.basmulder03.villagesim.path.Routes;
import io.github.basmulder03.villagesim.debug.WearLayer;
import io.github.basmulder03.villagesim.debug.BuildLayer;
import io.github.basmulder03.villagesim.building.Blueprint;
import io.github.basmulder03.villagesim.wear.Wear;
import io.github.basmulder03.villagesim.debug.RequestLayer;
import io.github.basmulder03.villagesim.work.Requests;
import io.github.basmulder03.villagesim.work.ToolRecipe;
import io.github.basmulder03.villagesim.work.Trade;
import io.github.basmulder03.villagesim.work.Market;
import io.github.basmulder03.villagesim.work.Offline;
import io.github.basmulder03.villagesim.village.Reputation;
import io.github.basmulder03.villagesim.village.TradeOffer;
import io.github.basmulder03.villagesim.debug.VillageLayer;
import io.github.basmulder03.villagesim.debug.VillagerLayer;
import io.github.basmulder03.villagesim.gametest.GameTests;
import io.github.basmulder03.villagesim.registry.ModBlocks;
import io.github.basmulder03.villagesim.job.JobDefinition;
import io.github.basmulder03.villagesim.registry.ModEntities;
import io.github.basmulder03.villagesim.registry.ModItems;
import io.github.basmulder03.villagesim.registry.Made;
import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.villager.VillagerConversion;
import io.github.basmulder03.villagesim.wardrobe.Wardrobes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

/** Mod entry point, loaded on both sides. */
@Mod(VillageSim.MOD_ID)
public final class VillageSim {
    public static final String MOD_ID = "villagesim";

    public VillageSim(IEventBus modBus, ModContainer container) {
        //? if >=26.1 {
        /*container.registerConfig(ModConfig.Type.SYNCED, ServerConfig.SPEC);
        *///?} else {
        container.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        //?}
        ModEntities.register(modBus);
        ModBlocks.register(modBus);
        ModItems.register(modBus);
        Made.register(modBus);
        NeoForge.EVENT_BUS.addListener(Made::tooltip);
        NeoForge.EVENT_BUS.addListener(JobDefinition.DATA::register);
        NeoForge.EVENT_BUS.addListener(ToolRecipe.DATA::register);
        NeoForge.EVENT_BUS.addListener(TokenEvents::onPlace);
        NeoForge.EVENT_BUS.addListener(TokenEvents::onBreak);
        NeoForge.EVENT_BUS.addListener(BuildingService::tick);
        NeoForge.EVENT_BUS.addListener(Requests::tick);
        NeoForge.EVENT_BUS.addListener(Requests::reset);
        NeoForge.EVENT_BUS.addListener(TradeOffer.DATA::register);
        NeoForge.EVENT_BUS.addListener(Trade::tick);
        NeoForge.EVENT_BUS.addListener(Trade::reset);
        NeoForge.EVENT_BUS.addListener(Market::reset);
        NeoForge.EVENT_BUS.addListener(Families::tick);
        NeoForge.EVENT_BUS.addListener(Milestones::tick);
        NeoForge.EVENT_BUS.addListener(Community::onStarting);
        NeoForge.EVENT_BUS.addListener(Raids::tick);
        NeoForge.EVENT_BUS.addListener(Raids::onJoin);
        DebugLayers.register("raids", Raids::shapes);
        NeoForge.EVENT_BUS.addListener(Offline::tick);
        NeoForge.EVENT_BUS.addListener(Offline::reset);
        NeoForge.EVENT_BUS.addListener(Reputation::hurt);
        NeoForge.EVENT_BUS.addListener(Reputation::killed);
        NeoForge.EVENT_BUS.addListener(Reputation::tick);
        NeoForge.EVENT_BUS.addListener(Reputation::reset);
        NeoForge.EVENT_BUS.addListener(Routes::tick);
        NeoForge.EVENT_BUS.addListener(Routes::onBlockChange);
        NeoForge.EVENT_BUS.addListener(Routes::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(Routes::onChunkUnload);
        NeoForge.EVENT_BUS.addListener(Routes::reset);
        DebugLayers.register("paths", PathLayer::shapes);
        NeoForge.EVENT_BUS.addListener(Wear::tick);
        NeoForge.EVENT_BUS.addListener(Wear::playerTick);
        NeoForge.EVENT_BUS.addListener(Wear::reset);
        DebugLayers.register("wear", WearLayer::shapes);
        NeoForge.EVENT_BUS.addListener(Blueprint.DATA::register);
        DebugLayers.register("build", BuildLayer::shapes);
        DebugLayers.register("requests", RequestLayer::shapes);
        modBus.addListener(RecognitionPayload::register);
        NeoForge.EVENT_BUS.addListener(Requirements.DATA::register);
        DebugLayers.register("buildings", BuildingLayer::shapes);
        NeoForge.EVENT_BUS.addListener(VillageStore::reset);
        NeoForge.EVENT_BUS.addListener(VillagerConversion::onJoin);
        NeoForge.EVENT_BUS.addListener(VillagerConversion::onTick);
        NeoForge.EVENT_BUS.addListener(VillagerConversion::onStopped);
        NeoForge.EVENT_BUS.addListener(Wardrobes.DATA::register);
        DebugLayers.register("villagers", VillagerLayer::shapes);
        GameTests.register(modBus);
        NeoForge.EVENT_BUS.addListener(VillageSimCommand::register);
        DebugLayers.register("village", VillageLayer::shapes);
        modBus.addListener(DebugLayers::registerPayload);
        NeoForge.EVENT_BUS.addListener(DebugLayers::tick);
        NeoForge.EVENT_BUS.addListener(DebugLayers::reset);
    }
}

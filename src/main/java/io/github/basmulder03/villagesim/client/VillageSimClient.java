package io.github.basmulder03.villagesim.client;

import io.github.basmulder03.villagesim.VillageSim;
import io.github.basmulder03.villagesim.debug.ReceivedShapes;
import io.github.basmulder03.villagesim.registry.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only entry point; a dedicated server never loads this package. */
@Mod(value = VillageSim.MOD_ID, dist = Dist.CLIENT)
public final class VillageSimClient {
    public VillageSimClient(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(ModEntities.VILLAGER.get(), VillagerRenderer::new));
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(VillagerRenderer.LAYER, VillagerParts::createLayer));
        NeoForge.EVENT_BUS.addListener(DebugDrawer::draw);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ReceivedShapes.clear());
    }
}

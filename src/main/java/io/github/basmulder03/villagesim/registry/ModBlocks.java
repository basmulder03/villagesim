package io.github.basmulder03.villagesim.registry;

import io.github.basmulder03.villagesim.VillageSim;
import io.github.basmulder03.villagesim.block.StructureTokenBlock;
import io.github.basmulder03.villagesim.building.BuildingType;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.SoundType;
//? if <26.1 {
import net.minecraft.world.level.block.state.BlockBehaviour;
//?}
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(VillageSim.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(VillageSim.MOD_ID);

    private static final Map<BuildingType, DeferredBlock<StructureTokenBlock>> TOKENS =
            new EnumMap<>(BuildingType.class);

    static {
        for (BuildingType type : BuildingType.values()) {
            DeferredBlock<StructureTokenBlock> token = BLOCKS.registerBlock(type.id() + "_token",
                    properties -> new StructureTokenBlock(type, properties),
                    //? if >=26.1 {
                    /*properties -> properties.strength(0.5F).sound(SoundType.WOOD).noOcclusion());
                    *///?} else {
                    BlockBehaviour.Properties.of().strength(0.5F).sound(SoundType.WOOD).noOcclusion());
                    //?}
            ITEMS.registerSimpleBlockItem(token);
            TOKENS.put(type, token);
        }
    }

    private ModBlocks() {
    }

    public static StructureTokenBlock token(BuildingType type) {
        return TOKENS.get(type).get();
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                TOKENS.values().forEach(token -> event.accept(token.get()));
            }
        });
    }
}

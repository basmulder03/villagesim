package io.github.basmulder03.villagesim.registry;

import io.github.basmulder03.villagesim.VillageSim;
import io.github.basmulder03.villagesim.block.TownHallBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.world.item.CreativeModeTabs;

public final class ModBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(VillageSim.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(VillageSim.MOD_ID);

    public static final DeferredBlock<TownHallBlock> TOWN_HALL = BLOCKS.registerBlock("town_hall", TownHallBlock::new,
            //? if >=26.1 {
            /*properties -> properties.strength(3, 6).sound(SoundType.WOOD));
            *///?} else {
            BlockBehaviour.Properties.of().strength(3, 6).sound(SoundType.WOOD));
            //?}

    static {
        ITEMS.registerSimpleBlockItem(TOWN_HALL);
    }

    private ModBlocks() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                event.accept(TOWN_HALL.get());
            }
        });
    }
}

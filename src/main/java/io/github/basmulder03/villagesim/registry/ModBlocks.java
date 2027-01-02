package io.github.basmulder03.villagesim.registry;

import io.github.basmulder03.villagesim.VillageSim;
import io.github.basmulder03.villagesim.block.FurnitureBlock;
import io.github.basmulder03.villagesim.block.StructureTokenBlock;
import io.github.basmulder03.villagesim.building.BuildingType;
import io.github.basmulder03.villagesim.village.Boards;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.shapes.VoxelShape;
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

    private static final List<DeferredBlock<FurnitureBlock>> FURNITURE = new ArrayList<>();

    static {
        furniture("notice_board", Block.box(1, 0, 6, 15, 15, 10), Block.box(6, 0, 1, 10, 15, 15), Boards::notices, 0);
        furniture("village_ledger", Block.box(2, 0, 2, 14, 13, 14), Block.box(2, 0, 2, 14, 13, 14), Boards::ledger, 0);
        furniture("street_lamp", Block.box(5, 0, 5, 11, 16, 11), Block.box(5, 0, 5, 11, 16, 11), null, 15);
        furniture("bench", Block.box(0, 0, 3, 16, 9, 13), Block.box(3, 0, 0, 13, 9, 16), null, 0);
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

    private static void furniture(String name, VoxelShape northSouth, VoxelShape eastWest,
            FurnitureBlock.Reading reading, int light) {
        DeferredBlock<FurnitureBlock> block = BLOCKS.registerBlock(name,
                properties -> new FurnitureBlock(northSouth, eastWest, reading, properties),
                //? if >=26.1 {
                /*properties -> properties.strength(1.5F).sound(SoundType.WOOD).noOcclusion()
                        .lightLevel(state -> light));
                *///?} else {
                BlockBehaviour.Properties.of().strength(1.5F).sound(SoundType.WOOD).noOcclusion()
                        .lightLevel(state -> light));
                //?}
        ITEMS.registerSimpleBlockItem(block);
        FURNITURE.add(block);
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
                FURNITURE.forEach(block -> event.accept(block.get()));
            }
        });
    }
}

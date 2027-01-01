package io.github.basmulder03.villagesim.registry;

import io.github.basmulder03.villagesim.VillageSim;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
//? if >=26.1 {
/*import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
*///?}

public final class ModEntities {
    private static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, VillageSim.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<VillagerEntity>> VILLAGER =
            TYPES.register("villager", () -> EntityType.Builder
                    .<VillagerEntity>of(VillagerEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(10)
                    //? if >=26.1 {
                    /*.build(ResourceKey.create(Registries.ENTITY_TYPE,
                            Identifier.fromNamespaceAndPath(VillageSim.MOD_ID, "villager"))));
                    *///?} else {
                    .build("villager"));
                    //?}

    private ModEntities() {
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(VILLAGER.get(), VillagerEntity.attributes().build()));
    }
}

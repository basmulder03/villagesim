package io.github.basmulder03.villagesim.registry;

import com.mojang.serialization.Codec;
import io.github.basmulder03.villagesim.VillageSim;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mark on what villagers produce. Only marked goods can be sold to the merchant. */
public final class Made {
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, VillageSim.MOD_ID);
    private static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> VILLAGER_MADE =
            COMPONENTS.register("villager_made", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

    private Made() {
    }

    public static ItemStack mark(ItemStack stack) {
        if (!stack.isEmpty()) {
            stack.set(VILLAGER_MADE.get(), true);
        }
        return stack;
    }

    public static List<ItemStack> mark(List<ItemStack> stacks) {
        stacks.forEach(Made::mark);
        return stacks;
    }

    public static boolean is(ItemStack stack) {
        return stack.has(VILLAGER_MADE.get());
    }

    public static void tooltip(ItemTooltipEvent event) {
        if (is(event.getItemStack())) {
            event.getToolTip().add(Component.translatable("tooltip.villagesim.villager_made")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
    }
}

package io.github.basmulder03.villagesim.work;

import io.github.basmulder03.villagesim.registry.Made;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** Making things out of what the storage chests hold. */
final class Crafting {
    private static final int PLANKS_PER_LOG = 4;

    private Crafting() {
    }

    static TagKey<net.minecraft.world.item.Item> tag(String name) {
        return TagKey.create(Registries.ITEM, ResourceLocation.parse(name.startsWith("#") ? name.substring(1) : name));
    }

    static ItemStack result(ToolRecipe recipe) {
        ResourceLocation id = ResourceLocation.parse(recipe.result());
        //? if >=26.1 {
        /*return Made.mark(new ItemStack(BuiltInRegistries.ITEM.getValue(id), recipe.count()));
        *///?} else {
        return Made.mark(new ItemStack(BuiltInRegistries.ITEM.get(id), recipe.count()));
        //?}
    }

    static boolean affordable(ServerLevel level, List<BlockPos> storage, ToolRecipe recipe) {
        boolean wood = recipe.wood() == 0 || count(level, storage, stack -> stack.is(ItemTags.PLANKS)) >= recipe.wood()
                || count(level, storage, stack -> stack.is(ItemTags.LOGS)) >= logs(recipe);
        return wood && recipe.cost().entrySet().stream()
                .allMatch(part -> count(level, storage, matching(part.getKey())) >= part.getValue());
    }

    /** Takes the ingredients; only when {@link #affordable}. Planks go first, so logs are left for building. */
    static void pay(ServerLevel level, List<BlockPos> storage, ToolRecipe recipe) {
        if (count(level, storage, stack -> stack.is(ItemTags.PLANKS)) >= recipe.wood()) {
            take(level, storage, stack -> stack.is(ItemTags.PLANKS), recipe.wood());
        } else {
            take(level, storage, stack -> stack.is(ItemTags.LOGS), logs(recipe));
        }
        recipe.cost().forEach((name, amount) -> take(level, storage, matching(name), amount));
    }

    private static int logs(ToolRecipe recipe) {
        return (recipe.wood() + PLANKS_PER_LOG - 1) / PLANKS_PER_LOG;
    }

    private static Predicate<ItemStack> matching(String name) {
        return name.startsWith("#") ? stack -> stack.is(tag(name))
                : stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(name);
    }

    private static int count(ServerLevel level, List<BlockPos> storage, Predicate<ItemStack> wanted) {
        int found = 0;
        for (BlockPos pos : storage) {
            Container chest = Tasks.chest(level, pos);
            for (int slot = 0; chest != null && slot < chest.getContainerSize(); slot++) {
                if (wanted.test(chest.getItem(slot))) {
                    found += chest.getItem(slot).getCount();
                }
            }
        }
        return found;
    }

    private static void take(ServerLevel level, List<BlockPos> storage, Predicate<ItemStack> wanted, int amount) {
        for (BlockPos pos : storage) {
            Container chest = Tasks.chest(level, pos);
            for (int slot = 0; chest != null && slot < chest.getContainerSize() && amount > 0; slot++) {
                if (wanted.test(chest.getItem(slot))) {
                    amount -= chest.removeItem(slot, amount).getCount();
                }
            }
        }
    }
}

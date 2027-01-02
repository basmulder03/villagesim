package io.github.basmulder03.villagesim.work;

import io.github.basmulder03.villagesim.villager.VillagerAction;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
//? if >=26.1 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

/** The enchanter enchants gear in storage for lapis; putting lapis there is how it is asked for. */
final class Enchanting {
    private static final int TICKS = 200;
    private static final int LAPIS = 3;
    private static final int MAX_COST = 30;
    private static final TagKey<Item> LAPIS_TAG = TagKey.create(Registries.ITEM,
            //? if >=26.1 {
            /*Identifier.fromNamespaceAndPath("c", "gems/lapis"));
            *///?} else {
            ResourceLocation.fromNamespaceAndPath("c", "gems/lapis"));
            //?}

    private Enchanting() {
    }

    static Optional<Task> enchant(VillagerEntity enchanter, ServerLevel level, List<BlockPos> storage,
            int experience) {
        Predicate<ItemStack> lapis = stack -> stack.is(LAPIS_TAG) && stack.getCount() >= LAPIS;
        // Gear only: things that wear out and carry no enchantment yet.
        Predicate<ItemStack> plain = stack -> stack.isDamageableItem() && stack.isEnchantable();
        Optional<BlockPos> gear = holding(level, storage, plain);
        Optional<BlockPos> fuel = holding(level, storage, lapis);
        if (gear.isEmpty() || fuel.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Task("enchant", gear::get, VillagerAction.WORK, TICKS,
                () -> slot(Tasks.chest(level, gear.get()), plain) >= 0
                        && slot(Tasks.chest(level, fuel.get()), lapis) >= 0,
                () -> {
                    Container chest = Tasks.chest(level, gear.get());
                    Container source = Tasks.chest(level, fuel.get());
                    int at = slot(chest, plain);
                    // Better enchantments at higher skill.
                    int cost = Math.min(MAX_COST, 5 + 5 * enchanter.skillLevel());
                    ItemStack made = EnchantmentHelper.enchantItem(level.getRandom(), chest.getItem(at), cost,
                            level.registryAccess(), level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                                    .get(EnchantmentTags.IN_ENCHANTING_TABLE));
                    chest.setItem(at, made);
                    source.removeItem(slot(source, lapis), LAPIS);
                    enchanter.addExperience(experience);
                }));
    }

    private static Optional<BlockPos> holding(ServerLevel level, List<BlockPos> storage,
            Predicate<ItemStack> wanted) {
        return storage.stream().filter(pos -> slot(Tasks.chest(level, pos), wanted) >= 0).findFirst();
    }

    private static int slot(Container chest, Predicate<ItemStack> wanted) {
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            if (wanted.test(chest.getItem(slot))) {
                return slot;
            }
        }
        return -1;
    }
}

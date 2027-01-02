package io.github.basmulder03.villagesim.work;

import io.github.basmulder03.villagesim.job.Profession;
import io.github.basmulder03.villagesim.villager.VillagerAction;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/**
 * The real tools villagers take from storage, use and wear out. A job file names them by item tag
 * ({@code #minecraft:hoes}), so a mod's tools work too; a plain item id is a prop that is only shown.
 */
public final class Tools {
    /**
     * Durability a villager can handle, as a stand-in for the tier that also works for modded tools: up to iron at
     * first, up to diamond from level 3, anything from level 6. shortcut: fixed, move to the job files on demand.
     */
    private static final int NOVICE_LIMIT = 250;
    private static final int SKILLED_LEVEL = 3;
    private static final int SKILLED_LIMIT = 1600;
    private static final int MASTER_LEVEL = 6;

    private Tools() {
    }

    /** The tag the job's tool must be in; empty for a prop. */
    public static Optional<TagKey<Item>> wanted(Profession job) {
        return job.tool().startsWith("#")
                ? Optional.of(TagKey.create(Registries.ITEM, ResourceLocation.parse(job.tool().substring(1))))
                : Optional.empty();
    }

    static boolean allowed(ItemStack tool, int skill) {
        return skill >= MASTER_LEVEL || tool.getMaxDamage() <= (skill >= SKILLED_LEVEL ? SKILLED_LIMIT : NOVICE_LIMIT);
    }

    /** Puts in the villager's hand what it works with, or nothing when off work. */
    static void hold(VillagerEntity villager, Profession job) {
        ItemStack wanted = job == null ? ItemStack.EMPTY : wanted(job).isPresent() ? villager.tool() : prop(job);
        ItemStack held = villager.getMainHandItem();
        // A real tool must be the very stack that wears out, not a look-alike.
        boolean same = wanted == villager.tool() && !wanted.isEmpty() ? held == wanted
                : ItemStack.isSameItem(held, wanted);
        if (!same) {
            villager.setItemSlot(EquipmentSlot.MAINHAND, wanted);
        }
    }

    private static ItemStack prop(Profession job) {
        ResourceLocation id = ResourceLocation.parse(job.tool());
        //? if >=26.1 {
        /*return new ItemStack(BuiltInRegistries.ITEM.getValue(id));
        *///?} else {
        return new ItemStack(BuiltInRegistries.ITEM.get(id));
        //?}
    }

    /** One use of the tool; it breaks when worn out. Nothing happens to bare hands. */
    static void use(VillagerEntity villager) {
        ItemStack tool = villager.tool();
        if (!tool.isEmpty()) {
            if (villager.getMainHandItem() != tool) {
                villager.setItemSlot(EquipmentSlot.MAINHAND, tool);
            }
            tool.hurtAndBreak(1, villager, EquipmentSlot.MAINHAND);
        }
    }

    /** How long work takes compared with an iron tool; bare hands take twice as long. */
    static double slowness(VillagerEntity villager) {
        if (villager.job().flatMap(Profession::of).flatMap(Tools::wanted).isEmpty()) {
            return 1;
        }
        ItemStack tool = villager.tool();
        if (tool.isEmpty()) {
            return 2;
        }
        float speed = Math.max(tool.getDestroySpeed(Blocks.STONE.defaultBlockState()),
                Math.max(tool.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState()),
                        tool.getDestroySpeed(Blocks.HAY_BLOCK.defaultBlockState())));
        // Weapons dig nothing faster: wood 1.5, stone 1.2, iron 1, diamond 0.86 for the rest.
        return speed > 1 ? 12 / (6 + speed) : 1;
    }

    /** Fetches a tool from storage, or swaps for a better one the villager can handle, leaving the old one there. */
    static Optional<Task> equip(VillagerEntity villager, ServerLevel level, List<BlockPos> storage) {
        TagKey<Item> tag = villager.job().flatMap(Profession::of).flatMap(Tools::wanted).orElse(null);
        if (tag == null) {
            return Optional.empty();
        }
        return storage.stream().filter(pos -> better(level, pos, tag, villager) >= 0)
                .findFirst()
                .map(pos -> new Task("equip", () -> pos, VillagerAction.WORK, 20,
                        () -> better(level, pos, tag, villager) >= 0, () -> {
                            Container chest = Tasks.chest(level, pos);
                            ItemStack old = villager.tool();
                            villager.setTool(chest.removeItem(better(level, pos, tag, villager), 1));
                            ItemStack left = HopperBlockEntity.addItem(null, chest, old, null);
                            if (!left.isEmpty()) {
                                villager.getInventory().addItem(left);
                            }
                            hold(villager, villager.job().flatMap(Profession::of).orElse(null));
                        }));
    }

    /** The slot with the best tool that beats the one carried, or -1. */
    private static int better(ServerLevel level, BlockPos pos, TagKey<Item> tag, VillagerEntity villager) {
        Container chest = Tasks.chest(level, pos);
        ItemStack best = villager.tool();
        int found = -1;
        for (int slot = 0; chest != null && slot < chest.getContainerSize(); slot++) {
            ItemStack stack = chest.getItem(slot);
            if (stack.is(tag) && allowed(stack, villager.skillLevel())
                    && (best.isEmpty() || stack.getMaxDamage() > best.getMaxDamage())) {
                best = stack;
                found = slot;
            }
        }
        return found;
    }

    /** At work with no tool to work with. */
    static boolean lacks(VillagerEntity villager) {
        return villager.tool().isEmpty() && WorkGoal.onDuty(villager)
                && villager.job().flatMap(Profession::of).flatMap(Tools::wanted).isPresent();
    }
}

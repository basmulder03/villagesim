package io.github.basmulder03.villagesim.work;

import io.github.basmulder03.villagesim.job.Profession;
import io.github.basmulder03.villagesim.village.Village;
import io.github.basmulder03.villagesim.villager.VillagerAction;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/**
 * The real tools and arrows villagers take from storage or make, and use up. A job file names them by item tag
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

    private static final int QUIVER = 16;
    private static final int CRAFT_TICKS = 60;
    private static final int FORGE_XP = 25;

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

    /**
     * Sees to what the job needs: a better tool from storage, else a wooden one of its own making, and arrows for who
     * shoots.
     */
    static Optional<Task> equip(VillagerEntity villager, ServerLevel level, List<BlockPos> storage) {
        Profession job = villager.job().flatMap(Profession::of).orElse(null);
        if (job == null || storage.isEmpty()) {
            return Optional.empty();
        }
        return wanted(job).flatMap(tag -> fetch(villager, level, storage, tag)
                        .or(() -> villager.tool().isEmpty() ? make(villager, level, storage, tag, made -> {
                            villager.setTool(made);
                            hold(villager, job);
                        }) : Optional.empty()))
                .or(() -> job.ammo().map(Crafting::tag).filter(tag -> villager.ammo().isEmpty())
                        .flatMap(tag -> restock(villager, level, storage, tag)
                                .or(() -> make(villager, level, storage, tag, villager::setAmmo))));
    }

    private static Optional<Task> fetch(VillagerEntity villager, ServerLevel level, List<BlockPos> storage,
            TagKey<Item> tag) {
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

    private static Optional<Task> restock(VillagerEntity villager, ServerLevel level, List<BlockPos> storage,
            TagKey<Item> tag) {
        return storage.stream().filter(pos -> slot(level, pos, tag) >= 0).findFirst()
                .map(pos -> new Task("fetch arrows", () -> pos, VillagerAction.WORK, 20,
                        () -> slot(level, pos, tag) >= 0 && villager.ammo().isEmpty(), () -> villager.setAmmo(
                                Tasks.chest(level, pos).removeItem(slot(level, pos, tag), QUIVER))));
    }

    private static int slot(ServerLevel level, BlockPos pos, TagKey<Item> tag) {
        Container chest = Tasks.chest(level, pos);
        for (int slot = 0; chest != null && slot < chest.getContainerSize(); slot++) {
            if (chest.getItem(slot).is(tag)) {
                return slot;
            }
        }
        return -1;
    }

    /** Something the villager can make for itself, out of what the storage holds. */
    private static Optional<Task> make(VillagerEntity villager, ServerLevel level, List<BlockPos> storage,
            TagKey<Item> tag, Consumer<ItemStack> keep) {
        return ToolRecipe.DATA.all().values().stream()
                .filter(recipe -> recipe.self() && Crafting.result(recipe).is(tag)
                        && Crafting.affordable(level, storage, recipe))
                .findFirst()
                .map(recipe -> new Task("craft", () -> storage.getFirst(), VillagerAction.WORK, CRAFT_TICKS,
                        () -> Crafting.affordable(level, storage, recipe), () -> {
                            Crafting.pay(level, storage, recipe);
                            keep.accept(Crafting.result(recipe));
                        }));
    }

    /** A blacksmith forges, for whoever could use it, the best tool that beats what they have. */
    static Optional<Task> smith(VillagerEntity smith, ServerLevel level, Village village, List<BlockPos> storage) {
        if (storage.isEmpty()) {
            return Optional.empty();
        }
        for (VillagerEntity worker : Requests.villagers(level, village)) {
            TagKey<Item> tag = worker.job().flatMap(Profession::of).flatMap(Tools::wanted).orElse(null);
            // A better one already waiting in storage is enough.
            if (tag == null || storage.stream().anyMatch(pos -> better(level, pos, tag, worker) >= 0)) {
                continue;
            }
            int carried = worker.tool().isEmpty() ? -1 : worker.tool().getMaxDamage();
            Optional<ToolRecipe> best = ToolRecipe.DATA.all().values().stream()
                    .filter(recipe -> {
                        ItemStack result = Crafting.result(recipe);
                        return !recipe.self() && recipe.level() <= smith.skillLevel() && result.is(tag)
                                && allowed(result, worker.skillLevel()) && result.getMaxDamage() > carried
                                && Crafting.affordable(level, storage, recipe);
                    })
                    .max(Comparator.comparingInt(recipe -> Crafting.result(recipe).getMaxDamage()));
            if (best.isPresent()) {
                ToolRecipe recipe = best.get();
                BlockPos at = storage.getFirst();
                return Optional.of(new Task("forge", () -> at, VillagerAction.WORK, CRAFT_TICKS * 2,
                        () -> Crafting.affordable(level, storage, recipe), () -> {
                            Crafting.pay(level, storage, recipe);
                            ItemStack left = HopperBlockEntity.addItem(null, Tasks.chest(level, at),
                                    Crafting.result(recipe), null);
                            if (!left.isEmpty()) {
                                Block.popResource(level, at.above(), left);
                            }
                            smith.addExperience(FORGE_XP);
                        }));
            }
        }
        return Optional.empty();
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

    /** At work with no tool, or no arrows, to work with. */
    static boolean lacks(VillagerEntity villager) {
        return WorkGoal.onDuty(villager) && villager.job().flatMap(Profession::of)
                .filter(job -> wanted(job).isPresent() && villager.tool().isEmpty()
                        || job.ammo().isPresent() && villager.ammo().isEmpty())
                .isPresent();
    }
}

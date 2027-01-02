package io.github.basmulder03.villagesim.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.basmulder03.villagesim.VillageSim;
//? if <26.1 {
import io.github.basmulder03.villagesim.wardrobe.Outfit;
//?}
import io.github.basmulder03.villagesim.wardrobe.Slot;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
//? if >=26.1 {
/*import net.minecraft.client.renderer.SubmitNodeCollector;
*///?} else {
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import net.minecraft.client.renderer.MultiBufferSource;
//?}

/**
 * Draws the clothes over the skin, one pass per worn piece.
 * shortcut: up to five extra draws per villager; combine them into one texture per outfit if profiling shows it.
 */
//? if >=26.1 {
/*final class OutfitLayer extends RenderLayer<VillagerState, VillagerModel> {
    OutfitLayer(RenderLayerParent<VillagerState, VillagerModel> parent) {
*///?} else {
final class OutfitLayer extends RenderLayer<VillagerEntity, VillagerModel> {
    OutfitLayer(RenderLayerParent<VillagerEntity, VillagerModel> parent) {
//?}
        super(parent);
    }

    static ResourceLocation texture(Slot slot, String piece) {
        return ResourceLocation.fromNamespaceAndPath(VillageSim.MOD_ID,
                "textures/entity/villager/" + slot.key() + "/" + piece + ".png");
    }

    //? if >=26.1 {
    /*@Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, VillagerState state, float yRot,
            float xRot) {
        if (state.isInvisible) {
            return;
        }
        int order = 1;
        for (var piece : state.outfit.pieces().entrySet()) {
            if (piece.getKey() != Slot.SKIN && !piece.getKey().isShaped()) {
                renderColoredCutoutModel(getParentModel(), texture(piece.getKey(), piece.getValue()), poseStack,
                        collector, light, state, -1, order++);
            }
        }
    }
    *///?} else {
    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, VillagerEntity villager,
            float walkPos, float walkSpeed, float partialTick, float age, float headYaw, float headPitch) {
        if (villager.isInvisible()) {
            return;
        }
        Outfit outfit = villager.outfit();
        outfit.pieces().forEach((slot, piece) -> {
            if (slot != Slot.SKIN && !slot.isShaped()) {
                renderColoredCutoutModel(getParentModel(), texture(slot, piece), poseStack, buffers, light, villager,
                        -1);
            }
        });
    }
    //?}
}

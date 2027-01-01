package io.github.basmulder03.villagesim.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.basmulder03.villagesim.VillageSim;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import io.github.basmulder03.villagesim.wardrobe.Outfit;
import io.github.basmulder03.villagesim.wardrobe.Slot;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
//? if >=26.1 {
/*import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
*///?}

//? if >=26.1 {
/*final class VillagerRenderer extends MobRenderer<VillagerEntity, VillagerState, VillagerModel> {
*///?} else {
final class VillagerRenderer extends MobRenderer<VillagerEntity, VillagerModel> {
//?}
    static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(VillageSim.MOD_ID, "villager"), "main");
    private static final float SCALE = 0.9375F;

    /** The bare skin with its face; the clothes are drawn over it. */
    private static ResourceLocation skin(Outfit outfit, boolean female) {
        return OutfitLayer.texture(Slot.SKIN,
                outfit.pieces().getOrDefault(Slot.SKIN, female ? "fair_female" : "fair_male"));
    }

    //? if >=26.1 {
    /*VillagerRenderer(EntityRendererProvider.Context context) {
        super(context, new VillagerModel(context.bakeLayer(LAYER)), 0.5F);
        addLayer(new OutfitLayer(this));
        addLayer(new ItemInHandLayer<>(this));
    }

    @Override
    public VillagerState createRenderState() {
        return new VillagerState();
    }

    @Override
    public void extractRenderState(VillagerEntity villager, VillagerState state, float partialTick) {
        super.extractRenderState(villager, state, partialTick);
        ArmedEntityRenderState.extractArmedEntityRenderState(villager, state, itemModelResolver, partialTick);
        state.action = villager.action();
        state.previousAction = villager.previousAction();
        state.ticksInAction = villager.ticksInAction(partialTick);
        state.female = villager.isFemale();
        state.child = villager.isBaby();
        state.blinkOffset = villager.getId();
        state.outfit = villager.outfit();
    }

    @Override
    public ResourceLocation getTextureLocation(VillagerState state) {
        return skin(state.outfit, state.female);
    }

    @Override
    protected void scale(VillagerState state, PoseStack poseStack) {
        float scale = state.child ? SCALE / 2 : SCALE;
        poseStack.scale(scale, scale, scale);
    }
    *///?} else {
    VillagerRenderer(EntityRendererProvider.Context context) {
        super(context, new VillagerModel(context.bakeLayer(LAYER)), 0.5F);
        addLayer(new OutfitLayer(this));
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(VillagerEntity villager) {
        return skin(villager.outfit(), villager.isFemale());
    }

    @Override
    protected void scale(VillagerEntity villager, PoseStack poseStack, float partialTick) {
        float scale = villager.isBaby() ? SCALE / 2 : SCALE;
        poseStack.scale(scale, scale, scale);
    }
    //?}
}

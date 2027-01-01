package io.github.basmulder03.villagesim.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.basmulder03.villagesim.animation.Poses;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
//? if <26.1 {
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
//?}

/** Applies the computed pose to the parts; the signatures are all that differ between the versions. */
//? if >=26.1 {
/*final class VillagerModel extends EntityModel<VillagerState> implements ArmedModel<VillagerState> {
    private final VillagerParts parts;

    VillagerModel(ModelPart root) {
        super(root);
        parts = new VillagerParts(root);
    }

    @Override
    public void setupAnim(VillagerState state) {
        super.setupAnim(state);
        parts.apply(Poses.blended(state.previousAction, state.action, state.ticksInAction, state.ageInTicks,
                state.walkAnimationPos, state.walkAnimationSpeed), state.yRot, state.xRot, state.female,
                Poses.eyesClosed(state.action, state.ageInTicks, state.blinkOffset), state.outfit);
    }

    @Override
    public void translateToHand(VillagerState state, HumanoidArm arm, PoseStack poseStack) {
        parts.translateToHand(arm, poseStack);
    }
}
*///?} else {
final class VillagerModel extends EntityModel<VillagerEntity> implements ArmedModel {
    private final ModelPart root;
    private final VillagerParts parts;

    VillagerModel(ModelPart root) {
        this.root = root;
        parts = new VillagerParts(root);
    }

    @Override
    public void setupAnim(VillagerEntity villager, float walkPos, float walkSpeed, float age, float headYaw,
            float headPitch) {
        young = false; // children are scaled by the renderer
        parts.apply(Poses.blended(villager.previousAction(), villager.action(),
                villager.ticksInAction(age - villager.tickCount), age, walkPos, walkSpeed),
                headYaw, headPitch, villager.isFemale(),
                Poses.eyesClosed(villager.action(), age, villager.getId()), villager.outfit());
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color) {
        root.render(poseStack, buffer, light, overlay, color);
    }

    @Override
    public void translateToHand(HumanoidArm arm, PoseStack poseStack) {
        parts.translateToHand(arm, poseStack);
    }
}
//?}

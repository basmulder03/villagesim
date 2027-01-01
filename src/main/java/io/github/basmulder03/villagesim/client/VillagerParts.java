package io.github.basmulder03.villagesim.client;

import io.github.basmulder03.villagesim.animation.Pose;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.HumanoidArm;
import com.mojang.blaze3d.vertex.PoseStack;

/**
 * The villager's shape, shared by both versions. Everything above the hips hangs from {@code upper}, so leaning moves
 * head and arms along. The two arms move on their own. The UV layout matches {@code tools/gen_textures.py}.
 */
final class VillagerParts {
    private static final float HIPS = 12;
    private final ModelPart upper;
    private final ModelPart head;
    private final ModelPart hair;
    private final ModelPart eyelids;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    VillagerParts(ModelPart root) {
        upper = root.getChild("upper");
        head = upper.getChild("head");
        hair = head.getChild("hair");
        eyelids = head.getChild("eyelids");
        rightArm = upper.getChild("right_arm");
        leftArm = upper.getChild("left_arm");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition upper = root.addOrReplaceChild("upper", CubeListBuilder.create(), PartPose.offset(0, HIPS, 0));
        upper.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 20).addBox(-4, -12, -3, 8, 12, 6),
                PartPose.ZERO);
        PartDefinition head = upper.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4, -10, -4, 8, 10, 8), PartPose.offset(0, -HIPS, 0));
        head.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(32, 0).addBox(-1, -4, -6, 2, 4, 2),
                PartPose.ZERO);
        head.addOrReplaceChild("hair", CubeListBuilder.create().texOffs(0, 40).addBox(-4, -7, 4, 8, 11, 1),
                PartPose.ZERO);
        // Flat pieces just in front of the face: lids over the eyes, then glasses drawn by their layer.
        head.addOrReplaceChild("eyelids", CubeListBuilder.create()
                .texOffs(58, 56).addBox(-3, -6, -4.02F, 2, 1, 0)
                .texOffs(58, 56).addBox(1, -6, -4.02F, 2, 1, 0), PartPose.ZERO);
        head.addOrReplaceChild("face", CubeListBuilder.create().texOffs(40, 56).addBox(-4, -10, -4.05F, 8, 10, 0),
                PartPose.ZERO);
        head.addOrReplaceChild("hat",
                CubeListBuilder.create().texOffs(0, 56).addBox(-4, -10, -4, 8, 10, 8, new CubeDeformation(0.4F)),
                PartPose.ZERO);
        head.addOrReplaceChild("brim", CubeListBuilder.create().texOffs(0, 76).addBox(-5, -8.5F, -5, 10, 1, 10),
                PartPose.ZERO);
        root.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(24, 40).addBox(-4.5F, 0, -3.5F, 9, 8, 7),
                PartPose.offset(0, HIPS, 0));
        upper.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(44, 20).addBox(-3, -2, -2, 4, 12, 4),
                PartPose.offset(-5, 2 - HIPS, 0));
        upper.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(44, 20).mirror().addBox(-1, -2, -2, 4, 12, 4),
                PartPose.offset(5, 2 - HIPS, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 20).addBox(-2, 0, -2, 4, 12, 4),
                PartPose.offset(-2, HIPS, 0));
        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(0, 20).mirror().addBox(-2, 0, -2, 4, 12, 4),
                PartPose.offset(2, HIPS, 0));
        return LayerDefinition.create(mesh, 64, 96);
    }

    /** @param headYaw and {@code headPitch} in degrees: where the entity looks, added to the animation. */
    void apply(Pose pose, float headYaw, float headPitch, boolean female, boolean eyesClosed) {
        rotate(upper, pose.body());
        upper.y = HIPS + pose.drop();
        rotate(head, pose.head());
        head.xRot += (float) Math.toRadians(headPitch);
        head.yRot += (float) Math.toRadians(headYaw);
        rotate(rightArm, pose.rightArm());
        rotate(leftArm, pose.leftArm());
        rotate(rightLeg, pose.rightLeg());
        rotate(leftLeg, pose.leftLeg());
        hair.visible = female;
        eyelids.visible = eyesClosed;
    }

    void translateToHand(HumanoidArm arm, PoseStack poseStack) {
        upper.translateAndRotate(poseStack);
        (arm == HumanoidArm.RIGHT ? rightArm : leftArm).translateAndRotate(poseStack);
    }

    private static void rotate(ModelPart part, Pose.Joint joint) {
        part.xRot = joint.x();
        part.yRot = joint.y();
        part.zRot = joint.z();
    }
}

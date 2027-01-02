package io.github.basmulder03.villagesim.animation;

import io.github.basmulder03.villagesim.animation.Pose.Joint;
import io.github.basmulder03.villagesim.villager.VillagerAction;

/**
 * Every villager animation, as a function of time. Plain Java without client or version types, so one definition
 * serves both versions and can be unit tested. Negative arm x raises the arm forwards.
 */
public final class Poses {
    /** Ticks taken to blend from one action into the next. */
    public static final float BLEND_TICKS = 6;

    private Poses() {
    }

    /** Closed while asleep; otherwise a short blink now and then, at a different moment for each villager. */
    public static boolean eyesClosed(VillagerAction action, float age, int offset) {
        return action == VillagerAction.SLEEP || Math.floorMod((int) age + offset * 37, 90) < 3;
    }

    /**
     * @param age       ticks, including the partial tick
     * @param walkPos   distance walked, as vanilla's limb swing
     * @param walkSpeed 0 standing to 1 running
     */
    public static Pose blended(VillagerAction previous, VillagerAction action, float ticksInAction, float age,
            float walkPos, float walkSpeed) {
        Pose target = of(action, age, walkPos, walkSpeed);
        if (ticksInAction >= BLEND_TICKS) {
            return target;
        }
        Pose from = of(previous, age, walkPos, walkSpeed);
        return ticksInAction <= 0 ? from : from.mix(target, ticksInAction / BLEND_TICKS);
    }

    public static Pose of(VillagerAction action, float age, float walkPos, float walkSpeed) {
        float speed = Math.min(1, walkSpeed);
        float stride = cos(walkPos * 0.6662F) * speed;
        float breathe = sin(age * 0.067F);
        Joint head = Joint.REST;
        Joint body = new Joint(0.02F * breathe + 0.08F * speed, 0, 0);
        Joint rightArm = new Joint(-stride * 1.1F, 0, 0.05F + 0.03F * breathe);
        Joint leftArm = new Joint(stride * 1.1F, 0, -0.05F - 0.03F * breathe);
        Joint rightLeg = new Joint(stride * 1.2F, 0, 0);
        Joint leftLeg = new Joint(-stride * 1.2F, 0, 0);
        float drop = 0.25F * speed * Math.abs(sin(walkPos * 0.6662F));
        switch (action) {
            case IDLE -> head = new Joint(0.03F * sin(age * 0.031F), 0.25F * sin(age * 0.017F), 0);
            case WORK -> {
                float swing = Math.max(0, sin(age * 0.45F));
                rightArm = new Joint(-0.5F - 1.5F * swing, -0.1F, 0.1F);
                leftArm = new Joint(-0.6F, 0.2F, -0.05F);
                body = new Joint(0.25F - 0.1F * swing, -0.12F * swing, 0);
                head = new Joint(0.3F, 0, 0);
            }
            case CARRY -> {
                rightArm = new Joint(-1.25F + 0.04F * breathe, -0.12F, 0.02F);
                leftArm = new Joint(-1.25F + 0.04F * breathe, 0.12F, -0.02F);
                body = new Joint(-0.06F, 0, 0.03F * stride);
            }
            case EAT -> {
                float bite = sin(age * 0.9F);
                rightArm = new Joint(-1.55F + 0.12F * bite, -0.55F, 0.1F);
                head = new Joint(0.12F + 0.08F * bite, 0, 0);
            }
            case SLEEP -> {
                head = new Joint(0.15F, 0, 0.12F);
                body = new Joint(0.04F * breathe, 0, 0);
                rightArm = new Joint(0, 0, 0.12F);
                leftArm = new Joint(0, 0, -0.12F);
                rightLeg = Joint.REST;
                leftLeg = Joint.REST;
            }
            case TALK -> {
                head = new Joint(0.08F * sin(age * 0.35F), 0.1F * sin(age * 0.11F), 0);
                rightArm = new Joint(-0.6F - 0.45F * sin(age * 0.22F), -0.2F, 0.25F);
                leftArm = new Joint(-0.35F - 0.3F * sin(age * 0.17F + 2), 0.2F, -0.2F);
            }
            case FIGHT -> {
                float strike = Math.max(0, sin(age * 0.6F));
                rightArm = new Joint(-1.9F + 1.4F * strike, -0.3F * strike, 0.15F);
                leftArm = new Joint(-1.1F, 0.6F, 0);
                body = new Joint(0.12F, -0.3F * strike, 0);
                rightLeg = new Joint(0.25F + stride * 1.2F, 0, 0.05F);
                leftLeg = new Joint(-0.25F - stride * 1.2F, 0, -0.05F);
            }
            case SHOOT -> {
                float draw = Math.max(0, sin(age * 0.2F));
                rightArm = new Joint(-1.55F, -0.05F, 0);
                leftArm = new Joint(-1.5F, 0.75F - 0.35F * draw, 0);
                body = new Joint(0.03F, -0.25F, 0);
                head = new Joint(0.02F, 0.12F, 0);
                rightLeg = new Joint(-0.2F + stride * 1.2F, 0, 0.05F);
                leftLeg = new Joint(0.2F - stride * 1.2F, 0, -0.05F);
            }
            case MOURN -> {
                float sob = sin(age * 0.5F) * Math.max(0, sin(age * 0.05F));
                head = new Joint(0.55F + 0.04F * sob, 0, 0);
                body = new Joint(0.22F + 0.03F * sob, 0, 0);
                rightArm = new Joint(-1.9F, -0.55F, 0.15F);
                leftArm = new Joint(-0.15F, 0, -0.04F);
                drop += 0.6F;
            }
        }
        return new Pose(head, body, rightArm, leftArm, rightLeg, leftLeg, drop);
    }

    private static float sin(float value) {
        return (float) Math.sin(value);
    }

    private static float cos(float value) {
        return (float) Math.cos(value);
    }
}

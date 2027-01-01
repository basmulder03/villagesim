package io.github.basmulder03.villagesim.animation;

/** Rotations in radians for each moving part, and how far the upper body sinks in pixels. */
public record Pose(Joint head, Joint body, Joint rightArm, Joint leftArm, Joint rightLeg, Joint leftLeg, float drop) {
    public record Joint(float x, float y, float z) {
        public static final Joint REST = new Joint(0, 0, 0);

        Joint mix(Joint other, float amount) {
            return new Joint(x + (other.x - x) * amount, y + (other.y - y) * amount, z + (other.z - z) * amount);
        }
    }

    /** {@code amount} 0 gives this pose, 1 the other one. */
    public Pose mix(Pose other, float amount) {
        return new Pose(head.mix(other.head, amount), body.mix(other.body, amount),
                rightArm.mix(other.rightArm, amount), leftArm.mix(other.leftArm, amount),
                rightLeg.mix(other.rightLeg, amount), leftLeg.mix(other.leftLeg, amount),
                drop + (other.drop - drop) * amount);
    }
}

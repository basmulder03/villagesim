package io.github.basmulder03.villagesim.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.basmulder03.villagesim.villager.VillagerAction;
import org.junit.jupiter.api.Test;

class PosesTest {
    @Test
    void everyActionMovesAndDiffersFromIdle() {
        for (VillagerAction action : VillagerAction.values()) {
            Pose first = Poses.of(action, 3, 0, 0);
            assertTrue(!first.equals(Poses.of(action, 10, 0, 0)), action + " never moves");
            if (action != VillagerAction.IDLE) {
                assertTrue(!first.equals(Poses.of(VillagerAction.IDLE, 3, 0, 0)), action + " looks idle");
            }
        }
    }

    @Test
    void walkingSwingsLegsAgainstEachOther() {
        Pose walking = Poses.of(VillagerAction.IDLE, 0, 0, 1);
        assertEquals(walking.rightLeg().x(), -walking.leftLeg().x(), 1.0e-6F);
        assertTrue(Math.abs(walking.rightLeg().x()) > 1);
    }

    @Test
    void blendingStartsAtThePreviousAndEndsAtTheNewAction() {
        Pose from = Poses.of(VillagerAction.IDLE, 20, 0, 0);
        Pose to = Poses.of(VillagerAction.CARRY, 20, 0, 0);
        assertEquals(from, Poses.blended(VillagerAction.IDLE, VillagerAction.CARRY, 0, 20, 0, 0));
        assertEquals(to, Poses.blended(VillagerAction.IDLE, VillagerAction.CARRY, Poses.BLEND_TICKS, 20, 0, 0));
        float halfway = Poses.blended(VillagerAction.IDLE, VillagerAction.CARRY, Poses.BLEND_TICKS / 2, 20, 0, 0)
                .rightArm().x();
        assertEquals((from.rightArm().x() + to.rightArm().x()) / 2, halfway, 1.0e-6F);
    }
}

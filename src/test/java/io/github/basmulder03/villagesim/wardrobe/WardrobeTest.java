package io.github.basmulder03.villagesim.wardrobe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.basmulder03.villagesim.animation.Poses;
import io.github.basmulder03.villagesim.villager.VillagerAction;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Objects;
import java.util.Random;
import org.junit.jupiter.api.Test;

class WardrobeTest {
    private static Wardrobe bundled() throws IOException {
        try (var reader = new InputStreamReader(Objects.requireNonNull(WardrobeTest.class
                .getResourceAsStream("/data/villagesim/wardrobe/default.json")))) {
            return Wardrobe.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
        }
    }

    @Test
    void everyListedPieceHasATexture() throws IOException {
        bundled().slots().forEach((slot, pieces) -> pieces.forEach(piece -> {
            String path = "/assets/villagesim/textures/entity/villager/" + slot + "/" + piece.name() + ".png";
            assertTrue(WardrobeTest.class.getResource(path) != null, "missing " + path);
        }));
    }

    @Test
    void outfitsAreCompleteAndFitTheSex() throws IOException {
        Wardrobe wardrobe = bundled();
        Random random = new Random(1);
        for (int i = 0; i < 200; i++) {
            Outfit man = wardrobe.pick(false, random);
            for (Slot slot : new Slot[] {Slot.SKIN, Slot.LEGS, Slot.SHOES, Slot.TOP, Slot.HAIR}) {
                assertTrue(man.pieces().containsKey(slot), "no " + slot);
            }
            assertFalse(man.pieces().get(Slot.LEGS).startsWith("skirt"));
            assertTrue(man.pieces().get(Slot.SKIN).endsWith("_male"));
        }
    }

    @Test
    void outfitTextSurvivesARoundTripAndDropsRubbish() throws IOException {
        Outfit outfit = bundled().pick(true, new Random(2));
        assertEquals(outfit, Outfit.decode(outfit.encode()));
        assertEquals(Outfit.NONE, Outfit.decode(""));
        assertEquals(Outfit.NONE, Outfit.decode("wings=big;top=../../x;broken"));
    }

    @Test
    void eyesCloseWhileAsleepAndOtherwiseOnlyBlink() {
        int closed = 0;
        for (int tick = 0; tick < 900; tick++) {
            assertTrue(Poses.eyesClosed(VillagerAction.SLEEP, tick, 5));
            closed += Poses.eyesClosed(VillagerAction.IDLE, tick, 5) ? 1 : 0;
        }
        assertEquals(30, closed);
    }
}

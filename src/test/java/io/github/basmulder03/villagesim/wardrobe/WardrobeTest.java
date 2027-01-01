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
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class WardrobeTest {
    private static Wardrobe bundled() throws IOException {
        try (var reader = new InputStreamReader(Objects.requireNonNull(WardrobeTest.class
                .getResourceAsStream("/data/villagesim/wardrobe/default.json")))) {
            return Wardrobe.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
        }
    }

    @Test
    void everyListedPieceHasATextureOrAShape() throws IOException {
        Set<String> shaped = new HashSet<>();
        Set<String> materials = new HashSet<>();
        try (var reader = new InputStreamReader(Objects.requireNonNull(
                WardrobeTest.class.getResourceAsStream("/assets/villagesim/accessories.json")))) {
            var root = JsonParser.parseReader(reader).getAsJsonObject();
            root.getAsJsonArray("materials").forEach(material -> materials.add(material.getAsString()));
            root.getAsJsonArray("pieces").forEach(element -> {
                var piece = element.getAsJsonObject();
                shaped.add(piece.get("slot").getAsString() + "/" + piece.get("name").getAsString());
                piece.getAsJsonArray("boxes").forEach(box -> assertTrue(
                        materials.contains(box.getAsJsonArray().get(6).getAsString()), "unknown material " + box));
            });
        }
        bundled().slots().forEach((slot, pieces) -> pieces.forEach(piece -> {
            String path = slot + "/" + piece.name();
            if (Slot.valueOf(slot.toUpperCase(Locale.ROOT)).isShaped()) {
                assertTrue(shaped.contains(path), "no shape for " + path);
            } else {
                assertTrue(WardrobeTest.class.getResource("/assets/villagesim/textures/entity/villager/" + path
                        + ".png") != null, "no texture for " + path);
            }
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
    void extrasAreTheExceptionNotTheRule() throws IOException {
        Wardrobe wardrobe = bundled();
        Random random = new Random(3);
        int none = 0;
        int several = 0;
        for (int i = 0; i < 1000; i++) {
            long extras = wardrobe.pick(i % 2 == 0, random).pieces().keySet().stream().filter(Slot::isShaped).count();
            none += extras == 0 ? 1 : 0;
            several += extras >= 3 ? 1 : 0;
        }
        assertTrue(none > 550, "too few without extras: " + none);
        assertTrue(several < 20, "too many loaded with extras: " + several);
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

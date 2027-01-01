package io.github.basmulder03.villagesim.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.basmulder03.villagesim.wardrobe.Outfit;
import io.github.basmulder03.villagesim.wardrobe.Slot;
import io.github.basmulder03.villagesim.wardrobe.Wardrobe;
import java.io.InputStreamReader;
import java.util.Map;
import java.util.Objects;
import org.junit.jupiter.api.Test;

class JobTest {
    @Test
    void levelsGetHarderAndNeverEnd() {
        assertEquals(0, Skill.level(99));
        assertEquals(1, Skill.level(100));
        assertEquals(2, Skill.level(400));
        assertEquals(100, Skill.level(1_000_000));
    }

    @Test
    void shiftsCanRunThroughMidnight() {
        JobDefinition day = new JobDefinition(0, 9000, "a", "b", 1, false);
        assertTrue(day.worksAt(0));
        assertFalse(day.worksAt(9000));
        assertTrue(day.worksAt(24000 + 100));
        JobDefinition night = new JobDefinition(20000, 2000, "a", "b", 1, false);
        assertTrue(night.worksAt(23000));
        assertTrue(night.worksAt(1000));
        assertFalse(night.worksAt(12000));
    }

    @Test
    void everyJobHasADefinitionAndAWardrobeWithTextures() throws Exception {
        for (JobType job : JobType.values()) {
            JobDefinition definition = read("job/" + job.id(), JobDefinition.CODEC);
            Wardrobe wardrobe = read("wardrobe/" + definition.wardrobe(), Wardrobe.CODEC);
            wardrobe.slots().forEach((slot, pieces) -> pieces.forEach(piece -> assertTrue(
                    Slot.valueOf(slot.toUpperCase(java.util.Locale.ROOT)).isShaped() || getClass().getResource(
                    "/assets/villagesim/textures/entity/villager/" + slot + "/" + piece.name() + ".png") != null,
                    job + " lists a missing piece " + piece.name())));
        }
    }

    @Test
    void newWorkClothesKeepTheFace() {
        Outfit old = new Outfit(Map.of(Slot.SKIN, "tan_male", Slot.HAIR, "short_red", Slot.TOP, "vest_blue",
                Slot.HAT, "cap_blue"));
        Outfit dressed = old.wearing(new Outfit(Map.of(Slot.SKIN, "fair_male", Slot.TOP, "apron_red")));
        assertEquals(new Outfit(Map.of(Slot.SKIN, "tan_male", Slot.HAIR, "short_red", Slot.TOP, "apron_red")),
                dressed);
    }

    private static <T> T read(String path, com.mojang.serialization.Codec<T> codec) throws Exception {
        try (var reader = new InputStreamReader(Objects.requireNonNull(
                JobTest.class.getResourceAsStream("/data/villagesim/" + path + ".json"), path))) {
            return codec.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
        }
    }
}

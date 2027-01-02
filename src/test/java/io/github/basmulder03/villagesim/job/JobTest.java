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
        Profession day = shift(0, 9000);
        assertTrue(day.worksAt(0));
        assertFalse(day.worksAt(9000));
        assertTrue(day.worksAt(24000 + 100));
        Profession night = shift(20000, 2000);
        assertTrue(night.worksAt(23000));
        assertTrue(night.worksAt(1000));
        assertFalse(night.worksAt(12000));
    }

    @Test
    void specialtiesInheritFromTheirParent() throws Exception {
        Map<String, JobDefinition> files = new java.util.HashMap<>();
        for (JobType job : JobType.values()) {
            files.put(job.id(), read("job/" + job.id(), JobDefinition.CODEC));
        }
        Profession guard = Profession.resolve(JobType.GUARD, files).orElseThrow();
        Profession archer = Profession.resolve(JobType.ARCHER, files).orElseThrow();
        assertEquals(java.util.List.of(Activity.FIGHT, Activity.EQUIP, Activity.EAT, Activity.PATROL), guard.plan());
        assertEquals(java.util.List.of(Activity.SHOOT, Activity.FIGHT, Activity.EQUIP, Activity.EAT,
                Activity.PATROL), archer.plan());
        assertEquals("#c:tools/bow", archer.tool());
        assertEquals(guard.workStart(), archer.workStart());
        assertEquals(guard.wardrobe(), archer.wardrobe());
        assertTrue(JobType.ARCHER.is(JobType.GUARD));
        assertFalse(JobType.GUARD.is(JobType.ARCHER));
        assertEquals("guard/archer", JobType.ARCHER.path());
        files.remove("guard");
        assertTrue(Profession.resolve(JobType.ARCHER, files).isEmpty(), "a specialty without its parent");
    }

    @Test
    void everyJobHasADefinitionAndAWardrobeWithTextures() throws Exception {
        Map<String, JobDefinition> files = new java.util.HashMap<>();
        for (JobType job : JobType.values()) {
            files.put(job.id(), read("job/" + job.id(), JobDefinition.CODEC));
        }
        for (JobType job : JobType.values()) {
            Profession definition = Profession.resolve(job, files).orElseThrow();
            Wardrobe wardrobe = read("wardrobe/" + definition.wardrobe(), Wardrobe.CODEC);
            wardrobe.slots().forEach((slot, pieces) -> pieces.forEach(piece -> assertTrue(
                    Slot.valueOf(slot.toUpperCase(java.util.Locale.ROOT)).isShaped() || getClass().getResource(
                    "/assets/villagesim/textures/entity/villager/" + slot + "/" + piece.name() + ".png") != null,
                    job + " lists a missing piece " + piece.name())));
        }
    }

    private static Profession shift(int start, int end) {
        return new Profession(start, end, "a", "b", java.util.Optional.empty(),
                java.util.Optional.empty(), 1, false, 20, 5, 0, false, false, java.util.List.of());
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

package io.github.basmulder03.villagesim.village.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.basmulder03.villagesim.building.Building;
import io.github.basmulder03.villagesim.village.Claims;
import io.github.basmulder03.villagesim.village.Village;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class VillageFormatTest {
    private final Village village = new Village(UUID.randomUUID(), "Oakford", // Not Level.NETHER: loading Level needs a running mod loader.
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.withDefaultNamespace("the_nether")),
            new BlockPos(1, -60, 3), Optional.of(UUID.randomUUID()), Set.of(UUID.randomUUID()),
            Claims.around(BlockPos.ZERO, BlockPos.ZERO, 1),
            List.of(new Building("home", BlockPos.ZERO, BlockPos.ZERO, new BlockPos(2, 2, 2), true)));

    @Test
    void writtenVillageReadsBack() {
        assertEquals(village, VillageFormat.read(VillageFormat.write(village)).orElseThrow());
    }

    @Test
    void versionOneVillagesGetNoOwnerAndAStartingClaim() {
        CompoundTag old = VillageFormat.write(village);
        old.remove("owner");
        old.remove("members");
        old.remove("chunks");
        old.remove("buildings");
        old.putInt(Migrations.VERSION_KEY, 1);

        Village upgraded = VillageFormat.read(old).orElseThrow();

        assertEquals(Optional.empty(), upgraded.owner());
        assertEquals(25, upgraded.chunks().size());
        assertTrue(upgraded.claims(village.center()));
        assertEquals(List.of(), upgraded.buildings());
    }

    @Test
    void newerOrBrokenDataIsRefused() {
        CompoundTag newer = VillageFormat.write(village);
        newer.putInt(Migrations.VERSION_KEY, VillageFormat.MIGRATIONS.currentVersion() + 1);
        assertTrue(VillageFormat.read(newer).isEmpty());
        assertTrue(VillageFormat.read(new CompoundTag()).isEmpty());
    }

    @Test
    void indexReadsBackAndRefusesNewerData() {
        List<UUID> ids = List.of(village.id(), UUID.randomUUID());
        assertEquals(ids, VillageIndex.read(VillageIndex.write(ids)).orElseThrow());
        CompoundTag newer = VillageIndex.write(ids);
        newer.putInt(Migrations.VERSION_KEY, VillageIndex.MIGRATIONS.currentVersion() + 1);
        assertTrue(VillageIndex.read(newer).isEmpty());
    }

    @Test
    void severalStepsRunOldestFirst() {
        Migrations migrations = new Migrations(List.of(append("a"), append("b")));
        CompoundTag saved = new CompoundTag();
        saved.putInt(Migrations.VERSION_KEY, 1);

        CompoundTag expected = new CompoundTag();
        expected.putInt(Migrations.VERSION_KEY, 3);
        append("a").andThen(append("b")).apply(expected);
        assertEquals(expected, migrations.upgrade(saved).orElseThrow());
    }

    /** Extends a text value, so the result shows the order the steps ran in. */
    private static UnaryOperator<CompoundTag> append(String step) {
        return tag -> {
            tag.put("log", StringTag.valueOf(String.valueOf(tag.get("log")) + step));
            return tag;
        };
    }

    @Test
    void migrationsRunInOrderFromTheSavedVersion() {
        Migrations migrations = new Migrations(List.of(
                tag -> { tag.putString("log", "never"); return tag; },
                tag -> { tag.putString("log", "second"); return tag; }));
        CompoundTag saved = new CompoundTag();
        saved.putInt(Migrations.VERSION_KEY, 2);

        CompoundTag upgraded = migrations.upgrade(saved).orElseThrow();

        CompoundTag expected = new CompoundTag();
        expected.putString("log", "second");
        expected.putInt(Migrations.VERSION_KEY, 3);
        assertEquals(expected, upgraded);
        assertEquals(1, saved.size(), "the saved tag must not be changed");
    }
}

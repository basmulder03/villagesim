package io.github.basmulder03.villagesim.village.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.basmulder03.villagesim.building.Building;
import io.github.basmulder03.villagesim.village.Claims;
import io.github.basmulder03.villagesim.village.Transaction;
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
    private final Village village = new Village(UUID.randomUUID(), "Oakford",
            // Not Level.NETHER: loading Level needs a running mod loader.
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.withDefaultNamespace("the_nether")),
            new BlockPos(1, -60, 3), Optional.of(UUID.randomUUID()), Set.of(UUID.randomUUID()),
            Claims.around(BlockPos.ZERO, BlockPos.ZERO, 1),
            List.of(new Building("home", BlockPos.ZERO, BlockPos.ZERO, new BlockPos(2, 2, 2), true)), 42,
            List.of(new Transaction(-10, "salary", "Bo")), java.util.Map.of("minecraft:wheat", 5),
            List.of(new io.github.basmulder03.villagesim.village.Site("house", 1, BlockPos.ZERO, 2, false)),
            java.util.Map.of("minecraft:wheat", 3),
            java.util.Map.of(UUID.randomUUID(), -40),
            java.util.Map.of(UUID.randomUUID(), new io.github.basmulder03.villagesim.village.Loan(50, 55, 3)),
            new io.github.basmulder03.villagesim.village.History(9, 1, java.util.Map.of("minecraft:wheat", 2),
                    java.util.Map.of("minecraft:egg", 5), 4),
            new io.github.basmulder03.villagesim.village.Progress(Set.of("rich"), Set.of("trader")));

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
        old.remove("treasury");
        old.remove("log");
        old.remove("keep");
        old.remove("sites");
        old.remove("glut");
        old.remove("reputation");
        old.remove("loans");
        old.remove("history");
        old.remove("progress");
        old.putInt(Migrations.VERSION_KEY, 1);

        Village upgraded = VillageFormat.read(old).orElseThrow();

        assertEquals(Optional.empty(), upgraded.owner());
        assertEquals(25, upgraded.chunks().size());
        assertTrue(upgraded.claims(village.center()));
        assertEquals(List.of(), upgraded.buildings());
        assertEquals(Village.STARTING_TREASURY, upgraded.treasury());
        assertEquals(List.of(), upgraded.log());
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
    void theLogKeepsTheLatestEntries() {
        Village paid = village;
        for (int i = 1; i <= 60; i++) {
            paid = paid.withTransaction(1, "meal", "n" + i);
        }
        assertEquals(village.treasury() + 60, paid.treasury());
        assertEquals(50, paid.log().size());
        assertEquals("n60", paid.log().get(49).who());
    }

    @Test
    void walletsReadBack() {
        java.util.Map<UUID, Long> balances = java.util.Map.of(UUID.randomUUID(), 7L);
        assertEquals(balances, WalletStore.read(WalletStore.write(balances)).orElseThrow());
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
                tag -> {
                    tag.putString("log", "never");
                    return tag;
                },
                tag -> {
                    tag.putString("log", "second");
                    return tag;
                }));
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

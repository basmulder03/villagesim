package io.github.basmulder03.villagesim.village.data;

import com.mojang.serialization.Codec;
import io.github.basmulder03.villagesim.village.Claims;
import io.github.basmulder03.villagesim.village.Village;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;

/** The saved form of a village. Add a migration step here whenever the layout changes. */
public final class VillageFormat {
    /**
     * Schema 12 added the skill tree. Schema 11 added the last raid.
     * Schema 10 added the gathering history. Schema 9 added loans. Schema 8 added
     * reputation. Schema 7 added recently sold lots. Schema 6 added building sites. Schema 5 added keep amounts.
     * Schema 4 added the treasury and its log. Schema 3 added buildings. Schema 2 added ownership and claimed chunks.
     * Version 1 villages get the old starting claim of radius 2.
     */
    public static final Migrations MIGRATIONS = new Migrations(List.of(
            VillageFormat::addOwnershipAndClaim, VillageFormat::addBuildings, VillageFormat::addTreasury,
            VillageFormat::addKeepAmounts, VillageFormat::addSites,
            VillageFormat::addGlut, VillageFormat::addReputation,
            VillageFormat::addLoans, VillageFormat::addHistory, VillageFormat::addRaids, VillageFormat::addProgress));

    private VillageFormat() {
    }

    private static CompoundTag addOwnershipAndClaim(CompoundTag tag) {
        BlockPos center = BlockPos.CODEC.fieldOf("center").codec().parse(NbtOps.INSTANCE, tag).getOrThrow();
        tag.put("members", new ListTag());
        tag.put("chunks", Codec.LONG.listOf()
                .encodeStart(NbtOps.INSTANCE, List.copyOf(Claims.around(center, center, 2))).getOrThrow());
        return tag;
    }

    private static CompoundTag addBuildings(CompoundTag tag) {
        tag.put("buildings", new ListTag());
        return tag;
    }

    private static CompoundTag addTreasury(CompoundTag tag) {
        tag.putLong("treasury", Village.STARTING_TREASURY);
        tag.put("log", new ListTag());
        return tag;
    }

    private static CompoundTag addKeepAmounts(CompoundTag tag) {
        tag.put("keep", new CompoundTag());
        return tag;
    }

    private static CompoundTag addHistory(CompoundTag tag) {
        CompoundTag history = new CompoundTag();
        history.putLong("seen", 0);
        history.putLong("day", 0);
        history.put("today", new CompoundTag());
        history.put("rate", new CompoundTag());
        tag.put("history", history);
        return tag;
    }

    private static CompoundTag addRaids(CompoundTag tag) {
        //? if >=26.1 {
        /*tag.getCompoundOrEmpty("history").putLong("raided", 0);
        *///?} else {
        tag.getCompound("history").putLong("raided", 0);
        //?}
        return tag;
    }

    private static CompoundTag addProgress(CompoundTag tag) {
        CompoundTag progress = new CompoundTag();
        progress.put("milestones", new ListTag());
        progress.put("perks", new ListTag());
        tag.put("progress", progress);
        return tag;
    }

    private static CompoundTag addLoans(CompoundTag tag) {
        tag.put("loans", new CompoundTag());
        return tag;
    }

    private static CompoundTag addReputation(CompoundTag tag) {
        tag.put("reputation", new CompoundTag());
        return tag;
    }

    private static CompoundTag addGlut(CompoundTag tag) {
        tag.put("glut", new CompoundTag());
        return tag;
    }

    private static CompoundTag addSites(CompoundTag tag) {
        tag.put("sites", new ListTag());
        return tag;
    }

    public static CompoundTag write(Village village) {
        CompoundTag tag = (CompoundTag) Village.CODEC.encodeStart(NbtOps.INSTANCE, village).getOrThrow();
        tag.putInt(Migrations.VERSION_KEY, MIGRATIONS.currentVersion());
        return tag;
    }

    /** Never throws: unreadable data gives empty, so the caller can leave the file alone. */
    public static Optional<Village> read(CompoundTag tag) {
        try {
            return MIGRATIONS.upgrade(tag).flatMap(upgraded -> Village.CODEC.parse(NbtOps.INSTANCE, upgraded).result());
        } catch (RuntimeException e) {
            return Optional.empty(); // a migration step met data it did not expect
        }
    }
}

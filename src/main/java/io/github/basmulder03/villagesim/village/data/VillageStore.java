package io.github.basmulder03.villagesim.village.data;

import com.mojang.serialization.Codec;
import io.github.basmulder03.villagesim.village.Village;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;

/** The villages of one dimension: one file per village, plus an index of their ids. */
public final class VillageStore {
    private static final String INDEX = "villages";
    private static final Codec<List<UUID>> IDS = UUIDUtil.CODEC.listOf().fieldOf(INDEX).codec();

    private VillageStore() {
    }

    /** Villages whose file cannot be read stay in the index but are not returned. */
    public static List<Village> all(ServerLevel level) {
        return ids(level).stream().map(id -> find(level, id)).flatMap(Optional::stream).toList();
    }

    public static Optional<Village> find(ServerLevel level, UUID id) {
        return TagData.read(level, file(id)).flatMap(VillageFormat::read);
    }

    public static Village create(ServerLevel level, String name, BlockPos center) {
        Village village = new Village(UUID.randomUUID(), name, center.immutable());
        TagData.write(level, file(village.id()), VillageFormat.write(village));
        List<UUID> ids = new ArrayList<>(ids(level));
        ids.add(village.id());
        writeIds(level, ids);
        return village;
    }

    /** The village's file is kept on disk, so a removal can be undone by hand. */
    public static boolean remove(ServerLevel level, UUID id) {
        List<UUID> ids = new ArrayList<>(ids(level));
        boolean removed = ids.remove(id);
        if (removed) {
            writeIds(level, ids);
        }
        return removed;
    }

    private static String file(UUID id) {
        return "village/" + id;
    }

    // shortcut: a corrupt index loses the list (village files survive); scan the folder if that ever happens.
    private static List<UUID> ids(ServerLevel level) {
        return TagData.read(level, INDEX)
                .flatMap(tag -> IDS.parse(NbtOps.INSTANCE, tag).result())
                .orElse(List.of());
    }

    private static void writeIds(ServerLevel level, List<UUID> ids) {
        TagData.write(level, INDEX, (CompoundTag) IDS.encodeStart(NbtOps.INSTANCE, ids).getOrThrow());
    }
}

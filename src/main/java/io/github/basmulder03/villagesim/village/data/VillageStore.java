package io.github.basmulder03.villagesim.village.data;

import com.mojang.logging.LogUtils;
import io.github.basmulder03.villagesim.village.History;
import io.github.basmulder03.villagesim.village.Progress;
import io.github.basmulder03.villagesim.village.Village;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.slf4j.Logger;

/** All villages of a world: one file per village, plus an index of their ids. */
public final class VillageStore {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String INDEX = "villages";
    private static final Set<UUID> REPORTED = new HashSet<>();
    private static final Map<UUID, Village> CACHE = new HashMap<>();

    private VillageStore() {
    }

    /** The readable villages of one dimension. */
    public static List<Village> all(ServerLevel level) {
        MinecraftServer server = level.getServer();
        return ids(server).orElse(List.of()).stream()
                .map(id -> find(server, id))
                .flatMap(Optional::stream)
                .filter(village -> village.dimension().equals(level.dimension()))
                .toList();
    }

    public static Optional<Village> find(MinecraftServer server, UUID id) {
        Village cached = CACHE.get(id);
        if (cached != null) {
            return Optional.of(cached);
        }
        Optional<Village> village = TagData.read(server, name(id)).flatMap(VillageFormat::read);
        village.ifPresent(found -> CACHE.put(id, found));
        if (village.isEmpty() && REPORTED.add(id)) {
            LOGGER.warn("Village {} cannot be read (damaged, or written by a newer version); its file is left alone",
                    id);
        }
        return village;
    }

    /** The village claiming this position, if any. */
    public static Optional<Village> at(ServerLevel level, BlockPos pos) {
        return all(level).stream().filter(village -> village.claims(pos)).findFirst();
    }

    /** Saves a changed village. */
    public static void save(MinecraftServer server, Village village) {
        TagData.write(server, name(village.id()), VillageFormat.write(village));
        CACHE.put(village.id(), village);
    }

    /** Forgets cached data, so the next world in the same game reads its own. */
    public static void reset(ServerStoppedEvent event) {
        CACHE.clear();
        REPORTED.clear();
    }

    /** Listed villages that cannot be read, in any dimension. Empty when the index itself cannot be read. */
    public static Optional<Long> unreadable(MinecraftServer server) {
        return ids(server).map(ids -> ids.stream().filter(id -> find(server, id).isEmpty()).count());
    }

    /** Empty, and nothing written, when the index cannot be read: writing it would forget the other villages. */
    public static Optional<Village> create(ServerLevel level, String name, BlockPos center, Optional<UUID> owner,
            Set<Long> chunks) {
        MinecraftServer server = level.getServer();
        return ids(server).map(existing -> {
            Village village = new Village(UUID.randomUUID(), name, level.dimension(), center.immutable(), owner,
                    Set.of(), chunks, List.of(), Village.STARTING_TREASURY, List.of(),
                    Map.of(), List.of(), Map.of(), Map.of(), Map.of(), History.NONE, Progress.NONE);
            save(server, village);
            List<UUID> ids = new ArrayList<>(existing);
            ids.add(village.id());
            TagData.write(server, INDEX, VillageIndex.write(ids));
            return village;
        });
    }

    /** The village's file is kept on disk, so a removal can be undone by hand. */
    public static boolean remove(MinecraftServer server, UUID id) {
        Optional<List<UUID>> existing = ids(server);
        if (existing.isEmpty()) {
            return false;
        }
        List<UUID> ids = new ArrayList<>(existing.get());
        boolean removed = ids.remove(id);
        if (removed) {
            TagData.write(server, INDEX, VillageIndex.write(ids));
        }
        return removed;
    }

    /** Writes pending changes to disk now. */
    public static void flush(MinecraftServer server) {
        TagData.flush(server);
    }

    public static Path file(MinecraftServer server, UUID id) {
        return TagData.file(server, name(id));
    }

    private static String name(UUID id) {
        return "village/" + id;
    }

    /** Empty when an index exists but cannot be read. */
    private static Optional<List<UUID>> ids(MinecraftServer server) {
        Optional<CompoundTag> saved = TagData.read(server, INDEX);
        if (saved.isPresent()) {
            return saved.flatMap(VillageIndex::read);
        }
        return TagData.exists(server, INDEX) ? Optional.empty() : Optional.of(List.of());
    }
}

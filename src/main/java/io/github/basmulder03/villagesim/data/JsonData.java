package io.github.basmulder03.villagesim.data;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.github.basmulder03.villagesim.VillageSim;
import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
//? if >=26.1 {
/*import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
*///?} else {
import net.neoforged.neoforge.event.AddReloadListenerEvent;
//?}

/** One folder of this mod's datapack files, {@code data/villagesim/<folder>/<name>.json}, reloaded with the world. */
public final class JsonData<T> extends SimplePreparableReloadListener<Map<String, T>> {
    private static final Logger LOGGER = LogUtils.getLogger();
    private final String folder;
    private final Codec<T> codec;
    private Map<String, T> loaded = Map.of();

    public JsonData(String folder, Codec<T> codec) {
        this.folder = folder;
        this.codec = codec;
    }

    /** By file name without extension. */
    public Map<String, T> all() {
        return loaded;
    }

    //? if >=26.1 {
    /*public void register(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(VillageSim.MOD_ID, folder), this);
    }
    *///?} else {
    public void register(AddReloadListenerEvent event) {
        event.addListener(this);
    }
    //?}

    @Override
    protected Map<String, T> prepare(ResourceManager resources, ProfilerFiller profiler) {
        FileToIdConverter files = FileToIdConverter.json(folder);
        Map<String, T> found = new HashMap<>();
        files.listMatchingResources(resources).forEach((file, resource) -> {
            if (!file.getNamespace().equals(VillageSim.MOD_ID)) {
                return;
            }
            try (Reader reader = resource.openAsReader()) {
                codec.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                        .resultOrPartial(error -> LOGGER.error("Bad data file {}: {}", file, error))
                        .ifPresent(value -> found.put(files.fileToId(file).getPath(), value));
            } catch (IOException | JsonParseException e) {
                LOGGER.error("Cannot read data file {}", file, e);
            }
        });
        return found;
    }

    @Override
    protected void apply(Map<String, T> found, ResourceManager resources, ProfilerFiller profiler) {
        loaded = Map.copyOf(found);
    }
}

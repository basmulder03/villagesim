package io.github.basmulder03.villagesim.wardrobe;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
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

/** The wardrobes of the loaded datapacks, by theme (the file name). */
public final class Wardrobes extends SimplePreparableReloadListener<Map<String, Wardrobe>> {
    public static final String DEFAULT = "default";
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final FileToIdConverter FILES = FileToIdConverter.json("wardrobe");
    private static Map<String, Wardrobe> loaded = Map.of();

    public static Wardrobe get(String theme) {
        return loaded.getOrDefault(theme, loaded.getOrDefault(DEFAULT, Wardrobe.EMPTY));
    }

    //? if >=26.1 {
    /*public static void register(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(VillageSim.MOD_ID, "wardrobe"), new Wardrobes());
    }
    *///?} else {
    public static void register(AddReloadListenerEvent event) {
        event.addListener(new Wardrobes());
    }
    //?}

    @Override
    protected Map<String, Wardrobe> prepare(ResourceManager resources, ProfilerFiller profiler) {
        Map<String, Wardrobe> found = new HashMap<>();
        FILES.listMatchingResources(resources).forEach((file, resource) -> {
            if (!file.getNamespace().equals(VillageSim.MOD_ID)) {
                return;
            }
            try (Reader reader = resource.openAsReader()) {
                Wardrobe.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                        .resultOrPartial(error -> LOGGER.error("Bad wardrobe {}: {}", file, error))
                        .ifPresent(wardrobe -> found.put(FILES.fileToId(file).getPath(), wardrobe));
            } catch (IOException | JsonParseException e) {
                LOGGER.error("Cannot read wardrobe {}", file, e);
            }
        });
        return found;
    }

    @Override
    protected void apply(Map<String, Wardrobe> found, ResourceManager resources, ProfilerFiller profiler) {
        loaded = Map.copyOf(found);
    }
}

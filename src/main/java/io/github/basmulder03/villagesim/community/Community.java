package io.github.basmulder03.villagesim.community;

import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import io.github.basmulder03.villagesim.building.Blueprint;
import io.github.basmulder03.villagesim.config.ServerConfig;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.GameMasterBlock;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import org.slf4j.Logger;

/** Buildings from a community server, when the config names one. What was fetched before works offline. */
public final class Community {
    private static final Logger LOGGER = LogUtils.getLogger();

    private Community() {
    }

    public static void onStarting(ServerStartingEvent event) {
        Blueprint.community(Map.of());
        String address = ServerConfig.COMMUNITY_URL.get().trim();
        if (address.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        Path folder = FMLPaths.CONFIGDIR.get().resolve("villagesim/community");
        load(folder);
        //? if >=26.1 {
        /*int dataVersion = SharedConstants.getCurrentVersion().dataVersion().version();
        *///?} else {
        int dataVersion = SharedConstants.getCurrentVersion().getDataVersion().getVersion();
        //?}
        Thread sync = new Thread(() -> {
            try {
                if (Downloads.fetch(URI.create(address), dataVersion, folder) > 0) {
                    server.execute(() -> load(folder));
                }
            } catch (IOException | IllegalArgumentException e) {
                LOGGER.warn("Community buildings not fetched, using the cached ones: {}", e.toString());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "villagesim-community");
        sync.setDaemon(true);
        sync.start();
    }

    /** Reads the cached files, leaving out any that is not a sound building. */
    public static void load(Path folder) {
        Map<String, Blueprint> found = new HashMap<>();
        if (Files.isDirectory(folder)) {
            try (Stream<Path> files = Files.list(folder)) {
                for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                    String name = file.getFileName().toString().replace(".json", "");
                    try {
                        Blueprint.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(file)))
                                .result().filter(Community::sound).ifPresentOrElse(
                                        blueprint -> found.put(name, blueprint),
                                        () -> LOGGER.warn("Community building {} is not usable", name));
                    } catch (IOException | RuntimeException e) {
                        LOGGER.warn("Cannot read community building {}: {}", name, e.toString());
                    }
                }
            } catch (IOException e) {
                LOGGER.warn("Cannot read {}: {}", folder, e.toString());
            }
        }
        Blueprint.community(found);
    }

    /** Downloaded data is not trusted: its shape and every block in it are checked. */
    private static boolean sound(Blueprint blueprint) {
        return blueprint.wellFormed() && blueprint.palette().values().stream().allMatch(Community::harmless);
    }

    /** A block that exists here and that no operator-only block such as a command block is. */
    private static boolean harmless(String state) {
        try {
            //? if >=26.1 {
            /*var parsed = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, state, false);
            *///?} else {
            var parsed = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), state, false);
            //?}
            return !(parsed.blockState().getBlock() instanceof GameMasterBlock) && parsed.nbt() == null;
        } catch (CommandSyntaxException e) {
            return false;
        }
    }

    /** For tests. */
    public static List<String> names() {
        return Blueprint.all().keySet().stream().sorted().toList();
    }
}

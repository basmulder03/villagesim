package io.github.basmulder03.villagesim.village.data;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
//? if >=26.1 {
/*import io.github.basmulder03.villagesim.VillageSim;
import java.io.IOException;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedDataType;
*///?} else {
import net.minecraft.core.HolderLookup;
import net.neoforged.neoforge.common.IOUtilities;
//?}

/**
 * A saved file holding one raw tag; the only place where the versions' saved-data APIs differ.
 * Files live in the world's root data folder: the 26.x world upgrade deletes the old Nether and End data folders.
 */
final class TagData extends SavedData {
    private CompoundTag tag;

    private TagData(CompoundTag tag) {
        this.tag = tag;
    }

    /** Empty when the file does not exist or cannot be parsed. Never creates or changes a file. */
    static Optional<CompoundTag> read(MinecraftServer server, String name) {
        //? if >=26.1 {
        /*TagData data = server.getDataStorage().get(type(name));
        if (data == null && !Files.exists(file(server, name))) {
            return readLegacy(server, name);
        }
        *///?} else {
        TagData data = server.overworld().getDataStorage().get(factory(), legacyName(name));
        //?}
        return Optional.ofNullable(data).map(found -> found.tag.copy());
    }

    /** Whether something was saved under this name, readable or not. */
    static boolean exists(MinecraftServer server, String name) {
        return Files.exists(file(server, name))
                || Files.exists(dataFolder(server).resolve(legacyName(name) + ".dat"));
    }

    static void write(MinecraftServer server, String name, CompoundTag tag) {
        TagData data = new TagData(tag.copy());
        //? if >=26.1 {
        /*server.getDataStorage().set(type(name), data);
        *///?} else {
        server.overworld().getDataStorage().set(legacyName(name), data);
        //?}
        data.setDirty();
    }

    /** Writes changed files now and returns when they are on disk. */
    static void flush(MinecraftServer server) {
        //? if >=26.1 {
        /*server.getDataStorage().saveAndJoin();
        *///?} else {
        server.overworld().getDataStorage().save();
        IOUtilities.waitUntilIOWorkerComplete();
        //?}
    }

    static Path file(MinecraftServer server, String name) {
        //? if >=26.1 {
        /*return dataFolder(server).resolve("villagesim").resolve(name + ".dat");
        *///?} else {
        return dataFolder(server).resolve(legacyName(name) + ".dat");
        //?}
    }

    private static Path dataFolder(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data");
    }

    /** The 1.21.1 file name, which 26.3 still reads after a world upgrade. */
    private static String legacyName(String name) {
        return "villagesim_" + name.replace('/', '_');
    }

    //? if >=26.1 {
    /*private static Optional<CompoundTag> readLegacy(MinecraftServer server, String name) {
        Path legacy = dataFolder(server).resolve(legacyName(name) + ".dat");
        if (!Files.exists(legacy)) {
            return Optional.empty();
        }
        try {
            return NbtIo.readCompressed(legacy, NbtAccounter.unlimitedHeap()).getCompound("data");
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private static SavedDataType<TagData> type(String name) {
        return new SavedDataType<>(Identifier.fromNamespaceAndPath(VillageSim.MOD_ID, name),
                () -> new TagData(new CompoundTag()),
                CompoundTag.CODEC.xmap(TagData::new, data -> data.tag));
    }
    *///?} else {
    private static SavedData.Factory<TagData> factory() {
        return new SavedData.Factory<>(() -> new TagData(new CompoundTag()),
                (saved, registries) -> new TagData(saved));
    }

    @Override
    public CompoundTag save(CompoundTag target, HolderLookup.Provider registries) {
        return target.merge(tag);
    }
    //?}
}

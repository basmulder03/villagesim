package io.github.basmulder03.villagesim.village.data;

import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
//? if >=26.1 {
/*import io.github.basmulder03.villagesim.VillageSim;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedDataType;
*///?} else {
import net.minecraft.core.HolderLookup;
//?}

/** A saved file holding one raw tag; the only place where the versions' saved-data APIs differ. */
final class TagData extends SavedData {
    private CompoundTag tag;

    private TagData(CompoundTag tag) {
        this.tag = tag;
    }

    /** Empty when the file does not exist or cannot be parsed. Never creates or changes a file. */
    static Optional<CompoundTag> read(ServerLevel level, String name) {
        //? if >=26.1 {
        /*TagData data = level.getDataStorage().get(type(name));
        *///?} else {
        TagData data = level.getDataStorage().get(factory(), fileName(name));
        //?}
        return Optional.ofNullable(data).map(found -> found.tag.copy());
    }

    static void write(ServerLevel level, String name, CompoundTag tag) {
        TagData data = new TagData(tag.copy());
        //? if >=26.1 {
        /*level.getDataStorage().set(type(name), data);
        *///?} else {
        level.getDataStorage().set(fileName(name), data);
        //?}
        data.setDirty();
    }

    //? if >=26.1 {
    /*private static SavedDataType<TagData> type(String name) {
        return new SavedDataType<>(Identifier.fromNamespaceAndPath(VillageSim.MOD_ID, name),
                () -> new TagData(new CompoundTag()),
                CompoundTag.CODEC.xmap(TagData::new, data -> data.tag));
    }
    *///?} else {
    private static SavedData.Factory<TagData> factory() {
        return new SavedData.Factory<>(() -> new TagData(new CompoundTag()),
                (saved, registries) -> new TagData(saved));
    }

    private static String fileName(String name) {
        return "villagesim_" + name.replace('/', '_');
    }

    @Override
    public CompoundTag save(CompoundTag target, HolderLookup.Provider registries) {
        return target.merge(tag);
    }
    //?}
}

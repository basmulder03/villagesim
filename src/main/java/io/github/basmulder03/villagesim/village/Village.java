package io.github.basmulder03.villagesim.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.basmulder03.villagesim.building.Building;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** One village. Every change to these fields needs a step in {@code VillageFormat}. */
public record Village(UUID id, String name, ResourceKey<Level> dimension, BlockPos center, Optional<UUID> owner,
        Set<UUID> members, Set<Long> chunks, List<Building> buildings) {
    public enum Role { OWNER, MEMBER, VISITOR }

    public static final Codec<Village> CODEC = RecordCodecBuilder.create(village -> village.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(Village::id),
            Codec.STRING.fieldOf("name").forGetter(Village::name),
            ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(Village::dimension),
            BlockPos.CODEC.fieldOf("center").forGetter(Village::center),
            UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(Village::owner),
            UUIDUtil.CODEC.listOf().fieldOf("members").forGetter(v -> List.copyOf(v.members())),
            Codec.LONG.listOf().fieldOf("chunks").forGetter(v -> List.copyOf(v.chunks())),
            Building.CODEC.listOf().fieldOf("buildings").forGetter(Village::buildings))
            .apply(village, (id, name, dimension, center, owner, members, chunks, buildings) -> new Village(id, name,
                    dimension, center, owner, new HashSet<>(members), new HashSet<>(chunks), buildings)));

    public Village {
        members = Set.copyOf(members);
        chunks = Set.copyOf(chunks);
        buildings = List.copyOf(buildings);
    }

    public Role role(UUID player) {
        if (owner.filter(player::equals).isPresent()) {
            return Role.OWNER;
        }
        return members.contains(player) ? Role.MEMBER : Role.VISITOR;
    }

    public boolean claims(BlockPos pos) {
        return chunks.contains(Claims.key(pos));
    }

    public Village withName(String newName) {
        return new Village(id, newName, dimension, center, owner, members, chunks, buildings);
    }

    public Village withCenter(BlockPos newCenter) {
        return new Village(id, name, dimension, newCenter.immutable(), owner, members, chunks, buildings);
    }

    public Village withOwner(UUID newOwner) {
        return new Village(id, name, dimension, center, Optional.of(newOwner), members, chunks, buildings);
    }

    public Village withMember(UUID player, boolean present) {
        Set<UUID> changed = new HashSet<>(members);
        if (present) {
            changed.add(player);
        } else {
            changed.remove(player);
        }
        return new Village(id, name, dimension, center, owner, changed, chunks, buildings);
    }

    public Village withChunks(Set<Long> added) {
        Set<Long> all = new HashSet<>(chunks);
        all.addAll(added);
        return new Village(id, name, dimension, center, owner, members, all, buildings);
    }

    public Village withBuildings(List<Building> replaced) {
        return new Village(id, name, dimension, center, owner, members, chunks, replaced);
    }
}

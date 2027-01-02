package io.github.basmulder03.villagesim.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.basmulder03.villagesim.building.Building;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
        Set<UUID> members, Set<Long> chunks, List<Building> buildings, long treasury, List<Transaction> log,
        Map<String, Integer> keep, List<Site> sites, Map<String, Integer> glut,
        Map<UUID, Integer> reputation, Map<UUID, Loan> loans, History history, Progress progress) {
    /** What a new village, and one from before the treasury, starts with. */
    public static final long STARTING_TREASURY = 500;
    private static final int LOG_SIZE = 50;

    public enum Role { OWNER, MEMBER, VISITOR }

    public static final Codec<Village> CODEC = RecordCodecBuilder.create(village -> village.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(Village::id),
            Codec.STRING.fieldOf("name").forGetter(Village::name),
            ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(Village::dimension),
            BlockPos.CODEC.fieldOf("center").forGetter(Village::center),
            UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(Village::owner),
            UUIDUtil.CODEC.listOf().fieldOf("members").forGetter(v -> List.copyOf(v.members())),
            Codec.LONG.listOf().fieldOf("chunks").forGetter(v -> List.copyOf(v.chunks())),
            Building.CODEC.listOf().fieldOf("buildings").forGetter(Village::buildings),
            Codec.LONG.fieldOf("treasury").forGetter(Village::treasury),
            Transaction.CODEC.listOf().fieldOf("log").forGetter(Village::log),
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("keep").forGetter(Village::keep),
            Site.CODEC.listOf().fieldOf("sites").forGetter(Village::sites),
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("glut").forGetter(Village::glut),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT).fieldOf("reputation").forGetter(Village::reputation),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Loan.CODEC).fieldOf("loans").forGetter(Village::loans),
            // One entry for two fields: a group takes no more than sixteen. They are saved side by side.
            Past.CODEC.forGetter(v -> new Past(v.history(), v.progress())))
            .apply(village, (id, name, dimension, center, owner, members, chunks, buildings, treasury, log,
                    keep, sites, glut, reputation, loans, past) ->
                    new Village(id, name, dimension, center, owner, new HashSet<>(members), new HashSet<>(chunks),
                            buildings, treasury, log, keep, sites, glut, reputation, loans, past.history(),
                            past.progress())));

    private record Past(History history, Progress progress) {
        static final MapCodec<Past> CODEC = RecordCodecBuilder.mapCodec(past -> past.group(
                History.CODEC.fieldOf("history").forGetter(Past::history),
                Progress.CODEC.fieldOf("progress").forGetter(Past::progress))
                .apply(past, Past::new));
    }

    public Village {
        members = Set.copyOf(members);
        // Not Set.copyOf: its probing clusters badly on neighbouring chunk keys, and claims() is hot.
        chunks = Collections.unmodifiableSet(new HashSet<>(chunks));
        buildings = List.copyOf(buildings);
        log = List.copyOf(log);
        keep = Map.copyOf(keep);
        sites = List.copyOf(sites);
        glut = Map.copyOf(glut);
        reputation = Map.copyOf(reputation);
        loans = Map.copyOf(loans);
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
        return new Village(id, newName, dimension, center, owner, members, chunks, buildings, treasury, log,
                keep, sites, glut, reputation, loans, history, progress);
    }

    public Village withCenter(BlockPos newCenter) {
        return new Village(id, name, dimension, newCenter.immutable(), owner, members, chunks, buildings, treasury,
                log, keep, sites, glut, reputation, loans, history, progress);
    }

    public Village withOwner(UUID newOwner) {
        return new Village(id, name, dimension, center, Optional.of(newOwner), members, chunks, buildings, treasury,
                log, keep, sites, glut, reputation, loans, history, progress);
    }

    public Village withMember(UUID player, boolean present) {
        Set<UUID> changed = new HashSet<>(members);
        if (present) {
            changed.add(player);
        } else {
            changed.remove(player);
        }
        return new Village(id, name, dimension, center, owner, changed, chunks, buildings, treasury, log,
                keep, sites, glut, reputation, loans, history, progress);
    }

    public Village withChunks(Set<Long> added) {
        Set<Long> all = new HashSet<>(chunks);
        all.addAll(added);
        return new Village(id, name, dimension, center, owner, members, all, buildings, treasury, log, keep, sites,
                glut, reputation, loans, history, progress);
    }

    public Village withBuildings(List<Building> replaced) {
        return new Village(id, name, dimension, center, owner, members, chunks, replaced, treasury, log, keep, sites,
                glut, reputation, loans, history, progress);
    }

    /** The village after its treasury gained {@code amount} (negative to pay). Only the latest entries are kept. */
    public Village withTransaction(long amount, String reason, String who) {
        List<Transaction> entries = new ArrayList<>(log);
        entries.add(new Transaction(amount, reason, who));
        return new Village(id, name, dimension, center, owner, members, chunks, buildings, treasury + amount,
                entries.subList(Math.max(0, entries.size() - LOG_SIZE), entries.size()), keep, sites, glut,
                reputation, loans, history, progress);
    }

    /** How much of an item the storage holds on to before the merchant may buy the rest. */
    public Village withKeep(String item, int amount) {
        Map<String, Integer> changed = new HashMap<>(keep);
        changed.put(item, amount);
        return new Village(id, name, dimension, center, owner, members, chunks, buildings, treasury, log,
                changed, sites, glut, reputation, loans, history, progress);
    }

    public Village withSites(List<Site> replaced) {
        return new Village(id, name, dimension, center, owner, members, chunks, buildings, treasury, log, keep,
                replaced, glut, reputation, loans, history, progress);
    }

    /** Lots of each item recently sold, which lower what the merchant pays. */
    public Village withGlut(Map<String, Integer> sold) {
        return new Village(id, name, dimension, center, owner, members, chunks, buildings, treasury, log, keep, sites,
                sold, reputation, loans, history, progress);
    }

    public Village withReputation(Map<UUID, Integer> standing) {
        return new Village(id, name, dimension, center, owner, members, chunks, buildings, treasury, log, keep, sites,
                glut, standing, loans, history, progress);
    }

    public Village withLoans(Map<UUID, Loan> debts) {
        return new Village(id, name, dimension, center, owner, members, chunks, buildings, treasury, log, keep, sites,
                glut, reputation, debts, history, progress);
    }

    public Village withProgress(Progress made) {
        return new Village(id, name, dimension, center, owner, members, chunks, buildings, treasury, log, keep, sites,
                glut, reputation, loans, history, made);
    }

    public Village withHistory(History recorded) {
        return new Village(id, name, dimension, center, owner, members, chunks, buildings, treasury, log, keep, sites,
                glut, reputation, loans, recorded, progress);
    }
}

package io.github.basmulder03.villagesim.village.data;

import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;

/** The players' wallets: one per player, shared by all villages. */
public final class WalletStore {
    private static final String FILE = "wallets";
    static final Migrations MIGRATIONS = new Migrations(java.util.List.of());
    private static final Codec<Map<UUID, Long>> BALANCES =
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.LONG).fieldOf("balances").codec();

    private WalletStore() {
    }

    /** Empty when the file exists but cannot be read; nothing may be changed then. */
    public static Optional<Long> balance(MinecraftServer server, UUID player) {
        return read(server).map(balances -> balances.getOrDefault(player, 0L));
    }

    /** Adds {@code amount} (negative to take). False, and nothing changed, if that would go below zero. */
    public static boolean add(MinecraftServer server, UUID player, long amount) {
        Optional<Map<UUID, Long>> saved = read(server);
        if (saved.isEmpty()) {
            return false;
        }
        Map<UUID, Long> balances = new HashMap<>(saved.get());
        long after = balances.getOrDefault(player, 0L) + amount;
        if (after < 0) {
            return false;
        }
        balances.put(player, after);
        TagData.write(server, FILE, write(balances));
        return true;
    }

    static CompoundTag write(Map<UUID, Long> balances) {
        CompoundTag tag = (CompoundTag) BALANCES.encodeStart(NbtOps.INSTANCE, balances).getOrThrow();
        tag.putInt(Migrations.VERSION_KEY, MIGRATIONS.currentVersion());
        return tag;
    }

    static Optional<Map<UUID, Long>> read(CompoundTag tag) {
        return MIGRATIONS.upgrade(tag).flatMap(upgraded -> BALANCES.parse(NbtOps.INSTANCE, upgraded).result());
    }

    private static Optional<Map<UUID, Long>> read(MinecraftServer server) {
        Optional<CompoundTag> saved = TagData.read(server, FILE);
        if (saved.isPresent()) {
            return read(saved.get());
        }
        return TagData.exists(server, FILE) ? Optional.empty() : Optional.of(Map.of());
    }
}

package io.github.basmulder03.villagesim.village;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;

/** Claimed land, as chunk keys. */
public final class Claims {
    private Claims() {
    }

    public static long key(int chunkX, int chunkZ) {
        return (long) chunkZ << 32 | chunkX & 0xFFFFFFFFL;
    }

    public static long key(BlockPos pos) {
        return key(pos.getX() >> 4, pos.getZ() >> 4);
    }

    public static int chunkX(long key) {
        return (int) key;
    }

    public static int chunkZ(long key) {
        return (int) (key >> 32);
    }

    /** Every chunk touched by the box between the two positions, widened by {@code margin} chunks. */
    public static Set<Long> around(BlockPos first, BlockPos second, int margin) {
        Set<Long> chunks = new HashSet<>();
        for (int x = (Math.min(first.getX(), second.getX()) >> 4) - margin;
                x <= (Math.max(first.getX(), second.getX()) >> 4) + margin; x++) {
            for (int z = (Math.min(first.getZ(), second.getZ()) >> 4) - margin;
                    z <= (Math.max(first.getZ(), second.getZ()) >> 4) + margin; z++) {
                chunks.add(key(x, z));
            }
        }
        return chunks;
    }
}

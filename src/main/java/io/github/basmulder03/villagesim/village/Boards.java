package io.github.basmulder03.villagesim.village;

import io.github.basmulder03.villagesim.village.data.VillageStore;
import io.github.basmulder03.villagesim.work.Requests;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** What the notice board and the ledger say about the village they stand in. */
public final class Boards {
    private static final int SHOWN = 8;

    private Boards() {
    }

    /** Anyone may read what the village needs. */
    public static void notices(ServerLevel level, BlockPos pos, ServerPlayer reader) {
        VillageStore.at(level, pos).ifPresentOrElse(
                village -> reader.sendSystemMessage(Requests.describe(level, village)),
                () -> reader.sendSystemMessage(Component.translatable("message.villagesim.no_village_here")));
    }

    /** The accounts are for the village's own people. */
    public static void ledger(ServerLevel level, BlockPos pos, ServerPlayer reader) {
        var found = VillageStore.at(level, pos);
        if (found.isEmpty()) {
            reader.sendSystemMessage(Component.translatable("message.villagesim.no_village_here"));
        } else if (found.get().role(reader.getUUID()) == Village.Role.VISITOR) {
            reader.sendSystemMessage(
                    Component.translatable("message.villagesim.not_your_village", found.get().name()));
        } else {
            accounts(found.get()).forEach(reader::sendSystemMessage);
        }
    }

    /** The treasury and its latest entries. */
    public static List<Component> accounts(Village village) {
        var lines = new java.util.ArrayList<Component>();
        lines.add(Component.translatable("message.villagesim.treasury", village.name(), village.treasury()));
        village.log().stream().skip(Math.max(0, village.log().size() - SHOWN))
                .forEach(entry -> lines.add(Component.translatable("transaction.villagesim." + entry.reason(),
                        entry.amount(), entry.who())));
        return lines;
    }
}

package io.github.basmulder03.villagesim.registry;

import io.github.basmulder03.villagesim.VillageSim;
import io.github.basmulder03.villagesim.item.ProfessionTokenItem;
import io.github.basmulder03.villagesim.job.JobType;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(VillageSim.MOD_ID);

    private static final Map<JobType, DeferredItem<ProfessionTokenItem>> PROFESSION_TOKENS =
            new EnumMap<>(JobType.class);

    static {
        for (JobType job : JobType.values()) {
            PROFESSION_TOKENS.put(job, ITEMS.registerItem(job.id() + "_token",
                    properties -> new ProfessionTokenItem(job, properties)));
        }
    }

    private ModItems() {
    }

    public static ProfessionTokenItem token(JobType job) {
        return PROFESSION_TOKENS.get(job).get();
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                PROFESSION_TOKENS.values().forEach(token -> event.accept(token.get()));
            }
        });
    }
}

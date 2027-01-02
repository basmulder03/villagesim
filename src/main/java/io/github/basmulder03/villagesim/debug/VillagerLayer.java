package io.github.basmulder03.villagesim.debug;

import io.github.basmulder03.villagesim.job.Profession;
import io.github.basmulder03.villagesim.villager.VillagerEntity;
import io.github.basmulder03.villagesim.work.Task;
import io.github.basmulder03.villagesim.work.WorkGoal;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Over each nearby villager: what it is doing, and a line to where it is walking. */
public final class VillagerLayer {
    private static final double RANGE = 64;
    private static final int TEXT = 0xFF66FF66;
    private static final int PATH = 0xFFFF66FF;

    private VillagerLayer() {
    }

    private static String job(ServerLevel level, VillagerEntity villager) {
        return villager.job().map(job -> {
            Profession profession = Profession.of(job).orElse(null);
            var tool = villager.tool();
            String held = tool.isEmpty() ? "" : " | %s %d/%d".formatted(tool.getHoverName().getString(),
                    tool.getMaxDamage() - tool.getDamageValue(), tool.getMaxDamage());
            if (!villager.ammo().isEmpty()) {
                held += ", " + villager.ammo().getCount() + " arrows";
            }
            return " | %s L%d, %dc%s, %s%s".formatted(job.path(), villager.skillLevel(), villager.coins(),
                    villager.owed() > 0 ? " owed " + villager.owed() : "",
                    profession != null && profession.worksAt(WorkGoal.time(level))
                            ? villager.task().map(Task::name).orElse("no task") : "off", held);
        }).orElse("");
    }

    public static List<DebugShape> shapes(ServerLevel level, ServerPlayer player) {
        List<DebugShape> shapes = new ArrayList<>();
        for (VillagerEntity villager : level.getEntitiesOfClass(VillagerEntity.class,
                player.getBoundingBox().inflate(RANGE))) {
            Vec3 above = villager.position().add(0, villager.getBbHeight() + 0.5, 0);
            shapes.add(DebugShape.label(above, "%s %s%s".formatted(villager.isFemale() ? "F" : "M",
                    villager.action(), villager.isMerchant() ? " | merchant"
                    : " %dd%s".formatted(villager.age(), villager.isBaby() ? " child" : "")
                            + (villager.isGrieving() ? " mourning" : "")
                            + (villager.isGraduated() ? " graduated" : villager.isSchooled() ? " schooled" : "")
                            + job(level, villager)), TEXT));
            villager.task().ifPresent(task ->
                    shapes.add(DebugShape.line(above, Vec3.atCenterOf(task.at().get()), TEXT)));
            var path = villager.getNavigation().getPath();
            if (path != null && !path.isDone()) {
                Vec3 from = villager.position().add(0, 0.1, 0);
                for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
                    Vec3 to = Vec3.atBottomCenterOf(path.getNodePos(i)).add(0, 0.1, 0);
                    shapes.add(DebugShape.line(from, to, PATH));
                    from = to;
                }
            }
        }
        return shapes;
    }
}

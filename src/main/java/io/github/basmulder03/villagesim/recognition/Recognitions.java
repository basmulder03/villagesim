package io.github.basmulder03.villagesim.recognition;

import io.github.basmulder03.villagesim.debug.DebugShape;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.world.phys.Vec3;

/** The recognition effects now playing on a client, and what each looks like at a given age. Client thread only. */
public final class Recognitions {
    public static final int SWEEP_TICKS = 30;
    public static final int TOTAL_TICKS = 100;
    private static final int OUTLINE = 0xFF55FF66;
    private static final int HIGHLIGHT = 0xFFFFDD33;

    private static final class Effect {
        private final RecognitionPayload room;
        private int age;

        private Effect(RecognitionPayload room) {
            this.room = room;
        }
    }

    private static final List<Effect> PLAYING = new ArrayList<>();

    private Recognitions() {
    }

    static void start(RecognitionPayload room) {
        // Looking at the same room again restarts its effect.
        PLAYING.removeIf(effect -> effect.room.min().equals(room.min()));
        PLAYING.add(new Effect(room));
    }

    public static void tick() {
        PLAYING.forEach(effect -> effect.age++);
        PLAYING.removeIf(effect -> effect.age >= TOTAL_TICKS);
    }

    public static void clear() {
        PLAYING.clear();
    }

    public static Stream<DebugShape> shapes() {
        return PLAYING.stream().flatMap(effect -> shapes(effect.room, effect.age).stream());
    }

    /** A ring climbing the walls while the outline grows behind it, then the outline with what was found inside. */
    static List<DebugShape> shapes(RecognitionPayload room, int age) {
        Vec3 min = Vec3.atLowerCornerOf(room.min());
        Vec3 max = Vec3.atLowerCornerOf(room.max().offset(1, 1, 1));
        double top = min.y + (max.y - min.y) * Math.min(1.0, (double) age / SWEEP_TICKS);
        List<DebugShape> shapes = new ArrayList<>();
        shapes.add(DebugShape.box(min, new Vec3(max.x, top, max.z), OUTLINE));
        if (age >= SWEEP_TICKS) {
            room.highlights().forEach(pos -> shapes.add(DebugShape.box(Vec3.atLowerCornerOf(pos),
                    Vec3.atLowerCornerOf(pos.offset(1, 1, 1)), HIGHLIGHT)));
        }
        return shapes;
    }
}

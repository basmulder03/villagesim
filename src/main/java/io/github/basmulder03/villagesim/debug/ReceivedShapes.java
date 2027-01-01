package io.github.basmulder03.villagesim.debug;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** What the client was last told to draw. Plain data, so common code can fill it; used on the client thread only. */
public final class ReceivedShapes {
    private static final Map<String, List<DebugShape>> LAYERS = new HashMap<>();

    private ReceivedShapes() {
    }

    static void accept(DebugShapesPayload payload) {
        LAYERS.put(payload.layer(), payload.shapes());
    }

    public static Stream<DebugShape> all() {
        return LAYERS.values().stream().flatMap(List::stream);
    }

    public static void clear() {
        LAYERS.clear();
    }
}

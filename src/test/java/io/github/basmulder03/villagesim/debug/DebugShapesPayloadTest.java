package io.github.basmulder03.villagesim.debug;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class DebugShapesPayloadTest {
    @Test
    void shapesSurviveTheNetworkEncoding() {
        DebugShapesPayload payload = new DebugShapesPayload("village", List.of(
                DebugShape.box(Vec3.ZERO, new Vec3(1, 2, 3), 0xFF00FF00),
                DebugShape.line(Vec3.ZERO, new Vec3(-4.5, 0, 9), -1),
                DebugShape.label(new Vec3(1, 1, 1), "Oakford", 0x80FFFFFF)));
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());

        DebugShapesPayload.CODEC.encode(buffer, payload);

        assertEquals(payload, DebugShapesPayload.CODEC.decode(buffer));
        assertEquals(0, buffer.readableBytes());
    }
}

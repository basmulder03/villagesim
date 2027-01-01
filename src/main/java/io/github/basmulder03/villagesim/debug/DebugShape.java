package io.github.basmulder03.villagesim.debug;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;

/** One thing to draw: a box between two corners, a line between two points, or a text label. */
public record DebugShape(Kind kind, Vec3 from, Vec3 to, int argb, String text) {
    public enum Kind { BOX, LINE, LABEL }

    static final StreamCodec<FriendlyByteBuf, DebugShape> CODEC = StreamCodec.of(DebugShape::write, DebugShape::read);

    public static DebugShape box(Vec3 from, Vec3 to, int argb) {
        return new DebugShape(Kind.BOX, from, to, argb, "");
    }

    public static DebugShape line(Vec3 from, Vec3 to, int argb) {
        return new DebugShape(Kind.LINE, from, to, argb, "");
    }

    public static DebugShape label(Vec3 at, String text, int argb) {
        return new DebugShape(Kind.LABEL, at, at, argb, text);
    }

    private static void write(FriendlyByteBuf buffer, DebugShape shape) {
        buffer.writeByte(shape.kind.ordinal());
        writePoint(buffer, shape.from);
        writePoint(buffer, shape.to);
        buffer.writeInt(shape.argb);
        buffer.writeUtf(shape.text);
    }

    private static DebugShape read(FriendlyByteBuf buffer) {
        return new DebugShape(Kind.values()[buffer.readByte()], readPoint(buffer), readPoint(buffer),
                buffer.readInt(), buffer.readUtf());
    }

    private static void writePoint(FriendlyByteBuf buffer, Vec3 point) {
        buffer.writeDouble(point.x);
        buffer.writeDouble(point.y);
        buffer.writeDouble(point.z);
    }

    private static Vec3 readPoint(FriendlyByteBuf buffer) {
        return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }
}

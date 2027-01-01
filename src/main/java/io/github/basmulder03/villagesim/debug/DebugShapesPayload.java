package io.github.basmulder03.villagesim.debug;

import io.github.basmulder03.villagesim.VillageSim;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: everything one layer currently shows. An empty list clears the layer. */
public record DebugShapesPayload(String layer, List<DebugShape> shapes) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<DebugShapesPayload> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(VillageSim.MOD_ID, "debug_shapes"));

    public static final StreamCodec<FriendlyByteBuf, DebugShapesPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, DebugShapesPayload::layer,
            DebugShape.CODEC.apply(ByteBufCodecs.list()), DebugShapesPayload::shapes,
            DebugShapesPayload::new);

    @Override
    public CustomPacketPayload.Type<DebugShapesPayload> type() {
        return TYPE;
    }
}

package io.github.basmulder03.villagesim.recognition;

import io.github.basmulder03.villagesim.VillageSim;
import java.util.List;
import net.minecraft.core.BlockPos;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
//? if >=26.1 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

/** Server to client: a room was recognised; show it. */
public record RecognitionPayload(BlockPos min, BlockPos max, List<BlockPos> highlights) implements CustomPacketPayload {
    public static final int MAX_HIGHLIGHTS = 64;

    public static final Type<RecognitionPayload> TYPE = new Type<>(
            //? if >=26.1 {
            /*Identifier.fromNamespaceAndPath(VillageSim.MOD_ID, "recognition"));
            *///?} else {
            ResourceLocation.fromNamespaceAndPath(VillageSim.MOD_ID, "recognition"));
            //?}

    public static final StreamCodec<ByteBuf, RecognitionPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RecognitionPayload::min,
            BlockPos.STREAM_CODEC, RecognitionPayload::max,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_HIGHLIGHTS)), RecognitionPayload::highlights,
            RecognitionPayload::new);

    public RecognitionPayload {
        highlights = List.copyOf(highlights.subList(0, Math.min(highlights.size(), MAX_HIGHLIGHTS)));
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (payload, context) -> Recognitions.start(payload));
    }

    @Override
    public Type<RecognitionPayload> type() {
        return TYPE;
    }
}

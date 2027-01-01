package io.github.basmulder03.villagesim.recognition;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class RecognitionsTest {
    private final RecognitionPayload room =
            new RecognitionPayload(BlockPos.ZERO, new BlockPos(2, 1, 2), List.of(new BlockPos(1, 0, 1)));

    @Test
    void theOutlineSweepsUpAndThenShowsWhatWasFound() {
        assertEquals(1, Recognitions.shapes(room, 0).size());
        assertEquals(0.0, Recognitions.shapes(room, 0).get(0).to().y);
        assertEquals(1.0, Recognitions.shapes(room, Recognitions.SWEEP_TICKS / 2).get(0).to().y);
        assertEquals(2.0, Recognitions.shapes(room, Recognitions.SWEEP_TICKS).get(0).to().y);
        assertEquals(2, Recognitions.shapes(room, Recognitions.SWEEP_TICKS).size());
    }

    @Test
    void thePayloadSurvivesTheNetworkAndIsBounded() {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        RecognitionPayload.CODEC.encode(buffer, room);
        assertEquals(room, RecognitionPayload.CODEC.decode(buffer));
        assertEquals(RecognitionPayload.MAX_HIGHLIGHTS, new RecognitionPayload(BlockPos.ZERO, BlockPos.ZERO,
                Collections.nCopies(500, BlockPos.ZERO)).highlights().size());
    }
}

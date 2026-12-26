package dev.beijong.mcblack;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TideSyncTest {
    @Test void groundAndCockpitReceiveOneSweepInTheSameDimension() {
        var dimension = Identifier.parse("minecraft:the_nether");
        var tide = new BlackTide(420, 22, 83);
        var right = new BlackTide.Beam(-2, 97, 21, -1, -2, 1);
        var wire = new FriendlyByteBuf(Unpooled.buffer());
        try {
            FogSync.Frame.CODEC.encode(wire, new FogSync.Frame(dimension, tide, right));
            FogSync.Frame.CODEC.encode(wire, new FogSync.Frame(dimension, tide, null));
            var onGround = FogSync.Frame.CODEC.decode(wire);
            assertEquals(dimension, onGround.dimension());
            assertEquals(tide, onGround.tide());
            assertTrue(onGround.beam().contains(-10, 81, 29));
            assertFalse(onGround.beam().contains(-2, 81, 21));
            assertNull(FogSync.Frame.CODEC.decode(wire).beam());
            assertFalse(wire.isReadable());
        } finally {
            wire.release();
        }
    }
}

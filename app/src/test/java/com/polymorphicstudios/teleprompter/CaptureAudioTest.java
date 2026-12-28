package com.polymorphicstudios.teleprompter;
import org.junit.Test;
import static org.junit.Assert.*;
import java.nio.*;
public class CaptureAudioTest {
    @Test public void sharedMicResamplingPreservesRateAndLevel(){
        short[] input={300,600,900,-600,-300,0};
        byte[] b=CaptureAudio.downsample(input,input.length,48000);
        assertEquals(4,b.length);ByteBuffer bytes=ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(600,bytes.getShort());assertEquals(-300,bytes.getShort());
    }
    @Test public void studioVoiceLabelsMatchPinnedIds(){
        assertTrue(NeuralVoice.label("kokoro:26").contains("George"));
        assertTrue(NeuralVoice.label("kokoro:27").contains("Lewis"));
        assertTrue(NeuralVoice.label("kokoro:21").contains("Emma"));
        assertFalse(NeuralVoice.validAudio(new float[]{1,1,1,1}));
        assertFalse(NeuralVoice.validAudio(new float[]{Float.NaN,.1f}));
        assertTrue(NeuralVoice.validAudio(new float[]{0,.2f,-.2f,.1f}));
    }
}

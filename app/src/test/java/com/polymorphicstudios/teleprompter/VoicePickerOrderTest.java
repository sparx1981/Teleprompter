package com.polymorphicstudios.teleprompter;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;
public class VoicePickerOrderTest {
    @Test public void studioVoicesComeFirst() {
        List<String> keys=VoicePicker.orderedKeys(Arrays.asList("device-a","device-b"),true,"device-b");
        for(int i=0;i<NeuralVoice.IDS.length;i++)assertEquals(NeuralVoice.PREFIX+NeuralVoice.IDS[i],keys.get(i));
        assertEquals("auto",keys.get(8));
        assertEquals("device-a",keys.get(9));
        assertEquals("device-b",keys.get(10));
        assertEquals(13,keys.size());
    }
    @Test public void existingUnavailableVoiceIsPreserved() {
        List<String> keys=VoicePicker.orderedKeys(Collections.emptyList(),true,"old-device");
        assertEquals("old-device",keys.get(keys.size()-1));
        assertTrue(keys.contains("auto"));
    }
    @Test public void noStudioKeepsAutomaticFirst() {
        List<String> keys=VoicePicker.orderedKeys(Collections.singletonList("device-a"),false,"auto");
        assertEquals(Arrays.asList("auto","device-a","lower","higher"),keys);
    }
}

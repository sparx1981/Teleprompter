package com.polymorphicstudios.teleprompter;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class StudioDialogueTest {
    @Test public void preparesOnlyUniqueStudioPassages(){
        Script s=new Script();s.partnerVoices="{\"Alex\":\"kokoro:21\",\"Jamie\":\"lower\"}";
        ScriptTokens tokens=new ScriptTokens("Read this yourself.\n[SAY: alex|Hello there.]\n[SAY: Jamie|Device voice.]\n[SAY: Alex|Hello there.]\n[CUE: Smile]\n[SAY: Alex|Next sentence.]");
        ArrayList<String[]> parts=StudioDialogue.parts(s,tokens);assertEquals(2,parts.size());assertArrayEquals(new String[]{"Hello there.","kokoro:21"},parts.get(0));assertArrayEquals(new String[]{"Next sentence.","kokoro:21"},parts.get(1));
    }
    @Test public void noButtonForHumanOrDeviceDialogue(){
        Script s=new Script();s.partnerVoices="{\"Jamie\":\"lower\"}";assertTrue(StudioDialogue.parts(s,new ScriptTokens("Read this. [SAY: Jamie|Hi.] [CUE: Smile]")).isEmpty());
    }
    @Test public void autoSelectsSameVoiceForPreparationAndLive(){
        Script s=new Script();ArrayList<String[]> parts=StudioDialogue.parts(s,new ScriptTokens("[SAY: Jamie|Welcome.]"));
        assertEquals(1,parts.size());assertEquals(NeuralVoice.choiceFor("auto","Jamie"),parts.get(0)[1]);
    }
}

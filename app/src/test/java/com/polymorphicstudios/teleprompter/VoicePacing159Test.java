package com.polymorphicstudios.teleprompter;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;
import org.json.JSONObject;
public class VoicePacing159Test {
    @Test public void independentVoiceFilters(){
        assertTrue(VoicePicker.matches("Female","British","Female","British"));
        assertFalse(VoicePicker.matches("Female","American","Female","British"));
        assertFalse(VoicePicker.matches("Male","British","Female","British"));
        assertTrue(VoicePicker.matches("Unlabelled","British English","All genders","British English"));
        assertFalse(VoicePicker.matches("Unlabelled","British English","Male","All accents"));
        assertTrue(VoicePicker.matches("","","All genders","All accents"));
        assertFalse(VoicePicker.matches("","","Female","All accents"));
    }
    @Test public void selectionCategory(){
        assertTrue(VoicePicker.studioChoice("auto"));
        assertTrue(VoicePicker.studioChoice(NeuralVoice.PREFIX+NeuralVoice.IDS[0]));
        assertFalse(VoicePicker.studioChoice("lower"));
        assertFalse(VoicePicker.studioChoice("en-gb-local"));
    }
    @Test public void missingDeviceVoiceCannotBeSilentlySubstituted(){
        List<String> installed=Arrays.asList("one","two");
        assertFalse(PartnerVoice.deviceChoiceAvailable("removed",installed));
        assertTrue(PartnerVoice.deviceChoiceAvailable("two",installed));
        assertTrue(PartnerVoice.deviceChoiceAvailable("lower",installed));
        assertFalse(PartnerVoice.deviceChoiceAvailable("higher",Collections.emptyList()));
    }
    @Test public void readerIdentifiesAllModesAndFallback(){
        assertEquals("Voice follow",PacingMode.chip(2,2,180));
        assertTrue(PacingMode.chip(1,1,180).contains("silence"));
        assertEquals("Fixed · 180 WPM",PacingMode.chip(0,0,180));
        assertEquals("Fixed fallback · 180 WPM",PacingMode.chip(2,0,180));
        assertEquals("Fixed fallback · 180 WPM",PacingMode.chip(1,0,180));
    }
    @Test public void recordingLocksPacing(){
        assertTrue(PacingMode.locked(true,false));
        assertTrue(PacingMode.locked(false,true));
        assertFalse(PacingMode.locked(false,false));
    }
    @Test public void estimatesAreExplicit(){
        assertTrue(PacingMode.estimate(2,"1:30",180).contains("estimate"));
        assertTrue(PacingMode.estimate(1,"1:30",180).contains("speaking time"));
    }
    @Test public void midScriptModeSwitchNotComparable()throws Exception{
        RehearsalMetrics m=new RehearsalMetrics(100,2,0,"rev");
        m.partialStart=true;m.readerMs=2000;m.matched.set(10);m.completed();
        JSONObject saved=m.snapshot();
        assertTrue(saved.getBoolean("partialStart"));
        assertFalse(PracticeTrend.eligible(saved,"rev",0));
        m.partialStart=false;assertTrue(PracticeTrend.eligible(m.snapshot(),"rev",0));
    }
}

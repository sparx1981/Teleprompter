package com.polymorphicstudios.teleprompter;
import org.junit.Test;
import static org.junit.Assert.*;

public class SpokenPartsTest {
    String render(int mode,String exclusions){
        Dialogue d=new Dialogue("Alex: Hello there.\nSam: Thanks Alex.\nRiley: [CUE: Smile] Good morning.");
        StringBuilder b=new StringBuilder();
        d.render("Alex",true,false,mode,exclusions,new Dialogue.Output(){
            public void source(int s,int e){b.append(d.source,s,e);} public void text(String t){b.append(t);}
        });return b.toString();
    }
    @Test public void allReadsEvenOwnRole(){
        String b=render(SpokenParts.ALL,"[]");ScriptTokens t=new ScriptTokens(b);
        assertEquals(0,t.words.size());assertEquals(3,t.cues.size());
        assertTrue(b.contains("[SAY: Alex|Hello there.]"));assertFalse(b.contains("Smile"));
    }
    @Test public void specificStartsWithAllAndLeavesDeselectedHuman(){
        String excluded=SpokenParts.set("[]","SAM",false);
        assertFalse(SpokenParts.speaks(SpokenParts.SPECIFIC,excluded,"sam"));
        assertTrue(SpokenParts.speaks(SpokenParts.SPECIFIC,excluded,"New speaker"));
        String b=render(SpokenParts.SPECIFIC,excluded);
        assertTrue(b.contains("[CUE: Sam]"));assertTrue(b.contains("Thanks Alex."));assertFalse(b.contains("[SAY: Sam|"));
        assertEquals(2,new ScriptTokens(b).words.size());
        assertTrue(SpokenParts.speaks(SpokenParts.SPECIFIC,SpokenParts.set(excluded,"Sam",true),"SAM"));
    }
    @Test public void noneDisablesSyntheticSpeech(){
        assertFalse(render(SpokenParts.NONE,"[]").contains("[SAY:"));
    }
    @Test public void scriptAndProfilePersistAssignments()throws Exception{
        SetupProfile p=new SetupProfile();p.multi=true;p.spokenMode=2;p.spokenExclusions=SpokenParts.set("[]","You",false);
        SetupProfile copy=SetupProfile.from(p.json().toString());Script s=new Script();s.text=copy.quickSample();copy.apply(s);
        Script read=Script.from(s.json());assertEquals(2,read.spokenMode);assertEquals(p.spokenExclusions,read.spokenExclusions);
        assertFalse(SpokenParts.speaks(read.spokenMode,read.spokenExclusions,"You"));assertTrue(new Dialogue(s.text).speakers.contains("You"));
    }
}

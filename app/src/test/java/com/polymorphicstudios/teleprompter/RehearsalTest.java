package com.polymorphicstudios.teleprompter;
import org.junit.Test;
import static org.junit.Assert.*;

public class RehearsalTest {
    @Test public void wordsExcludeCues(){
        ScriptTokens t=new ScriptTokens("Welcome [CUE: Look up] to the show. [PAUSE:3] [SAY: Jamie|I am ready] Next line");
        assertEquals(6,t.words.size());assertEquals(3,t.cues.size());assertEquals(3,t.cues.get(1).seconds);assertEquals(-2,t.cues.get(2).seconds);
        assertEquals("welcome",t.words.get(0).value);assertEquals("next",t.words.get(4).value);
    }
    @Test public void partialsDoNotRepeat(){
        SpeechMatcher m=new SpeechMatcher(new ScriptTokens("We we are ready now"),0);
        assertEquals(1,m.accept("we",false));assertEquals(1,m.accept("we",false));
        assertEquals(3,m.accept("we we are",false));assertEquals(4,m.accept("we we are ready",true));assertEquals(5,m.accept("now",true));
    }
    @Test public void skipRequiresPair(){
        SpeechMatcher m=new SpeechMatcher(new ScriptTokens("one two three four five six"),0);
        assertEquals(0,m.accept("five",false));assertEquals(6,m.accept("five six",true));
    }
    @Test public void ignoresOffScriptSpeech(){
        SpeechMatcher m=new SpeechMatcher(new ScriptTokens("one two three four five six"),0);
        assertEquals(0,m.accept("an unrelated sentence",true));assertEquals(1,m.accept("one",true));assertEquals(2,m.accept("two",true));
        m.reset(4);assertEquals(4,m.position());assertEquals(6,m.accept("five six",true));
    }
    @Test public void normalizesPunctuationAndContractions(){
        SpeechMatcher m=new SpeechMatcher(new ScriptTokens("It's a wonderful day."),0);
        assertEquals(4,m.accept("its a wonderful day",true));
    }
    @Test public void explicitRoleFilter(){
        Dialogue d=new Dialogue("[SPEAKER: Jamie]\nWelcome.\n[SPEAKER: Alex]\nThank you.\n[SPEAKER: Jamie]\nLet's start.");
        assertEquals(2,d.speakers.size());String solo=d.plain("Jamie",false);
        assertTrue(solo.contains("Welcome"));assertTrue(solo.contains("Let's start"));assertFalse(solo.contains("Thank you"));
        String context=d.plain("Jamie",true);assertTrue(context.contains("[CUE: Alex: Thank you.]"));assertTrue(context.contains("[PAUSE]"));assertEquals(3,new ScriptTokens(context).words.size());
    }
    @Test public void detectsConventionalDialogue(){
        Dialogue d=new Dialogue("Alex: Are you ready?\nJamie: Absolutely.\nAlex: Great!");
        assertEquals(2,d.speakers.size());assertTrue(d.plain("Jamie",false).contains("Absolutely"));assertFalse(d.plain("Jamie",false).contains("Great"));
    }
    @Test public void spokenPartnerExcludedFromWordCounts(){
        Dialogue d=new Dialogue("Alex: Ready?\nJamie: Yes.\nAlex: Excellent.");
        StringBuilder b=new StringBuilder();d.render("Jamie",true,true,new Dialogue.Output(){
            public void source(int s,int e){b.append(d.source,s,e);} public void text(String t){b.append(t);}
        });
        ScriptTokens tokens=new ScriptTokens(b.toString());assertEquals(1,tokens.words.size());assertEquals(2,tokens.cues.size());assertEquals(-2,tokens.cues.get(0).seconds);
        assertTrue(b.toString().contains("[SAY: Alex|Ready?]"));
    }
    @Test public void preservesSettingsWithoutApiKey() throws Exception{
        Script s=new Script();s.speechMode=2;s.partnerSpeak=true;s.practiceRole="Jamie";s.styles="[{\"type\":\"bold\",\"start\":0,\"end\":3}]";s.partnerVoices="{\"Alex\":\"lower\"}";
        Script c=Script.from(s.json());assertEquals(2,c.speechMode);assertTrue(c.partnerSpeak);assertEquals("Jamie",c.practiceRole);assertEquals(s.styles,c.styles);assertEquals(s.partnerVoices,c.partnerVoices);
    }
}

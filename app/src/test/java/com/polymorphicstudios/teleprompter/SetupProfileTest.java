package com.polymorphicstudios.teleprompter;

import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class SetupProfileTest {
    @Test public void walkthroughBranchesByUseCase(){
        SetupProfile p=new SetupProfile();assertArrayEquals(new int[]{0,3,4,5},p.steps());p.multi=true;assertArrayEquals(new int[]{0,1,2,3,4,5},p.steps());
    }
    @Test public void defaultSoloProfileProducesSafeDefaults(){
        SetupProfile p=new SetupProfile();
        Script s=new Script();s.text="Welcome to our session";
        p.apply(s);
        assertFalse(p.multi);assertEquals(130,s.wpm);assertEquals(38,s.size);assertEquals(3,s.countdown);
        assertEquals(0,s.speechMode);assertFalse(s.partnerSpeak);assertTrue(s.practiceRole.isEmpty());assertTrue(p.template().isEmpty());
    }
    @Test public void roundTripPreservesCastVoiceDisplayAndPacing()throws Exception{
        SetupProfile p=new SetupProfile();p.multi=true;p.resize(3);p.names.set(0,"Grace");p.names.set(1,"Chris");p.names.set(2,"Riley");
        p.role=2;p.voices.set(1,"en-gb-test-local");p.playback=1;p.speechMode=2;p.wpm=145;p.size=52;p.countdown=5;p.mirror=true;p.center=true;p.color=1;
        SetupProfile q=SetupProfile.from(p.json().toString());
        assertTrue(q.multi);assertEquals(p.names,q.names);assertEquals(p.voices,q.voices);assertEquals("Riley",q.roleName());
        assertEquals(1,q.playback);assertEquals(2,q.speechMode);assertEquals(145,q.wpm);assertEquals(52,q.size);assertEquals(5,q.countdown);assertTrue(q.mirror);assertTrue(q.center);assertEquals(1,q.color);
    }
    @Test public void validatesUniqueSafeNames(){
        SetupProfile p=new SetupProfile();assertEquals("",p.validateNames());
        p.names.set(1," you ");assertTrue(p.validateNames().contains("different"));
        p.names.set(1,"[bad]");assertTrue(p.validateNames().contains("brackets"));
        p.names.set(1,"  ");assertTrue(p.validateNames().contains("Enter"));
        p.names.set(1,"Alice");assertEquals("",p.validateNames());
    }
    @Test public void castTemplateHasRolesAndNoSpokenWords(){
        SetupProfile p=new SetupProfile();p.multi=true;p.resize(4);p.role=3;
        String template=p.template();assertEquals(4,new Dialogue(template).speakers.size());assertEquals(0,Script.words(template));
        Script s=new Script();s.text=template;p.apply(s);assertEquals("Speaker 4",s.practiceRole);
    }
    @Test public void importedDialogueUsesMatchingRoleAndVoice()throws Exception{
        SetupProfile p=new SetupProfile();p.multi=true;p.names.set(0,"Alex");p.names.set(1,"Jamie");p.voices.set(1,"lower");p.role=0;p.playback=1;p.speechMode=2;
        Script s=new Script();s.text="alex: Good morning.\nJamie: Welcome.";p.apply(s);
        assertEquals("alex",s.practiceRole);assertEquals("lower",new JSONObject(s.partnerVoices).getString("Jamie"));assertTrue(s.partnerSpeak);assertTrue(s.partnerCues);assertEquals(2,s.speechMode);
        Script other=new Script();other.text="Morgan: Hi.\nCasey: Hello.";p.apply(other);assertEquals("",other.practiceRole);
    }
    @Test public void allSpeakersAndMyLinesOnly(){
        SetupProfile p=new SetupProfile();p.multi=true;p.role=-1;p.playback=2;p.speechMode=1;
        Script s=new Script();s.text=p.sample();p.apply(s);
        assertEquals("",s.practiceRole);assertFalse(s.partnerSpeak);assertFalse(s.partnerCues);assertTrue(s.voice);
    }
    @Test public void resizeClampsAndPreservesRemainingCast(){
        SetupProfile p=new SetupProfile();p.resize(50);assertEquals(12,p.names.size());p.role=11;p.voices.set(0,"higher");p.resize(1);
        assertEquals(2,p.names.size());assertEquals(0,p.role);assertEquals("higher",p.voices.get(0));
    }
    @Test public void malformedSettingsClamped(){
        SetupProfile p=SetupProfile.from("{\"speechMode\":9,\"wpm\":2,\"size\":900,\"countdown\":-1,\"role\":99}");
        assertEquals(2,p.speechMode);assertEquals(40,p.wpm);assertEquals(100,p.size);assertEquals(0,p.countdown);assertEquals(1,p.role);
    }
    @Test public void applyingPreferencesDoesNotAlterScriptContentOrIdentity(){
        Script s=new Script();String id=s.id;s.title="Existing text";s.text="This is the text.";s.progress=.5f;s.runs=3;new SetupProfile().apply(s);
        assertEquals(id,s.id);assertEquals("Existing text",s.title);assertEquals("This is the text.",s.text);assertEquals(.5f,s.progress,0);assertEquals(3,s.runs);
    }
}

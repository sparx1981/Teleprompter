package com.polymorphicstudios.teleprompter;
import org.junit.Test;
import static org.junit.Assert.*;
public class SettingsConfigTest {
 @Test public void presetsKeepScriptAndPositions() throws Exception {
  Script s=new Script();s.text="Alex: Hello\nSam: Hi";s.source="https://example.org";s.practiceRole="Alex";s.position(true,.6f);s.position(false,.3f);s.anchor(true,23,45);
  Script preset=new Script();preset.wpm=225;preset.font="serif";preset.guide=false;SettingsConfig.apply(s,SettingsConfig.capture(preset));
  assertEquals(225,s.wpm);assertEquals("serif",s.font);assertFalse(s.guide);assertEquals("Alex",s.practiceRole);assertEquals("https://example.org",s.source);assertEquals("Alex: Hello\nSam: Hi",s.text);assertEquals(.6f,s.liveProgress,.001);assertEquals(.3f,s.progress,.001);assertEquals(23,s.anchor(true,45));
 }
 @Test public void scenarioRetainsHumanRoleAndSpecificAssignments() {
  Script s=new Script();s.text="Alex: Hello\nSam: Hi";s.practiceRole="Alex";s.spokenMode=SpokenParts.NONE;
  SettingsConfig.switchScenario(s,2);assertFalse(SpokenParts.speaks(s.spokenMode,s.spokenExclusions,"Alex"));assertTrue(SpokenParts.speaks(s.spokenMode,s.spokenExclusions,"Sam"));
  s.spokenExclusions=SpokenParts.set(s.spokenExclusions,"Sam",false);
  SettingsConfig.switchScenario(s,1);assertEquals("Alex",s.practiceRole);SettingsConfig.switchScenario(s,2);assertFalse(SpokenParts.speaks(s.spokenMode,s.spokenExclusions,"Sam"));
 }
 @Test public void allSpokenModeRemembered(){Script s=new Script();s.spokenMode=SpokenParts.ALL;SettingsConfig.switchScenario(s,0);SettingsConfig.switchScenario(s,2);assertEquals(SpokenParts.ALL,s.spokenMode);}
 @Test public void defaultsAffectFutureReadingPreferencesOnly()throws Exception{SetupProfile p=new SetupProfile();Script s=new Script();s.size=56;s.flip=true;s.font="serif";SettingsConfig.saveDefaults(p,s);SetupProfile restored=SetupProfile.from(p.json().toString());Script fresh=restored.newScript("Fresh","New text","");assertEquals(56,fresh.size);assertTrue(fresh.flip);assertEquals("serif",fresh.font);assertEquals("New text",fresh.text);}
 @Test public void recordingContrastAndLayout(){assertEquals(0,SettingsConfig.recordingTheme(2));assertEquals(1,SettingsConfig.recordingTheme(1));assertFalse(SettingsConfig.tablet(360,800));assertTrue(SettingsConfig.tablet(800,1050));assertTrue(SettingsConfig.tablet(640,400));}
 @Test public void anchorsAreIndependentAndVersioned()throws Exception{Script s=new Script();s.anchor(true,21,10);s.anchor(false,12,20);s=Script.from(s.json());assertEquals(21,s.anchor(true,10));assertEquals(12,s.anchor(false,20));assertEquals(-1,s.anchor(true,20));s.resetPositions();assertEquals(-1,s.anchor(true,10));}
 @Test public void renamePreservesBothConventionalSpeakersAndText()throws Exception{Script s=new Script();s.text="Alex: Hello\nSam: Hi";s.practiceRole="Alex";s.partnerVoices="{\"Alex\":\"auto\"}";assertTrue(CastEditing.edit(s,"Alex","David"));assertTrue(s.cast().contains("David"));assertTrue(s.cast().contains("Sam"));assertEquals("David",s.practiceRole);assertEquals(1,CastEditing.words(s,"David"));assertEquals(1,CastEditing.words(s,"Sam"));assertFalse(s.cast().contains("Alex"));}
 @Test public void removeLeavesOtherSpeakerAssigned(){Script s=new Script();s.text="Alex: Goodbye\nSam: Hello";assertTrue(CastEditing.edit(s,"Alex",""));assertEquals(1,s.cast().size());assertEquals("Sam",s.cast().get(0));assertEquals(1,CastEditing.words(s,"Sam"));}
 @Test public void speakerColoursStableAcrossRenderedContexts()throws Exception{Script s=new Script();s.text="Alex: Hello\nSam: Hi";int base=SpeakerColors.color(s,"Sam");Script display=Script.from(s.json());display.colorCast.addAll(s.cast());display.text="Sam: Hi";assertEquals(base,SpeakerColors.color(display,"Sam"));SpeakerColors.set(s,"Sam",5);assertEquals(SpeakerColors.DARK[5],SpeakerColors.color(s,"Sam"));}
}

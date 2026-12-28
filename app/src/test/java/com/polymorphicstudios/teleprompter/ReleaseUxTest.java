package com.polymorphicstudios.teleprompter;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;
public class ReleaseUxTest {
 @Test public void liveDoesNotChangeRehearsal() throws Exception {
  Script s=new Script();s.text="Alex: Hello\nSam: Good morning";s.practiceRole="Alex";s.spokenMode=SpokenParts.SPECIFIC;s.partnerSpeak=true;s.progress=.4f;s.liveProgress=.7f;s.loop=true;
  Script live=s.liveCopy();assertEquals("",live.practiceRole);assertEquals(SpokenParts.NONE,live.spokenMode);assertFalse(live.partnerSpeak);assertFalse(live.loop);assertEquals(.7f,live.progress,0.0001f);assertEquals(.4f,s.progress,0.0001f);assertEquals("Alex",s.practiceRole);
 }
 @Test public void revisionBackupKeepsTextAndSettings() throws Exception {
  Script s=new Script();s.text="Local edits";s.styles="[]";s.source="https://example.com";s.wpm=175;s.lastTake="content://video/1";
  Script b=s.revisionBackup();assertNotEquals(s.id,b.id);assertEquals(s.text,b.text);assertEquals(s.wpm,b.wpm);assertEquals("",b.source);assertEquals("",b.lastTake);
 }
 @Test public void independentPositionsAndRecordingSurviveReload() throws Exception {
  Script s=new Script();s.position(true,.8f);s.position(false,.3f);s.lastTake="content://video/2";Script restored=Script.from(s.json());assertEquals(.8f,restored.position(true),.001f);assertEquals(.3f,restored.position(false),.001f);assertEquals(s.lastTake,restored.lastTake);restored.resetPositions();assertEquals(0,restored.position(true),0);assertEquals(0,restored.position(false),0);
 }
 @Test public void comparisonIdentifiesFirstChangedLine(){String diff=LinkedRevision.comparison("same\nold","same\nnew");assertTrue(diff.contains("line 2"));assertTrue(diff.contains("old"));assertTrue(diff.contains("new"));}
 @Test public void twelveCastColoursAreDistinct(){List<SpeakerColors.Range> ranges=new ArrayList<>();for(int i=0;i<12;i++)ranges.add(new SpeakerColors.Range(i,i+1,"Speaker "+i,false));Set<Integer> dark=new HashSet<>(),light=new HashSet<>();for(SpeakerColors.Range r:ranges){dark.add(SpeakerColors.color(r.speaker,0,ranges));light.add(SpeakerColors.color(r.speaker,2,ranges));}assertEquals(12,dark.size());assertEquals(12,light.size());}
}

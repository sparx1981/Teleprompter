package com.polymorphicstudios.teleprompter;
import org.junit.Test;
import static org.junit.Assert.*;
public class PremiumWorkflowTest {
    @Test public void appearanceIsSharedUnlessOverridden() throws Exception {
        Script s=new Script();s.size=45;s.wpm=150;Script custom=AppearanceProfiles.effective(s,2);custom.size=25;custom.wpm=200;AppearanceProfiles.save(s,2,custom);
        s.size=55;assertEquals(55,AppearanceProfiles.effective(s,0).size);assertEquals(55,AppearanceProfiles.effective(s,1).size);assertEquals(25,AppearanceProfiles.effective(s,2).size);assertEquals(150,AppearanceProfiles.effective(s,2).wpm);
        Script copy=Script.from(s.json());assertTrue(AppearanceProfiles.has(copy,2));AppearanceProfiles.clear(copy,2);assertEquals(55,AppearanceProfiles.effective(copy,2).size);
    }
    @Test public void takeHistoryMigratesAndRetainsPrevious() throws Exception {
        Script s=new Script();s.lastTake="file:///old.mp4";s.lastTakeName="Old";
        TakeHistory.add(s,"file:///new.mp4","New",100);assertEquals(2,TakeHistory.records(s).length());assertEquals("file:///new.mp4",s.lastTake);
        Script copy=Script.from(s.json());assertEquals(2,TakeHistory.records(copy).length());assertEquals(0,TakeHistory.records(copy.revisionBackup()).length());
        org.json.JSONArray items=TakeHistory.records(copy);items.remove(0);TakeHistory.update(copy,items);assertEquals("file:///old.mp4",copy.lastTake);items.remove(0);TakeHistory.update(copy,items);assertEquals("",copy.lastTake);
    }
    @Test public void sectionsHaveStableOffsetsAndSearch(){String text="Opening words.\n\nSecond section has a useful detail.\n\nFinal line.";assertEquals(3,ScriptSections.list(text,"").size());assertEquals(text.indexOf("Second"),ScriptSections.list(text,"USEFUL").get(0).start);}
    @Test public void distantRecoveryRequiresFinalUniquePhrase(){String text="one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen a bright blue bird sings today";SpeechMatcher m=new SpeechMatcher(new ScriptTokens(text),0);assertEquals(0,m.accept("bright blue bird sings today",false));assertEquals(new ScriptTokens(text).words.size(),m.accept("bright blue bird sings today",true));}
    @Test public void distantRepeatedPhraseDoesNotJump(){String text="one two three four five six seven eight nine ten eleven twelve thirteen fourteen bright blue bird sings today then bright blue bird sings today";SpeechMatcher m=new SpeechMatcher(new ScriptTokens(text),0);assertEquals(0,m.accept("bright blue bird sings today",true));}
}

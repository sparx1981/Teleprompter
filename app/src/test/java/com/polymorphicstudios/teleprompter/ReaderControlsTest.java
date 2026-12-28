package com.polymorphicstudios.teleprompter;

import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class ReaderControlsTest {
    @Test public void onlyActiveWordFollowHidesSpeedControls(){
        Script s=new Script();
        for(int mode=0;mode<=2;mode++){
            s.speechMode=mode;
            assertEquals(mode!=2,s.showWpmControls(mode==2));
        }
        assertTrue(s.showWpmControls(false)); // Recognition fallback.
        s.hideUnusedControls=false;
        assertTrue(s.showWpmControls(true));
        assertTrue(s.showWpmControls(false));
    }
    @Test public void settingPersistsAcrossScriptRoundTrip()throws Exception{
        Script s=new Script();s.hideUnusedControls=false;
        assertFalse(Script.from(s.json()).hideUnusedControls);
        assertTrue(Script.from(new JSONObject("{}")).hideUnusedControls);
    }
    @Test public void defaultsApplyOnlyToNewScripts()throws Exception{
        SetupProfile p=new SetupProfile();Script existing=p.newScript("Existing","Hello","");
        p.hideUnusedControls=false;
        SetupProfile restored=SetupProfile.from(p.json().toString());
        assertFalse(restored.hideUnusedControls);
        assertTrue(existing.hideUnusedControls);
        assertFalse(restored.newScript("New","Hello","").hideUnusedControls);
        assertFalse(restored.newScript("Imported","Hello","https://example.com").hideUnusedControls);
        Script test=restored.quickTestScript();assertFalse(test.hideUnusedControls);
        test.hideUnusedControls=true;assertFalse(restored.hideUnusedControls);
        assertTrue(SetupProfile.from("{}").hideUnusedControls);
    }
}

package com.polymorphicstudios.teleprompter;
import org.junit.Test;
import static org.junit.Assert.*;
import org.json.*;
import java.util.*;

public class Design158Test {
    @Test public void themePreferenceFollowsSystemAndOverrides(){
        assertTrue(AppPalette.isLight(AppPalette.SYSTEM,false));
        assertFalse(AppPalette.isLight(AppPalette.SYSTEM,true));
        assertTrue(AppPalette.isLight(AppPalette.LIGHT,true));
        assertFalse(AppPalette.isLight(AppPalette.DARK,false));
    }
    @Test public void bothPalettesHaveAccessibleCoreColours(){
        for(boolean light:new boolean[]{false,true}){
            AppPalette p=new AppPalette(light);
            assertTrue(AppPalette.contrast(p.ink,p.bg)>=4.5);
            assertTrue(AppPalette.contrast(p.muted,p.panel)>=4.5);
            assertTrue(AppPalette.contrast(p.accent,p.panel)>=4.5);
            assertTrue(AppPalette.contrast(p.onAccent,p.accent)>=4.5);
            assertTrue(AppPalette.contrast(p.outline,p.panel)>=3);
            assertTrue(AppPalette.contrast(p.outline,p.bg)>=3);
            assertTrue(AppPalette.contrast(p.onDanger,p.danger)>=4.5);
            assertTrue(AppPalette.contrast(p.disabledInk,p.disabled)>=4.5);
        }
    }
    @Test public void actionRowsAndColumnsReactToFontScale(){
        assertTrue(UiLayout.compactActions(320,1f));
        assertFalse(UiLayout.compactActions(400,1f));
        assertTrue(UiLayout.compactActions(400,1.4f));
        assertEquals(3,UiLayout.columns(1200,1f));
        assertEquals(1,UiLayout.columns(900,1.5f));
    }
    static JSONObject record(String revision,int memory,int mode,boolean fallback,boolean complete,int matches,long ms)throws Exception{
        return new JSONObject().put("revision",revision).put("memory",memory).put("mode",mode).put("fallback",fallback).put("complete",complete).put("matched",matches).put("readerMs",ms);
    }
    @Test public void trendRejectsIncomparableSessions()throws Exception{
        JSONArray history=new JSONArray().put(record("r",0,2,false,true,100,40000)).put(record("r",50,2,false,true,100,50000)).put(record("r",0,0,false,true,100,50000)).put(record("r",0,2,true,true,100,50000)).put(record("r",0,2,false,false,50,20000)).put(record("older",0,2,false,true,100,50000)).put(record("r",0,2,false,true,100,60000));
        assertEquals(Arrays.asList(100,150),PracticeTrend.rates(history,"r",0));
        assertEquals(Arrays.asList(120),PracticeTrend.rates(history,"r",50));
    }
    @Test public void trendIsLimitedToEightRecentComparableSessions()throws Exception{
        JSONArray history=new JSONArray();for(int i=12;i>=1;i--)history.put(record("r",0,2,false,true,i,60000));
        assertEquals(Arrays.asList(5,6,7,8,9,10,11,12),PracticeTrend.rates(history,"r",0));
    }
    @Test public void defaultsDoNotMutateExistingScript()throws Exception{
        SetupProfile p=new SetupProfile();Script original=p.newScript("Existing","Original words","");
        original.progress=.5f;original.rehearsalHistory="[]";String before=original.json().toString();
        Script draft=p.newScript("Default preferences","Preview","");
        draft.wpm=190;draft.size=52;draft.color=2;SettingsConfig.saveDefaults(p,draft);
        assertEquals(before,original.json().toString());
        Script next=p.newScript("New","New text","");assertEquals(190,next.wpm);assertEquals(52,next.size);assertEquals(2,next.color);assertEquals(0f,next.progress,0f);
    }
}

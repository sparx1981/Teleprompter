package com.polymorphicstudios.teleprompter;

import org.json.*;
import java.util.*;

/** Only transferable reading preferences: never copy text, cast assignments, links or progress. */
final class SettingsConfig {
    static final String[] KEYS={"speechMode","wpm","size","width","spacing","countdown","focus","color","speakerColors","mirror","flip","loop","center","hideUnusedControls","showSpeakerPhotos","font","guide","guideWeight","remoteKeys"};
    static String capture(Script s){try{JSONObject source=s.json(),out=new JSONObject();for(String k:KEYS)out.put(k,source.get(k));return out.toString();}catch(Exception e){return "{}";}}
    static void apply(Script s,String value){
        try{JSONObject target=s.json(),from=new JSONObject(value);for(String k:KEYS)if(from.has(k))target.put(k,from.get(k));Script n=Script.from(target);
            s.speechMode=n.speechMode;s.voice=n.speechMode==1;s.wpm=n.wpm;s.size=n.size;s.width=n.width;s.spacing=n.spacing;s.countdown=n.countdown;s.focus=n.focus;s.color=n.color;s.speakerColors=n.speakerColors;s.mirror=n.mirror;s.flip=n.flip;s.loop=n.loop;s.center=n.center;s.hideUnusedControls=n.hideUnusedControls;s.showSpeakerPhotos=n.showSpeakerPhotos;s.font=n.font;s.guide=n.guide;s.guideWeight=n.guideWeight;s.remoteKeys=n.remoteKeys;
        }catch(Exception ignored){}
    }
    static void applyExtras(Script s,String value){try{JSONObject o=new JSONObject(value);for(String k:new String[]{"speechMode","wpm","size","countdown","color","mirror","center","hideUnusedControls"})o.remove(k);apply(s,o.toString());}catch(Exception ignored){}}
    static void saveDefaults(SetupProfile p,Script s){p.speechMode=s.speechMode;p.wpm=s.wpm;p.size=s.size;p.countdown=s.countdown;p.color=s.color;p.mirror=s.mirror;p.center=s.center;p.hideUnusedControls=s.hideUnusedControls;p.extraSettings=capture(s);}
    static void reset(Script s,SetupProfile p){Script defaults=new Script();p.apply(defaults);apply(s,capture(defaults));}
    static int scenario(Script s){return s.spokenMode>0||s.spokenMode==SpokenParts.LEGACY&&s.partnerSpeak&&!s.practiceRole.isEmpty()?2:s.practiceRole.isEmpty()?0:1;}
    static void switchScenario(Script s,int mode){
        if(!s.practiceRole.isEmpty())s.rememberedRole=s.practiceRole;if(s.spokenMode>0)s.rememberedSpokenMode=s.spokenMode;
        if(mode==2){if(s.spokenMode<=0){boolean first=s.rememberedSpokenMode==0;s.spokenMode=first?SpokenParts.SPECIFIC:s.rememberedSpokenMode;if(first&&!s.rememberedRole.isEmpty())s.spokenExclusions=SpokenParts.set(s.spokenExclusions,s.rememberedRole,false);}s.practiceRole="";}
        else{s.spokenMode=SpokenParts.NONE;s.practiceRole=mode==1?(s.cast().contains(s.rememberedRole)?s.rememberedRole:s.cast().isEmpty()?"":s.cast().get(0)):"";}
    }
    static int recordingTheme(int theme){return theme==2?0:theme;}
    static boolean tablet(int width,int height){return width>=720||width>=600&&height<540;}
}

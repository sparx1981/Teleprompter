package com.polymorphicstudios.teleprompter;
import org.json.*;
/** Shared appearance remains the default; overrides are explicit, script-local snapshots. */
final class AppearanceProfiles {
    static final String[] NAMES={"Present","Rehearse","Record"};
    static final String[] KEYS={"size","width","spacing","focus","color","speakerColors","center","showSpeakerPhotos","font","guide","guideWeight"};
    static JSONObject parse(String v){try{return new JSONObject(v);}catch(Exception e){return new JSONObject();}}
    static String capture(Script s){try{JSONObject all=s.json(),out=new JSONObject();for(String k:KEYS)out.put(k,all.get(k));return out.toString();}catch(Exception e){return "{}";}}
    static void apply(Script s,String value){JSONObject in=parse(value),out=new JSONObject();try{for(String k:KEYS)if(in.has(k))out.put(k,in.get(k));SettingsConfig.apply(s,out.toString());}catch(Exception ignored){}}
    static boolean has(Script s,int mode){return parse(s.appearanceOverrides).has(""+mode);}
    static void save(Script s,int mode,Script settings){JSONObject o=parse(s.appearanceOverrides);try{o.put(""+mode,capture(settings));s.appearanceOverrides=o.toString();}catch(Exception ignored){}}
    static void clear(Script s,int mode){JSONObject o=parse(s.appearanceOverrides);o.remove(""+mode);s.appearanceOverrides=o.toString();}
    static void applyMode(Script target,Script owner,int mode){apply(target,parse(owner.appearanceOverrides).optString(""+mode,"{}"));}
    static Script effective(Script s,int mode){try{Script copy=Script.from(s.json());applyMode(copy,s,mode);return copy;}catch(Exception e){return new Script();}}
}

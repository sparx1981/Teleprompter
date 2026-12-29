package com.polymorphicstudios.teleprompter;

import org.json.*;
import java.util.*;

/** Local, session-level observations. Never equate script movement or ASR matching with accuracy. */
final class RehearsalMetrics {
    static final int LIMIT=30;
    final String id=UUID.randomUUID().toString();
    final long started=System.currentTimeMillis();
    final int total,mode,memory;
    final String revision;
    final BitSet matched=new BitSet(), traversed=new BitSet();
    long activeMs,readerMs,silenceMs,waitingMs,cueMs,lastMatchAt=-1;
    int pauseActions,hints,passes;
    boolean complete,usedFallback,partialStart;
    float position;
    RehearsalMetrics(int total,int mode,int memory,String revision){this.total=Math.max(0,total);this.mode=mode;this.memory=memory;this.revision=revision;}
    void tick(long dt,boolean cue,boolean wordFollow,boolean silenceMode,boolean audible){
        dt=Math.max(0,Math.min(250,dt));activeMs+=dt;
        if(cue){cueMs+=dt;return;}readerMs+=dt;
        if(silenceMode&&!audible)silenceMs+=dt;
        if(wordFollow&&(lastMatchAt<0?readerMs>1000:readerMs-lastMatchAt>1000))waitingMs+=dt;
        if(mode==2&&!wordFollow)usedFallback=true;
    }
    void matched(List<Integer> indices,int acceptedUntil){for(Integer i:indices)if(i!=null&&i>=0&&i<total&&i<acceptedUntil){matched.set(i);lastMatchAt=readerMs;}}
    void traversed(int from,int to){from=Math.max(0,Math.min(total,from));to=Math.max(from,Math.min(total,to));traversed.set(from,to);}
    void completed(){passes++;complete=true;}
    boolean meaningful(){return activeMs>=1000||!matched.isEmpty()||!traversed.isEmpty()||hints>0||complete;}
    JSONObject snapshot(){try{return new JSONObject().put("id",id).put("started",started).put("revision",revision).put("mode",mode).put("memory",memory).put("total",total).put("matched",matched.cardinality()).put("traversed",traversed.cardinality()).put("activeMs",activeMs).put("readerMs",readerMs).put("silenceMs",silenceMs).put("waitingMs",waitingMs).put("cueMs",cueMs).put("pauses",pauseActions).put("hints",hints).put("passes",passes).put("position",Math.round(Math.max(0,Math.min(1,position))*100)).put("complete",complete).put("fallback",usedFallback).put("partialStart",partialStart);}catch(Exception e){throw new IllegalStateException(e);}}
    static String upsert(String history,JSONObject entry){JSONArray result=new JSONArray();result.put(entry);try{JSONArray a=new JSONArray(history);for(int i=0;i<a.length()&&result.length()<LIMIT;i++){JSONObject old=a.optJSONObject(i);if(old!=null&&!old.optString("id").equals(entry.optString("id")))result.put(old);}}catch(Exception ignored){}return result.toString();}
    static JSONArray records(String history){try{return new JSONArray(history);}catch(Exception e){return new JSONArray();}}
    static String mode(JSONObject o){return new String[]{"Fixed speed","Pause during silence","Word follow"}[Math.max(0,Math.min(2,o.optInt("mode")))] +(o.optInt("memory")>0?" · Memorise "+o.optInt("memory")+"%":"")+(o.optBoolean("fallback")?" · fallback used":"")+(o.optBoolean("partialStart")?" · started partway through":"");}
    static String rate(JSONObject o){long ms=o.optLong("readerMs");return o.optInt("mode")==2&&!o.optBoolean("fallback")&&ms>=1000?Math.round(o.optInt("matched")*60000.0/ms)+" matched words/min (incl. pauses)":"—";}
}

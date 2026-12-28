package com.polymorphicstudios.teleprompter;

import org.json.JSONObject;
import java.util.UUID;

final class Script {
    String id=UUID.randomUUID().toString(), title="Untitled script", text="", source="", styles="[]", practiceRole="";
    String remoteHash="",linkState="Not checked",extraSpeakers="[]",speakerPhotos="{}"; boolean showSpeakerPhotos=true; long checkedAt=0;
    int spokenMode=SpokenParts.LEGACY; String spokenExclusions="[]";
    boolean partnerCues=true,partnerSpeak=false; String partnerVoices="{}";
    long modified=System.currentTimeMillis();
    int speechMode=0; // 0 fixed, 1 silence aware, 2 offline word-follow
    int speakerColors=1;
    final java.util.ArrayList<SpeakerColors.Range> speakerRanges=new java.util.ArrayList<>();
    int wpm=130, size=38, width=85, spacing=35, countdown=3, focus=40, color=0;
    boolean mirror=false, flip=false, loop=false, center=false, pinned=false, voice=false;
    float progress=0;
    int runs=0; long lastSeconds=0;
    JSONObject json() throws Exception {
        JSONObject o=new JSONObject();
        o.put("id",id).put("title",title).put("text",text).put("source",source).put("remoteHash",remoteHash).put("linkState",linkState).put("checkedAt",checkedAt).put("extraSpeakers",extraSpeakers).put("speakerPhotos",speakerPhotos).put("showSpeakerPhotos",showSpeakerPhotos).put("styles",styles).put("practiceRole",practiceRole).put("partnerCues",partnerCues).put("partnerSpeak",partnerSpeak).put("spokenMode",spokenMode).put("spokenExclusions",spokenExclusions).put("partnerVoices",partnerVoices).put("speechMode",speechMode).put("modified",modified)
            .put("wpm",wpm).put("size",size).put("width",width).put("spacing",spacing).put("countdown",countdown)
            .put("focus",focus).put("color",color).put("speakerColors",speakerColors).put("mirror",mirror).put("flip",flip).put("loop",loop)
            .put("center",center).put("pinned",pinned).put("voice",voice).put("progress",progress).put("runs",runs).put("lastSeconds",lastSeconds);
        return o;
    }
    static Script from(JSONObject o) {
        Script s=new Script();
        s.id=o.optString("id",s.id); s.title=o.optString("title",s.title); s.text=o.optString("text"); s.source=o.optString("source");s.remoteHash=o.optString("remoteHash");s.linkState=o.optString("linkState","Not checked");s.checkedAt=o.optLong("checkedAt");s.extraSpeakers=o.optString("extraSpeakers","[]");s.speakerPhotos=o.optString("speakerPhotos","{}");s.showSpeakerPhotos=o.optBoolean("showSpeakerPhotos",true);s.styles=o.optString("styles","[]");s.practiceRole=o.optString("practiceRole","");s.partnerCues=o.optBoolean("partnerCues",true);s.partnerSpeak=o.optBoolean("partnerSpeak");s.spokenMode=clamp(o.optInt("spokenMode",-1),-1,2);s.spokenExclusions=o.optString("spokenExclusions","[]");s.partnerVoices=o.optString("partnerVoices","{}");s.speechMode=clamp(o.optInt("speechMode",o.optBoolean("voice")?1:0),0,2);
        s.modified=o.optLong("modified",s.modified); s.wpm=clamp(o.optInt("wpm",130),40,300); s.size=clamp(o.optInt("size",38),18,100);
        s.width=clamp(o.optInt("width",85),40,100); s.spacing=clamp(o.optInt("spacing",35),0,100);
        s.countdown=clamp(o.optInt("countdown",3),0,10); s.focus=clamp(o.optInt("focus",40),20,70); s.color=clamp(o.optInt("color",0),0,2);s.speakerColors=clamp(o.optInt("speakerColors",1),0,3);
        s.mirror=o.optBoolean("mirror"); s.flip=o.optBoolean("flip"); s.loop=o.optBoolean("loop"); s.center=o.optBoolean("center");
        s.pinned=o.optBoolean("pinned"); s.voice=o.optBoolean("voice"); s.progress=Math.max(0,Math.min(1,(float)o.optDouble("progress",0)));
        s.runs=o.optInt("runs"); s.lastSeconds=o.optLong("lastSeconds"); return s;
    }
    java.util.ArrayList<String> cast(){
        java.util.ArrayList<String> result=new java.util.ArrayList<>(new Dialogue(text).speakers);
        try{org.json.JSONArray a=new org.json.JSONArray(extraSpeakers);for(int i=0;i<a.length();i++){String name=a.optString(i);if(!name.isEmpty()&&!result.stream().anyMatch(x->x.equalsIgnoreCase(name)))result.add(name);}}catch(Exception ignored){}
        return result;
    }
    boolean addSpeaker(String name){
        name=name.trim();if(name.isEmpty()||name.length()>40||name.matches("(?s).*[\\[\\]|:\\r\\n].*"))return false;
        for(String existing:cast())if(existing.equalsIgnoreCase(name))return false;
        try{org.json.JSONArray a=new org.json.JSONArray(extraSpeakers);a.put(name);extraSpeakers=a.toString();return true;}catch(Exception e){return false;}
    }
    static int clamp(int n,int min,int max){return Math.max(min,Math.min(max,n));}
    private String countedText; private int cachedWords;
    int words(){if(countedText!=text){countedText=text;cachedWords=words(text);}return cachedWords;}
    static int words(String t){return new ScriptTokens(new Dialogue(t).plain("",false)).words.size();}
    static String duration(long seconds){return String.format(java.util.Locale.UK,"%d:%02d",seconds/60,seconds%60);}
    String estimate(){return duration(Math.round(words()*60.0/wpm));}
}

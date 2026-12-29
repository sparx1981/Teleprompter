package com.polymorphicstudios.teleprompter;

import org.json.JSONObject;
import java.util.UUID;

final class Script {
    String id=UUID.randomUUID().toString(), title="Untitled script", text="", source="", styles="[]", practiceRole="";
    int rememberedSpokenMode=0; int liveAnchor=-1,rehearsalAnchor=-1,liveAnchorHash=0,rehearsalAnchorHash=0; String rememberedRole="",manualColors="{}",font="sans-serif"; boolean guide=true,remoteKeys=true; int guideWeight=1; final java.util.ArrayList<String> colorCast=new java.util.ArrayList<>();
    String remoteHash="",linkState="Not checked",extraSpeakers="[]",speakerPhotos="{}"; boolean showSpeakerPhotos=true; long checkedAt=0;
    int spokenMode=SpokenParts.LEGACY; String spokenExclusions="[]";
    boolean partnerCues=true,partnerSpeak=false; String partnerVoices="{}";
    long modified=System.currentTimeMillis();
    int speechMode=0; // 0 fixed, 1 silence aware, 2 offline word-follow
    int speakerColors=1;
    final java.util.ArrayList<SpeakerColors.Range> speakerRanges=new java.util.ArrayList<>();
    int wpm=130, size=38, width=85, spacing=35, countdown=3, focus=40, color=0;
    boolean mirror=false, flip=false, loop=false, center=false, pinned=false, voice=false, hideUnusedControls=true;
    float progress=0,liveProgress=0; String lastTake="",lastTakeName="",takeHistory="[]",appearanceOverrides="{}";
    int runs=0; long lastSeconds=0; String rehearsalHistory="[]",syncUri="",syncName="",syncHash="",syncState="Not checked"; long syncChecked=0; boolean syncBeforeRead=true;
    JSONObject json() throws Exception {
        JSONObject o=new JSONObject();
        o.put("id",id).put("title",title).put("text",text).put("source",source).put("remoteHash",remoteHash).put("linkState",linkState).put("checkedAt",checkedAt).put("extraSpeakers",extraSpeakers).put("speakerPhotos",speakerPhotos).put("showSpeakerPhotos",showSpeakerPhotos).put("styles",styles).put("practiceRole",practiceRole).put("partnerCues",partnerCues).put("partnerSpeak",partnerSpeak).put("spokenMode",spokenMode).put("spokenExclusions",spokenExclusions).put("partnerVoices",partnerVoices).put("speechMode",speechMode).put("rememberedSpokenMode",rememberedSpokenMode).put("liveAnchor",liveAnchor).put("rehearsalAnchor",rehearsalAnchor).put("liveAnchorHash",liveAnchorHash).put("rehearsalAnchorHash",rehearsalAnchorHash).put("rememberedRole",rememberedRole).put("manualColors",manualColors).put("font",font).put("guide",guide).put("guideWeight",guideWeight).put("remoteKeys",remoteKeys).put("modified",modified)
            .put("wpm",wpm).put("size",size).put("width",width).put("spacing",spacing).put("countdown",countdown)
            .put("focus",focus).put("color",color).put("speakerColors",speakerColors).put("mirror",mirror).put("flip",flip).put("loop",loop)
            .put("center",center).put("hideUnusedControls",hideUnusedControls).put("pinned",pinned).put("voice",voice).put("progress",progress).put("liveProgress",liveProgress).put("appearanceOverrides",appearanceOverrides).put("takeHistory",takeHistory).put("lastTake",lastTake).put("lastTakeName",lastTakeName).put("runs",runs).put("lastSeconds",lastSeconds).put("rehearsalHistory",rehearsalHistory).put("syncUri",syncUri).put("syncName",syncName).put("syncHash",syncHash).put("syncState",syncState).put("syncChecked",syncChecked).put("syncBeforeRead",syncBeforeRead);
        return o;
    }
    static Script from(JSONObject o) {
        Script s=new Script();
        s.id=o.optString("id",s.id); s.title=o.optString("title",s.title); s.text=o.optString("text"); s.source=o.optString("source");s.remoteHash=o.optString("remoteHash");s.linkState=o.optString("linkState","Not checked");s.checkedAt=o.optLong("checkedAt");s.extraSpeakers=o.optString("extraSpeakers","[]");s.speakerPhotos=o.optString("speakerPhotos","{}");s.showSpeakerPhotos=o.optBoolean("showSpeakerPhotos",true);s.styles=o.optString("styles","[]");s.practiceRole=o.optString("practiceRole","");s.partnerCues=o.optBoolean("partnerCues",true);s.partnerSpeak=o.optBoolean("partnerSpeak");s.spokenMode=clamp(o.optInt("spokenMode",-1),-1,2);s.spokenExclusions=o.optString("spokenExclusions","[]");s.partnerVoices=o.optString("partnerVoices","{}");s.speechMode=clamp(o.optInt("speechMode",o.optBoolean("voice")?1:0),0,2);
        s.rememberedSpokenMode=clamp(o.optInt("rememberedSpokenMode",s.spokenMode>0?s.spokenMode:0),0,2);s.liveAnchor=o.optInt("liveAnchor",-1);s.rehearsalAnchor=o.optInt("rehearsalAnchor",-1);s.liveAnchorHash=o.optInt("liveAnchorHash",0);s.rehearsalAnchorHash=o.optInt("rehearsalAnchorHash",0);s.rememberedRole=o.optString("rememberedRole",s.practiceRole);s.manualColors=o.optString("manualColors","{}");s.font=o.optString("font","sans-serif");s.guide=o.optBoolean("guide",true);s.guideWeight=clamp(o.optInt("guideWeight",1),1,3);s.remoteKeys=o.optBoolean("remoteKeys",true);
        s.modified=o.optLong("modified",s.modified); s.wpm=clamp(o.optInt("wpm",130),40,300); s.size=clamp(o.optInt("size",38),18,100);
        s.width=clamp(o.optInt("width",85),40,100); s.spacing=clamp(o.optInt("spacing",35),0,100);
        s.countdown=clamp(o.optInt("countdown",3),0,10); s.focus=clamp(o.optInt("focus",40),20,70); s.color=clamp(o.optInt("color",0),0,2);s.speakerColors=clamp(o.optInt("speakerColors",1),0,3);
        s.mirror=o.optBoolean("mirror"); s.flip=o.optBoolean("flip"); s.loop=o.optBoolean("loop"); s.center=o.optBoolean("center");s.hideUnusedControls=o.optBoolean("hideUnusedControls",true);
        s.pinned=o.optBoolean("pinned"); s.voice=o.optBoolean("voice"); s.progress=Math.max(0,Math.min(1,(float)o.optDouble("progress",0)));
        s.liveProgress=Math.max(0,Math.min(1,(float)o.optDouble("liveProgress",0)));s.appearanceOverrides=o.optString("appearanceOverrides","{}");s.takeHistory=o.optString("takeHistory","[]");s.lastTake=o.optString("lastTake");s.lastTakeName=o.optString("lastTakeName");s.runs=o.optInt("runs"); s.lastSeconds=o.optLong("lastSeconds");s.rehearsalHistory=o.optString("rehearsalHistory","[]");s.syncUri=o.optString("syncUri");s.syncName=o.optString("syncName");s.syncHash=o.optString("syncHash");s.syncState=o.optString("syncState","Not checked");s.syncChecked=o.optLong("syncChecked",0);s.syncBeforeRead=o.optBoolean("syncBeforeRead",true);return s;
    }
    static final String STARTER_TITLE="Your first take";
    static final String STARTER_TEXT="Welcome to Teleprompter.\n\nGreat presentations start with a clear message and a comfortable pace.\n\nTake a breath. Look towards the camera. Speak as if you are talking to one person.\n\nUse the controls to find your natural reading speed, and tap the screen to pause whenever you need to.\n\nYou are ready for your first take.";
    static Script starter(){Script s=new Script();s.title=STARTER_TITLE;s.text=STARTER_TEXT;return s;}
    boolean isUntouchedStarter(String starterId){
        if(starterId==null||starterId.isEmpty()||!id.equals(starterId))return false;
        try{
            JSONObject actual=json(),expected=starter().json();
            java.util.Iterator<String> keys=expected.keys();
            while(keys.hasNext()){String key=keys.next();if(key.equals("id")||key.equals("modified"))continue;if(!java.util.Objects.equals(actual.opt(key),expected.opt(key)))return false;}
            return true;
        }catch(Exception e){return false;}
    }
    java.util.ArrayList<String> speakerSuggestions(){
        java.util.ArrayList<String> result=cast();
        if(!result.isEmpty())return result;
        // SetupProfile copies the original cast voice mapping into each new script.
        // Never consult the current app defaults when editing an existing script.
        try{java.util.Iterator<String> keys=new JSONObject(partnerVoices).keys();while(keys.hasNext()){String name=keys.next();if(!name.isEmpty()&&!result.stream().anyMatch(n->n.equalsIgnoreCase(name)))result.add(name);}}catch(Exception ignored){}
        return result;
    }
    String voiceChoice(String name){
        try{JSONObject voices=new JSONObject(partnerVoices);if(voices.has(name))return voices.optString(name,"auto");java.util.Iterator<String> keys=voices.keys();while(keys.hasNext()){String key=keys.next();if(key.equalsIgnoreCase(name))return voices.optString(key,"auto");}}catch(Exception ignored){}
        return "auto";
    }
    java.util.ArrayList<String> cast(){
        java.util.ArrayList<String> result=new java.util.ArrayList<>(dialogue().speakers);
        try{org.json.JSONArray a=new org.json.JSONArray(extraSpeakers);for(int i=0;i<a.length();i++){String name=a.optString(i);if(!name.isEmpty()&&!result.stream().anyMatch(x->x.equalsIgnoreCase(name)))result.add(name);}}catch(Exception ignored){}
        return result;
    }
    boolean addSpeaker(String name){
        name=name.trim();if(name.isEmpty()||name.length()>40||name.matches("(?s).*[\\[\\]|:\\r\\n].*"))return false;
        for(String existing:cast())if(existing.equalsIgnoreCase(name))return false;
        try{org.json.JSONArray a=new org.json.JSONArray(extraSpeakers);a.put(name);extraSpeakers=a.toString();return true;}catch(Exception e){return false;}
    }
    // Use the actual reader mode, so speed controls return on speech-recognition fallback.
    boolean showWpmControls(boolean wordFollow){return !hideUnusedControls||!wordFollow;}
    float position(boolean live){return live?liveProgress:progress;}
    void position(boolean live,float value){if(live)liveProgress=value;else progress=value;}
    void resetPositions(){progress=0;liveProgress=0;liveAnchor=rehearsalAnchor=-1;}
    void anchor(boolean live,int character,int hash){if(live){liveAnchor=character;liveAnchorHash=hash;}else{rehearsalAnchor=character;rehearsalAnchorHash=hash;}}
    int anchor(boolean live,int hash){return live?(liveAnchorHash==hash?liveAnchor:-1):(rehearsalAnchorHash==hash?rehearsalAnchor:-1);}
    Script liveCopy() throws Exception {Script copy=from(json());copy.practiceRole="";copy.spokenMode=SpokenParts.NONE;copy.partnerSpeak=false;copy.progress=liveProgress;copy.loop=false;return copy;}
    Script revisionBackup() throws Exception {Script copy=from(json());copy.id=UUID.randomUUID().toString();copy.title=title+" (previous version)";copy.source="";copy.remoteHash="";copy.linkState="Not checked";copy.checkedAt=0;copy.pinned=false;copy.lastTake="";copy.lastTakeName="";copy.takeHistory="[]";copy.syncUri="";copy.syncName="";copy.syncHash="";copy.syncState="Not checked";copy.syncChecked=0;copy.modified=System.currentTimeMillis();return copy;}
    static int clamp(int n,int min,int max){return Math.max(min,Math.min(max,n));}
    private String dialogueText;private Dialogue cachedDialogue;Dialogue dialogue(){if(cachedDialogue==null||dialogueText!=text){dialogueText=text;cachedDialogue=new Dialogue(text);}return cachedDialogue;}
    private String countedText; private int cachedWords;
    int words(){if(countedText!=text){countedText=text;cachedWords=words(text);}return cachedWords;}
    static int words(String t){return new ScriptTokens(new Dialogue(t).plain("",false)).words.size();}
    static String duration(long seconds){return String.format(java.util.Locale.UK,"%d:%02d",seconds/60,seconds%60);}
    String estimate(){return duration(Math.round(words()*60.0/wpm));}
}

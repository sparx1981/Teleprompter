package com.polymorphicstudios.teleprompter;

import org.json.*;
import java.util.*;

/** Local, reusable preferences applied only to newly created scripts. */
final class SetupProfile {
    static final int MAX_SPEAKERS=12;
    static final String[] PACE={"Fixed speed","Pause during silence","Follow spoken words"};
    static final String[] PLAYBACK={"Show other speakers as cues","Read other speakers aloud","My lines only"};
    static final String[] THEMES={"White on black","Amber on black","Black on cream"};
    String extraSettings="{}"; boolean multi=false, mirror=false, center=false, hideUnusedControls=true;
    int spokenMode=SpokenParts.LEGACY; String spokenExclusions="[]";
    int role=0, playback=0, speechMode=0, wpm=130, size=38, countdown=3, color=0;
    final ArrayList<String> names=new ArrayList<>();
    final ArrayList<String> voices=new ArrayList<>();
    SetupProfile(){resize(2);}
    void resize(int count){
        int n=Script.clamp(count,2,MAX_SPEAKERS);
        while(names.size()<n){int i=names.size();names.add(i==0?"You":"Speaker "+(i+1));voices.add("auto");}
        while(names.size()>n){names.remove(names.size()-1);voices.remove(voices.size()-1);}
        if(role>=n)role=0;
    }
    String name(int i){return names.get(i).trim();}
    String validateNames(){
        Set<String> seen=new HashSet<>();
        for(int i=0;i<names.size();i++){
            String n=name(i);
            if(n.isEmpty())return "Enter a name for speaker "+(i+1)+".";
            if(n.length()>40||n.matches("(?s).*[\\[\\]|:\\r\\n].*"))return "Use a short name without brackets, colons or vertical bars.";
            if(!seen.add(n.toLowerCase(Locale.ROOT)))return "Give each speaker a different name.";
        }
        return "";
    }
    int[] steps(){return multi?new int[]{0,1,2,3,4,5}:new int[]{0,3,4,5};}
    String roleName(){return role<0?"All speakers":name(role);}
    JSONObject json() throws JSONException {
        JSONObject o=new JSONObject();JSONArray array=new JSONArray();
        for(int i=0;i<names.size();i++)array.put(new JSONObject().put("name",names.get(i)).put("voice",voices.get(i)));
        return o.put("multi",multi).put("cast",array).put("role",role).put("playback",playback).put("spokenMode",spokenMode).put("spokenExclusions",spokenExclusions)
            .put("speechMode",speechMode).put("wpm",wpm).put("size",size).put("countdown",countdown).put("mirror",mirror).put("center",center).put("hideUnusedControls",hideUnusedControls).put("color",color).put("extraSettings",extraSettings);
    }
    static SetupProfile from(String json){
        SetupProfile p=new SetupProfile();
        try{
            JSONObject o=new JSONObject(json);p.multi=o.optBoolean("multi");JSONArray a=o.optJSONArray("cast");
            if(a!=null){p.resize(a.length());for(int i=0;i<Math.min(a.length(),p.names.size());i++){JSONObject s=a.getJSONObject(i);p.names.set(i,s.optString("name",p.names.get(i)));p.voices.set(i,s.optString("voice","auto"));}}
            p.spokenMode=Script.clamp(o.optInt("spokenMode",-1),-1,2);p.spokenExclusions=o.optString("spokenExclusions","[]");
            p.role=Script.clamp(o.optInt("role",0),-1,p.names.size()-1);p.playback=Script.clamp(o.optInt("playback",0),0,2);p.speechMode=Script.clamp(o.optInt("speechMode"),0,2);
            p.wpm=Script.clamp(o.optInt("wpm",130),40,300);p.size=Script.clamp(o.optInt("size",38),18,100);p.countdown=Script.clamp(o.optInt("countdown",3),0,10);
            p.extraSettings=o.optString("extraSettings","{}");p.mirror=o.optBoolean("mirror");p.center=o.optBoolean("center");p.hideUnusedControls=o.optBoolean("hideUnusedControls",true);p.color=Script.clamp(o.optInt("color"),0,2);
        }catch(Exception ignored){}
        return p;
    }
    Script newScript(String title,String text,String source){
        Script s=new Script();s.title=title.length()>160?title.substring(0,160):title;s.text=text;s.source=source;apply(s);
        if(!source.isEmpty())LinkedRevision.accept(s,text);
        return s;
    }
    Script quickTestScript(){return newScript("Quick setup test",quickSample(),"");}
    boolean personaliseStarter(Script s,String id){
        if(!s.isUntouchedStarter(id))return false;
        s.text=sample();s.styles="[]";apply(s);return true;
    }
    void apply(Script s){
        s.speechMode=speechMode;s.voice=speechMode==1;s.wpm=wpm;s.size=size;s.countdown=countdown;s.mirror=mirror;s.center=center;s.color=color;s.hideUnusedControls=hideUnusedControls;
        s.spokenMode=multi?spokenMode:SpokenParts.NONE;s.spokenExclusions=spokenExclusions;
        SettingsConfig.applyExtras(s,extraSettings);s.partnerCues=!multi||playback!=2;s.partnerSpeak=multi&&playback==1;s.practiceRole="";s.partnerVoices="{}";
        if(!multi)return;
        Dialogue d=new Dialogue(s.text);
        JSONObject mapped=new JSONObject();
        try{
            for(String name:d.speakers)for(int i=0;i<names.size();i++)if(name.equalsIgnoreCase(name(i))){
                mapped.put(name,voices.get(i));if(i==role&&(spokenMode==SpokenParts.NONE||spokenMode==SpokenParts.LEGACY))s.practiceRole=name;
            }
            // Save the configured cast voices as defaults even in a blank script.
            for(int i=0;i<names.size();i++)if(!mapped.has(name(i)))mapped.put(name(i),voices.get(i));
            s.partnerVoices=mapped.toString();
        }catch(JSONException ignored){}
    }
    String template(){
        if(!multi||!validateNames().isEmpty())return "";
        StringBuilder text=new StringBuilder();
        for(int i=0;i<names.size();i++){if(i>0)text.append("\n");text.append("[SPEAKER: ").append(name(i)).append("]\n\n");}
        return text.toString();
    }
    String quickSample(){
        if(!multi)return "Welcome. Take a breath and look up.\n\nRead these words at your natural pace.\n\nYou are ready to present.";
        StringBuilder b=new StringBuilder();for(int i=0;i<names.size();i++){if(i>0)b.append("\n\n");b.append("[SPEAKER: ").append(name(i)).append("]\n").append(i==0?"Welcome. Let us begin.":i==names.size()-1?"Thank you for joining us.":"I am ready to speak.");}return b.toString();
    }
    String sample(){
        if(!multi||!validateNames().isEmpty())return "Welcome to Teleprompter.\n\nTake a breath and look towards your audience.\n\nToday I'd like to share an idea with you.\n\n[CUE: Look up]\nSpeak naturally and follow the reading guide.\n\nYou are ready for your first take.";
        StringBuilder b=new StringBuilder();
        for(int i=0;i<names.size();i++){
            if(i>0)b.append("\n\n");b.append("[SPEAKER: ").append(name(i)).append("]\n");
            b.append(i==0?"Welcome everyone. Let's begin with our opening remarks.":i==names.size()-1?"Thank you. That concludes our practice presentation.":"Thank you. I am ready to share my part of the presentation.");
        }
        return b.toString();
    }
}

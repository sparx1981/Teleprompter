package com.polymorphicstudios.teleprompter;

import java.util.*;
import java.util.regex.*;

final class ScriptTokens {
    static final Pattern CUE=Pattern.compile("\\[(?:SAY:\\s*([^\\]\\r\\n]{1,140})|CUE:\\s*([^\\]\\r\\n]{1,100})|PAUSE(?::\\s*(\\d{1,2}))?)\\]",Pattern.CASE_INSENSITIVE);
    static final Pattern WORD=Pattern.compile("[\\p{L}\\p{N}]+(?:['’][\\p{L}\\p{N}]+)*");
    static final class Word {
        final String value; final int start,end;
        Word(String value,int start,int end){this.value=value;this.start=start;this.end=end;}
    }
    static final class Cue {
        final int start,end,seconds; final String label;
        Cue(int start,int end,int seconds,String label){this.start=start;this.end=end;this.seconds=seconds;this.label=label;}
    }
    final List<Word> words=new ArrayList<>();
    final List<Cue> cues=new ArrayList<>();
    ScriptTokens(String text){
        Matcher cue=CUE.matcher(text);
        while(cue.find()){
            String speech=cue.group(1),label=cue.group(2);int seconds=speech!=null?-2:label!=null?-1:cue.group(3)==null?0:Math.max(1,Math.min(60,Integer.parseInt(cue.group(3))));if(speech!=null)label=speech.trim();
            cues.add(new Cue(cue.start(),cue.end(),seconds,label==null?(seconds==0?"PAUSE · tap to continue":"PAUSE · "+seconds+"s"):label.trim()));
        }
        Matcher m=WORD.matcher(text);int index=0;
        while(m.find()){
            while(index<cues.size()&&cues.get(index).end<=m.start())index++;
            if(index<cues.size()&&cues.get(index).start<=m.start())continue;
            words.add(new Word(normalize(m.group()),m.start(),m.end()));
        }
    }
    static String normalize(String v){return v.toLowerCase(Locale.ROOT).replace("’","'").replace("'","");}
    static List<String> spoken(String text){ArrayList<String> out=new ArrayList<>();Matcher m=WORD.matcher(text);while(m.find())out.add(normalize(m.group()));return out;}
    int wordAt(int character){
        int lo=0,hi=words.size();
        while(lo<hi){int mid=(lo+hi)/2;if(words.get(mid).end<=character)lo=mid+1;else hi=mid;}
        return lo;
    }
}

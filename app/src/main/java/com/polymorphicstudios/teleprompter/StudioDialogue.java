package com.polymorphicstudios.teleprompter;

import java.util.ArrayList;
import java.util.HashSet;

/** Pre-generate only actual, app-spoken Studio passages, using the same key as live playback. */
final class StudioDialogue {
    static ArrayList<String[]> parts(Script script,ScriptTokens tokens){
        ArrayList<String[]> result=new ArrayList<>();HashSet<String> seen=new HashSet<>();
        for(ScriptTokens.Cue cue:tokens.cues){
            if(cue.seconds!=-2)continue;int split=cue.label.indexOf('|');if(split<0)continue;
            String name=cue.label.substring(0,split),text=cue.label.substring(split+1);
            String key=NeuralVoice.choiceFor(script.voiceChoice(name),name);
            if(!text.trim().isEmpty()&&NeuralVoice.isNeural(key)&&seen.add(key+"\n"+text))result.add(new String[]{text,key});
        }
        return result;
    }
}

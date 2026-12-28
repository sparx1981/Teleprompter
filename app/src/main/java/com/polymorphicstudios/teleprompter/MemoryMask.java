package com.polymorphicstudios.teleprompter;
import java.util.*;

/** Deterministic practice masks; never alters the original script or stage/partner cues. */
final class MemoryMask {
    static boolean hidden(int wordIndex,int percent){return percent>=100||percent>0&&Math.floorMod(wordIndex*37+13,100)<percent;}
    static String accessible(String text,ScriptTokens tokens,int start,int end,int percent,boolean revealed){
        start=Math.max(0,Math.min(text.length(),start));end=Math.max(start,Math.min(text.length(),end));if(revealed||percent<=0)return text.substring(start,end);
        StringBuilder b=new StringBuilder(text.substring(start,end));for(int i=tokens.wordAt(start);i<tokens.words.size();i++){ScriptTokens.Word w=tokens.words.get(i);if(w.start>=end)break;if(hidden(i,percent))for(int j=Math.max(start,w.start);j<Math.min(end,w.end);j++)b.setCharAt(j-start,'–');}return b.toString();
    }
}

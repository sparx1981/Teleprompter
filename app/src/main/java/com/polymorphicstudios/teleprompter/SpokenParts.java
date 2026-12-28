package com.polymorphicstudios.teleprompter;
import org.json.JSONArray;
import java.util.*;

/** Explicit assignment: exclusions are stored so newly discovered speakers default to on. */
final class SpokenParts {
    static final int LEGACY=-1,NONE=0,ALL=1,SPECIFIC=2;
    static final String[] LABELS={"None · people read","All · app reads","Specific parts · choose speakers"};
    static boolean speaks(int mode,String excluded,String name){
        if(mode==ALL)return true;
        if(mode!=SPECIFIC)return false;
        try{JSONArray a=new JSONArray(excluded);for(int i=0;i<a.length();i++)if(name.equalsIgnoreCase(a.optString(i)))return false;}catch(Exception ignored){}
        return true;
    }
    static String set(String excluded,String name,boolean speak){
        JSONArray result=new JSONArray();
        try{JSONArray a=new JSONArray(excluded);for(int i=0;i<a.length();i++)if(!name.equalsIgnoreCase(a.optString(i)))result.put(a.optString(i));}catch(Exception ignored){}
        if(!speak)result.put(name);return result.toString();
    }
}

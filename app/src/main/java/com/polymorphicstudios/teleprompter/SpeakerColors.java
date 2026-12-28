package com.polymorphicstudios.teleprompter;
import java.util.*;
final class SpeakerColors {
    static final class Range {
        final int start,end;final String speaker;final boolean name;
        Range(int start,int end,String speaker,boolean name){this.start=start;this.end=end;this.speaker=speaker;this.name=name;}
    }
    static boolean enabled(int mode,boolean name){return mode==3||(name?mode==1:mode==2);}
    // Stable, high contrast against each supported reading theme.
    static final int[] DARK={0xff9cebd5,0xffffb9a6,0xffb7d4ff,0xffe5c1ff,0xffffd78e,0xffb9e8a6,0xffffbde1,0xffa4e5ff,0xfff1eea0,0xffd3c5ff,0xffffcaa0,0xffa4f0bf};
    static final int[] LIGHT={0xff126b54,0xff984326,0xff255e98,0xff77469a,0xff795400,0xff466e20,0xff953865,0xff155c75,0xff666300,0xff554694,0xff8e4815,0xff22674b};
    static int color(String name,int theme){
        int index=Math.floorMod(name.toLowerCase(Locale.ROOT).hashCode(),DARK.length);
        return (theme==2?LIGHT:DARK)[index];
    }
    static int color(String name,int theme,List<Range> ranges){LinkedHashSet<String> names=new LinkedHashSet<>();for(Range r:ranges)names.add(r.speaker.toLowerCase(Locale.ROOT));int index=new ArrayList<>(names).indexOf(name.toLowerCase(Locale.ROOT));return index<0?color(name,theme):(theme==2?LIGHT:DARK)[index%DARK.length];}
    static int index(Script s,String name){try{int i=new org.json.JSONObject(s.manualColors).optInt(name.toLowerCase(Locale.ROOT),-1);if(i>=0&&i<DARK.length)return i;}catch(Exception ignored){}List<String> cast=s.colorCast.isEmpty()?s.cast():s.colorCast;for(int i=0;i<cast.size();i++)if(name.equalsIgnoreCase(cast.get(i)))return i%DARK.length;return Math.floorMod(name.toLowerCase(Locale.ROOT).hashCode(),DARK.length);}
    static int color(Script s,String name){return (s.color==2?LIGHT:DARK)[index(s,name)];}
    static void set(Script s,String name,int index){try{org.json.JSONObject o=new org.json.JSONObject(s.manualColors);String key=name.toLowerCase(Locale.ROOT);if(index<0)o.remove(key);else o.put(key,index);s.manualColors=o.toString();}catch(Exception ignored){}}
    static int foreground(int theme){return theme==1?0xffffe0a0:theme==2?0xff171b20:0xfff4f7fa;}
}

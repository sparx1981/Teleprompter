package com.polymorphicstudios.teleprompter;
import java.util.*;
final class SpeakerColors {
    static final class Range {
        final int start,end;final String speaker;final boolean name;
        Range(int start,int end,String speaker,boolean name){this.start=start;this.end=end;this.speaker=speaker;this.name=name;}
    }
    static boolean enabled(int mode,boolean name){return mode==3||(name?mode==1:mode==2);}
    // Stable, high contrast against each supported reading theme.
    static final int[] DARK={0xff9cebd5,0xffffb9a6,0xffb7d4ff,0xffe5c1ff,0xffffd78e,0xffb9e8a6};
    static final int[] LIGHT={0xff126b54,0xff984326,0xff255e98,0xff77469a,0xff795400,0xff466e20};
    static int color(String name,int theme){
        int index=Math.floorMod(name.toLowerCase(Locale.ROOT).hashCode(),DARK.length);
        return (theme==2?LIGHT:DARK)[index];
    }
    static int foreground(int theme){return theme==1?0xffffe0a0:theme==2?0xff171b20:0xfff4f7fa;}
}

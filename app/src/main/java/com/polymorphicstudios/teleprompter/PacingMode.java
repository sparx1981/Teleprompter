package com.polymorphicstudios.teleprompter;

/** Shared reader/settings names and effective-versus-preferred pacing. */
final class PacingMode {
    static final String[] LABELS={"Fixed speed","Pause during silence","Follow spoken words"};
    static final String[] DETAILS={"Scroll continuously at your chosen words-per-minute rate.","Scroll at your chosen pace only while speech is detected.","Advance with the words you say using offline English recognition."};
    static String label(int mode){return LABELS[Script.clamp(mode,0,2)];}
    static String chip(int preferred,int effective,int wpm){
        if(preferred!=effective)return "Fixed fallback · "+wpm+" WPM";
        if(effective==2)return "Voice follow";
        if(effective==1)return "Pause on silence · "+wpm+" WPM";
        return "Fixed · "+wpm+" WPM";
    }
    static boolean locked(boolean recording,boolean saving){return recording||saving;}
    static String estimate(int mode,String duration,int wpm){
        return mode==2?"~"+duration+" at "+wpm+" WPM (estimate)":mode==1?"~"+duration+" speaking time":"~"+duration+" at "+wpm+" WPM";
    }
}

package com.polymorphicstudios.teleprompter;

import java.util.*;
import java.util.regex.*;

/** Supports explicit speaker tags and common Name: dialogue formatting. */
final class Dialogue {
    private static final Pattern EXPLICIT=Pattern.compile("(?im)^\\s*\\[SPEAKER:\\s*([^\\]\\r\\n]{1,40})\\][ \\t]*");
    private static final Pattern SIMPLE=Pattern.compile("(?m)^([\\p{L}][\\p{L} .'-]{0,39}):[ \\t]*");
    static final class Turn {
        final String name;final int start,end,headerStart;
        Turn(String name,int start,int end,int headerStart){this.name=name;this.start=start;this.end=end;this.headerStart=headerStart;}
    }
    final String source;final int preambleEnd;final ArrayList<Turn> turns=new ArrayList<>();final List<String> speakers=new ArrayList<>();
    Dialogue(String source){
        this.source=source;
        ArrayList<String> names=new ArrayList<>();ArrayList<Integer> starts=new ArrayList<>(),ends=new ArrayList<>();
        Matcher m=EXPLICIT.matcher(source);while(m.find()){names.add(m.group(1).trim());starts.add(m.start());ends.add(m.end());}
        ArrayList<String> conventional=new ArrayList<>();ArrayList<Integer> conventionalStart=new ArrayList<>(),conventionalEnd=new ArrayList<>();
        m=SIMPLE.matcher(source);while(m.find()){conventional.add(m.group(1).trim());conventionalStart.add(m.start());conventionalEnd.add(m.end());}
        HashSet<String> unique=new HashSet<>();for(String n:conventional)unique.add(n.toLowerCase(Locale.ROOT));
        // Preserve conventional speakers when the user inserts an explicit tag into an imported dialogue.
        if(unique.size()>=2||(!names.isEmpty()&&unique.size()==1&&names.stream().anyMatch(n->unique.contains(n.toLowerCase(Locale.ROOT))))){
            for(int i=0;i<conventional.size();i++){int start=conventionalStart.get(i);int j=0;while(j<starts.size()&&starts.get(j)<start)j++;names.add(j,conventional.get(i));starts.add(j,start);ends.add(j,conventionalEnd.get(i));}
        }
        preambleEnd=starts.isEmpty()?0:starts.get(0);
        for(int i=0;i<names.size();i++){
            String n=names.get(i);for(String already:speakers)if(already.equalsIgnoreCase(n)){n=already;break;}
            if(!speakers.contains(n))speakers.add(n);
            int end=i+1<names.size()?starts.get(i+1):source.length();int start=ends.get(i);
            while(start<end&&Character.isWhitespace(source.charAt(start)))start++;
            while(end>start&&Character.isWhitespace(source.charAt(end-1)))end--;
            turns.add(new Turn(n,start,end,starts.get(i)));
        }
    }
    interface Output {void source(int start,int end);void text(String text);default void speaker(String name){} }
    void render(String role,boolean context,Output out){render(role,context,false,out);}
    void render(String role,boolean context,boolean speak,Output out){
        render(role,context,speak,SpokenParts.LEGACY,"[]",out);
    }
    void render(String role,boolean context,boolean speak,int mode,String excluded,Output out){
        if(turns.isEmpty()){out.source(0,source.length());return;}
        boolean assigned=mode==SpokenParts.ALL||mode==SpokenParts.SPECIFIC;
        boolean all=assigned||role==null||role.isEmpty()||!speakers.contains(role);
        // Unassigned opening text is always human-readable, never synthesized.
        if(preambleEnd>0&&!source.substring(0,preambleEnd).trim().isEmpty()){out.source(0,preambleEnd);out.text("\n\n");}
        boolean otherSinceOwn=false, wroteOwn=false;
        for(Turn turn:turns){
            out.speaker(turn.name);
            boolean auto=assigned?SpokenParts.speaks(mode,excluded,turn.name):mode==SpokenParts.LEGACY&&speak&&!all&&!turn.name.equals(role);
            if(!auto&&(all||turn.name.equals(role))){
                if(!all&&context&&!speak&&otherSinceOwn){out.text("[PAUSE]\n");otherSinceOwn=false;}
                if(all)out.text("[CUE: "+safe(turn.name)+"]\n");
                out.source(turn.start,turn.end);out.text("\n\n");wroteOwn=true;
            }else if(context||auto){
                String speech=ScriptTokens.CUE.matcher(source.substring(turn.start,turn.end)).replaceAll("").replaceAll("\\s+"," ").trim();
                String label=auto?speech:turn.name+": "+speech;
                for(int i=0;i<label.length();){int end=Math.min(label.length(),i+90);if(end<label.length()){int space=label.lastIndexOf(' ',end);if(space>i)end=space;}out.text((auto?"[SAY: "+safe(turn.name).replace("|"," ")+"|":"[CUE: ")+safe(label.substring(i,end).trim())+"]\n");i=end;while(i<label.length()&&label.charAt(i)==' ')i++;}
                out.text("\n");otherSinceOwn=true;
            }
        }
        if(!wroteOwn&&!all)out.text("");
    }
    static String safe(String s){return s.replace('[','(').replace(']',')').replace('\n',' ').replace('\r',' ');}
    String plain(String role,boolean context){StringBuilder b=new StringBuilder();render(role,context,new Output(){public void source(int s,int e){b.append(source,s,e);}public void text(String t){b.append(t);}});return b.toString();}
}

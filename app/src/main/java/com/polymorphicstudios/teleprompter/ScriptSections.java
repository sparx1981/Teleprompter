package com.polymorphicstudios.teleprompter;
import java.util.*;
import java.util.regex.*;
final class ScriptSections {
    static final class Section {final int start;final String text,label;Section(int start,String text,int n){this.start=start;this.text=text;String line=text.trim().replaceAll("\\s+"," ");label=n+". "+(line.length()>68?line.substring(0,65)+"…":line);}}
    static List<Section> list(String text,String query){List<Section> out=new ArrayList<>();Matcher m=Pattern.compile("(?m)\\S[\\s\\S]*?(?=\\n\\s*\\n|\\z)").matcher(text);int n=0;String q=query.toLowerCase(Locale.ROOT);while(m.find()){Section s=new Section(m.start(),m.group(),++n);if(s.text.toLowerCase(Locale.ROOT).contains(q))out.add(s);}return out;}
}

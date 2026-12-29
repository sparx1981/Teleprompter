package com.polymorphicstudios.teleprompter;

import android.graphics.Typeface;
import android.text.*;
import android.text.style.*;
import org.json.*;
import java.util.*;

final class RichText {
    static final String[] TOOLS={"Bold","Italic","Underline","Highlight","Amber","Mint","Heading","Clear"};
    static final int GOLD=0xffffcf75, MINT=0xff83e8ca, HIGHLIGHT=0xff675018;
    static String kind(Object span){
        if(span instanceof StyleSpan){int style=((StyleSpan)span).getStyle();return style==Typeface.BOLD?"bold":style==Typeface.ITALIC?"italic":style==Typeface.BOLD_ITALIC?"bolditalic":null;}
        if(span instanceof UnderlineSpan)return "underline";
        if(span instanceof BackgroundColorSpan&&((BackgroundColorSpan)span).getBackgroundColor()==HIGHLIGHT)return "highlight";
        if(span instanceof ForegroundColorSpan){int c=((ForegroundColorSpan)span).getForegroundColor();return c==GOLD?"amber":c==MINT?"mint":null;}
        if(span instanceof RelativeSizeSpan&&Math.abs(((RelativeSizeSpan)span).getSizeChange()-1.3f)<.01f)return "heading";
        return null;
    }
    static Object span(String type){
        switch(type){case "bold":return new StyleSpan(Typeface.BOLD);case "italic":return new StyleSpan(Typeface.ITALIC);case "bolditalic":return new StyleSpan(Typeface.BOLD_ITALIC);case "underline":return new UnderlineSpan();case "highlight":return new BackgroundColorSpan(HIGHLIGHT);case "amber":return new ForegroundColorSpan(GOLD);case "mint":return new ForegroundColorSpan(MINT);case "heading":return new RelativeSizeSpan(1.3f);default:return null;}
    }
    static SpannableStringBuilder render(String text,String styles,boolean cues){
        SpannableStringBuilder b=new SpannableStringBuilder(text);
        try{JSONArray array=new JSONArray(styles);for(int i=0;i<Math.min(array.length(),10000);i++){JSONObject o=array.getJSONObject(i);int start=o.optInt("start",-1),end=o.optInt("end",-1);Object span=span(o.optString("type"));if(span!=null&&start>=0&&end>start&&end<=b.length())b.setSpan(span,start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);}}catch(Exception ignored){}
        if(cues){for(ScriptTokens.Cue cue:new ScriptTokens(text).cues){
            b.setSpan(new BackgroundColorSpan(0xff303762),cue.start,cue.end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            b.setSpan(new ForegroundColorSpan(0xffd9dbff),cue.start,cue.end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            b.setSpan(new RelativeSizeSpan(.75f),cue.start,cue.end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }}
        return b;
    }
    static CharSequence renderPrompt(Script s){
        SpannableStringBuilder b=render(s.text,s.styles,true);
        java.util.List<ScriptTokens.Cue> cues=new ScriptTokens(s.text).cues;
        for(SpeakerColors.Range range:s.speakerRanges){
            if(range.start<0||range.end>b.length()||range.start>=range.end)continue;
            int fg=SpeakerColors.enabled(s.speakerColors,range.name)?SpeakerColors.color(s,range.speaker):SpeakerColors.foreground(s.color);
            // Keep the stage cues distinct, but let speaker labels follow the selected theme.
            boolean cuePart=false;for(ScriptTokens.Cue cue:cues)if(range.start>=cue.start&&range.end<=cue.end&&(cue.seconds==-1||cue.seconds==-2)){cuePart=true;break;}
            if(range.name||cuePart||SpeakerColors.enabled(s.speakerColors,false)){
                for(ForegroundColorSpan span:b.getSpans(range.start,range.end,ForegroundColorSpan.class)){
                    int lo=b.getSpanStart(span),hi=b.getSpanEnd(span);int old=span.getForegroundColor();b.removeSpan(span);
                    if(lo<range.start)b.setSpan(new ForegroundColorSpan(old),lo,range.start,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    if(hi>range.end)b.setSpan(new ForegroundColorSpan(old),range.end,hi,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                b.setSpan(new ForegroundColorSpan(fg),range.start,range.end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            if(range.name)for(BackgroundColorSpan span:b.getSpans(range.start,range.end,BackgroundColorSpan.class)){
                if(span.getBackgroundColor()==0xff303762)b.removeSpan(span);
            }
        }
        return b;
    }
    // The semantic colours remain unchanged in the saved script; the light editor draws darker ink.
    static final class EditorInk extends ForegroundColorSpan {
        final int visible;EditorInk(int stored,int visible){super(stored);this.visible=visible;}
        @Override public void updateDrawState(TextPaint paint){paint.setColor(visible);}
    }
    static final class EditorHighlight extends BackgroundColorSpan {
        EditorHighlight(){super(HIGHLIGHT);}
        @Override public void updateDrawState(TextPaint paint){paint.bgColor=0xffffe3a7;}
    }
    static final class EditorTag extends CharacterStyle {
        final int color; EditorTag(int color){this.color=color;}
        public void updateDrawState(TextPaint paint){paint.bgColor=color;paint.setColor(0xfff4f5ff);}
    }
    static void editorTags(Spannable text){
        if(MainActivity.palette.light){
            for(ForegroundColorSpan span:text.getSpans(0,text.length(),ForegroundColorSpan.class)){String k=kind(span);if(span instanceof EditorInk||k==null)continue;int a=text.getSpanStart(span),b=text.getSpanEnd(span),flags=text.getSpanFlags(span);text.removeSpan(span);text.setSpan(new EditorInk(span.getForegroundColor(),k.equals("mint")?0xff17664f:0xff80530c),a,b,flags);}
            for(BackgroundColorSpan span:text.getSpans(0,text.length(),BackgroundColorSpan.class)){if(span instanceof EditorHighlight||span.getBackgroundColor()!=HIGHLIGHT)continue;int a=text.getSpanStart(span),b=text.getSpanEnd(span),flags=text.getSpanFlags(span);text.removeSpan(span);text.setSpan(new EditorHighlight(),a,b,flags);}
        }
        for(EditorTag tag:text.getSpans(0,text.length(),EditorTag.class))text.removeSpan(tag);
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?im)\\[(?:SPEAKER|CUE):[^\\]\\r\\n]+\\]|^\\p{L}[\\p{L} .'-]{0,39}:").matcher(text);
        while(m.find()){int color=0xff343b70;String tag=m.group();if(tag.toUpperCase(Locale.ROOT).contains("SPEAKER")||!tag.startsWith("["))color=Math.floorMod(tag.toLowerCase(Locale.ROOT).hashCode(),2)==0?0xff634139:0xff343b70;text.setSpan(new EditorTag(color),m.start(),m.end(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);}
    }
    static Script presentation(Script original,boolean fixed){
        try{
            Script s=Script.from(original.json());s.colorCast.addAll(original.cast());Dialogue dialogue=new Dialogue(original.text);
            if(!dialogue.turns.isEmpty()){
                SpannableStringBuilder source=render(original.text,original.styles,false), result=new SpannableStringBuilder();
                dialogue.render(fixed&&original.spokenMode>0?"":original.practiceRole,original.partnerCues,original.spokenMode==SpokenParts.LEGACY&&original.partnerSpeak&&!fixed,fixed?(original.spokenMode==SpokenParts.LEGACY?SpokenParts.LEGACY:SpokenParts.NONE):original.spokenMode,original.spokenExclusions,new Dialogue.Output(){
                    String name="";
                    public void speaker(String n){name=n;}
                    public void source(int a,int b){
                        int start=result.length();result.append(source,a,b);
                        if(!name.isEmpty()){
                            int cursor=start;
                            for(ScriptTokens.Cue cue:new ScriptTokens(source.subSequence(a,b).toString()).cues){
                                if(start+cue.start>cursor)s.speakerRanges.add(new SpeakerColors.Range(cursor,start+cue.start,name,false));
                                cursor=start+cue.end;
                            }
                            if(cursor<result.length())s.speakerRanges.add(new SpeakerColors.Range(cursor,result.length(),name,false));
                        }
                    }
                    public void text(String text){
                        int start=result.length();result.append(text);
                        if(name.isEmpty()||!(text.startsWith("[CUE: ")||text.startsWith("[SAY: ")))return;
                        int end=text.indexOf(']');if(end<0)return;
                        int split=text.startsWith("[SAY: ")?text.indexOf('|'):text.indexOf(": ",6);
                        if(split<0||split>end)split=end;
                        // Apply the selected theme to the whole context/speech cue, with independent name and dialogue colours.
                        s.speakerRanges.add(new SpeakerColors.Range(start,start+split+(split==end?1:0),name,true));
                        if(split<end)s.speakerRanges.add(new SpeakerColors.Range(start+split,start+end+1,name,false));
                    }
                });
                s.text=result.toString();s.styles=serialize(result);
            }
            if(fixed){s.speechMode=0;s.voice=false;}return s;
        }catch(Exception e){return original;}
    }
    static String serialize(Spanned text){
        JSONArray array=new JSONArray();ArrayList<JSONObject> values=new ArrayList<>();
        for(Object o:text.getSpans(0,text.length(),Object.class)){
            String type=kind(o);int start=text.getSpanStart(o),end=text.getSpanEnd(o);
            if(type==null||start<0||end<=start)continue;
            try{values.add(new JSONObject().put("type",type).put("start",start).put("end",end));}catch(Exception ignored){}
        }
        values.sort((a,b)->{int c=Integer.compare(a.optInt("start"),b.optInt("start"));if(c==0)c=Integer.compare(a.optInt("end"),b.optInt("end"));if(c==0)c=a.optString("type").compareTo(b.optString("type"));return c;});
        for(JSONObject v:values)array.put(v);return array.toString();
    }
    static void toggle(Spannable text,int lo,int hi,String type){
        if(lo>=hi)return;
        boolean clear=type.equals("clear"),covered=false;
        for(Object o:text.getSpans(lo,hi,Object.class)){
            String k=kind(o);if(k==null)continue;
            if(k.equals(type)&&text.getSpanStart(o)<=lo&&text.getSpanEnd(o)>=hi)covered=true;
            if(!clear&&!k.equals(type)&&!( (type.equals("amber")||type.equals("mint"))&&(k.equals("amber")||k.equals("mint"))))continue;
            int s=text.getSpanStart(o),e=text.getSpanEnd(o);text.removeSpan(o);
            if(s<lo)text.setSpan(span(k),s,lo,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if(e>hi)text.setSpan(span(k),hi,e,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        if(!clear&&!covered){Object o=span(type);if(o!=null)text.setSpan(o,lo,hi,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);}
    }
}

package com.polymorphicstudios.teleprompter;
import java.util.*;

/** Monotonic, bounded alignment of cumulative streaming hypotheses. Never jump on one distant word. */
final class SpeechMatcher {
    private final List<ScriptTokens.Word> script;
    private int cursor;
    private List<String> previous=Collections.emptyList();
    private int consumed=0;private final ArrayList<Integer> recentlyMatched=new ArrayList<>();
    List<Integer> recentMatches(){return new ArrayList<>(recentlyMatched);}
    SpeechMatcher(ScriptTokens tokens,int cursor){script=tokens.words;reset(cursor);}
    void reset(int position){cursor=Math.max(0,Math.min(script.size(),position));previous=Collections.emptyList();consumed=0;}
    int position(){return cursor;}
    int accept(String hypothesis,boolean finalResult){
        int before=cursor;recentlyMatched.clear();List<String> spoken=ScriptTokens.spoken(hypothesis);
        // Vosk partials are cumulative within an utterance. Ignore recognised text already acted upon.
        int common=0;while(common<previous.size()&&common<spoken.size()&&previous.get(common).equals(spoken.get(common)))common++;
        if(common<consumed) {
            // A revision of an already-consumed prefix must not re-advance repeated words.
            consumed=Math.min(consumed,spoken.size());
        }
        int i=Math.min(consumed,spoken.size());
        while(i<spoken.size()&&cursor<script.size()){
            String word=spoken.get(i);
            if(matches(script.get(cursor).value,word)){
                recentlyMatched.add(cursor);cursor++;i++;consumed=i;continue;
            }
            // A matching pair permits skipping a few misrecognised or omitted words.
            int found=-1;
            if(i+1<spoken.size())for(int j=cursor+1;j<Math.min(script.size()-1,cursor+9);j++){
                if(matches(script.get(j).value,word)&&matches(script.get(j+1).value,spoken.get(i+1))){found=j;break;}
            }
            if(found>=0){recentlyMatched.add(found);recentlyMatched.add(found+1);cursor=found+2;i+=2;consumed=i;continue;}
            // Keep the last unmatched partial token for a possible pair on the next update.
            if(i+1==spoken.size()&&!finalResult)break;
            i++;consumed=i;
        }
        // Only a unique exact five-word final phrase may recover from a larger skipped passage.
        if(finalResult&&cursor==before&&spoken.size()>=5){
            List<String> phrase=spoken.subList(spoken.size()-5,spoken.size());int candidate=-1,count=0;
            if(new HashSet<>(phrase).size()>=4)for(int j=cursor;j<=Math.min(script.size()-5,cursor+100);j++){
                boolean exact=true;for(int k=0;k<5;k++)if(!script.get(j+k).value.equals(phrase.get(k))){exact=false;break;}
                if(exact){candidate=j;count++;}
            }
            if(count==1&&candidate>=cursor+9){for(int k=0;k<5;k++)recentlyMatched.add(candidate+k);cursor=candidate+5;}
        }
        previous=spoken;
        if(finalResult){previous=Collections.emptyList();consumed=0;}
        return cursor;
    }
    private static boolean matches(String a,String b){
        if(a.equals(b))return true;
        // Minor ASR spelling variation on long words, without allowing short common-word drift.
        if(a.length()<6||b.length()<6||Math.abs(a.length()-b.length())>1)return false;
        int i=0,j=0,edits=0;
        while(i<a.length()&&j<b.length()){
            if(a.charAt(i)==b.charAt(j)){i++;j++;continue;}
            if(++edits>1)return false;
            if(a.length()>b.length())i++;else if(b.length()>a.length())j++;else{i++;j++;}
        }
        return edits+(a.length()-i)+(b.length()-j)<=1;
    }
}

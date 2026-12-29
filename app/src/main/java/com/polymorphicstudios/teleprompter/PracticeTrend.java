package com.polymorphicstudios.teleprompter;

import java.util.*;
import org.json.*;

/** Only like-for-like completed word-follow sessions can be compared. */
final class PracticeTrend {
    static boolean eligible(JSONObject o,String revision,int memory){
        return o!=null&&o.optString("revision").equals(revision)&&o.optInt("memory")==memory&&o.optInt("mode")==2&&!o.optBoolean("fallback")&&!o.optBoolean("partialStart")&&o.optBoolean("complete")&&o.optLong("readerMs")>=1000&&o.optInt("matched")>0;
    }
    static int rate(JSONObject o){return (int)Math.round(o.optInt("matched")*60000.0/Math.max(1,o.optLong("readerMs")));}
    static List<Integer> rates(JSONArray history,String revision,int memory){
        ArrayList<Integer> values=new ArrayList<>();
        for(int i=history.length()-1;i>=0;i--){JSONObject o=history.optJSONObject(i);if(eligible(o,revision,memory))values.add(rate(o));}
        return values.size()>8?new ArrayList<>(values.subList(values.size()-8,values.size())):values;
    }
}

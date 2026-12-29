package com.polymorphicstudios.teleprompter;
import org.json.*;
final class TakeHistory {
    static JSONArray records(Script s){JSONArray out;try{out=new JSONArray(s.takeHistory);}catch(Exception e){out=new JSONArray();}if(out.length()==0&&!s.lastTake.isEmpty()){try{out.put(new JSONObject().put("uri",s.lastTake).put("name",s.lastTakeName).put("time",0));}catch(Exception ignored){}}return out;}
    static void add(Script s,String uri,String name,long time){JSONArray old=records(s),out=new JSONArray();try{out.put(new JSONObject().put("uri",uri).put("name",name).put("time",time));for(int i=0;i<old.length();i++){JSONObject o=old.optJSONObject(i);if(o!=null&&!uri.equals(o.optString("uri")))out.put(o);}update(s,out);}catch(Exception ignored){}}
    static void update(Script s,JSONArray out){s.takeHistory=out.toString();JSONObject first=out.optJSONObject(0);s.lastTake=first==null?"":first.optString("uri");s.lastTakeName=first==null?"":first.optString("name");}
}

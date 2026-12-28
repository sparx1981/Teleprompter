package com.polymorphicstudios.teleprompter;
import android.app.*;
import android.widget.*;
import org.json.*;
import java.text.DateFormat;
import java.util.Date;

/** Read-only dashboard with observed measures and script revision markers. */
final class RehearsalHistory {
    static String duration(long ms){return Script.duration(Math.max(0,ms)/1000);}
    static String details(JSONObject o){
        int total=o.optInt("total"),matched=o.optInt("matched"),traversed=o.optInt("traversed");
        String text="Active reader time: "+duration(o.optLong("activeMs"))+"\nReading time: "+duration(o.optLong("readerMs"))+"\nPartner / cue time: "+duration(o.optLong("cueMs"))+"\nPause actions: "+o.optInt("pauses")+"\nFinal script position: "+o.optInt("position")+"%";
        if(o.optInt("mode")==2){text+="\nDistinct matched words: "+matched+" of "+total+"\n"+RehearsalMetrics.rate(o)+"\nWaiting for matches: "+duration(o.optLong("waitingMs"));}
        if(o.optInt("mode")!=2||o.optBoolean("fallback"))text+="\nWords scrolled (not verified speech): "+traversed+" of "+total;
        if(o.optInt("mode")==1)text+="\nDetected silence: "+duration(o.optLong("silenceMs"));
        if(o.optInt("memory")>0)text+="\nReveal hints: "+o.optInt("hints");
        return text+"\nCompleted passes: "+o.optInt("passes");
    }
    static void show(MainActivity a,Script s,Runnable back){
        a.stopSession();a.saveEditor();a.current=s;a.base("analytics");a.analyticsBack=back;
        LinearLayout top=a.row();top.addView(a.quietButton("Back",back));a.gap(top,8);a.weighted(top,a.heading("Rehearsal insights",23));a.add(a.root,top,-2);a.gap(a.root,8);a.add(a.root,a.text(s.title+" · stored on this device",13,MainActivity.MUTED),-2);
        ScrollView scroll=new ScrollView(a);LinearLayout body=a.col();scroll.addView(body);a.root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));JSONArray history=RehearsalMetrics.records(s.rehearsalHistory);
        a.sectionHeading(body,"Practice history");if(history.length()==0){a.add(body,a.text("No measured rehearsal yet. Start a rehearsal or memorisation practice to collect local timing and progress observations.",15,MainActivity.MUTED),-2);}
        else{
            long active=0;int complete=0;for(int i=0;i<history.length();i++){JSONObject o=history.optJSONObject(i);if(o!=null){active+=o.optLong("activeMs");complete+=o.optInt("passes");}}
            a.add(body,a.heading(history.length()+" sessions · "+duration(active)+" active",20),-2);a.add(body,a.text(complete+" completed passes in stored history",13,MainActivity.MUTED),-2);a.gap(body,12);
            for(int i=0;i<history.length();i++){JSONObject o=history.optJSONObject(i);if(o==null)continue;LinearLayout card=a.col();card.setPadding(a.d(14),a.d(12),a.d(14),a.d(12));card.setBackground(a.outlined(MainActivity.PANEL));a.add(card,a.heading(DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT).format(new Date(o.optLong("started"))),16),-2);a.add(card,a.text(RehearsalMetrics.mode(o)+" · "+(o.optBoolean("complete")?"Completed":"Partial")+(o.optString("revision").equals(LinkedRevision.hash(s.text))?"":" · Earlier script revision"),13,MainActivity.MINT),-2);a.gap(card,8);a.add(card,a.text(details(o),14,MainActivity.INK),-2);a.add(body,card,-2);a.gap(body,10);}
        }
        a.add(body,a.text("These are observed reader and recognition statistics, not a fluency or pronunciation score. Fixed pace cannot establish what was spoken. Waiting for a recognition match is not necessarily silence.",13,MainActivity.MUTED),-2);a.gap(body,12);
        if(history.length()>0)a.add(body,a.quietButton("Clear rehearsal insights",()->new AlertDialog.Builder(a).setTitle("Clear local rehearsal insights?").setMessage("This removes measured sessions, not your script, recording or reading positions.").setNegativeButton("Cancel",null).setPositiveButton("Clear",(d,w)->{s.rehearsalHistory="[]";a.save();show(a,s,back);}).show()),-2);
        a.add(a.root,a.button("Rehearse",true,()->a.openReader(s,false)),-2);
    }
}

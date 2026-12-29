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
        a.stopSession();a.saveEditor();a.current=s;
        LinearLayout body=a.pageBody("analytics","Rehearsal insights",s.title+" · stored on this device",back);a.analyticsBack=back;
        JSONArray history=RehearsalMetrics.records(s.rehearsalHistory);
        String revision=LinkedRevision.hash(s.text);
        if(history.length()==0){
            a.add(body,a.heading("Your practice starts here",21),-2);a.gap(body,8);
            a.add(body,a.text("Practise reading or memorising to measure progress, time and recognised words. Your results stay on this device.",15,MainActivity.MUTED),-2);
        }else{
            long active=0;int completed=0;for(int i=0;i<history.length();i++){JSONObject o=history.optJSONObject(i);if(o!=null){active+=o.optLong("activeMs");completed+=o.optInt("passes");}}
            JSONObject latest=history.optJSONObject(0);
            a.add(body,a.heading(history.length()+" measured sessions",23),-2);a.gap(body,4);
            a.add(body,a.text(duration(active)+" active time · "+completed+" completed passes",14,MainActivity.MUTED),-2);
            if(latest!=null){a.sectionHeading(body,"Latest session");LinearLayout summary=a.col();summary.setPadding(a.d(16),a.d(14),a.d(16),a.d(14));summary.setBackground(a.outlined(MainActivity.PANEL));
                a.add(summary,a.text(RehearsalMetrics.mode(latest),13,MainActivity.MUTED),-2);a.gap(summary,8);
                a.add(summary,a.heading(latest.optInt("position")+"% final script position",24),-2);
                a.add(summary,a.text(duration(latest.optLong("activeMs"))+" active · "+latest.optInt("pauses")+" pauses"+(latest.optBoolean("complete")?" · Completed":" · Partial"),14,MainActivity.INK),-2);
                if(latest.optInt("mode")==2&&!latest.optBoolean("fallback")&&latest.optLong("readerMs")>=1000){a.gap(summary,8);a.add(summary,a.heading(PracticeTrend.rate(latest)+" matched words/min",20),-2);a.add(summary,a.text("Includes pauses · not a speech accuracy score",12,MainActivity.MUTED),-2);}
                a.add(body,summary,-2);
                a.sectionHeading(body,"Suggested next practice");
                String next=!latest.optString("revision").equals(revision)?"Practise the current revision for a fresh baseline.":latest.optBoolean("fallback")?"Test the microphone before repeating word-follow practice.":latest.optInt("memory")>0&&latest.optInt("hints")>0?"Repeat this memorisation level before increasing the challenge.":!latest.optBoolean("complete")?"Return to practice and try a complete pass, or resume from your saved position.":latest.optInt("mode")==2&&latest.optLong("waitingMs")>latest.optLong("readerMs")/3?"Repeat with a comfortable pace. Waiting for matches may reflect pauses or recognition difficulty.":"Try another complete pass at your preferred pace, or use memorisation to build confidence.";
                a.add(body,a.text(next,14,MainActivity.INK),-2);a.add(body,a.quietButton("Choose next practice",back),-2);
                java.util.List<Integer> values=PracticeTrend.rates(history,revision,latest.optInt("memory"));
                a.sectionHeading(body,"Reading pace over time");
                if(values.size()>=2){a.add(body,new PracticeChart(a,values,MainActivity.palette),156);a.add(body,a.text("Matched words/min · completed word-follow sessions on this revision and memorisation level",13,MainActivity.MUTED),-2);}
                else a.add(body,a.text("Complete at least two comparable word-follow sessions on this script version and memorisation level to see a trend.",14,MainActivity.MUTED),-2);
            }
            a.sectionHeading(body,"Practice history");
            for(int i=0;i<history.length();i++){JSONObject o=history.optJSONObject(i);if(o==null)continue;
                LinearLayout card=a.col();card.setPadding(a.d(14),a.d(10),a.d(14),a.d(10));card.setBackground(a.outlined(MainActivity.PANEL));
                a.add(card,a.heading(DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT).format(new Date(o.optLong("started"))),16),-2);
                a.add(card,a.text(RehearsalMetrics.mode(o)+" · "+(o.optBoolean("complete")?"Completed":"Partial")+(o.optString("revision").equals(revision)?"":" · Earlier script revision"),13,MainActivity.MUTED),-2);
                a.add(card,a.text(duration(o.optLong("activeMs"))+" active · "+o.optInt("position")+"% final position",13,MainActivity.INK),-2);
                TextView detail=a.text(details(o),14,MainActivity.INK);detail.setVisibility(android.view.View.GONE);
                TextView expand=a.quietButton("Show session details",()->{});expand.setOnClickListener(v->{boolean show=detail.getVisibility()!=android.view.View.VISIBLE;detail.setVisibility(show?android.view.View.VISIBLE:android.view.View.GONE);expand.setText(show?"Hide session details":"Show session details");});a.add(card,expand,-2);a.add(card,detail,-2);
                a.add(body,card,-2);a.gap(body,8);}
        }
        a.gap(body,12);a.add(body,a.text("These are reader and recognition observations, not fluency or pronunciation scores. Fixed pace cannot establish what was spoken. Waiting for a match is not necessarily silence.",13,MainActivity.MUTED),-2);
        if(history.length()>0)a.add(body,a.quietButton("Clear rehearsal insights",()->new AlertDialog.Builder(a).setTitle("Clear local rehearsal insights?").setMessage("This removes measured sessions, not your script, recording or reading positions.").setNegativeButton("Cancel",null).setPositiveButton("Clear",(d,w)->{s.rehearsalHistory="[]";a.save();show(a,s,back);}).show()),-2);
        a.add(a.root,a.button("Practise again",true,()->{a.practiceOrigin=true;a.startFreshRehearsal(s);}),-2);
    }
}

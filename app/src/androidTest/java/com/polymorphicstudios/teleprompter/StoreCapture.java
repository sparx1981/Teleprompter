package com.polymorphicstudios.teleprompter;
import android.app.*;
import android.content.*;
import android.graphics.Bitmap;
import android.os.*;
import java.io.*;
import org.json.*;

/** Captures genuine UI from a seeded demonstration library. Test APK only. */
public class StoreCapture extends Instrumentation {
    @Override public void onCreate(Bundle arguments){super.onCreate(arguments);start();}
    private MainActivity activity;
    private File dir;
    private void screen(String name,Runnable action) throws Exception {
        runOnMainSync(action);waitForIdleSync();Thread.sleep(850);
        if(name.equals("02-voice-follow")||name.equals("04-memorise")){
            long deadline=SystemClock.elapsedRealtime()+90000;
            boolean[] ready={false};
            while(SystemClock.elapsedRealtime()<deadline){
                runOnMainSync(()->ready[0]=activity.prompt!=null&&activity.prompt.ready);
                if(ready[0])break;
                Thread.sleep(500);
            }
            if(!ready[0])throw new IOException("Reader did not initialise: "+name);
            waitForIdleSync();Thread.sleep(500);
        }
        Bitmap b=getUiAutomation().takeScreenshot();
        if(b==null)throw new IOException("No screenshot for "+name);
        try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){if(!b.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("PNG failed");}
        b.recycle();
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context context=getTargetContext();
            Script keynote=new Script();keynote.title="Opening keynote";keynote.text="Every great presentation begins with a simple idea.\n\nSpeak naturally, connect with your audience, and let your message do the work.\n\nTake a breath. Make eye contact. Give each word room to land.";keynote.pinned=true;keynote.speechMode=2;keynote.wpm=145;keynote.size=30;keynote.focus=28;
            Script dialogue=new Script();dialogue.title="Panel discussion";dialogue.text="[SPEAKER: Alex]\nWhat makes a great presentation?\n\n[SPEAKER: Emma]\nClear ideas, a little practice, and the confidence to speak naturally.\n\n[SPEAKER: Alex]\nExactly. Let's begin with the story.";dialogue.spokenMode=SpokenParts.SPECIFIC;dialogue.spokenExclusions=SpokenParts.set("[]","Alex",false);dialogue.partnerVoices=new JSONObject().put("Emma",NeuralVoice.PREFIX+21).toString();
            Script lesson=new Script();lesson.title="Welcome address";lesson.text="Welcome everyone. Today we will explore new ideas together.\n\nThank you for being here.";lesson.pinned=false;
            JSONArray list=new JSONArray().put(keynote.json()).put(dialogue.json()).put(lesson.json());
            context.getSharedPreferences("MainActivity",0).edit().putBoolean("setupComplete",true).putBoolean("initialised",true).putBoolean("presentationCheck",false).putInt("appTheme",AppPalette.DARK).putString("scripts",list.toString()).commit();
            Intent i=new Intent(context,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity=(MainActivity)startActivitySync(i);waitForIdleSync();Thread.sleep(1800);
            Script a=activity.scripts.get(0),d=activity.scripts.get(1);
            dir=new File(context.getExternalFilesDir(null),"store-captures");if(!dir.exists()&&!dir.mkdirs())throw new IOException("Capture directory");
            screen("01-library",activity::library);
            screen("02-voice-follow",()->activity.reader(a,false,true));
            screen("03-rehearsal",()->activity.practice(d,activity::library));
            screen("04-memorise",()->{a.speechMode=0;activity.reader(a,false,false,50);});
            screen("05-appearance",()->{a.speechMode=2;activity.settings(a,activity::library);activity.settingsScreen.navigate(1);});
            screen("06-editor",()->activity.editor(d));
            screen("07-speakers",()->{activity.settings(d,activity::library);activity.settingsScreen.navigate(2);});
            screen("09-import",activity::importOptions);
            screen("07-speakers",()->{activity.settings(d,activity::library);activity.settingsScreen.navigate(2);});
            screen("08-studio-voices",()->VoicePicker.choose(activity,"Emma",NeuralVoice.PREFIX+21,key->{}));
            result.putString("stream","Captured nine screens.\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable e){result.putString("stream",android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,result);}
    }
}

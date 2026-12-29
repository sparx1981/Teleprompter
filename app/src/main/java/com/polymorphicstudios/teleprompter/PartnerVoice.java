package com.polymorphicstudios.teleprompter;

import android.content.Context;
import android.os.*;
import android.speech.tts.*;
import java.util.*;

final class PartnerVoice {
    private final Handler main=new Handler(Looper.getMainLooper());
    private TextToSpeech tts;
    final NeuralVoice neural; private final Context context;
    private boolean ready,failed,closed;
    private final ArrayList<Runnable> pending=new ArrayList<>(),readyObservers=new ArrayList<>();
    private Runnable completion, playbackStarted; private java.util.function.Consumer<String> failure;
    private String activeId="";
    PartnerVoice(Context context){
        this.context=context.getApplicationContext();neural=new NeuralVoice(context);
        tts=new TextToSpeech(context.getApplicationContext(),status->main.post(()->{
            if(closed)return;ready=status==TextToSpeech.SUCCESS;failed=!ready;
            if(ready)tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){public void onStart(String id){main.post(()->{if(id.equals(activeId)&&playbackStarted!=null)playbackStarted.run();});}public void onDone(String id){done(id);}public void onError(String id){fail(id,"Device voice could not read this line.");}});
            ArrayList<Runnable> callbacks=new ArrayList<>(pending);pending.clear();for(Runnable r:callbacks)r.run();ArrayList<Runnable> observers=new ArrayList<>(readyObservers);readyObservers.clear();for(Runnable r:observers)r.run();
        }));
    }
    void whenReady(Runnable r){if(ready||failed)r.run();else pending.add(r);}
    void observeReady(Runnable r){if(ready||failed)r.run();else readyObservers.add(r);}
    List<Voice> voices(){
        ArrayList<Voice> result=new ArrayList<>();if(!ready)return result;
        Set<Voice> all=tts.getVoices();if(all!=null)for(Voice v:all){
            if(!v.isNetworkConnectionRequired()&&v.getLocale().getLanguage().equals("en")&&(v.getFeatures()==null||!v.getFeatures().contains("notInstalled")))result.add(v);
        }
        result.sort((a,b)->{int quality=Integer.compare(b.getQuality(),a.getQuality());return quality!=0?quality:a.getName().compareTo(b.getName());});return result;
    }
    void speak(String text,String choice,String speaker,Runnable done,java.util.function.Consumer<String> error){
        if(NeuralVoice.isNeural(choice)||(choice.equals("auto")&&neural.available())){
            String key=NeuralVoice.choiceFor(choice,speaker);
            if(tts!=null)tts.stop();activeId="";completion=null;
            neural.speak(text,key,done,message->{android.widget.Toast.makeText(context,message+" · trying Android voice",android.widget.Toast.LENGTH_LONG).show();speakSystem(text,"auto",speaker,done,error);});return;
        }
        neural.stop();speakSystem(text,choice,speaker,done,error);
    }
    void preview(String choice,String speaker,Runnable done,java.util.function.Consumer<String> error){preview(choice,speaker,()->{},done,error);}
    void preview(String choice,String speaker,Runnable started,Runnable done,java.util.function.Consumer<String> error){
        stop();
        if(NeuralVoice.isNeural(choice)||choice.equals("auto"))neural.preview(NeuralVoice.choiceFor(choice,speaker),started,done,error);
        else speakSystem("Hello. I am your rehearsal partner. Speak naturally, and take your time.",choice,speaker,started,done,error);
    }
    static boolean automaticDeviceChoice(String choice){return Arrays.asList("auto","lower","higher").contains(choice);}
    static boolean deviceChoiceAvailable(String choice,Collection<String> voices){return automaticDeviceChoice(choice)?!voices.isEmpty():voices.contains(choice);}
    private void speakSystem(String text,String choice,String speaker,Runnable done,java.util.function.Consumer<String> error){speakSystem(text,choice,speaker,()->{},done,error);}
    private void speakSystem(String text,String choice,String speaker,Runnable started,Runnable done,java.util.function.Consumer<String> error){
        whenReady(()->{
            if(closed)return;List<Voice> options=voices();
            ArrayList<String> names=new ArrayList<>();for(Voice v:options)names.add(v.getName());
            if(!deviceChoiceAvailable(choice,names)){error.accept(automaticDeviceChoice(choice)?"No offline device voice available. Choose a Studio voice or install a device voice.":"The assigned device voice is no longer available. Choose a replacement voice.");return;}
            int best=options.get(0).getQuality(), top=1;while(top<options.size()&&options.get(top).getQuality()==best)top++;
            Voice selected=options.get(Math.floorMod(speaker.toLowerCase(Locale.ROOT).hashCode(),top));
            for(Voice v:options)if(v.getName().equals(choice)){selected=v;break;}
            if(tts.setVoice(selected)!=TextToSpeech.SUCCESS){error.accept("Device voice unavailable.");return;}
            tts.setSpeechRate(1f);tts.setPitch(choice.equals("lower")?.85f:choice.equals("higher")?1.15f:1f);
            activeId=UUID.randomUUID().toString();completion=done;failure=error;playbackStarted=started;
            if(tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,activeId)!=TextToSpeech.SUCCESS)fail(activeId,"Device voice could not start.");
        });
    }
    void fail(String id,String message){main.post(()->{if(id.equals(activeId)){java.util.function.Consumer<String> r=failure;failure=null;completion=null;activeId="";if(r!=null)r.accept(message);}});}
    void done(String id){main.post(()->{if(id.equals(activeId)){Runnable r=completion;completion=null;activeId="";if(r!=null)r.run();}});}
    void stop(){neural.stop();activeId="";completion=null;failure=null;playbackStarted=null;pending.clear();if(tts!=null)tts.stop();}
    void close(){closed=true;readyObservers.clear();stop();neural.close();if(tts!=null){tts.shutdown();tts=null;}}
}

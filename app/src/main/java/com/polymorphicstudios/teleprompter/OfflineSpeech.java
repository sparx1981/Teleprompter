package com.polymorphicstudios.teleprompter;

import android.content.Context;
import android.media.*;
import android.os.*;
import org.vosk.Model;
import org.vosk.Recognizer;
import org.json.JSONObject;
import java.io.*;
import java.util.zip.*;

final class OfflineSpeech {
    interface Listener {void status(String status,boolean error);void words(String text,boolean isFinal,int generation);}
    private final Context context; private final Listener listener; private final Handler main=new Handler(Looper.getMainLooper());
    private volatile boolean closed, listening; private volatile int generation;
    private volatile AudioRecord active;
    private final Thread worker;
    private final boolean external;private final java.util.concurrent.ArrayBlockingQueue<byte[]> feed=new java.util.concurrent.ArrayBlockingQueue<>(20);
    private static final String NAME="vosk-model-small-en-us-0.15";
    OfflineSpeech(Context c,Listener l){this(c,l,false);}
    OfflineSpeech(Context c,Listener l,boolean external){context=c.getApplicationContext();listener=l;this.external=external;worker=new Thread(this::run,"offline-speech");worker.start();}
    void feed(byte[] bytes){if(external&&listening&&!closed){if(!feed.offer(bytes)){feed.poll();feed.offer(bytes);}}}
    void listen(boolean value){if(listening!=value){listening=value;generation++;feed.clear();if(!value){AudioRecord r=active;if(r!=null)try{r.stop();}catch(Exception ignored){}}}}
    int generation(){return generation;}
    void reset(){generation++;feed.clear();}
    void close(){closed=true;listening=false;generation++;AudioRecord r=active;if(r!=null)try{r.stop();}catch(Exception ignored){}worker.interrupt();}
    void status(String s,boolean error){main.post(()->{if(!closed)listener.status(s,error);});}
    void run(){
        status("Preparing offline speech…",false);
        try(Model model=new Model(modelDirectory(context).getAbsolutePath());Recognizer recognizer=new Recognizer(model,16000f)){
            status("Offline speech ready",false);
            if(external){runExternal(recognizer);return;}
            int min=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
            if(min<=0)throw new IOException("Microphone unavailable");
            while(!closed){
                if(!listening){try{Thread.sleep(80);}catch(InterruptedException ignored){}continue;}
                int gen=generation;
                if(context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED)throw new SecurityException("Microphone permission revoked");
                AudioRecord audio=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min,8192));
                active=audio;
                try{
                    if(audio.getState()!=AudioRecord.STATE_INITIALIZED)throw new IOException("Microphone unavailable");
                    recognizer.reset();audio.startRecording();status("Listening offline",false);
                    byte[] buffer=new byte[3200];String last="";
                    while(!closed&&listening&&generation==gen){
                        int n=audio.read(buffer,0,buffer.length);
                        if(n<=0){if(closed||!listening||generation!=gen)break;throw new IOException("Could not read microphone audio");}
                        boolean end=recognizer.acceptWaveForm(buffer,n);
                        String result=new JSONObject(end?recognizer.getResult():recognizer.getPartialResult()).optString(end?"text":"partial");
                        if(end||!result.equals(last)){
                            last=end?"":result;final boolean f=end;final String words=result;
                            main.post(()->{if(!closed&&listening&&generation==gen)listener.words(words,f,gen);});
                        }
                    }
                }finally{active=null;try{audio.stop();}catch(Exception ignored){}audio.release();}
                if(!closed&&!listening)status("Offline speech ready",false);
            }
        }catch(Throwable e){if(!closed)status("Offline speech unavailable: "+(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage()),true);}
    }
    private void runExternal(Recognizer recognizer)throws Exception{
        int lastGeneration=-1;String last="";
        while(!closed){
            byte[] bytes=feed.poll(100,java.util.concurrent.TimeUnit.MILLISECONDS);if(bytes==null||!listening)continue;
            int gen=generation;if(gen!=lastGeneration){recognizer.reset();last="";lastGeneration=gen;}
            boolean end=recognizer.acceptWaveForm(bytes,bytes.length);String words=new JSONObject(end?recognizer.getResult():recognizer.getPartialResult()).optString(end?"text":"partial");
            if(end||!words.equals(last)){last=end?"":words;main.post(()->{if(!closed&&listening&&generation==gen)listener.words(words,end,gen);});}
        }
    }
    static synchronized File modelDirectory(Context c)throws IOException {
        File dir=new File(c.getFilesDir(),"speech-v1");File model=new File(dir,NAME);
        if(new File(dir,"ready").exists()&&new File(model,"am/final.mdl").isFile())return model;
        delete(dir);if(!dir.mkdirs()&&!dir.isDirectory())throw new IOException("Can't prepare local model");
        String base=dir.getCanonicalPath()+File.separator;long total=0;
        try(ZipInputStream zip=new ZipInputStream(c.getAssets().open("speech-model.zip"))){
            ZipEntry e;byte[] buffer=new byte[32768];
            while((e=zip.getNextEntry())!=null){
                File dest=new File(dir,e.getName());if(!dest.getCanonicalPath().startsWith(base))throw new IOException("Invalid model archive");
                if(e.isDirectory()){if(!dest.mkdirs()&&!dest.isDirectory())throw new IOException("Can't create model directory");continue;}
                File parent=dest.getParentFile();if(!parent.mkdirs()&&!parent.isDirectory())throw new IOException("Can't create model parent");
                try(OutputStream out=new FileOutputStream(dest)){int n;while((n=zip.read(buffer))!=-1){total+=n;if(total>100*1024*1024)throw new IOException("Model archive too large");out.write(buffer,0,n);}}
            }
            if(!new File(model,"am/final.mdl").isFile())throw new IOException("Incomplete speech model");
            if(!new File(dir,"ready").createNewFile())throw new IOException("Could not mark local model ready");
        }catch(IOException e){delete(dir);throw e;}
        return model;
    }
    static void delete(File f){File[] child=f.listFiles();if(child!=null)for(File x:child)delete(x);f.delete();}
}

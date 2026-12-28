package com.polymorphicstudios.teleprompter;
import android.media.*;
final class VoiceGate {
    volatile boolean active, speaking;
    private AudioRecord recorder; private Thread thread;
    boolean start(android.content.Context context){
        if(context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return false;
        try{
            int n=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
            if(n<=0)return false;
            recorder=new AudioRecord(MediaRecorder.AudioSource.MIC,16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(n,4096));
            if(recorder.getState()!=AudioRecord.STATE_INITIALIZED){recorder.release();recorder=null;return false;}
            recorder.startRecording();active=true;
            final AudioRecord r=recorder;
            thread=new Thread(()->{short[] b=new short[1024];long last=0;while(active){int len=r.read(b,0,b.length);if(len<=0)continue;double sum=0;for(int i=0;i<len;i++)sum+=(double)b[i]*b[i];if(Math.sqrt(sum/len)>480)last=android.os.SystemClock.elapsedRealtime();speaking=android.os.SystemClock.elapsedRealtime()-last<700;} },"voice-gate");
            thread.start();return true;
        }catch(Exception ex){stop();return false;}
    }
    void stop(){active=false;AudioRecord r=recorder;recorder=null;if(r!=null){try{r.stop();}catch(Exception ignored){}try{if(thread!=null)thread.join(400);}catch(InterruptedException ignored){}r.release();}speaking=false;}
}

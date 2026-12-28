package com.polymorphicstudios.teleprompter;

import android.content.Context;
import android.media.*;
import android.os.SystemClock;
import java.io.*;
import java.nio.*;
import java.util.function.Consumer;

/** A single microphone stream feeds both the recorded soundtrack and pacing. */
final class CaptureAudio {
    final File file;
    final int rate;
    final long offsetUs;
    volatile boolean speaking,active=true,failed;
    private final AudioRecord mic;
    private final Thread worker;
    CaptureAudio(Context context,File file,long videoStartNs,Consumer<byte[]> listen)throws Exception{
        if(context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED)throw new SecurityException("Microphone permission required");
        this.file=file;AudioRecord r=null;int sr=48000;
        for(int candidate:new int[]{48000,16000}){
            int minimum=AudioRecord.getMinBufferSize(candidate,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);if(minimum<=0)continue;
            AudioRecord temp=new AudioRecord(MediaRecorder.AudioSource.CAMCORDER,candidate,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(minimum,candidate/2));
            if(temp.getState()==AudioRecord.STATE_INITIALIZED){r=temp;sr=candidate;break;}temp.release();
        }
        if(r==null)throw new IOException("Microphone unavailable");
        mic=r;rate=sr;FileOutputStream raw;
        try{raw=new FileOutputStream(file);}catch(Exception e){mic.release();throw e;}
        try{mic.startRecording();}catch(Exception e){raw.close();mic.release();throw e;}
        offsetUs=Math.max(0,(System.nanoTime()-videoStartNs)/1000);
        worker=new Thread(()->{
            try(FileOutputStream out=raw){
                short[] buf=new short[rate/10];long last=0;ByteBuffer pcm=ByteBuffer.allocate(buf.length*2).order(ByteOrder.LITTLE_ENDIAN);
                while(active){
                    int n=mic.read(buf,0,buf.length);if(n<=0){if(active)failed=true;break;}
                    pcm.clear();double sum=0;for(int i=0;i<n;i++){pcm.putShort(buf[i]);sum+=(double)buf[i]*buf[i];}out.write(pcm.array(),0,n*2);
                    if(Math.sqrt(sum/n)>480)last=SystemClock.elapsedRealtime();
                    speaking=SystemClock.elapsedRealtime()-last<700;
                    if(listen!=null)listen.accept(downsample(buf,n,rate));
                }
            }catch(Exception e){failed=true;}finally{active=false;try{mic.stop();}catch(Exception ignored){}mic.release();}
        },"recording-microphone");
        worker.start();
    }
    static byte[] downsample(short[] buffer,int count,int rate){
        int step=rate/16000,frames=count/step;ByteBuffer out=ByteBuffer.allocate(frames*2).order(ByteOrder.LITTLE_ENDIAN);
        for(int i=0;i<frames;i++){int sum=0;for(int j=0;j<step;j++)sum+=buffer[i*step+j];out.putShort((short)(sum/step));}return out.array();
    }
    void stop(){active=false;try{mic.stop();}catch(Exception ignored){}try{worker.join(2000);}catch(InterruptedException e){Thread.currentThread().interrupt();}if(worker.isAlive())failed=true;}
    /** Encode PCM to AAC and multiplex with the video-only MP4. */
    static void mux(File video,File pcm,File result,int rate,long offsetUs)throws Exception{
        MediaExtractor extractor=new MediaExtractor();MediaCodec encoder=null;MediaMuxer mux=null;
        try(FileInputStream input=new FileInputStream(pcm)){
            extractor.setDataSource(video.getAbsolutePath());int track=-1;
            for(int i=0;i<extractor.getTrackCount();i++)if(extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).startsWith("video/")){track=i;break;}
            if(track<0||pcm.length()==0)throw new IOException("Missing video or microphone audio");
            MediaFormat vf=extractor.getTrackFormat(track);extractor.selectTrack(track);
            long duration=vf.containsKey(MediaFormat.KEY_DURATION)?vf.getLong(MediaFormat.KEY_DURATION):Long.MAX_VALUE;
            mux=new MediaMuxer(result.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            if(vf.containsKey(MediaFormat.KEY_ROTATION))mux.setOrientationHint(vf.getInteger(MediaFormat.KEY_ROTATION));
            int videoTrack=mux.addTrack(vf);
            MediaFormat af=MediaFormat.createAudioFormat("audio/mp4a-latm",rate,1);
            af.setInteger(MediaFormat.KEY_AAC_PROFILE,MediaCodecInfo.CodecProfileLevel.AACObjectLC);af.setInteger(MediaFormat.KEY_BIT_RATE,rate==48000?96000:48000);
            encoder=MediaCodec.createEncoderByType("audio/mp4a-latm");encoder.configure(af,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);encoder.start();
            boolean inputEnd=false,outputEnd=false,started=false;int audioTrack=-1;long frames=0;MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
            long maxFrames=duration==Long.MAX_VALUE?Long.MAX_VALUE:Math.max(0,(duration-offsetUs)*rate/1000000);
            while(!outputEnd){
                if(!inputEnd){int index=encoder.dequeueInputBuffer(10000);if(index>=0){
                    ByteBuffer b=encoder.getInputBuffer(index);b.clear();int limit=(int)Math.min(b.remaining()/2,Math.max(0,maxFrames-frames))*2;
                    byte[] data=new byte[Math.min(limit,8192)];int n=data.length==0?-1:input.read(data);if(n<=0){encoder.queueInputBuffer(index,0,0,frames*1000000/rate,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inputEnd=true;}
                    else{n-=n%2;b.put(data,0,n);encoder.queueInputBuffer(index,0,n,frames*1000000/rate,0);frames+=n/2;}
                }}
                int index=encoder.dequeueOutputBuffer(info,10000);
                if(index==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){audioTrack=mux.addTrack(encoder.getOutputFormat());mux.start();started=true;
                    // Each track is monotonic; interleaving is handled by MediaMuxer.
                    ByteBuffer v=ByteBuffer.allocateDirect(Math.max(4*1024*1024,vf.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)?vf.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE):0));MediaCodec.BufferInfo vi=new MediaCodec.BufferInfo();
                    while(true){v.clear();int n=extractor.readSampleData(v,0);if(n<0)break;vi.set(0,n,extractor.getSampleTime(),(extractor.getSampleFlags()&MediaExtractor.SAMPLE_FLAG_SYNC)!=0?MediaCodec.BUFFER_FLAG_KEY_FRAME:0);mux.writeSampleData(videoTrack,v,vi);extractor.advance();}
                }else if(index>=0){
                    if(started&&info.size>0&&(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){ByteBuffer out=encoder.getOutputBuffer(index);out.position(info.offset);out.limit(info.offset+info.size);info.presentationTimeUs=Math.max(0,info.presentationTimeUs+offsetUs);mux.writeSampleData(audioTrack,out,info);}
                    outputEnd=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;encoder.releaseOutputBuffer(index,false);
                }
            }
            if(!started||frames==0)throw new IOException("Audio encoding failed");mux.stop();
        }finally{extractor.release();if(encoder!=null){try{encoder.stop();}catch(Exception ignored){}encoder.release();}if(mux!=null)mux.release();}
    }
}

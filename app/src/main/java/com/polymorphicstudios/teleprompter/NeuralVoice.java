package com.polymorphicstudios.teleprompter;

import android.content.Context;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import com.k2fsa.sherpa.onnx.*;
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream;
import org.apache.commons.compress.archivers.tar.*;
import java.io.*;
import android.media.AudioAttributes;
import android.util.Base64;
import android.util.Log;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** Bundled Studio inference and immediate, genuine voice samples. */
final class NeuralVoice {
    static final String PREFIX="kokoro:", ASSET="studio-voice-pack.tar.bz2";
    static final int[] IDS={21,22,26,27,3,16,2,11};
    static final String[] NAMES={"Emma · Female · British","Isabella · Female · British","George · Male · British","Lewis · Male · British","Heart · Female · American","Michael · Male · American","Bella · Female · American","Adam · Male · American"};
    static final String[] FILES={"model.int8.onnx","voices.bin","tokens.txt","lexicon-gb-en.txt","lexicon-us-en.txt"};
    final Context context;final File pack,cache;final ExecutorService executor=Executors.newSingleThreadExecutor();
    final Handler main=new Handler(Looper.getMainLooper());volatile long generation;volatile boolean closed;
    private OfflineTts engine;private boolean british;private Set<String> words;private MediaPlayer player;
    NeuralVoice(Context context){this.context=context.getApplicationContext();pack=new File(context.getFilesDir(),"studio-voices-v1");cache=new File(context.getCacheDir(),"studio-audio");}
    boolean available(){return true;} // Required build asset; no network or separate user action.
    boolean installed(){if(!new File(pack,"verified").isFile())return false;for(String f:FILES)if(!new File(pack,f).isFile()||new File(pack,f).length()==0)return false;return true;}
    static boolean isNeural(String key){return key!=null&&key.startsWith(PREFIX);}
    static int id(String key){try{return Integer.parseInt(key.substring(PREFIX.length()));}catch(Exception e){return -1;}}
    static String label(String key){int id=id(key);for(int i=0;i<IDS.length;i++)if(IDS[i]==id)return "Studio HQ · "+NAMES[i];return "Studio voice";}
    private void ensurePack() throws IOException {
        if(installed())return;
        File temp=new File(context.getFilesDir(),"studio-install.part");
        try {
            OfflineSpeech.delete(temp);
            if(!temp.mkdirs()||temp.getUsableSpace()<165L*1024*1024)throw new IOException("Free at least 165 MB to prepare Studio voices.");
            Set<String> expected=new HashSet<>(Arrays.asList(FILES));
            try(TarArchiveInputStream tar=new TarArchiveInputStream(new BZip2CompressorInputStream(new BufferedInputStream(context.getAssets().open(ASSET))))){
                TarArchiveEntry entry;byte[] buffer=new byte[65536];long unpacked=0;
                while((entry=tar.getNextTarEntry())!=null){
                    if(closed)throw new IOException("Preparation cancelled");
                    String path=entry.getName(),name=path.substring(path.lastIndexOf('/')+1);
                    if(!entry.isFile()||!expected.remove(name))continue;
                    try(OutputStream out=new FileOutputStream(new File(temp,name))){int n;while((n=tar.read(buffer))!=-1){unpacked+=n;if(unpacked>280L*1024*1024)throw new IOException("Invalid voice pack");out.write(buffer,0,n);}}
                    if(expected.isEmpty())break;
                }
            }
            if(!expected.isEmpty()||!new File(temp,"verified").createNewFile())throw new IOException("Incomplete voice pack");
            OfflineSpeech.delete(pack);if(!temp.renameTo(pack))throw new IOException("Could not prepare voices");
            // Remove deprecated downloaded copy only once the bundled replacement is ready.
            OfflineSpeech.delete(new File(context.getFilesDir(),"kokoro-int8-v1"));
            OfflineSpeech.delete(new File(context.getCacheDir(),"kokoro-audio"));
        }finally{OfflineSpeech.delete(temp);}
    }
    void preview(String key,Runnable done,Consumer<String> error){preview(key,()->{},done,error);}
    void preview(String key,Runnable started,Runnable done,Consumer<String> error){
        stop();long g=generation;int sid=id(key);
        // Actual samples of the eight included voices. No model initialization or network needed.
        try{
            File file=new File(context.getCacheDir(),"studio-preview-"+sid+".mp3");
            try(InputStream in=new android.util.Base64InputStream(context.getAssets().open("studio-previews/"+sid+".b64"),Base64.DEFAULT);
                OutputStream out=new FileOutputStream(file)){byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);}
            play(file,g,started,done,error);
        }catch(Exception e){Log.e("StudioVoice","Preview failed",e);error.accept("Unable to play preview. Check media volume and try again.");}
    }
    private void play(File wav,long g,Runnable done,Consumer<String> error){play(wav,g,()->{},done,error);}
    private void play(File wav,long g,Runnable started,Runnable done,Consumer<String> error){
        if(g!=generation||closed)return;
        try{
            releasePlayer();MediaPlayer m=new MediaPlayer();player=m;
            m.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            m.setDataSource(wav.getPath());
            m.setOnPreparedListener(p->{if(player==m&&g==generation){m.start();started.run();}});
            m.setOnCompletionListener(p->{if(player==m){releasePlayer();done.run();}});
            m.setOnErrorListener((p,w,e)->{if(player==m){releasePlayer();error.accept("Could not play Studio voice. Check media volume.");}return true;});
            m.prepareAsync();
        }catch(Exception e){Log.e("StudioVoice","Playback failed",e);releasePlayer();error.accept("Could not play Studio voice.");}
    }
    void speak(String text,String key,Runnable done,Consumer<String> error){
        stop();final long g=generation;final int sid=id(key);
        if(!Arrays.stream(IDS).anyMatch(x->x==sid)){error.accept("Studio voice unavailable");return;}
        executor.execute(()->{
            try{
                if(closed||generation!=g)return;ensurePack();
                File wav=prepareWav(text,key,sid,g);
                main.post(()->play(wav,g,done,error));
            }catch(Throwable e){Log.e("StudioVoice","Synthesis failed",e);main.post(()->{if(generation==g&&!closed)error.accept(e instanceof IOException?e.getMessage():"Studio voice could not generate this line.");});}
        });
    }
    static String choiceFor(String choice,String speaker){
        return choice.equals("auto")?PREFIX+IDS[Math.floorMod(speaker.toLowerCase(Locale.ROOT).hashCode(),IDS.length)]:choice;
    }
    private File prepareWav(String text,String key,int sid,long g)throws Exception{
                ensurePack();cache.mkdirs();String hash=LinkedRevision.hash("2.0.4:"+key+":"+text);File wav=new File(cache,hash+".wav");
                if(!wav.isFile()){
                    boolean gb=sid>=20&&sid<=27;
                    if(engine==null||british!=gb){if(engine!=null)engine.release();engine=null;
                        OfflineTtsKokoroModelConfig k=new OfflineTtsKokoroModelConfig();k.setModel(new File(pack,FILES[0]).getPath());k.setVoices(new File(pack,FILES[1]).getPath());k.setTokens(new File(pack,FILES[2]).getPath());k.setLexicon(new File(pack,gb?FILES[3]:FILES[4]).getPath());
                        OfflineTtsModelConfig model=new OfflineTtsModelConfig();model.setKokoro(k);model.setNumThreads(Math.min(4,Math.max(1,Runtime.getRuntime().availableProcessors()/2)));OfflineTtsConfig cfg=new OfflineTtsConfig();cfg.setModel(model);engine=new OfflineTts(null,cfg);british=gb;words=loadLexicon(new File(pack,gb?FILES[3]:FILES[4]));
                    }
                    if(!knownWords(text,words))throw new IOException("Some words need an alternative pronunciation");
                    GeneratedAudio generated=engine.generate(text,sid,1f);if(generation!=g||closed)throw new IOException("Preparation cancelled");
                    float[] samples=generated.getSamples();if(samples==null||samples.length<100||!validAudio(samples))throw new IOException("Invalid generated speech");
                    File temp=new File(cache,hash+".part.wav");writeWav(temp,samples,generated.getSampleRate());if(!temp.renameTo(wav)){temp.delete();throw new IOException("Cannot cache generated speech");}
                    trimCache(wav);
                }
        return wav;
    }
    int cachedCount(List<String[]> parts){int n=0;for(String[] p:parts){File wav=new File(cache,LinkedRevision.hash("2.0.4:"+p[1]+":"+p[0])+".wav");if(wav.isFile()&&wav.length()>44)n++;}return n;}
    void prepare(List<String[]> parts,Consumer<String> progress,Consumer<String> finished){
        stop();long g=generation;
        executor.execute(()->{
            int ready=0,skipped=0;for(int i=0;i<parts.size();i++){
                if(closed||g!=generation)return;String[] part=parts.get(i);int n=i+1;main.post(()->{if(g==generation)progress.accept("Preparing "+n+" of "+parts.size()+" voice lines…");});
                try{prepareWav(part[0],part[1],id(part[1]),g);ready++;}catch(Throwable ex){skipped++;}
            }
            int r=ready,k=skipped;main.post(()->{if(g==generation&&!closed)finished.accept(r+" lines prepared"+(k>0?" · "+k+" will use fallback or retry":""));});
        });
    }
    static void writeWav(File file,float[] samples,int rate)throws IOException{
        if(rate<8000||rate>48000)throw new IOException("Invalid sample rate");
        try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file)))){
            int size=samples.length*2;
            out.writeBytes("RIFF");out.writeInt(Integer.reverseBytes(size+36));out.writeBytes("WAVEfmt ");out.writeInt(Integer.reverseBytes(16));out.writeShort(Short.reverseBytes((short)1));out.writeShort(Short.reverseBytes((short)1));out.writeInt(Integer.reverseBytes(rate));out.writeInt(Integer.reverseBytes(rate*2));out.writeShort(Short.reverseBytes((short)2));out.writeShort(Short.reverseBytes((short)16));out.writeBytes("data");out.writeInt(Integer.reverseBytes(size));
            for(float sample:samples)out.writeShort(Short.reverseBytes((short)(Math.max(-1f,Math.min(1f,sample))*32767)));
        }
    }
    static Set<String> loadLexicon(File file)throws IOException{
        Set<String> result=new HashSet<>();try(BufferedReader input=new BufferedReader(new InputStreamReader(new FileInputStream(file),java.nio.charset.StandardCharsets.UTF_8))){String line;while((line=input.readLine())!=null){int split=line.indexOf(' ');if(split>0)result.add(line.substring(0,split).toLowerCase(Locale.ROOT));}}return result;
    }
    static boolean knownWords(String text,Set<String> lexicon){
        // v2 uses the supplied dictionary without eSpeak. Never silently omit unknown names/numbers.
        java.util.regex.Matcher matcher=java.util.regex.Pattern.compile("[\\p{L}\\p{N}]+(?:['’][\\p{L}]+)*").matcher(text);
        while(matcher.find()){String word=matcher.group().toLowerCase(Locale.ROOT).replace("’","'");if(!lexicon.contains(word))return false;}return true;
    }
    static boolean validAudio(float[] audio){int clipped=0;double power=0;for(float x:audio){if(Float.isNaN(x)||Float.isInfinite(x))return false;if(Math.abs(x)>.995f)clipped++;power+=x*x;}return clipped<audio.length/4&&power/audio.length>0.00000001;}
    void trimCache(File keep){File[] files=cache.listFiles();if(files==null)return;Arrays.sort(files,Comparator.comparingLong(File::lastModified));long bytes=0;for(File f:files)bytes+=f.length();for(File f:files){if(bytes<=64*1024*1024)break;if(f.equals(keep))continue;long n=f.length();if(f.delete())bytes-=n;}}
    void releasePlayer(){if(player!=null){try{player.release();}catch(Exception ignored){}player=null;}}
    void stop(){generation++;releasePlayer();}
    void close(){closed=true;stop();executor.execute(()->{if(engine!=null){engine.release();engine=null;}});executor.shutdown();}
}

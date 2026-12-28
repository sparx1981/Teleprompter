package com.polymorphicstudios.teleprompter;

import android.content.Context;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import com.k2fsa.sherpa.onnx.*;
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream;
import org.apache.commons.compress.archivers.tar.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** Optional Kokoro inference. Only a known, verified model is accepted; all synthesis is local. */
final class NeuralVoice {
    static final String PREFIX="kokoro:", MODEL_URL="https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-int8-multi-lang-v1_0.tar.bz2";
    static final String SHA="986f8279096a8feeba7debbb229c9d878cb52caed46ad53279b2a0557bf121d7";
    static final int[] IDS={21,22,26,27,3,16,2,11};
    static final String[] NAMES={"Emma · Female · British","Isabella · Female · British","George · Male · British","Lewis · Male · British","Heart · Female · American","Michael · Male · American","Bella · Female · American","Adam · Male · American"};
    static final String[] FILES={"model.int8.onnx","voices.bin","tokens.txt","lexicon-gb-en.txt","lexicon-us-en.txt"};
    final Context context;final File pack,cache;final ExecutorService executor=Executors.newSingleThreadExecutor();
    final Handler main=new Handler(Looper.getMainLooper());volatile long generation;volatile boolean installing,closed;
    private OfflineTts engine;private boolean british;private Set<String> words;private MediaPlayer player;
    NeuralVoice(Context context){this.context=context.getApplicationContext();pack=new File(context.getFilesDir(),"kokoro-int8-v1");cache=new File(context.getCacheDir(),"kokoro-audio");}
    boolean installed(){if(!new File(pack,"verified").isFile())return false;for(String f:FILES)if(!new File(pack,f).isFile())return false;return true;}
    static boolean isNeural(String key){return key!=null&&key.startsWith(PREFIX);}
    static int id(String key){try{return Integer.parseInt(key.substring(PREFIX.length()));}catch(Exception e){return -1;}}
    static String label(String key){int id=id(key);for(int i=0;i<IDS.length;i++)if(IDS[i]==id)return "Studio · "+NAMES[i];return "Studio voice";}
    void install(Consumer<String> status,Consumer<Boolean> complete){
        if(installed()){complete.accept(true);return;}if(installing)return;installing=true;
        executor.execute(()->{
            File archive=new File(context.getCacheDir(),"kokoro-download.part"),temp=new File(context.getFilesDir(),"kokoro-install.part");
            boolean success=false;
            try{
                OfflineSpeech.delete(temp);if(!temp.mkdirs())throw new IOException("Could not prepare model storage");
                if(temp.getUsableSpace()<340L*1024*1024)throw new IOException("At least 340 MB free storage is required");
                MessageDigest digest=MessageDigest.getInstance("SHA-256");HttpsDownload download=new HttpsDownload(MODEL_URL);long total=0,last=0;
                try(InputStream in=download.stream;OutputStream out=new FileOutputStream(archive)){
                    byte[] b=new byte[32768];int count;while((count=in.read(b))!=-1){if(closed)throw new IOException("Download cancelled");total+=count;if(total>180L*1024*1024)throw new IOException("Unexpected model size");out.write(b,0,count);digest.update(b,0,count);
                        if(total-last>2*1024*1024){last=total;long number=total;main.post(()->status.accept("Downloading voice pack · "+number/1048576+" MB"));}}
                }finally{download.connection.disconnect();}
                StringBuilder hex=new StringBuilder();for(byte b:digest.digest())hex.append(String.format(Locale.ROOT,"%02x",b&255));if(!SHA.equals(hex.toString()))throw new IOException("Model checksum mismatch");
                main.post(()->status.accept("Verifying and installing…"));
                // Only allow-list model files, never extract executable paths or the legacy phonemizer data.
                Set<String> expected=new HashSet<>(Arrays.asList(FILES));try(TarArchiveInputStream tar=new TarArchiveInputStream(new BZip2CompressorInputStream(new BufferedInputStream(new FileInputStream(archive))))){
                    TarArchiveEntry entry;byte[] buffer=new byte[32768];long unpacked=0;while((entry=tar.getNextTarEntry())!=null){
                        if(closed)throw new IOException("Download cancelled");String path=entry.getName();String name=path.substring(path.lastIndexOf('/')+1);
                        if(!entry.isFile()||!expected.remove(name))continue;
                        try(OutputStream out=new FileOutputStream(new File(temp,name))){int n;while((n=tar.read(buffer))!=-1){unpacked+=n;if(unpacked>280L*1024*1024)throw new IOException("Invalid model archive");out.write(buffer,0,n);}}
                    }
                }
                if(!expected.isEmpty())throw new IOException("Missing model files: "+expected);
                if(!new File(temp,"verified").createNewFile())throw new IOException("Cannot mark pack verified");
                OfflineSpeech.delete(pack);if(!temp.renameTo(pack))throw new IOException("Cannot activate pack");success=true;
            }catch(Throwable e){String message=e.getMessage();main.post(()->status.accept("Installation failed: "+message));}
            finally{archive.delete();OfflineSpeech.delete(temp);installing=false;boolean result=success;main.post(()->complete.accept(result));}
        });
    }
    private static final class HttpsDownload {
        final HttpURLConnection connection;final InputStream stream;
        HttpsDownload(String path)throws IOException{
            URL url=new URL(path);
            for(int i=0;i<6;i++){
                if(!"https".equals(url.getProtocol()))throw new IOException("Insecure model URL");
                HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(20000);c.setReadTimeout(45000);int code=c.getResponseCode();
                if(code>=300&&code<400){String location=c.getHeaderField("Location");c.disconnect();if(location==null)throw new IOException("Missing model redirect");url=new URL(url,location);continue;}
                if(code!=200){c.disconnect();throw new IOException("Download HTTP "+code);}
                connection=c;stream=c.getInputStream();return;
            }throw new IOException("Too many redirects");
        }
    }
    void speak(String text,String key,Runnable done,Consumer<String> error){
        stop();final long g=generation;final int sid=id(key);
        if(!installed()||!Arrays.stream(IDS).anyMatch(x->x==sid)){error.accept("Studio voice pack not installed");return;}
        executor.execute(()->{
            try{
                if(closed||generation!=g)return;
                File wav=prepareWav(text,key,sid,g);
                main.post(()->{if(g!=generation||closed)return;try{
                    MediaPlayer m=new MediaPlayer();player=m;m.setDataSource(wav.getPath());m.setOnCompletionListener(p->{if(player==m){releasePlayer();done.run();}});m.setOnErrorListener((p,w,e)->{if(player==m){releasePlayer();error.accept("Could not play studio voice");}return true;});m.prepare();m.start();
                }catch(Exception e){releasePlayer();error.accept("Could not play studio voice");}});
            }catch(Throwable e){main.post(()->{if(generation==g&&!closed)error.accept(e instanceof IOException?e.getMessage():"Studio voice unavailable: "+e.getClass().getSimpleName());});}
        });
    }
    static String choiceFor(String choice,String speaker){
        return choice.equals("auto")?PREFIX+IDS[Math.floorMod(speaker.toLowerCase(Locale.ROOT).hashCode(),IDS.length)]:choice;
    }
    private File prepareWav(String text,String key,int sid,long g)throws Exception{
                cache.mkdirs();String hash=LinkedRevision.hash("2.0.4:"+key+":"+text);File wav=new File(cache,hash+".wav");
                if(!wav.isFile()){
                    boolean gb=sid>=20&&sid<=27;
                    if(engine==null||british!=gb){if(engine!=null)engine.release();engine=null;
                        OfflineTtsKokoroModelConfig k=new OfflineTtsKokoroModelConfig();k.setModel(new File(pack,FILES[0]).getPath());k.setVoices(new File(pack,FILES[1]).getPath());k.setTokens(new File(pack,FILES[2]).getPath());k.setLexicon(new File(pack,gb?FILES[3]:FILES[4]).getPath());
                        OfflineTtsModelConfig model=new OfflineTtsModelConfig();model.setKokoro(k);model.setNumThreads(Math.min(4,Math.max(1,Runtime.getRuntime().availableProcessors()/2)));OfflineTtsConfig cfg=new OfflineTtsConfig();cfg.setModel(model);engine=new OfflineTts(null,cfg);british=gb;words=loadLexicon(new File(pack,gb?FILES[3]:FILES[4]));
                    }
                    if(!knownWords(text,words))throw new IOException("Unsupported pronunciation in Studio lexicon");
                    GeneratedAudio generated=engine.generate(text,sid,1f);if(generation!=g||closed)throw new IOException("Preparation cancelled");
                    float[] samples=generated.getSamples();if(samples==null||samples.length<100||!validAudio(samples))throw new IOException("Invalid generated speech");
                    File temp=new File(cache,hash+".part.wav");if(!generated.save(temp.getPath())||!temp.renameTo(wav)){temp.delete();throw new IOException("Cannot cache generated speech");}
                    trimCache(wav);
                }
        return wav;
    }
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

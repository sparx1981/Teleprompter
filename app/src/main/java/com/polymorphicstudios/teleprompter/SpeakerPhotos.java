package com.polymorphicstudios.teleprompter;
import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import java.io.*;
import java.util.*;
import org.json.JSONObject;

/** Photos are private, bounded thumbnails, not live links to an external gallery. */
final class SpeakerPhotos {
    static String key(String name){return name.toLowerCase(Locale.ROOT);}
    static String get(Script s,String name){
        try{String value=new JSONObject(s.speakerPhotos).optString(key(name),"");return value.matches("[a-f0-9-]{36}\\.jpg")?value:"";}catch(Exception ignored){return "";}
    }
    static void set(Script s,String name,String value){
        try{JSONObject o=new JSONObject(s.speakerPhotos);if(value.isEmpty())o.remove(key(name));else o.put(key(name),value);s.speakerPhotos=o.toString();}catch(Exception ignored){}
    }
    static File directory(Context context){return new File(context.getFilesDir(),"speaker-photos");}
    static Bitmap read(Context c,Script s,String name){String value=get(s,name);return value.isEmpty()?null:BitmapFactory.decodeFile(new File(directory(c),value).getPath());}
    static String copy(Context c,Uri uri)throws IOException{
        Bitmap bitmap;
        if(android.os.Build.VERSION.SDK_INT>=28){
            bitmap=ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.getContentResolver(),uri),(decoder,info,source)->{
                int w=info.getSize().getWidth(),h=info.getSize().getHeight();float scale=Math.min(1f,384f/Math.max(w,h));
                decoder.setTargetSize(Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)));decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            });
        }else{
            BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
            try(InputStream in=c.getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,bounds);}
            if(bounds.outWidth<=0||bounds.outHeight<=0)throw new IOException("Invalid image");
            BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=1;while(Math.max(bounds.outWidth,bounds.outHeight)/opts.inSampleSize>768)opts.inSampleSize*=2;
            try(InputStream in=c.getContentResolver().openInputStream(uri)){bitmap=BitmapFactory.decodeStream(in,null,opts);}
        }
        if(bitmap==null)throw new IOException("Invalid image");
        int edge=Math.min(bitmap.getWidth(),bitmap.getHeight());
        Bitmap crop=Bitmap.createBitmap(bitmap,(bitmap.getWidth()-edge)/2,(bitmap.getHeight()-edge)/2,edge,edge);
        Bitmap thumb=Bitmap.createScaledBitmap(crop,256,256,true);File dir=directory(c);if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Could not save photo");
        String token=UUID.randomUUID().toString()+".jpg";File result=new File(dir,token);
        try(OutputStream out=new FileOutputStream(result)){if(!thumb.compress(Bitmap.CompressFormat.JPEG,86,out))throw new IOException("Could not save photo");}
        catch(IOException e){result.delete();throw e;}
        return token;
    }
    static void prune(Context c,java.util.List<Script> scripts){
        Set<String> keep=new HashSet<>();for(Script s:scripts)try{JSONObject o=new JSONObject(s.speakerPhotos);Iterator<String> it=o.keys();while(it.hasNext())keep.add(o.optString(it.next()));}catch(Exception ignored){}
        File[] files=directory(c).listFiles();if(files!=null)for(File f:files)if(!keep.contains(f.getName()))f.delete();
    }
}

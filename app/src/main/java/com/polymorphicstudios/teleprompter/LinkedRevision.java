package com.polymorphicstudios.teleprompter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Compare remote text with the last accepted remote snapshot, never with a local edited copy alone. */
final class LinkedRevision {
    static String hash(String text){
        try{byte[] bytes=MessageDigest.getInstance("SHA-256").digest(text.replace("\r\n","\n").replace('\r','\n').trim().getBytes(StandardCharsets.UTF_8));StringBuilder b=new StringBuilder();for(byte x:bytes)b.append(String.format(java.util.Locale.ROOT,"%02x",x&255));return b.toString();}
        catch(Exception impossible){throw new IllegalStateException(impossible);}
    }
    static boolean changed(Script s,String remote){return !hash(remote).equals(s.remoteHash.isEmpty()?hash(s.text):s.remoteHash);}
    static boolean localEdits(Script s){return !s.remoteHash.isEmpty()&&!hash(s.text).equals(s.remoteHash);}
    static void accept(Script s,String remote){s.remoteHash=hash(remote);s.checkedAt=System.currentTimeMillis();s.linkState="Current";}
    static String status(Script s){
        if(s.source.isEmpty())return "";
        String time=s.checkedAt==0?"Not checked yet":androidDate(s.checkedAt);
        return s.linkState+" · "+time+(localEdits(s)?" · Local edits":"");
    }
    private static String androidDate(long timestamp){return new java.text.SimpleDateFormat("d MMM HH:mm",java.util.Locale.UK).format(new java.util.Date(timestamp));}
}

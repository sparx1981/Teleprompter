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
    static String comparison(String local,String remote){
        String[] a=local.split("\n",-1),b=remote.split("\n",-1);int i=0;
        while(i<Math.min(a.length,b.length)&&a[i].equals(b[i]))i++;
        if(i==a.length&&i==b.length)return "Text is identical.";
        return "First difference near line "+(i+1)+"\n\nSaved version:\n"+excerpt(a,i)+"\n\nOnline version:\n"+excerpt(b,i);
    }
    private static String excerpt(String[] lines,int i){if(i>=lines.length)return "(End of script)";StringBuilder b=new StringBuilder();for(int n=i;n<Math.min(lines.length,i+3);n++){if(n>i)b.append("\n");b.append(lines[n]);if(b.length()>420)return b.substring(0,420)+"…";}return b.toString();}
    static String status(Script s){
        if(s.source.isEmpty())return "";
        String time=s.checkedAt==0?"Not checked yet":androidDate(s.checkedAt);
        return s.linkState+" · "+time+(localEdits(s)?" · Local edits":"");
    }
    private static String androidDate(long timestamp){return new java.text.SimpleDateFormat("d MMM HH:mm",java.util.Locale.UK).format(new java.util.Date(timestamp));}
}

package com.polymorphicstudios.teleprompter;

import android.content.*;
import android.net.Uri;
import java.io.*;
import java.nio.charset.*;
import java.security.MessageDigest;
import java.util.Locale;

/** Shared plain-text document synchronisation through Android's authorised document provider. */
final class DocumentSync {
    enum State { SAME, LOCAL_ONLY, REMOTE_ONLY, CONFLICT }
    static String normalize(String text){return text.replace("\r\n","\n").replace('\r','\n');}
    static String hash(String text){try{byte[] bytes=MessageDigest.getInstance("SHA-256").digest(normalize(text).getBytes(StandardCharsets.UTF_8));StringBuilder b=new StringBuilder();for(byte x:bytes)b.append(String.format(Locale.ROOT,"%02x",x&255));return b.toString();}catch(Exception e){throw new IllegalStateException(e);}}
    static State state(String baseline,String local,String remote){String l=hash(local),r=hash(remote);if(l.equals(r))return State.SAME;if(baseline.isEmpty())return State.CONFLICT;if(r.equals(baseline))return State.LOCAL_ONLY;if(l.equals(baseline))return State.REMOTE_ONLY;return State.CONFLICT;}
    static String status(Script s){if(s.syncUri.isEmpty())return "";return s.syncState+" · "+(s.syncChecked==0?"Not checked":new java.text.SimpleDateFormat("d MMM HH:mm",Locale.UK).format(new java.util.Date(s.syncChecked)))+(!s.syncHash.isEmpty()&&!s.syncHash.equals(hash(s.text))?" · Local edits":"");}
    static void accept(Script s,String remote){s.syncHash=hash(remote);s.syncChecked=System.currentTimeMillis();s.syncState="In sync";}
    static void detach(Script s){s.syncUri="";s.syncName="";s.syncHash="";s.syncChecked=0;s.syncState="Not checked";}
    static String read(Context c,Uri uri)throws IOException{
        if(!"content".equals(uri.getScheme()))throw new IOException("Choose a document from Android's file picker.");
        String name=Importer.name(c,uri).toLowerCase(Locale.ROOT);String mime=c.getContentResolver().getType(uri);
        if(!(name.endsWith(".txt")||"text/plain".equals(mime)))throw new IOException("Choose a shared TXT file. Word, PDF and native Google Docs can be imported as copies.");
        try(InputStream in=c.getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Document unavailable");byte[] bytes=Importer.read(in);String text;
            if(bytes.length>=2&&((bytes[0]&255)==255&&(bytes[1]&255)==254||(bytes[0]&255)==254&&(bytes[1]&255)==255))text=Importer.decode(bytes);
            else{text=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(java.nio.ByteBuffer.wrap(bytes)).toString();if(text.startsWith("\ufeff"))text=text.substring(1);}
            if(text.indexOf('\0')>=0||text.length()>300000)throw new IOException("Invalid TXT or exceeds 300,000 characters");return normalize(text);
        }
    }
    static boolean writable(Context c,Uri uri){for(UriPermission p:c.getContentResolver().getPersistedUriPermissions())if(p.getUri().equals(uri)&&p.isWritePermission())return true;return false;}
    static void writeChecked(Context c,Uri uri,String expectedRemote,String text)throws IOException{
        // Re-read immediately before an explicitly approved write. Providers cannot offer atomic compare-and-swap.
        if(!writable(c,uri))throw new IOException("This document provider granted read-only access.");
        if(!hash(read(c,uri)).equals(expectedRemote))throw new IOException("The shared document changed again. Check it before publishing.");
        try(OutputStream out=c.getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new IOException("Cannot write the shared file");out.write(text.getBytes(StandardCharsets.UTF_8));out.flush();}
        if(!hash(read(c,uri)).equals(hash(text)))throw new IOException("Provider could not verify the written file. Your local script is unchanged.");
    }
}

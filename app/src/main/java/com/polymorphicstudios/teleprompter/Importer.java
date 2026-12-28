package com.polymorphicstudios.teleprompter;

import android.content.Context;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.database.Cursor;
import android.text.Html;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.graphics.pdf.PdfRenderer;
import org.xmlpull.v1.XmlPullParserFactory;
import org.xmlpull.v1.XmlPullParser;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.*;

final class Importer {
    static final int LIMIT=5*1024*1024;
    static class Result { final String title,text,source; Result(String t,String x,String s){title=t;text=x;source=s;} }
    static String name(Context c,Uri uri){
        try(Cursor q=c.getContentResolver().query(uri,null,null,null,null)){
            if(q!=null && q.moveToFirst()){int i=q.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(i>=0)return q.getString(i);}
        }catch(Exception ignored){}
        return "Imported script";
    }
    static Result file(Context c,Uri uri) throws Exception {
        String n=name(c,uri); byte[] bytes;
        try(InputStream in=c.getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Cannot open document");bytes=read(in);}
        return parse(c,n,bytes,"",c.getContentResolver().getType(uri));
    }
    static Result url(Context c,String input) throws Exception {
        String value=input.trim();
        if(value.startsWith("https://docs.google.com/document/d/")&&!value.startsWith("https://docs.google.com/document/d/e/")){
            String id=value.substring("https://docs.google.com/document/d/".length()).split("[/?#]")[0];
            if(!id.matches("[A-Za-z0-9_-]+"))throw new IOException("Invalid Google Docs link");
            value="https://docs.google.com/document/d/"+id+"/export?format=txt";
        }
        URL url=new URL(value);
        for(int redirects=0;redirects<6;redirects++){
            if(!"https".equalsIgnoreCase(url.getProtocol()) || url.getUserInfo()!=null)throw new IOException("Use a public HTTPS document link");
            HttpURLConnection con=(HttpURLConnection)url.openConnection();con.setInstanceFollowRedirects(false);con.setUseCaches(false);con.setRequestProperty("Cache-Control","no-cache");con.setConnectTimeout(12000);con.setReadTimeout(15000);
            try{
                int status=con.getResponseCode();
                if(status>=300 && status<400){String loc=con.getHeaderField("Location");if(loc==null)throw new IOException("Missing redirect");url=new URL(url,loc);continue;}
                if(status!=200)throw new IOException("Document server returned "+status+". Check sharing permissions.");
                String path=url.getPath(); String filename=path.substring(path.lastIndexOf('/')+1);
                if(filename.isEmpty()||filename.equals("export"))filename="Linked script";
                String disposition=con.getHeaderField("Content-Disposition");
                if(disposition!=null){java.util.regex.Matcher m=java.util.regex.Pattern.compile("filename=\"?([^;\"\\r\\n]+)").matcher(disposition);if(m.find())filename=m.group(1);}
                try(InputStream in=con.getInputStream()){return parse(c,filename,read(in),input,con.getContentType());}
            }finally{con.disconnect();}
        }
        throw new IOException("Too many redirects");
    }
    static byte[] read(InputStream in)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;
        while((n=in.read(b))!=-1){if(out.size()+n>LIMIT)throw new IOException("Document exceeds 5 MB");out.write(b,0,n);}return out.toByteArray();
    }
    static Result parse(Context c,String name,byte[] b,String source,String mime)throws Exception{
        String lower=name.toLowerCase(Locale.ROOT), type=mime==null?"":mime.toLowerCase(Locale.ROOT);
        String t;
        if(lower.endsWith(".docx")||type.contains("wordprocessingml")||(b.length>3&&b[0]=='P'&&b[1]=='K'))t=docx(b);
        else if(lower.endsWith(".pdf")||type.contains("pdf")||(b.length>4&&new String(b,0,4,StandardCharsets.US_ASCII).equals("%PDF")))t=pdf(c,b);
        else if(lower.endsWith(".doc")||type.contains("msword")||lower.endsWith(".rtf"))throw new IOException("Please export this document as DOCX, TXT or PDF.");
        else {
            t=decode(b);
            if(type.contains("html")||lower.endsWith(".html")||t.trim().toLowerCase(Locale.ROOT).startsWith("<!doctype html")||t.trim().toLowerCase(Locale.ROOT).startsWith("<html")){
                if(t.toLowerCase(Locale.ROOT).contains("accounts.google.com") && t.toLowerCase(Locale.ROOT).contains("sign in"))throw new IOException("Document requires sign-in. Share a public link or import the file.");
                t=t.replaceAll("(?is)<(script|style|nav|header|footer)\\b[^>]*>.*?</\\1>","");t=Html.fromHtml(t,Html.FROM_HTML_MODE_LEGACY).toString();
            }
            if(t.indexOf('\0')>=0)throw new IOException("Unsupported binary document.");
        }
        t=t.replace("\r\n","\n").replace('\r','\n').trim();
        if(t.isEmpty())throw new IOException("No readable text found.");
        if(t.length()>300000)throw new IOException("Script exceeds 300,000 characters.");
        return new Result(name.replaceFirst("(?i)\\.(txt|md|docx|html?|pdf)$",""),t,source);
    }
    static String decode(byte[] b){
        if(b.length>=2&&(b[0]&255)==255&&(b[1]&255)==254)return new String(b,2,b.length-2,StandardCharsets.UTF_16LE);
        if(b.length>=2&&(b[0]&255)==254&&(b[1]&255)==255)return new String(b,2,b.length-2,StandardCharsets.UTF_16BE);
        String t=new String(b,StandardCharsets.UTF_8);return t.startsWith("\ufeff")?t.substring(1):t;
    }
    static String docx(byte[] bytes)throws Exception{
        try(ZipInputStream in=new ZipInputStream(new ByteArrayInputStream(bytes))){
            ZipEntry e; int count=0, expanded=0;
            while((e=in.getNextEntry())!=null){
                if(++count>5000)throw new IOException("Invalid document archive");
                if(!e.getName().equals("word/document.xml")){byte[] discard=new byte[8192];int n;while((n=in.read(discard))!=-1){expanded+=n;if(expanded>LIMIT*4)throw new IOException("Document archive too large");}continue;}
                byte[] xml=read(in);XmlPullParser p=XmlPullParserFactory.newInstance().newPullParser();
                p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,true);p.setInput(new ByteArrayInputStream(xml),null);
                StringBuilder out=new StringBuilder();
                for(int event=p.getEventType();event!=XmlPullParser.END_DOCUMENT;event=p.next()){
                    if(event==XmlPullParser.START_TAG){String tag=p.getName();if(tag.equals("t"))out.append(p.nextText());else if(tag.equals("tab"))out.append(' ');else if(tag.equals("br"))out.append('\n');}
                    if(event==XmlPullParser.END_TAG&&p.getName().equals("p"))out.append("\n\n");
                }
                return out.toString();
            }
        }throw new IOException("Not a Word DOCX document.");
    }
    static String pdf(Context c,byte[] b)throws Exception{
        if(Build.VERSION.SDK_INT<35)throw new IOException("PDF text import requires Android 15 or later. Export as TXT or DOCX on older devices.");
        File tmp=File.createTempFile("import",".pdf",c.getCacheDir());
        try{
            try(FileOutputStream out=new FileOutputStream(tmp)){out.write(b);}
            try(PdfRenderer renderer=new PdfRenderer(ParcelFileDescriptor.open(tmp,ParcelFileDescriptor.MODE_READ_ONLY))){
                StringBuilder out=new StringBuilder();
                for(int i=0;i<renderer.getPageCount();i++){
                    try(PdfRenderer.Page page=renderer.openPage(i)){
                        java.util.List<?> content=(java.util.List<?>)page.getClass().getMethod("getTextContents").invoke(page);
                        for(Object item:content)out.append(item.getClass().getMethod("getText").invoke(item)).append('\n');
                        out.append('\n');
                        if(out.length()>300000)throw new IOException("PDF text exceeds script limit");
                    }
                }
                return out.toString();
            }
        }finally{tmp.delete();}
    }
}

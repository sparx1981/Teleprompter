package com.polymorphicstudios.teleprompter;
import org.junit.Test;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.io.*;
import static org.junit.Assert.*;

public class ScriptTest {
    @Test public void countsAndEstimates() {
        Script s=new Script(); s.text="One two\n\nthree four"; s.wpm=120;
        assertEquals(4,s.words()); assertEquals("0:02",s.estimate()); assertEquals(0,Script.words(" \n "));
        assertEquals("1:05",Script.duration(65));
    }
    @Test public void roundTrip() throws Exception {
        Script s=new Script();s.title="Test";s.text="A script"; s.mirror=true;s.progress=.48f;s.pinned=true;s.voice=true;s.source="https://example.com/script.txt";
        Script copy=Script.from(new JSONObject(s.json().toString()));
        assertEquals(s.id,copy.id);assertEquals(s.title,copy.title);assertEquals(s.text,copy.text);
        assertEquals(s.source,copy.source);assertEquals(.48f,copy.progress,.001f);assertTrue(copy.mirror);assertTrue(copy.pinned);assertTrue(copy.voice);
    }
    @Test public void clampsInvalidSettings() throws Exception {
        Script s=Script.from(new JSONObject("{\"wpm\":999,\"size\":0,\"width\":-1,\"progress\":8}"));
        assertEquals(300,s.wpm);assertEquals(18,s.size);assertEquals(40,s.width);assertEquals(1,s.progress,0);
    }
    @Test public void decodesUnicodeAndBom() {
        assertEquals("Hello — world",Importer.decode("\ufeffHello — world".getBytes(StandardCharsets.UTF_8)));
        assertEquals("Hello",Importer.decode(new byte[]{(byte)255,(byte)254,72,0,101,0,108,0,108,0,111,0}));
    }
    @Test public void readsWordParagraphs() throws Exception {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(java.util.zip.ZipOutputStream z=new java.util.zip.ZipOutputStream(bytes)){
            z.putNextEntry(new java.util.zip.ZipEntry("word/document.xml"));
            z.write(("<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body><w:p><w:r><w:t>First</w:t></w:r></w:p><w:p><w:r><w:t>Second</w:t></w:r></w:p></w:body></w:document>").getBytes(StandardCharsets.UTF_8));z.closeEntry();
        }
        assertEquals("First\n\nSecond\n\n",Importer.docx(bytes.toByteArray()));
    }
    @Test public void boundsDocumentSize() throws Exception {
        assertArrayEquals(new byte[]{1,2,3},Importer.read(new ByteArrayInputStream(new byte[]{1,2,3})));
        try {Importer.read(new ByteArrayInputStream(new byte[Importer.LIMIT+1]));fail("Oversize file accepted");}
        catch(IOException e){assertTrue(e.getMessage().contains("5 MB"));}
    }
}

package com.polymorphicstudios.teleprompter;
import org.junit.Test;
import java.io.*;
import static org.junit.Assert.*;
public class StudioUpdateTest {
    @Test public void colourChoicesPersist()throws Exception{
        Script s=new Script();s.speakerColors=3;assertEquals(3,Script.from(s.json()).speakerColors);
        assertFalse(SpeakerColors.enabled(0,true));assertFalse(SpeakerColors.enabled(0,false));
        assertTrue(SpeakerColors.enabled(1,true));assertFalse(SpeakerColors.enabled(1,false));
        assertFalse(SpeakerColors.enabled(2,true));assertTrue(SpeakerColors.enabled(2,false));
        assertTrue(SpeakerColors.enabled(3,true));assertTrue(SpeakerColors.enabled(3,false));
        assertEquals(SpeakerColors.color("Alex",0),SpeakerColors.color("alex",1));
    }
    @Test public void appAssignmentOverridesHumanRole()throws Exception{
        SetupProfile p=new SetupProfile();p.multi=true;p.role=0;p.spokenMode=SpokenParts.SPECIFIC;
        Script s=new Script();s.text=p.quickSample();p.apply(s);assertEquals("",s.practiceRole);
        p.spokenMode=SpokenParts.NONE;p.apply(s);assertEquals("You",s.practiceRole);
    }
    @Test public void generatedWavHasValidPcmHeader()throws Exception{
        File f=File.createTempFile("voice",".wav");try{
            NeuralVoice.writeWav(f,new float[]{0,.25f,-.25f},24000);
            try(DataInputStream in=new DataInputStream(new FileInputStream(f))){
                assertEquals(0x52494646,in.readInt());assertEquals(42,Integer.reverseBytes(in.readInt()));assertEquals(0x57415645,in.readInt());
                assertEquals(50,f.length());
            }
        }finally{f.delete();}
    }
    @Test public void speakerPhotosAreLocalAndCaseInsensitive()throws Exception{
        Script s=new Script();String id="12345678-1234-1234-1234-123456789abc.jpg";SpeakerPhotos.set(s,"Alex",id);
        Script restored=Script.from(s.json());assertEquals(id,SpeakerPhotos.get(restored,"ALEX"));
        SpeakerPhotos.set(restored,"Alex","../secret.jpg");assertEquals("",SpeakerPhotos.get(restored,"Alex"));
        SpeakerPhotos.set(s,"Alex","");assertEquals("",SpeakerPhotos.get(s,"alex"));
    }
}

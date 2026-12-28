package com.polymorphicstudios.teleprompter;
import org.junit.Test;
import static org.junit.Assert.*;
public class LinkedRevisionTest {
    @Test public void tracksRemoteAndLocalIndependently(){
        Script s=new Script();s.text="original";LinkedRevision.accept(s,s.text);
        s.text="local edit";assertTrue(LinkedRevision.localEdits(s));assertFalse(LinkedRevision.changed(s,"original"));assertTrue(LinkedRevision.changed(s,"new revision"));
    }
    @Test public void legacyLinkWarnsOnDifference(){
        Script s=new Script();s.text="old";assertFalse(LinkedRevision.changed(s,"old"));assertTrue(LinkedRevision.changed(s,"new"));
    }
    @Test public void normalizesLineEndingsAndPersists()throws Exception{
        Script s=new Script();s.text="one\ntwo";LinkedRevision.accept(s,"one\r\ntwo ");
        assertFalse(LinkedRevision.localEdits(s));Script copy=Script.from(s.json());assertEquals(s.remoteHash,copy.remoteHash);assertEquals(s.checkedAt,copy.checkedAt);
    }
    @Test public void namedCastDoesNotLoseExistingSpeakers()throws Exception{
        Script s=new Script();s.text="Alice: Hello\nBob: Hello\n[SPEAKER: Kate]\nGood morning.";
        assertEquals(3,s.cast().size());assertTrue(s.addSpeaker("Nina"));assertFalse(s.addSpeaker("alice"));assertEquals(4,Script.from(s.json()).cast().size());
    }
    @Test public void preambleRemainsHumanText(){
        Dialogue d=new Dialogue("Welcome.\n[SPEAKER: Alex]\nHi.\n[SPEAKER: Bob]\nHello.");
        assertTrue(d.plain("Bob",false).startsWith("Welcome."));
    }
}

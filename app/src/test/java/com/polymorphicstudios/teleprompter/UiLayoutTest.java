package com.polymorphicstudios.teleprompter;
import org.junit.Test;
import static org.junit.Assert.*;

public class UiLayoutTest {
    @Test public void libraryBreakpoints(){assertEquals(1,UiLayout.columns(320));assertEquals(1,UiLayout.columns(679));assertEquals(2,UiLayout.columns(680));assertEquals(2,UiLayout.columns(1079));assertEquals(3,UiLayout.columns(1080));}
    @Test public void largeToolbarOnlyWithSpace(){assertFalse(UiLayout.wideToolbar(360));assertFalse(UiLayout.wideToolbar(719));assertTrue(UiLayout.wideToolbar(720));}
    @Test public void readerKeepsStageSpace(){assertFalse(UiLayout.readerSide(360,800));assertTrue(UiLayout.readerSide(800,360));assertTrue(UiLayout.readerSide(480,320));assertFalse(UiLayout.readerSide(700,1000));assertTrue(UiLayout.readerSide(900,1200));assertTrue(480-2*UiLayout.margin(480)-UiLayout.readerPanel(480)>=220);}
    @Test public void readerPanelIsBounded(){assertTrue(UiLayout.readerPanel(480)>=208);assertEquals(332,UiLayout.readerPanel(1400));}
    @Test public void previewAdaptsToWindow(){assertFalse(UiLayout.previewSide(360,800));assertTrue(UiLayout.previewSide(800,360));assertTrue(UiLayout.previewSide(768,1024));assertTrue(UiLayout.previewHeight(480)<UiLayout.previewHeight(800));assertEquals(212,UiLayout.previewHeight(1200));}
    @Test public void contentMarginsAndTouchTargets(){assertEquals(12,UiLayout.margin(320));assertEquals(16,UiLayout.margin(360));assertEquals(24,UiLayout.margin(900));assertEquals(160,UiLayout.contentMargin(1200,880));assertEquals(48,UiLayout.TOUCH);}
}

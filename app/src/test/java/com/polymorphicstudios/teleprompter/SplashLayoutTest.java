package com.polymorphicstudios.teleprompter;
import org.junit.Test;
import static org.junit.Assert.*;
public class SplashLayoutTest {
    @Test public void boundsFitEveryOrientation(){
        float[][] sizes={{320,560,1},{1080,2200,3},{2400,1080,3},{1600,2560,2},{2560,1600,2}};
        for(float[] size:sizes){
            SplashLayout l=new SplashLayout(size[0],size[1],size[2]);
            assertTrue(l.left>=-.01f);assertTrue(l.top>=-.01f);
            assertTrue(l.left+SplashLayout.WIDTH*l.scale<=size[0]+.01f);
            assertTrue(l.top+l.height<=size[1]+.01f);
        }
    }
    @Test public void progressAndRepeatAreClamped(){
        assertEquals(0,SplashLayout.progress(-20),.001f);
        assertEquals(.5f,SplashLayout.progress(1300),.001f);
        assertEquals(1,SplashLayout.progress(9000),.001f);
        assertEquals(9,SplashLayout.wrap(-1,10),.001f);
        assertEquals(1,SplashLayout.wrap(11,10),.001f);
    }
    @Test public void waveRepeatsWithoutHeightJump(){
        assertEquals(SplashLayout.waveY(200,615,30),SplashLayout.waveY(655,615,30),.001f);
    }
}

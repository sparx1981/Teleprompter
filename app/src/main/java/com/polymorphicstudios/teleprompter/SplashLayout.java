package com.polymorphicstudios.teleprompter;

/** Geometry in reference-design units. Pure Java so narrow and wide layouts can be tested. */
final class SplashLayout {
    static final float WIDTH=709f, HEIGHT=1380f;
    static final long DURATION_MS=2600;
    final float scale,left,top,height;
    final boolean compact;
    SplashLayout(float w,float h,float density){
        // Landscape retains a comfortable reading size without stretching the graphic.
        compact=w>h;float designHeight=compact?830f:HEIGHT;
        scale=Math.max(.001f, Math.min(Math.min(w/WIDTH,h/designHeight),density*1.8f));
        left=(w-WIDTH*scale)/2f;
        top=(h-designHeight*scale)/2f;
        height=designHeight*scale;
    }
    static float progress(long elapsed){return Math.max(0f,Math.min(1f,elapsed/(float)DURATION_MS));}
    static float wrap(float offset,float repeat){return repeat<=0?0:((offset%repeat)+repeat)%repeat;}
    static float waveY(float x,float y,float amplitude){
        return y+(float)(amplitude*Math.sin((x-120)*Math.PI*2/455));
    }
}

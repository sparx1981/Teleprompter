package com.polymorphicstudios.teleprompter;
import android.graphics.*;
import android.text.style.ReplacementSpan;
import java.util.function.BooleanSupplier;
final class MemorySpan extends ReplacementSpan {
    final BooleanSupplier revealed;
    MemorySpan(BooleanSupplier revealed){this.revealed=revealed;}
    @Override public int getSize(Paint p,CharSequence text,int start,int end,Paint.FontMetricsInt fm){return (int)Math.ceil(p.measureText(text,start,end));}
    @Override public void draw(Canvas c,CharSequence text,int start,int end,float x,int top,int y,int bottom,Paint p){if(revealed.getAsBoolean()){c.drawText(text,start,end,x,y,p);return;}float width=p.measureText(text,start,end),old=p.getStrokeWidth();p.setStrokeWidth(Math.max(1,p.getTextSize()*.045f));c.drawLine(x,y+p.getTextSize()*.08f,x+width,y+p.getTextSize()*.08f,p);p.setStrokeWidth(old);}
}

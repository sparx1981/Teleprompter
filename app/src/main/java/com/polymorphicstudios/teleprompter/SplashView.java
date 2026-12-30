package com.polymorphicstudios.teleprompter;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

/** Native, resolution-independent launch artwork. Text moves along fixed sine-wave rails. */
final class SplashView extends View {
    private final AppPalette palette=MainActivity.palette;
    private final int BACK=palette.bg, WHITE=palette.ink;
    private static final String TITLE="TELEPROMPTER PRO";
    private static final String SUBTITLE="SPEAK NATURALLY • DELIVER CONFIDENTLY";
    private static final String CREDIT="CREATED BY POLYMORPHIC STUDIOS";
    private static final String[] WORDS={
        "YOUR WORDS • YOUR PACE • DELIVERED NATURALLY • ",
        "REHEARSE • FLOW • CLARITY • CONFIDENCE • TIMING • ",
        "SPEAK NATURALLY • DELIVER CONFIDENTLY • "
    };
    private static final float[] LEVEL={525,615,705};
    private static final float[] AMP={24,30,25};
    private final int[] RAIL={palette.outline,palette.accent,palette.line};
    private final int[] LETTERS={palette.muted,palette.ink,palette.muted};
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
    private final Path[] paths={new Path(),new Path(),new Path()};
    private final float[] lengths=new float[3],periods=new float[3];
    private final long started=SystemClock.uptimeMillis();
    private final boolean animate;private final long duration;
    private final Typeface regular=Typeface.create("sans-serif",Typeface.NORMAL);
    private final Typeface medium=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    private final Typeface bold=Typeface.create("sans-serif-black",Typeface.NORMAL);
    private final Shader ambient=new RadialGradient(354,624,430,new int[]{palette.selected,palette.panel,BACK},new float[]{0,.49f,1},Shader.TileMode.CLAMP);
    private final Shader grid=new RadialGradient(354,655,440,new int[]{(palette.outline&0xffffff)|0x39000000,(palette.outline&0xffffff)|0x19000000,palette.outline&0xffffff},new float[]{0,.65f,1},Shader.TileMode.CLAMP);
    private final Shader edges=new LinearGradient(0,0,709,0,new int[]{BACK,BACK&0xffffff,BACK&0xffffff,BACK},new float[]{0,.12f,.88f,1},Shader.TileMode.CLAMP);
    private final Shader progress=new LinearGradient(60,0,650,0,palette.accent,palette.light?0xff7276d3:0xffb5b8ff,Shader.TileMode.CLAMP);
    private SplashLayout layout;
    private float layoutWidth=-1,layoutHeight=-1;
    SplashView(Context c,long duration){
        super(c);this.duration=duration;setContentDescription("Teleprompter. Speak naturally, deliver confidently. Created by Polymorphic Studios. Preparing your workspace.");
        animate=Build.VERSION.SDK_INT<26||ValueAnimator.areAnimatorsEnabled();
        paint.setTypeface(medium);paint.setTextSize(25f);
        for(int i=0;i<paths.length;i++){
            Path p=paths[i];
            // Extend rails off both sides so each phrase can enter and leave without clipping.
            for(int x=-1450;x<=2150;x+=3){float y=SplashLayout.waveY(x,LEVEL[i],AMP[i]);if(x==-1450)p.moveTo(x,y);else p.lineTo(x,y);}
            lengths[i]=new PathMeasure(p,false).getLength();periods[i]=paint.measureText(WORDS[i])+22;
        }
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);c.drawColor(BACK);
        // Recompute if insets changed after measurement.
        float w=getWidth()-getPaddingLeft()-getPaddingRight(),h=getHeight()-getPaddingTop()-getPaddingBottom();
        if(w<=0||h<=0)return;
        if(layout==null||layoutWidth!=w||layoutHeight!=h){layout=new SplashLayout(w,h,getResources().getDisplayMetrics().density);layoutWidth=w;layoutHeight=h;}
        SplashLayout l=layout;
        c.save();c.translate(getPaddingLeft()+l.left,getPaddingTop()+l.top);c.scale(l.scale,l.scale);
        c.save();if(l.compact)c.translate(0,-378);
        paint.setStyle(Paint.Style.FILL);paint.setShader(ambient);c.drawRect(0,230,709,1100,paint);
        paint.setShader(grid);paint.setStrokeWidth(1);
        for(int x=0;x<=709;x+=88)c.drawLine(x,260,x,1080,paint);
        for(int y=260;y<=1080;y+=88)c.drawLine(0,y,709,y,paint);
        paint.setShader(null);
        long elapsed=SystemClock.uptimeMillis()-started;
        float t=animate?elapsed/1000f:0;
        c.save();c.clipRect(0,385,709,760);
        for(int i=0;i<3;i++){
            paint.setStyle(Paint.Style.STROKE);paint.setColor(RAIL[i]);paint.setStrokeWidth(i==1?4:3);
            if(i==1){paint.setStrokeWidth(13);paint.setColor((palette.accent&0xffffff)|0x17000000);c.drawPath(paths[i],paint);paint.setStrokeWidth(4);paint.setColor(RAIL[i]);}
            c.drawPath(paths[i],paint);
            paint.setStyle(Paint.Style.FILL);paint.setColor(LETTERS[i]);paint.setTypeface(medium);paint.setTextSize(25);paint.setTextAlign(Paint.Align.LEFT);
            // A constant arc-length offset gives smooth horizontal motion, following the curve.
            float phase=SplashLayout.wrap(65+i*110-t*(i==1?58:43),periods[i]);
            for(float at=phase;at<lengths[i]-periods[i]/2;at+=periods[i])c.drawTextOnPath(WORDS[i],paths[i],at,-13,paint);
        }
        paint.setShader(edges);c.drawRect(0,385,709,760,paint);paint.setShader(null);c.restore();
        line(c,TITLE,822,56,bold,WHITE,622);
        line(c,SUBTITLE,868,21,medium,palette.accent,640);
        line(c,CREDIT,931,18,regular,palette.muted,630);
        c.restore();
        if(l.compact)c.translate(0,-570);
        paint.setColor(palette.line);c.drawRoundRect(60,1255,649,1271,8,8,paint);
        float fraction=animate?Math.min(1f,elapsed/(float)duration):1;
        float end=60+589*fraction;
        if(end>60){paint.setColor((palette.accent&0xffffff)|0x24000000);c.drawRoundRect(55,1250,end+5,1276,13,13,paint);paint.setShader(progress);c.drawRoundRect(60,1255,end,1271,8,8,paint);paint.setShader(null);}
        line(c,"Preparing your workspace…",1311,21,regular,palette.muted,620);
        line(c,"Private by design • Scripts stored on device",1342,18,regular,palette.muted,650);
        c.restore();
        if(animate&&elapsed<duration&&isShown())postInvalidateOnAnimation();
    }
    private void line(Canvas c,String text,float y,float size,Typeface font,int color,float maxWidth){
        paint.setStyle(Paint.Style.FILL);paint.setColor(color);paint.setTypeface(font);paint.setTextSize(size);paint.setTextAlign(Paint.Align.CENTER);
        float width=paint.measureText(text);if(width>maxWidth)paint.setTextSize(size*maxWidth/width);
        c.drawText(text,354.5f,y,paint);
    }
}

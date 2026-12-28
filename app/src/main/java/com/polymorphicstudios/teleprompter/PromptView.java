package com.polymorphicstudios.teleprompter;

import android.content.Context;
import android.graphics.*;
import android.text.*;
import android.view.*;
import android.os.SystemClock;

final class PromptView extends View {
    final Script s;
    final TextPaint textPaint=new TextPaint(Paint.ANTI_ALIAS_FLAG);
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    StaticLayout layout;
    float offset=0, max=1, startY, startOffset, initial;
    int count=0; long last=0, countdownEnd=0, elapsed=0;
    boolean playing=false, dragged=false, audible=true, finished=false, transparent=false;
    Runnable changed;
    PromptView(Context c,Script script){super(c);s=script;initial=s.progress;setFocusable(true);setContentDescription("Teleprompter. Tap to play or pause, drag to scroll.");}
    float dp(float n){return n*getResources().getDisplayMetrics().density;}
    float sp(float n){return n*getResources().getDisplayMetrics().scaledDensity;}
    int fg(){return s.color==1?0xffffe0a0:s.color==2?0xff171b20:0xfff4f7fa;}
    int bg(){return s.color==2?0xfff7f4eb:0xff080a0d;}
    void rebuild(){
        float fraction=layout==null?initial:progress();
        int w=Math.max(1,Math.round(getWidth()*s.width/100f-dp(30)));
        textPaint.setColor(fg());textPaint.setTextSize(sp(s.size));textPaint.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));
        layout=StaticLayout.Builder.obtain(s.text,0,s.text.length(),textPaint,w)
            .setAlignment(s.center?Layout.Alignment.ALIGN_CENTER:Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(dp(2),1+s.spacing/100f).setIncludePad(false).build();
        max=Math.max(1,layout.getLineTop(Math.max(0,layout.getLineCount()-1)));
        offset=fraction*max;invalidate();
    }
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){rebuild();}
    float progress(){return Math.max(0,Math.min(1,offset/max));}
    void seek(float q){offset=Math.max(0,Math.min(max,q*max));finished=false;invalidate();notifyChange();}
    void toggle(){if(playing){pause();return;} if(finished||progress()>=.999f)seek(0);playing=true;last=0;countdownEnd=SystemClock.uptimeMillis()+s.countdown*1000L;invalidate();notifyChange();}
    void pause(){playing=false;countdownEnd=0;last=0;invalidate();notifyChange();}
    void step(int dir){if(layout==null)return;int line=layout.getLineForVertical((int)offset);int target=Math.max(0,Math.min(layout.getLineCount()-1,line+dir*3));offset=layout.getLineTop(target);finished=false;invalidate();notifyChange();}
    void cue(int dir){
        if(layout==null)return;
        int position=layout.getLineStart(layout.getLineForVertical((int)offset));
        String t=s.text;int target;
        if(dir>0){target=t.indexOf("\n\n",position+1);target=target<0?t.length():target+2;}
        else{target=t.lastIndexOf("\n\n",Math.max(-1,position-3));target=target<0?0:target+2;}
        seek(layout.getLineTop(layout.getLineForOffset(Math.min(t.length(),target)))/max);
    }
    void notifyChange(){if(changed!=null)changed.run();}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        if(!transparent)c.drawColor(bg()); else c.drawColor(0x99101419);
        if(layout==null)return;
        long now=SystemClock.uptimeMillis();count=playing&&countdownEnd>now?(int)Math.ceil((countdownEnd-now)/1000.0):0;
        if(playing&&count==0){
            if(last!=0&&audible){
                long dt=Math.min(100,now-last);elapsed+=dt;
                float duration=Math.max(1,s.words())*60f/s.wpm;
                offset+=max/duration*dt/1000f;
                if(offset>=max){if(s.loop)offset=0;else{offset=max;playing=false;finished=true;}}
            }
            last=now;
        }else last=0;
        float focus=getHeight()*s.focus/100f;
        c.save();c.scale(s.mirror?-1:1,s.flip?-1:1,getWidth()/2f,getHeight()/2f);
        c.translate((getWidth()-layout.getWidth())/2f,focus-offset);
        layout.draw(c);c.restore();
        p.setColor(0xff83e8ca);float lineY=s.flip?getHeight()-focus:focus;
        Path marker=new Path();marker.moveTo(dp(3),lineY+dp(8));marker.lineTo(dp(13),lineY+dp(14));marker.lineTo(dp(3),lineY+dp(20));marker.close();c.drawPath(marker,p);
        p.setStrokeWidth(dp(1));p.setColor(0x5583e8ca);c.drawLine(0,lineY-dp(2),getWidth(),lineY-dp(2),p);
        if(count>0){p.setColor(0xbb000000);c.drawRect(0,0,getWidth(),getHeight(),p);p.setColor(0xff83e8ca);p.setTextSize(sp(84));p.setTextAlign(Paint.Align.CENTER);c.drawText(""+count,getWidth()/2f,getHeight()/2f,p);p.setTextSize(sp(14));c.drawText("GET READY",getWidth()/2f,getHeight()/2f+dp(32),p);}
        if(playing){postInvalidateOnAnimation();}
        if(now-lastNotify>220||finished){lastNotify=now;notifyChange();}
    }
    long lastNotify=0;
    @Override public boolean onTouchEvent(android.view.MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:startY=e.getY();startOffset=offset;dragged=false;return true;
            case MotionEvent.ACTION_MOVE:float d=e.getY()-startY;if(Math.abs(d)>dp(8))dragged=true;if(dragged){if(playing)pause();offset=Math.max(0,Math.min(max,startOffset-d*(s.flip?-1:1)));finished=false;invalidate();notifyChange();}return true;
            case MotionEvent.ACTION_UP:if(!dragged){performClick();toggle();}return true;
            default:return true;
        }
    }
    @Override public boolean performClick(){super.performClick();return true;}
}
